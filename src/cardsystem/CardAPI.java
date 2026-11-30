package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/** Stable public interface for the standalone Card System. */
public final class CardAPI {
    private final CardSystem system;

    CardAPI(CardSystem system) { this.system = system; }

    /** Forwards completed-level reward events through the public API facade. */
    public RewardOffer onLevelCompleted(int completedLevel) {
        return system.onLevelCompleted(completedLevel);
    }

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
    /** Returns host base stats plus namespaced card.* buff/attribute values. */
    public Map<String, Double> getEffectiveAttributes() { return system.getEffectiveAttributes(); }
    public ShipProfile getShipProfile() { return system.getShipProfile(); }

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

    /** Legacy one-point result retained for simple host adapters. */
    public int rollLifestealOnEnemyDefeated() { return system.rollLifestealOnEnemyDefeated(); }

    /** Returns the actual health restoration after clamping to missing health. */
    public LifestealResult rollLifestealOnEnemyDefeated(int currentHealth, int maxHealth) {
        return system.rollLifestealOnEnemyDefeated(currentHealth, maxHealth);
    }

    /** Legacy event retained for adapters that only need the enemy archetype and duration. */
    public AllyEvent rollNecromancyOnEnemyDefeated(String enemyTypeId) {
        return system.rollNecromancyOnEnemyDefeated(enemyTypeId);
    }

    /** Creates a run-managed ally controller from a host-provided defeated-enemy profile. */
    public TemporaryAlly trySummonTemporaryAlly(EnemyBlueprint defeatedEnemy, long nowMillis) {
        return system.trySummonTemporaryAlly(defeatedEnemy, nowMillis);
    }

    /** Advances all run-managed allies and returns the actions the host should apply this tick. */
    public List<AllyAction> updateTemporaryAllies(long nowMillis, double playerX, double playerY,
            List<CombatTarget> hostiles) {
        return system.updateTemporaryAllies(nowMillis, playerX, playerY, hostiles);
    }

    public List<TemporaryAllySnapshot> getActiveAllies() { return system.getActiveAllies(); }
    public RicochetTracker createRicochetTracker() { return system.createRicochetTracker(); }
    public LaserCharge createLaserCharge() { return system.createLaserCharge(); }

    /** Generates the complete set of directions for one Triple Space Shot firing event. */
    public ProjectilePattern createProjectilePattern(double originX, double originY,
            double aimX, double aimY) {
        return system.createProjectilePattern(originX, originY, aimX, aimY);
    }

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
        private final int equippedStacks;

        CardInfo(CardCatalog.CardDefinition definition, int stacks, int equippedStacks) {
            this.definition = definition;
            this.stacks = stacks;
            this.equippedStacks = equippedStacks;
        }
        public String getId() { return definition.getId(); }
        public String getName() { return definition.getName(); }
        public String getDescription() { return definition.getDescription(); }
        public String getEffectText() { return definition.getEffectText(); }
        public CardCatalog.Rarity getRarity() { return definition.getRarity(); }
        public CardCatalog.EffectType getEffectType() { return definition.getEffectType(); }
        public int getStacks() { return stacks; }
        public int getEquippedStacks() { return equippedStacks; }
        public int getMaxStacks() { return definition.getMaxStacks(); }
        public boolean isStackable() { return definition.isStackable(); }
        public boolean isEquipped() { return equippedStacks > 0; }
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
        private final int activeAllies;
        private final String shipId;
        SystemStatus(State state, int equippedCount, int ownedTypes, int totalCopies,
                int activeAllies, String shipId) {
            this.state = state;
            this.equippedCount = equippedCount;
            this.ownedTypes = ownedTypes;
            this.totalCopies = totalCopies;
            this.activeAllies = activeAllies;
            this.shipId = shipId;
        }
        public State getState() { return state; }
        public boolean isInitialized() { return state != State.NOT_INITIALIZED; }
        public boolean isRunning() { return state == State.RUNNING; }
        public boolean isReady() { return isInitialized(); }
        public int getEquippedCount() { return equippedCount; }
        public int getOwnedTypes() { return ownedTypes; }
        public int getTotalCopies() { return totalCopies; }
        public int getActiveAllies() { return activeAllies; }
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
        /** Returns 1.0 while at least one Ricochet copy is equipped, otherwise 0.0. */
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

    /** A candidate that can be hit, selected by Ricochet or attacked by an ally. */
    public static final class CombatTarget {
        private final String id;
        private final double x;
        private final double y;
        private final double radius;
        private final boolean alive;
        private final boolean hostile;

