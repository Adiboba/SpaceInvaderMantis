package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Iterator;

/**
 * Main facade and lifecycle owner. Create one instance per game application,
 * initialize it once, then start/end a run as the host game starts/ends runs.
 */
public final class CardSystem {
    private final CardCatalog catalog;
    private final Random random;
    private final CardEffectEngine effectEngine;
    private CardManager manager;
    private CardRewardSystem rewardSystem;
    private final CardAPI api;
    private boolean initialized;
    private boolean running;
    private final List<CardAPI.TemporaryAlly> activeAllies = new ArrayList<CardAPI.TemporaryAlly>();
    private long nextAllySequence = 1L;

    public CardSystem() { this(new Random()); }

    /** Random is injectable to make reward and combat-proc tests deterministic. */
    public CardSystem(Random random) {
        this.random = random == null ? new Random() : random;
        this.catalog = new CardCatalog();
        this.effectEngine = new CardEffectEngine();
        this.api = new CardAPI(this);
    }

    public synchronized void initialize() {
        if (initialized) return;
        manager = new CardManager(catalog);
        rewardSystem = new CardRewardSystem(catalog, random);
        initialized = true;
    }

    public synchronized void startRun(CardAPI.ShipProfile initialShip) {
        if (!initialized) throw new IllegalStateException("Call initialize() before startRun()");
        if (running) throw new IllegalStateException("A Card System run is already active");
        manager.startRun(initialShip);
        activeAllies.clear();
        nextAllySequence = 1L;
        rewardSystem.resetForNewRun();
        running = true;
        markEffectsDirty();
    }

    public synchronized void endRun() {
        if (!initialized || !running) return;
        manager.endRun();
        activeAllies.clear();
        rewardSystem.resetForNewRun();
        running = false;
        markEffectsDirty();
    }

    public CardAPI api() { return api; }
    public CardAPI getAPI() { return api; }
    public boolean isInitialized() { return initialized; }
    public boolean isRunning() { return running; }
    public boolean isReady() { return initialized; }

    public synchronized CardAPI.SystemStatus getStatus() {
        CardAPI.SystemStatus.State state;
        if (!initialized) state = CardAPI.SystemStatus.State.NOT_INITIALIZED;
        else if (running) state = CardAPI.SystemStatus.State.RUNNING;
        else state = CardAPI.SystemStatus.State.INITIALIZED_IDLE;
        return new CardAPI.SystemStatus(state,
                running ? manager.equippedCount() : 0,
                running ? manager.collectionCount() : 0,
                running ? manager.totalCardCopies() : 0,
                running ? countActiveAllies() : 0,
                running && manager.getShipProfile() != null ? manager.getShipProfile().getId() : null);
    }

    /** Returns a reward offer on completed levels 2, 4, 6, ...; otherwise null. */
    public synchronized CardAPI.RewardOffer onLevelCompleted(int completedLevel) {
        ensureRunning();
        List<String> ids = rewardSystem.onLevelCompleted(completedLevel, manager);
        return ids.isEmpty() ? null : createOffer(rewardSystem.getPendingLevel(), ids);
    }

    synchronized boolean chooseReward(int choiceIndex) {
        ensureRunning();
        boolean selected = rewardSystem.selectChoice(choiceIndex, manager);
        if (selected) markEffectsDirty();
        return selected;
    }

    synchronized CardAPI.RewardOffer getPendingReward() {
        if (!running || rewardSystem.getPendingIds().isEmpty()) return null;
        return createOffer(rewardSystem.getPendingLevel(), rewardSystem.getPendingIds());
    }

    private CardAPI.RewardOffer createOffer(int level, List<String> ids) {
        List<CardAPI.CardInfo> choices = new ArrayList<CardAPI.CardInfo>();
        for (String id : ids) {
            CardCatalog.CardDefinition definition = catalog.get(id);
            if (definition != null) choices.add(toInfo(definition));
        }
        return new CardAPI.RewardOffer(level, choices);
    }

    synchronized CardManager.AddResult grantCard(String cardId) {
        ensureRunning();
        CardManager.AddResult result = manager.addCard(cardId);
        if (result != CardManager.AddResult.UNKNOWN_CARD
                && result != CardManager.AddResult.NON_STACKABLE_DUPLICATE
                && result != CardManager.AddResult.STACK_LIMIT_REACHED) markEffectsDirty();
        return result;
    }

