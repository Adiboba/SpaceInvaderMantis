package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Owns run-only card collection and the active eight-slot loadout. */
final class CardManager {
    enum AddResult {
        NEW_EQUIPPED, NEW_STORED, STACKED_EQUIPPED, STACKED_STORED,
        NON_STACKABLE_DUPLICATE, STACK_LIMIT_REACHED, UNKNOWN_CARD
    }

    private final CardCatalog catalog;
    private final Map<String, Integer> collection = new LinkedHashMap<String, Integer>();
    private final CardLoadout loadout = new CardLoadout();
    private CardAPI.ShipProfile shipProfile;
    private boolean derivedStateDirty = true;
    private CardAPI.EffectSnapshot cachedEffects;
    private Map<String, Double> cachedEffectiveBaseStats = Collections.emptyMap();
    private Map<String, Double> cachedEffectiveAttributes = Collections.emptyMap();

    CardManager(CardCatalog catalog) { this.catalog = catalog; }

    void startRun(CardAPI.ShipProfile profile) {
        collection.clear();
        loadout.clear();
        shipProfile = profile == null ? CardAPI.ShipProfile.empty("unknown", "Unknown Ship") : profile;
        invalidateDerivedState();
    }

    void endRun() {
        collection.clear();
        loadout.clear();
        shipProfile = null;
        invalidateDerivedState();
    }

    AddResult addCard(String cardId) {
        CardCatalog.CardDefinition definition = catalog.get(cardId);
        if (definition == null) return AddResult.UNKNOWN_CARD;
        Integer current = collection.get(cardId);
        if (current != null) {
            if (!definition.isStackable()) return AddResult.NON_STACKABLE_DUPLICATE;
            if (current.intValue() >= definition.getMaxStacks()) return AddResult.STACK_LIMIT_REACHED;
            collection.put(cardId, current.intValue() + 1);
            if (loadout.autoEquip(cardId)) {
                invalidateDerivedState();
                return AddResult.STACKED_EQUIPPED;
            }
            invalidateDerivedState();
            return AddResult.STACKED_STORED;
        }
        collection.put(cardId, Integer.valueOf(1));
        boolean equipped = loadout.autoEquip(cardId);
        invalidateDerivedState();
        return equipped ? AddResult.NEW_EQUIPPED : AddResult.NEW_STORED;
    }

    boolean equip(String cardId, int slot) {
        boolean hasUnequippedCopy = collection.containsKey(cardId)
                && loadout.count(cardId) < count(cardId);
        boolean changed = hasUnequippedCopy && loadout.equip(cardId, slot);
        if (changed) invalidateDerivedState();
        return changed;
    }

    boolean move(String cardId, int slot) {
        boolean changed = collection.containsKey(cardId) && loadout.move(cardId, slot);
        if (changed) invalidateDerivedState();
        return changed;
    }

    boolean unequip(int slot) {
        boolean changed = loadout.unequip(slot);
        if (changed) invalidateDerivedState();
        return changed;
    }

    boolean owns(String cardId) { return collection.containsKey(cardId); }
    int count(String cardId) {
        Integer count = collection.get(cardId);
        return count == null ? 0 : count.intValue();
    }
    int equippedStacks(String cardId) { return loadout.count(cardId); }
    int luckLevel() { return equippedStacks(CardCatalog.LUCK_BLESSINGS); }
    int equippedCount() { return loadout.size(); }
    int collectionCount() { return collection.size(); }
    int totalCardCopies() {
        int total = 0;
        for (Integer count : collection.values()) total += count.intValue();
        return total;
    }
    CardLoadout getLoadout() { return loadout; }
    List<CardCatalog.CardDefinition> getDefinitions() { return catalog.getAll(); }
    CardAPI.ShipProfile getShipProfile() { return shipProfile; }