        public CombatTarget(String id, double x, double y, double radius, boolean alive, boolean hostile) {
            if (id == null || id.trim().isEmpty() || !finite(x) || !finite(y)
                    || !finite(radius) || radius < 0.0) {
                throw new IllegalArgumentException("Invalid combat target");
            }
            this.id = id;
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.alive = alive;
            this.hostile = hostile;
        }
        public String getId() { return id; }
        public double getX() { return x; }
        public double getY() { return y; }
        public double getRadius() { return radius; }
        public boolean isAlive() { return alive; }
        public boolean isHostile() { return hostile; }
    }

    public static final class ProjectileDirection {
        private final double directionX;
        private final double directionY;
        private final double angleDegrees;
        ProjectileDirection(double directionX, double directionY, double angleDegrees) {
            this.directionX = directionX;
            this.directionY = directionY;
            this.angleDegrees = angleDegrees;
        }
        public double getDirectionX() { return directionX; }
        public double getDirectionY() { return directionY; }
        public double getAngleDegrees() { return angleDegrees; }
    }

    public static final class ProjectilePattern {
        private final double originX;
        private final double originY;
        private final List<ProjectileDirection> directions;
        ProjectilePattern(double originX, double originY, List<ProjectileDirection> directions) {
            this.originX = originX;
            this.originY = originY;
            this.directions = Collections.unmodifiableList(new ArrayList<ProjectileDirection>(directions));
        }
        public double getOriginX() { return originX; }
        public double getOriginY() { return originY; }
        public List<ProjectileDirection> getDirections() { return directions; }
        public int getProjectileCount() { return directions.size(); }
    }

    public static final class LifestealResult {
        private final boolean triggered;
        private final double chance;
        private final int restoredHealth;
        private final int resultingHealth;
        LifestealResult(boolean triggered, double chance, int restoredHealth, int resultingHealth) {
            this.triggered = triggered;
            this.chance = chance;
            this.restoredHealth = restoredHealth;
            this.resultingHealth = resultingHealth;
        }
        public boolean isTriggered() { return triggered; }
        public double getChance() { return chance; }
        public int getRestoredHealth() { return restoredHealth; }
        public int getResultingHealth() { return resultingHealth; }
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

    /** Simple legacy summon result retained for adapters that only need an archetype and duration. */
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

    /** Primitive snapshot of a defeated enemy; no host game entity is retained. */
    public static final class EnemyBlueprint {
        private final String typeId;
        private final double x;
        private final double y;
        private final int maxHealth;
        private final int attackDamage;
        private final double movementSpeed;
        private final long attackIntervalMillis;
        private final double attackRange;
        private final double aggroRange;

        public EnemyBlueprint(String typeId, double x, double y, int maxHealth, int attackDamage,
                double movementSpeed, long attackIntervalMillis, double attackRange, double aggroRange) {
            if (typeId == null || typeId.trim().isEmpty() || !finite(x) || !finite(y)
                    || maxHealth <= 0 || attackDamage < 0 || !finite(movementSpeed) || movementSpeed < 0.0
                    || attackIntervalMillis <= 0L || !finite(attackRange) || attackRange < 0.0
                    || !finite(aggroRange) || aggroRange < attackRange) {
                throw new IllegalArgumentException("Invalid enemy blueprint");
            }
            this.typeId = typeId;
            this.x = x;
            this.y = y;
            this.maxHealth = maxHealth;
            this.attackDamage = attackDamage;
            this.movementSpeed = movementSpeed;
            this.attackIntervalMillis = attackIntervalMillis;
            this.attackRange = attackRange;
            this.aggroRange = aggroRange;
        }
        public String getTypeId() { return typeId; }
        public double getX() { return x; }
        public double getY() { return y; }
        public int getMaxHealth() { return maxHealth; }
        public int getAttackDamage() { return attackDamage; }
        public double getMovementSpeed() { return movementSpeed; }
        public long getAttackIntervalMillis() { return attackIntervalMillis; }
        public double getAttackRange() { return attackRange; }
        public double getAggroRange() { return aggroRange; }
    }

