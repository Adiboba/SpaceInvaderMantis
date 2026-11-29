package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Stable public interface for the standalone Card System. */
public final class CardAPI {
    private final CardSystem system;

    CardAPI(CardSystem system) { this.system = system; }

    public boolean isInitialized() { return system.isInitialized(); }
    public boolean isRunning() { return system.isRunning(); }
    public boolean isReady() { return system.isReady(); }
    public SystemStatus getStatus() { return system.getStatus(); }
    public List<CardInfo> getLibrary() { return system.getLibraryInfo(); }
    public List<CardInfo> getCollection() { return system.getCollectionInfo(); }
    public CardInfo getCard(String cardId) { return system.getCardInfo(cardId); }
    public List<String> getLoadoutSlots() { return system.getLoadoutSlots(); }
    public int getLoadoutCapacity() { return CardLoadout.CAPACITY; }
    public int getEquippedCount() { return system.getEquippedCount(); }
    public int getCollectionCount() { return system.getCollectionCount(); }
    public int getTotalCardCopies() { return system.getTotalCardCopies(); }
    public int getLuckLevel() { return system.getLuckLevel(); }
    public RewardOffer getPendingReward() { return system.getPendingReward(); }
    public EffectSnapshot getActiveEffects() { return system.getActiveEffects(); }
    public Map<String, Double> getEffectiveBaseStats() { return system.getEffectiveBaseStats(); }
    public CardAPI.ShipProfile getShipProfile() { return system.getShipProfile(); }

    public boolean chooseReward(int choiceIndex) { return system.chooseReward(choiceIndex); }
    /** Controlled entry point for host reward events and standalone tests. */
    public GrantResult grantCard(String cardId) {
        CardManager.AddResult result = system.grantCard(cardId);
        return GrantResult.valueOf(result.name());
    }
    public boolean equip(String cardId, int slotIndex) { return system.equip(cardId, slotIndex); }
    public boolean move(String cardId, int slotIndex) { return system.move(cardId, slotIndex); }
    public boolean unequip(int slotIndex) { return system.unequip(slotIndex); }
    public void setShipProfile(ShipProfile profile) { system.setShipProfile(profile); }
    public DoomResult activateDoom(int currentLevel, List<Integer> bossLevels) {
        return system.activateDoom(currentLevel, bossLevels);
    }
    public int rollLifestealOnEnemyDefeated() { return system.rollLifestealOnEnemyDefeated(); }
    public AllyEvent rollNecromancyOnEnemyDefeated(String enemyTypeId) {
        return system.rollNecromancyOnEnemyDefeated(enemyTypeId);
    }
    public RicochetTracker createRicochetTracker() { return system.createRicochetTracker(); }
    public LaserCharge createLaserCharge() { return system.createLaserCharge(); }

    public enum GrantResult {
        NEW_EQUIPPED, NEW_STORED, STACKED_EQUIPPED, STACKED_STORED,
        NON_STACKABLE_DUPLICATE, STACK_LIMIT_REACHED, UNKNOWN_CARD
    }

    public static final class ShipProfile {
        private final String id;
        private final String name;
        private final Map<String, Double> baseStats;

        public ShipProfile(String id, String name, Map<String, Double> baseStats) {
            if (id == null || id.trim().isEmpty() || name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Ship id and name are required");
            }
            this.id = id.trim();
            this.name = name.trim();
            Map<String, Double> copy = new LinkedHashMap<String, Double>();
            if (baseStats != null) {
                for (Map.Entry<String, Double> entry : baseStats.entrySet()) {
                    if (entry.getKey() == null || entry.getKey().trim().isEmpty() || entry.getValue() == null
                            || Double.isNaN(entry.getValue().doubleValue())
                            || Double.isInfinite(entry.getValue().doubleValue())) {
                        throw new IllegalArgumentException("Ship base stats must have valid names and finite values");
                    }
                    copy.put(entry.getKey(), entry.getValue());
                }
            }
            this.baseStats = Collections.unmodifiableMap(copy);
        }

        public static ShipProfile empty(String id, String name) {
            return new ShipProfile(id, name, Collections.<String, Double>emptyMap());
        }
        public String getId() { return id; }
        public String getName() { return name; }
        public Map<String, Double> getBaseStats() { return baseStats; }
    }