    synchronized boolean equip(String cardId, int slotIndex) {
        ensureRunning();
        boolean changed = manager.equip(cardId, slotIndex);
        if (changed) markEffectsDirty();
        return changed;
    }

    synchronized boolean move(String cardId, int slotIndex) {
        ensureRunning();
        boolean changed = manager.move(cardId, slotIndex);
        if (changed) markEffectsDirty();
        return changed;
    }

    synchronized boolean unequip(int slotIndex) {
        ensureRunning();
        boolean changed = manager.unequip(slotIndex);
        if (changed) markEffectsDirty();
        return changed;
    }

    synchronized void setShipProfile(CardAPI.ShipProfile profile) {
        ensureRunning();
        manager.setShipProfile(profile);
        markEffectsDirty();
    }

    synchronized CardAPI.DoomResult activateDoom(int currentLevel, List<Integer> bossLevels) {
        ensureRunning();
        if (!manager.owns(CardCatalog.DOOM)
                || !manager.getLoadout().contains(CardCatalog.DOOM)) {
            return new CardAPI.DoomResult(false, -1, "Doom must be equipped before activation.");
        }
        int destination = Integer.MAX_VALUE;
        if (bossLevels != null) {
            for (Integer level : bossLevels) {
                if (level != null && level.intValue() > currentLevel && level.intValue() < destination) {
                    destination = level.intValue();
                }
            }
        }
        if (destination == Integer.MAX_VALUE) {
            return new CardAPI.DoomResult(false, -1, "There is no upcoming boss level.");
        }
        manager.consumeEquippedCard(CardCatalog.DOOM);
        markEffectsDirty();
        return new CardAPI.DoomResult(true, destination, "Doom activated. Proceed to boss level " + destination + ".");
    }

    synchronized int rollLifestealOnEnemyDefeated() {
        ensureRunning();
        return effectEngine.rollLifestealOnEnemyDefeated(getActiveEffects(), random);
    }

    synchronized CardAPI.LifestealResult rollLifestealOnEnemyDefeated(int currentHealth, int maxHealth) {
        ensureRunning();
        return effectEngine.rollLifestealOnEnemyDefeated(getActiveEffects(), currentHealth, maxHealth, random);
    }

    synchronized CardAPI.AllyEvent rollNecromancyOnEnemyDefeated(String enemyTypeId) {
        ensureRunning();
        return effectEngine.rollNecromancyOnEnemyDefeated(getActiveEffects(), enemyTypeId, random);
    }

    synchronized CardAPI.TemporaryAlly trySummonTemporaryAlly(CardAPI.EnemyBlueprint defeatedEnemy,
            long nowMillis) {
        ensureRunning();
        purgeInactiveAllies();
        if (activeAllies.size() >= CardEffectEngine.MAX_ACTIVE_ALLIES) return null;
        String allyId = "card-ally-" + nextAllySequence++;
        CardAPI.TemporaryAlly ally = effectEngine.createTemporaryAlly(
                getActiveEffects(), defeatedEnemy, nowMillis, allyId, random);
        if (ally != null) activeAllies.add(ally);
        return ally;
    }

    synchronized List<CardAPI.AllyAction> updateTemporaryAllies(long nowMillis,
            double playerX, double playerY, List<CardAPI.CombatTarget> hostiles) {
        ensureRunning();
        List<CardAPI.AllyAction> actions = new ArrayList<CardAPI.AllyAction>();
        Iterator<CardAPI.TemporaryAlly> iterator = activeAllies.iterator();
        while (iterator.hasNext()) {
            CardAPI.TemporaryAlly ally = iterator.next();
            CardAPI.AllyAction action = ally.update(nowMillis, playerX, playerY, hostiles);
            actions.add(action);
            if (action.getType() == CardAPI.AllyAction.Type.EXPIRED) iterator.remove();
        }
        return Collections.unmodifiableList(actions);
    }

    private void purgeInactiveAllies() {
        Iterator<CardAPI.TemporaryAlly> iterator = activeAllies.iterator();
        while (iterator.hasNext()) if (!iterator.next().isActive()) iterator.remove();
    }

    private int countActiveAllies() {
        int count = 0;
        for (CardAPI.TemporaryAlly ally : activeAllies) if (ally.isActive()) count++;
        return count;
    }