    public static final class AllyAction {
        public enum Type { IDLE, MOVE_TO_TARGET, FOLLOW_PLAYER, ATTACK, EXPIRED }
        private final Type type;
        private final String allyId;
        private final String targetId;
        private final double x;
        private final double y;
        private final int damage;
        private final long expiresAtMillis;
        AllyAction(Type type, String allyId, String targetId, double x, double y,
                int damage, long expiresAtMillis) {
            this.type = type;
            this.allyId = allyId;
            this.targetId = targetId;
            this.x = x;
            this.y = y;
            this.damage = damage;
            this.expiresAtMillis = expiresAtMillis;
        }
        public Type getType() { return type; }
        public String getAllyId() { return allyId; }
        public String getTargetId() { return targetId; }
        public double getX() { return x; }
        public double getY() { return y; }
        public int getDamage() { return damage; }
        public long getExpiresAtMillis() { return expiresAtMillis; }
    }

    /** Run-managed ally state machine. Host applies returned move/attack actions and renders its snapshot. */
    public static final class TemporaryAlly {
        public static final double FOLLOW_DISTANCE = 42.0;
        private static final long MAX_MOVEMENT_STEP_MILLIS = 250L;
        private final String id;
        private final EnemyBlueprint blueprint;
        private final long spawnedAtMillis;
        private final long expiresAtMillis;
        private double x;
        private double y;
        private int health;
        private long nextAttackAtMillis;
        private long lastUpdateAtMillis;
        private boolean expired;

        TemporaryAlly(String id, EnemyBlueprint blueprint, long spawnedAtMillis, long durationMillis) {
            this.id = id;
            this.blueprint = blueprint;
            this.spawnedAtMillis = spawnedAtMillis;
            this.expiresAtMillis = spawnedAtMillis + durationMillis;
            this.x = blueprint.getX();
            this.y = blueprint.getY();
            this.health = blueprint.getMaxHealth();
            this.nextAttackAtMillis = spawnedAtMillis;
            this.lastUpdateAtMillis = spawnedAtMillis;
        }
        public String getId() { return id; }
        public String getEnemyTypeId() { return blueprint.getTypeId(); }
        public long getSpawnedAtMillis() { return spawnedAtMillis; }
        public long getExpiresAtMillis() { return expiresAtMillis; }
        public long getDurationMillis() { return expiresAtMillis - spawnedAtMillis; }
        public double getX() { return x; }
        public double getY() { return y; }
        public int getHealth() { return health; }
        public int getMaxHealth() { return blueprint.getMaxHealth(); }
        public int getAttackDamage() { return blueprint.getAttackDamage(); }
        public boolean isActive() { return !expired && health > 0; }

        public boolean takeDamage(int amount) {
            if (!isActive() || amount <= 0) return false;
            health = Math.max(0, health - amount);
            if (health == 0) expired = true;
            return health == 0;
        }

        public AllyAction update(long nowMillis, double playerX, double playerY,
                List<CombatTarget> hostiles) {
            if (expired || nowMillis >= expiresAtMillis) {
                expired = true;
                return action(AllyAction.Type.EXPIRED, null, 0);
            }
            long elapsed = Math.max(0L, Math.min(MAX_MOVEMENT_STEP_MILLIS, nowMillis - lastUpdateAtMillis));
            lastUpdateAtMillis = Math.max(lastUpdateAtMillis, nowMillis);
            CombatTarget target = nearestHostile(hostiles);
            if (target != null) {
                double distance = distance(x, y, target.getX(), target.getY());
                if (distance <= blueprint.getAttackRange() + target.getRadius()) {
                    if (nowMillis >= nextAttackAtMillis) {
                        nextAttackAtMillis = nowMillis + blueprint.getAttackIntervalMillis();
                        return action(AllyAction.Type.ATTACK, target.getId(), blueprint.getAttackDamage());
                    }
                    return action(AllyAction.Type.IDLE, target.getId(), 0);
                }
                moveToward(target.getX(), target.getY(), elapsed);
                return action(AllyAction.Type.MOVE_TO_TARGET, target.getId(), 0);
            }
            if (distance(x, y, playerX, playerY) > FOLLOW_DISTANCE) {
                moveToward(playerX, playerY, elapsed);
                return action(AllyAction.Type.FOLLOW_PLAYER, null, 0);
            }
            return action(AllyAction.Type.IDLE, null, 0);
        }