    public static final class CardInfo {
        private final CardCatalog.CardDefinition definition;
        private final int stacks;
        private final boolean equipped;

        CardInfo(CardCatalog.CardDefinition definition, int stacks, boolean equipped) {
            this.definition = definition;
            this.stacks = stacks;
            this.equipped = equipped;
        }
        public String getId() { return definition.getId(); }
        public String getName() { return definition.getName(); }
        public String getDescription() { return definition.getDescription(); }
        public String getEffectText() { return definition.getEffectText(); }
        public CardCatalog.Rarity getRarity() { return definition.getRarity(); }
        public CardCatalog.EffectType getEffectType() { return definition.getEffectType(); }
        public int getStacks() { return stacks; }
        public int getMaxStacks() { return definition.getMaxStacks(); }
        public boolean isStackable() { return definition.isStackable(); }
        public boolean isEquipped() { return equipped; }
        public int getRequiredLuck() { return definition.getRequiredLuck(); }
        public String getArtworkKey() { return definition.getId(); }
        public CardCatalog.CardDefinition getDefinition() { return definition; }
    }

    public static final class RewardOffer {
        private final int completedLevel;
        private final List<CardInfo> choices;
        RewardOffer(int completedLevel, List<CardInfo> choices) {
            this.completedLevel = completedLevel;
            this.choices = Collections.unmodifiableList(new ArrayList<CardInfo>(choices));
        }
        public int getCompletedLevel() { return completedLevel; }
        public List<CardInfo> getChoices() { return choices; }
        public int size() { return choices.size(); }
    }

    public static final class SystemStatus {
        public enum State { NOT_INITIALIZED, INITIALIZED_IDLE, RUNNING }
        private final State state;
        private final int equippedCount;
        private final int ownedTypes;
        private final int totalCopies;
        private final String shipId;
        SystemStatus(State state, int equippedCount, int ownedTypes, int totalCopies, String shipId) {
            this.state = state;
            this.equippedCount = equippedCount;
            this.ownedTypes = ownedTypes;
            this.totalCopies = totalCopies;
            this.shipId = shipId;
        }
        public State getState() { return state; }
        public boolean isInitialized() { return state != State.NOT_INITIALIZED; }
        public boolean isRunning() { return state == State.RUNNING; }
        public boolean isReady() { return isInitialized(); }
        public int getEquippedCount() { return equippedCount; }
        public int getOwnedTypes() { return ownedTypes; }
        public int getTotalCopies() { return totalCopies; }
        public String getShipId() { return shipId; }
    }

    public static final class EffectSnapshot {
        private final double fireRateMultiplier;
        private final double projectileSizeMultiplier;
        private final double projectileSpeedMultiplier;
        private final double shieldDurationMultiplier;
        private final double freezeDurationMultiplier;
        private final double scoreMultiplier;
        private final int luckLevel;
        private final double ricochetChance;
        private final int ricochetMaxBounces;
        private final boolean laserEnabled;
        private final long laserChargeMillis;
        private final double lifestealChance;
        private final int lifestealHeal;
        private final int spreadProjectiles;
        private final double necromancyChance;
        private final long allyDurationMillis;
        private final boolean griffinBlessing;