    Map<String, Integer> getCollectionSnapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(collection));
    }

    /**
     * Central buff/attribute manager. The snapshot is recalculated only after
     * collection, loadout, or ship-profile changes; normal frame reads are cached.
     */
    CardAPI.EffectSnapshot getActiveEffects() {
        ensureDerivedState();
        return cachedEffects;
    }

    /** Ship base attributes after equipped Griffin Blessing has been applied. */
    Map<String, Double> getEffectiveBaseStats() {
        ensureDerivedState();
        return cachedEffectiveBaseStats;
    }

    /**
     * Unified attribute view: host base attributes plus namespaced card-derived
     * multipliers and combat attributes. The card.* keys never overwrite host keys.
     */
    Map<String, Double> getEffectiveAttributes() {
        ensureDerivedState();
        return cachedEffectiveAttributes;
    }

    void invalidateDerivedState() {
        derivedStateDirty = true;
        cachedEffects = null;
        cachedEffectiveBaseStats = Collections.emptyMap();
        cachedEffectiveAttributes = Collections.emptyMap();
    }

    private void ensureDerivedState() {
        if (!derivedStateDirty && cachedEffects != null) return;

        double fireRate = 1.0;
        double projectileSize = 1.0;
        double projectileSpeed = 1.0;
        double shieldDuration = 1.0;
        double freezeDuration = 1.0;
        double score = 1.0;
        int luck = 0;
        double ricochetChance = 0.0;
        int ricochetBounces = 0;
        boolean laserEnabled = false;
        long laserCharge = 0L;
        double lifestealChance = 0.0;
        int lifestealHeal = 0;
        int spreadProjectiles = 1;
        double necromancyChance = 0.0;
        boolean griffin = false;

        for (CardCatalog.CardDefinition definition : catalog.getAll()) {
            int stacks = equippedStacks(definition.getId());
            if (stacks <= 0) continue;
            switch (definition.getEffectType()) {
                case FIRE_RATE: fireRate += definition.getValuePerStack() * stacks; break;
                case PROJECTILE_SIZE: projectileSize += definition.getValuePerStack() * stacks; break;
                case PROJECTILE_SPEED: projectileSpeed += definition.getValuePerStack() * stacks; break;
                case SHIELD_DURATION: shieldDuration += definition.getValuePerStack() * stacks; break;
                case FREEZE_DURATION: freezeDuration += definition.getValuePerStack() * stacks; break;
                case SCORE: score += definition.getValuePerStack() * stacks; break;
                case LUCK: luck += stacks; break;
                case RICOCHET:
                    // A single equipped copy guarantees the first eligible bounce.
                    // Additional equipped copies add one bounce each, capped at four.
                    ricochetChance = 1.0;
                    ricochetBounces = Math.min(CardEffectEngine.MAX_RICOCHET_BOUNCES, stacks);
                    break;
                case LASER_CONVERSION:
                    laserEnabled = true;
                    laserCharge = Math.max(1500L,
                            3000L - (stacks - 1) * (long) definition.getValuePerStack());
                    break;
                case LIFESTEAL:
                    lifestealChance = Math.min(0.50, definition.getValuePerStack() * stacks);
                    lifestealHeal = 1;
                    break;
                case TRIPLE_SPACE_SHOT:
                    spreadProjectiles = Math.min(5, 3 + Math.max(0, stacks - 1));
                    break;
                case NECROMANCY:
                    necromancyChance = Math.min(0.30, definition.getValuePerStack() * stacks);
                    break;
                case GRIFFIN_BLESSING: griffin = true; break;
                case DOOM:
                default: break;
            }
        }

        cachedEffects = new CardAPI.EffectSnapshot(fireRate, projectileSize, projectileSpeed,
                shieldDuration, freezeDuration, score, luck, ricochetChance, ricochetBounces,
                laserEnabled, laserCharge, lifestealChance, lifestealHeal, spreadProjectiles,
                necromancyChance, necromancyChance > 0.0 ? 8000L : 0L, griffin);

        Map<String, Double> baseStats = new LinkedHashMap<String, Double>();
        if (shipProfile != null) baseStats.putAll(shipProfile.getBaseStats());
        if (griffin) {
            for (Map.Entry<String, Double> entry : new ArrayList<Map.Entry<String, Double>>(baseStats.entrySet())) {
                baseStats.put(entry.getKey(), Double.valueOf(entry.getValue().doubleValue() + 2.0));
            }
        }
        cachedEffectiveBaseStats = Collections.unmodifiableMap(baseStats);

        Map<String, Double> attributes = new LinkedHashMap<String, Double>(baseStats);
        attributes.put("card.fireRateMultiplier", Double.valueOf(fireRate));
        attributes.put("card.projectileSizeMultiplier", Double.valueOf(projectileSize));
        attributes.put("card.projectileSpeedMultiplier", Double.valueOf(projectileSpeed));
        attributes.put("card.shieldDurationMultiplier", Double.valueOf(shieldDuration));
        attributes.put("card.freezeDurationMultiplier", Double.valueOf(freezeDuration));
        attributes.put("card.scoreMultiplier", Double.valueOf(score));
        attributes.put("card.luckLevel", Double.valueOf(luck));
        attributes.put("card.ricochetChance", Double.valueOf(ricochetChance));
        attributes.put("card.ricochetMaxBounces", Double.valueOf(ricochetBounces));
        attributes.put("card.laserEnabled", Double.valueOf(laserEnabled ? 1.0 : 0.0));
        attributes.put("card.laserChargeMillis", Double.valueOf(laserCharge));
        attributes.put("card.lifestealChance", Double.valueOf(lifestealChance));
        attributes.put("card.lifestealHeal", Double.valueOf(lifestealHeal));
        attributes.put("card.spreadProjectiles", Double.valueOf(spreadProjectiles));
        attributes.put("card.necromancyChance", Double.valueOf(necromancyChance));
        attributes.put("card.allyDurationMillis", Double.valueOf(necromancyChance > 0.0 ? 8000L : 0L));
        attributes.put("card.griffinBlessing", Double.valueOf(griffin ? 1.0 : 0.0));
        cachedEffectiveAttributes = Collections.unmodifiableMap(attributes);
        derivedStateDirty = false;
    }

    CardManager.AddResult consumeEquippedCard(String cardId) {
        if (!loadout.contains(cardId) || !collection.containsKey(cardId)) return AddResult.UNKNOWN_CARD;
        loadout.remove(cardId);
        collection.remove(cardId);
        invalidateDerivedState();
        return AddResult.NEW_STORED;
    }

    boolean isAtStackLimit(String cardId) {
        CardCatalog.CardDefinition definition = catalog.get(cardId);
        return definition != null && count(cardId) >= definition.getMaxStacks();
    }

    List<String> availableRewardCardIds() {
        List<String> result = new ArrayList<String>();
        for (CardCatalog.CardDefinition definition : catalog.getAll()) {
            if (definition.isSecret() && count(definition.getId()) > 0) continue;
            if (count(definition.getId()) >= definition.getMaxStacks()) continue;
            result.add(definition.getId());
        }
        return result;
    }

    void setShipProfile(CardAPI.ShipProfile profile) {
        if (profile != null) {
            shipProfile = profile;
            invalidateDerivedState();
        }
    }
}