        private CombatTarget nearestHostile(List<CombatTarget> hostiles) {
            if (hostiles == null || hostiles.isEmpty()) return null;
            CombatTarget nearest = null;
            double best = blueprint.getAggroRange() * blueprint.getAggroRange();
            for (CombatTarget candidate : hostiles) {
                if (candidate == null || !candidate.isAlive() || !candidate.isHostile()) continue;
                double distanceSquared = squaredDistance(x, y, candidate.getX(), candidate.getY());
                if (distanceSquared <= best) {
                    if (nearest == null || distanceSquared < best
                            || candidate.getId().compareTo(nearest.getId()) < 0) {
                        nearest = candidate;
                        best = distanceSquared;
                    }
                }
            }
            return nearest;
        }

        private void moveToward(double targetX, double targetY, long elapsedMillis) {
            if (elapsedMillis <= 0L || blueprint.getMovementSpeed() <= 0.0) return;
            double dx = targetX - x;
            double dy = targetY - y;
            double distance = Math.sqrt(dx * dx + dy * dy);
            if (distance <= 0.000001) return;
            double step = Math.min(distance, blueprint.getMovementSpeed() * elapsedMillis / 1000.0);
            x += dx / distance * step;
            y += dy / distance * step;
        }

        private AllyAction action(AllyAction.Type type, String targetId, int damage) {
            return new AllyAction(type, id, targetId, x, y, damage, expiresAtMillis);
        }
    }

    public static final class TemporaryAllySnapshot {
        private final String id;
        private final String enemyTypeId;
        private final double x;
        private final double y;
        private final int health;
        private final int maxHealth;
        private final long expiresAtMillis;
        TemporaryAllySnapshot(TemporaryAlly ally) {
            id = ally.getId(); enemyTypeId = ally.getEnemyTypeId(); x = ally.getX(); y = ally.getY();
            health = ally.getHealth(); maxHealth = ally.getMaxHealth(); expiresAtMillis = ally.getExpiresAtMillis();
        }
        public String getId() { return id; }
        public String getEnemyTypeId() { return enemyTypeId; }
        public double getX() { return x; }
        public double getY() { return y; }
        public int getHealth() { return health; }
        public int getMaxHealth() { return maxHealth; }
        public long getExpiresAtMillis() { return expiresAtMillis; }
    }

    /** A bounced projectile cannot hit the same target twice. */
    public static final class RicochetTracker {
        private final int maxBounces;
        private int remainingBounces;
        private final List<String> hitTargets = new ArrayList<String>();
        RicochetTracker(int maxBounces) { this.maxBounces = maxBounces; this.remainingBounces = maxBounces; }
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
        /** Picks and records the nearest valid hostile target, including diagonal targets. */
        public CombatTarget selectNextTarget(double projectileX, double projectileY,
                List<CombatTarget> candidates, double maxDistance) {
            if (remainingBounces <= 0 || candidates == null || !finite(maxDistance) || maxDistance < 0.0) return null;
            CombatTarget selected = null;
            double maxSquared = maxDistance * maxDistance;
            double bestSquared = maxSquared;
            for (CombatTarget candidate : candidates) {
                if (candidate == null || !candidate.isAlive() || !candidate.isHostile()
                        || !canHit(candidate.getId())) continue;
                double distance = squaredDistance(projectileX, projectileY, candidate.getX(), candidate.getY());
                if (distance <= bestSquared) {
                    if (selected == null || distance < bestSquared
                            || candidate.getId().compareTo(selected.getId()) < 0) {
                        selected = candidate;
                        bestSquared = distance;
                    }
                }
            }
            if (selected != null) recordBounce(selected.getId());
            return selected;
        }
        public int getRemainingBounces() { return remainingBounces; }
        public int getMaxBounces() { return maxBounces; }
        public List<String> getHitTargets() { return Collections.unmodifiableList(new ArrayList<String>(hitTargets)); }
    }

    /** Reusable 3-second hold-to-charge controller. Each successful release produces one beam. */
    public static final class LaserCharge {
        private final long chargeMillis;
        private final boolean enabled;
        private long pressedAt = -1L;
        private long lastShotAt = -1L;
        LaserCharge(long chargeMillis) { this.chargeMillis = chargeMillis; this.enabled = chargeMillis > 0L; }
        public void press(long nowMillis) {
            if (enabled && pressedAt < 0L) pressedAt = nowMillis;
        }
        public boolean isEnabled() { return enabled; }
        public boolean isPressed() { return pressedAt >= 0L; }
        public boolean isCharged(long nowMillis) {
            return enabled && pressedAt >= 0L && nowMillis >= pressedAt
                    && nowMillis - pressedAt >= chargeMillis;
        }
        public double getChargeProgress(long nowMillis) {
            if (!enabled || pressedAt < 0L || nowMillis <= pressedAt) return 0.0;
            return Math.min(1.0, (double) (nowMillis - pressedAt) / (double) chargeMillis);
        }
        /** Returns true on a valid charged release and resets for the next charge cycle. */
        public boolean release(long nowMillis) {
            boolean success = isCharged(nowMillis);
            if (success) lastShotAt = nowMillis;
            pressedAt = -1L;
            return success;
        }
        public LaserBeam releaseBeam(long nowMillis, double originX, double originY,
                double aimX, double aimY) {
            return releaseBeam(nowMillis, originX, originY, aimX, aimY,
                    CardEffectEngine.LASER_BASE_RANGE, CardEffectEngine.LASER_BASE_WIDTH,
                    CardEffectEngine.LASER_BASE_DAMAGE_MULTIPLIER);
        }