        EffectSnapshot(double fireRateMultiplier, double projectileSizeMultiplier,
                double projectileSpeedMultiplier, double shieldDurationMultiplier,
                double freezeDurationMultiplier, double scoreMultiplier, int luckLevel,
                double ricochetChance, int ricochetMaxBounces, boolean laserEnabled,
                long laserChargeMillis, double lifestealChance, int lifestealHeal,
                int spreadProjectiles, double necromancyChance, long allyDurationMillis,
                boolean griffinBlessing) {
            this.fireRateMultiplier = fireRateMultiplier;
            this.projectileSizeMultiplier = projectileSizeMultiplier;
            this.projectileSpeedMultiplier = projectileSpeedMultiplier;
            this.shieldDurationMultiplier = shieldDurationMultiplier;
            this.freezeDurationMultiplier = freezeDurationMultiplier;
            this.scoreMultiplier = scoreMultiplier;
            this.luckLevel = luckLevel;
            this.ricochetChance = ricochetChance;
            this.ricochetMaxBounces = ricochetMaxBounces;
            this.laserEnabled = laserEnabled;
            this.laserChargeMillis = laserChargeMillis;
            this.lifestealChance = lifestealChance;
            this.lifestealHeal = lifestealHeal;
            this.spreadProjectiles = spreadProjectiles;
            this.necromancyChance = necromancyChance;
            this.allyDurationMillis = allyDurationMillis;
            this.griffinBlessing = griffinBlessing;
        }
        public double getFireRateMultiplier() { return fireRateMultiplier; }
        public double getProjectileSizeMultiplier() { return projectileSizeMultiplier; }
        public double getProjectileSpeedMultiplier() { return projectileSpeedMultiplier; }
        public double getShieldDurationMultiplier() { return shieldDurationMultiplier; }
        public double getFreezeDurationMultiplier() { return freezeDurationMultiplier; }
        public double getScoreMultiplier() { return scoreMultiplier; }
        public int getLuckLevel() { return luckLevel; }
        public double getRicochetChance() { return ricochetChance; }
        public int getRicochetMaxBounces() { return ricochetMaxBounces; }
        public boolean isLaserEnabled() { return laserEnabled; }
        public long getLaserChargeMillis() { return laserChargeMillis; }
        public double getLifestealChance() { return lifestealChance; }
        public int getLifestealHeal() { return lifestealHeal; }
        public int getSpreadProjectiles() { return spreadProjectiles; }
        public double getNecromancyChance() { return necromancyChance; }
        public long getAllyDurationMillis() { return allyDurationMillis; }
        public boolean hasGriffinBlessing() { return griffinBlessing; }
    }

    public static final class DoomResult {
        private final boolean activated;
        private final int destinationLevel;
        private final String message;
        DoomResult(boolean activated, int destinationLevel, String message) {
            this.activated = activated;
            this.destinationLevel = destinationLevel;
            this.message = message;
        }
        public boolean isActivated() { return activated; }
        public int getDestinationLevel() { return destinationLevel; }
        public String getMessage() { return message; }
    }

    public static final class AllyEvent {
        private final String enemyTypeId;
        private final long durationMillis;
        AllyEvent(String enemyTypeId, long durationMillis) {
            this.enemyTypeId = enemyTypeId;
            this.durationMillis = durationMillis;
        }
        public String getEnemyTypeId() { return enemyTypeId; }
        public long getDurationMillis() { return durationMillis; }
    }

    public static final class RicochetTracker {
        private final int maxBounces;
        private int remainingBounces;
        private final List<String> hitTargets = new ArrayList<String>();
        RicochetTracker(int maxBounces) { this.maxBounces = maxBounces; this.remainingBounces = maxBounces; }
        /** Record the enemy hit by the original projectile before selecting bounce targets. */
        public boolean rememberInitialHit(String targetId) {
            if (targetId == null || hitTargets.contains(targetId)) return false;
            hitTargets.add(targetId);
            return true;
        }
        public boolean canHit(String targetId) {
            return remainingBounces > 0 && targetId != null && !hitTargets.contains(targetId);
        }
        public boolean recordBounce(String targetId) {
            if (!canHit(targetId)) return false;
            hitTargets.add(targetId);
            remainingBounces--;
            return true;
        }
        public int getRemainingBounces() { return remainingBounces; }
        public int getMaxBounces() { return maxBounces; }
    }

    public static final class LaserCharge {
        private final long chargeMillis;
        private final boolean enabled;
        private long pressedAt = -1L;
        private boolean fired;
        LaserCharge(long chargeMillis) { this.chargeMillis = chargeMillis; this.enabled = chargeMillis > 0L; }
        public void press(long nowMillis) { if (enabled && pressedAt < 0L && !fired) pressedAt = nowMillis; }
        public boolean isEnabled() { return enabled; }
        public boolean isCharged(long nowMillis) {
            return enabled && pressedAt >= 0L && nowMillis - pressedAt >= chargeMillis;
        }
        public boolean release(long nowMillis) {
            if (!enabled || fired || !isCharged(nowMillis)) { pressedAt = -1L; return false; }
            fired = true;
            pressedAt = -1L;
            return true;
        }
        public long getChargeMillis() { return chargeMillis; }
        public boolean hasFired() { return fired; }
    }
}
