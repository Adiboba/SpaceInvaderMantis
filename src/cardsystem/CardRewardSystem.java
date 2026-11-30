package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Every-second-level reward scheduler, weighted rarity rolls and Luck-gated secrets. */
public final class CardRewardSystem {
    public static final int LEVEL_INTERVAL = 2;
    public static final int CHOICE_COUNT = 2;

    public static final int COMMON_WEIGHT = 60;
    public static final int RARE_WEIGHT = 25;
    public static final int EPIC_WEIGHT = 10;
    public static final int LEGENDARY_WEIGHT = 5;

    public static final double GRIFFIN_SECRET_CHANCE = 0.005; // 0.5% per reward slot.
    public static final double DOOM_SECRET_CHANCE = 0.001;    // 0.1% per reward slot.

    private final CardCatalog catalog;
    private final Random random;
    private int lastRewardedLevel = -1;
    private int pendingLevel = -1;
    private List<String> pendingIds = Collections.emptyList();

    CardRewardSystem(CardCatalog catalog, Random random) {
        this.catalog = catalog;
        this.random = random == null ? new Random() : random;
    }

    /** Returns true for level 2, 4, 6, ...; other completed levels grant no card reward. */
    public boolean isRewardLevel(int completedLevel) {
        return completedLevel > 0 && completedLevel % LEVEL_INTERVAL == 0;
    }

    /**
     * Creates exactly two different card choices on reward levels. Repeated calls
     * while an offer is pending return the existing offer and do not reroll it.
     */
    public List<String> onLevelCompleted(int completedLevel, CardManager manager) {
        if (!isRewardLevel(completedLevel) || manager == null) return Collections.emptyList();
        if (pendingLevel == completedLevel && !pendingIds.isEmpty()) return pendingIds;
        if (completedLevel == lastRewardedLevel) return Collections.emptyList();
        if (!pendingIds.isEmpty()) return pendingIds;

        List<String> choices = new ArrayList<String>(CHOICE_COUNT);
        Set<String> used = new HashSet<String>();
        for (int i = 0; i < CHOICE_COUNT; i++) {
            String id = drawCard(manager, used);
            if (id != null) {
                choices.add(id);
                used.add(id);
            }
        }
        if (choices.isEmpty()) return Collections.emptyList();
        pendingLevel = completedLevel;
        lastRewardedLevel = completedLevel;
        pendingIds = Collections.unmodifiableList(choices);
        return pendingIds;
    }

    private String drawCard(CardManager manager, Set<String> alreadyOffered) {
        String secret = drawEligibleSecret(manager, alreadyOffered);
        if (secret != null) return secret;

        CardCatalog.Rarity rarity = rollStandardRarity(random.nextInt(100));
        List<String> candidates = candidatesFor(manager, rarity, alreadyOffered);
        if (candidates.isEmpty()) {
            List<String> fallback = new ArrayList<String>();
            for (CardCatalog.Rarity option : new CardCatalog.Rarity[] {
                    CardCatalog.Rarity.COMMON, CardCatalog.Rarity.RARE,
                    CardCatalog.Rarity.EPIC, CardCatalog.Rarity.LEGENDARY }) {
                fallback.addAll(candidatesFor(manager, option, alreadyOffered));
            }
            candidates = fallback;
        }
        if (candidates.isEmpty()) return null;
        return candidates.get(random.nextInt(candidates.size()));
    }

    private String drawEligibleSecret(CardManager manager, Set<String> alreadyOffered) {
        int luck = manager.luckLevel();
        boolean doomEligible = isSecretEligible(CardCatalog.DOOM, luck)
                && canOffer(manager, CardCatalog.DOOM, alreadyOffered);
        boolean griffinEligible = isSecretEligible(CardCatalog.GRIFFIN_BLESSING, luck)
                && canOffer(manager, CardCatalog.GRIFFIN_BLESSING, alreadyOffered);
        if (!doomEligible && !griffinEligible) return null;

        // Use non-overlapping ranges so configured secret chances remain exact.
        double roll = random.nextDouble();
        if (doomEligible && roll < DOOM_SECRET_CHANCE) return CardCatalog.DOOM;
        if (griffinEligible && roll < DOOM_SECRET_CHANCE + GRIFFIN_SECRET_CHANCE
                && doomEligible) return CardCatalog.GRIFFIN_BLESSING;
        if (griffinEligible && !doomEligible && roll < GRIFFIN_SECRET_CHANCE) {
            return CardCatalog.GRIFFIN_BLESSING;
        }
        return null;
    }

    private List<String> candidatesFor(CardManager manager, CardCatalog.Rarity rarity,
            Set<String> alreadyOffered) {
        List<String> result = new ArrayList<String>();
        for (CardCatalog.CardDefinition definition : catalog.getByRarity(rarity)) {
            if (alreadyOffered.contains(definition.getId())) continue;
            if (canOffer(manager, definition.getId(), alreadyOffered)) result.add(definition.getId());
        }
        return result;
    }

    private boolean canOffer(CardManager manager, String id, Set<String> alreadyOffered) {
        if (alreadyOffered.contains(id)) return false;
        CardCatalog.CardDefinition definition = catalog.get(id);
        if (definition == null) return false;
        int owned = manager.count(id);
        if (owned > 0 && !definition.isStackable()) return false;
        return owned < definition.getMaxStacks();
    }

    public static boolean isSecretEligible(String cardId, int equippedLuckLevel) {
        if (CardCatalog.GRIFFIN_BLESSING.equals(cardId)) return equippedLuckLevel >= 2;
        if (CardCatalog.DOOM.equals(cardId)) return equippedLuckLevel >= 4;
        return false;
    }

    public static double getSecretChance(String cardId) {
        if (CardCatalog.GRIFFIN_BLESSING.equals(cardId)) return GRIFFIN_SECRET_CHANCE;
        if (CardCatalog.DOOM.equals(cardId)) return DOOM_SECRET_CHANCE;
        return 0.0;
    }

    /** Input is a percentile in [0, 99], exposed for deterministic tests and tools. */
    public static CardCatalog.Rarity rollStandardRarity(int percentile) {
        if (percentile < 0 || percentile >= 100) throw new IllegalArgumentException("percentile must be 0..99");
        if (percentile < COMMON_WEIGHT) return CardCatalog.Rarity.COMMON;
        if (percentile < COMMON_WEIGHT + RARE_WEIGHT) return CardCatalog.Rarity.RARE;
        if (percentile < COMMON_WEIGHT + RARE_WEIGHT + EPIC_WEIGHT) return CardCatalog.Rarity.EPIC;
        return CardCatalog.Rarity.LEGENDARY;
    }

    public boolean selectChoice(int choiceIndex, CardManager manager) {
        if (manager == null || pendingIds.isEmpty() || choiceIndex < 0 || choiceIndex >= pendingIds.size()) {
            return false;
        }
        String id = pendingIds.get(choiceIndex);
        CardManager.AddResult result = manager.addCard(id);
        if (result == CardManager.AddResult.UNKNOWN_CARD
                || result == CardManager.AddResult.NON_STACKABLE_DUPLICATE
                || result == CardManager.AddResult.STACK_LIMIT_REACHED) {
            return false;
        }
        pendingIds = Collections.emptyList();
        pendingLevel = -1;
        return true;
    }

    public List<String> getPendingIds() { return pendingIds; }
    public int getPendingLevel() { return pendingLevel; }

    public void resetForNewRun() {
        lastRewardedLevel = -1;
        pendingLevel = -1;
        pendingIds = Collections.emptyList();
    }
}