        public LaserBeam releaseBeam(long nowMillis, double originX, double originY,
                double aimX, double aimY, double range, double width, double damageMultiplier) {
            double dx = aimX - originX;
            double dy = aimY - originY;
            double length = Math.sqrt(dx * dx + dy * dy);
            if (length <= 0.000001 || !finite(range) || range <= 0.0
                    || !finite(width) || width <= 0.0
                    || !finite(damageMultiplier) || damageMultiplier <= 0.0) {
                pressedAt = -1L;
                return null;
            }
            if (!release(nowMillis)) return null;
            dx /= length;
            dy /= length;
            return new LaserBeam(originX, originY, originX + dx * range, originY + dy * range,
                    width, damageMultiplier);
        }
        public void cancel() { pressedAt = -1L; }
        public long getChargeMillis() { return chargeMillis; }
        public long getLastShotAtMillis() { return lastShotAt; }
    }

    /** Piercing laser segment with deterministic target-intersection queries. */
    public static final class LaserBeam {
        private final double startX, startY, endX, endY, width, damageMultiplier;
        LaserBeam(double startX, double startY, double endX, double endY,
                double width, double damageMultiplier) {
            this.startX = startX; this.startY = startY; this.endX = endX; this.endY = endY;
            this.width = width; this.damageMultiplier = damageMultiplier;
        }
        public double getStartX() { return startX; }
        public double getStartY() { return startY; }
        public double getEndX() { return endX; }
        public double getEndY() { return endY; }
        public double getWidth() { return width; }
        public double getDamageMultiplier() { return damageMultiplier; }

        /** Returns all living hostile target IDs intersected by this beam, sorted from near to far. */
        public List<String> findHitTargets(List<CombatTarget> targets) {
            if (targets == null || targets.isEmpty()) return Collections.emptyList();
            final double vx = endX - startX;
            final double vy = endY - startY;
            final double lengthSquared = vx * vx + vy * vy;
            List<TargetHit> hits = new ArrayList<TargetHit>();
            Set<String> seenIds = new HashSet<String>();
            for (CombatTarget target : targets) {
                if (target == null || !target.isAlive() || !target.isHostile()
                        || !seenIds.add(target.getId())) continue;
                double rawT = ((target.getX() - startX) * vx + (target.getY() - startY) * vy) / lengthSquared;
                double t = Math.max(0.0, Math.min(1.0, rawT));
                double closestX = startX + t * vx;
                double closestY = startY + t * vy;
                double reach = width / 2.0 + target.getRadius();
                if (squaredDistance(target.getX(), target.getY(), closestX, closestY) <= reach * reach) {
                    hits.add(new TargetHit(target.getId(), t));
                }
            }
            Collections.sort(hits);
            List<String> result = new ArrayList<String>();
            for (TargetHit hit : hits) result.add(hit.id);
            return Collections.unmodifiableList(result);
        }
    }

    private static final class TargetHit implements Comparable<TargetHit> {
        private final String id;
        private final double progress;
        private TargetHit(String id, double progress) { this.id = id; this.progress = progress; }
        public int compareTo(TargetHit other) {
            int distanceOrder = Double.compare(progress, other.progress);
            return distanceOrder != 0 ? distanceOrder : id.compareTo(other.id);
        }
    }

    private static double squaredDistance(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        return dx * dx + dy * dy;
    }
    private static double distance(double x1, double y1, double x2, double y2) {
        return Math.sqrt(squaredDistance(x1, y1, x2, y2));
    }
    private static boolean finite(double value) { return !Double.isNaN(value) && !Double.isInfinite(value); }
}