    synchronized List<CardAPI.TemporaryAllySnapshot> getActiveAllies() {
        List<CardAPI.TemporaryAllySnapshot> result = new ArrayList<CardAPI.TemporaryAllySnapshot>();
        if (running) {
            for (CardAPI.TemporaryAlly ally : activeAllies) {
                if (ally.isActive()) result.add(new CardAPI.TemporaryAllySnapshot(ally));
            }
        }
        return Collections.unmodifiableList(result);
    }

    synchronized CardAPI.RicochetTracker createRicochetTracker() {
        ensureRunning();
        return effectEngine.createRicochetTracker(getActiveEffects(), random);
    }

    synchronized CardAPI.LaserCharge createLaserCharge() {
        ensureRunning();
        return effectEngine.createLaserCharge(getActiveEffects());
    }

    synchronized CardAPI.ProjectilePattern createProjectilePattern(double originX, double originY,
            double aimX, double aimY) {
        ensureRunning();
        return effectEngine.createProjectilePattern(getActiveEffects(), originX, originY, aimX, aimY);
    }

    synchronized CardAPI.EffectSnapshot getActiveEffects() {
        if (!running) return emptyEffects();
        return manager.getActiveEffects();
    }

    synchronized Map<String, Double> getEffectiveBaseStats() {
        if (!running || manager.getShipProfile() == null) return Collections.emptyMap();
        return manager.getEffectiveBaseStats();
    }

    synchronized Map<String, Double> getEffectiveAttributes() {
        if (!running) return Collections.emptyMap();
        return manager.getEffectiveAttributes();
    }

    synchronized CardAPI.ShipProfile getShipProfile() {
        return running ? manager.getShipProfile() : null;
    }

    synchronized List<CardAPI.CardInfo> getLibraryInfo() {
        List<CardAPI.CardInfo> result = new ArrayList<CardAPI.CardInfo>();
        for (CardCatalog.CardDefinition definition : catalog.getAll()) result.add(toInfo(definition));
        return Collections.unmodifiableList(result);
    }

    synchronized List<CardAPI.CardInfo> getCollectionInfo() {
        List<CardAPI.CardInfo> result = new ArrayList<CardAPI.CardInfo>();
        if (!running) return Collections.unmodifiableList(result);
        for (CardCatalog.CardDefinition definition : catalog.getAll()) {
            if (manager.owns(definition.getId())) result.add(toInfo(definition));
        }
        return Collections.unmodifiableList(result);
    }

    synchronized CardAPI.CardInfo getCardInfo(String cardId) {
        CardCatalog.CardDefinition definition = catalog.get(cardId);
        return definition == null ? null : toInfo(definition);
    }

    private CardAPI.CardInfo toInfo(CardCatalog.CardDefinition definition) {
        int count = running ? manager.count(definition.getId()) : 0;
        int equippedStacks = running ? manager.equippedStacks(definition.getId()) : 0;
        return new CardAPI.CardInfo(definition, count, equippedStacks);
    }

    synchronized List<String> getLoadoutSlots() {
        if (!running) {
            List<String> empty = new ArrayList<String>();
            for (int i = 0; i < CardLoadout.CAPACITY; i++) empty.add(null);
            return Collections.unmodifiableList(empty);
        }
        return manager.getLoadout().snapshot();
    }

    synchronized int getEquippedCount() { return running ? manager.equippedCount() : 0; }
    synchronized int getCollectionCount() { return running ? manager.collectionCount() : 0; }
    synchronized int getTotalCardCopies() { return running ? manager.totalCardCopies() : 0; }
    synchronized int getLuckLevel() { return running ? manager.luckLevel() : 0; }

    private CardAPI.EffectSnapshot emptyEffects() {
        return new CardAPI.EffectSnapshot(1.0, 1.0, 1.0, 1.0, 1.0, 1.0,
                0, 0.0, 0, false, 0L, 0.0, 0, 1, 0.0, 0L, false);
    }

    private void markEffectsDirty() {
        if (manager != null) manager.invalidateDerivedState();
    }

    private void ensureRunning() {
        if (!initialized) throw new IllegalStateException("Card System has not been initialized");
        if (!running) throw new IllegalStateException("Card System has no active run");
    }
}
