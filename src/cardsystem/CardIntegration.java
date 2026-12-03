package cardsystem;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Optional host adapter helpers. The Card System computes outcomes and combat
 * instructions; the host applies them to its actual sprites, bullets and health.
 */
public final class CardIntegration {
    private static final List<Integer> CAMPAIGN_BOSS_LEVELS = Collections.unmodifiableList(
            Arrays.asList(Integer.valueOf(5), Integer.valueOf(10),
                    Integer.valueOf(15), Integer.valueOf(20),
                    Integer.valueOf(25)));

    private CardIntegration() { }

    public static List<Integer> getCampaignBossLevels() { return CAMPAIGN_BOSS_LEVELS; }

    public static CardAPI.ShipProfile createShipProfile(String shipId, String shipName,
            double baseMovementSpeed, double baseFiringRate, double baseBulletsPerShot) {
        java.util.Map<String, Double> stats = new java.util.LinkedHashMap<String, Double>();
        stats.put("movementSpeed", Double.valueOf(baseMovementSpeed));
        stats.put("firingRate", Double.valueOf(baseFiringRate));
        stats.put("bulletsPerShot", Double.valueOf(baseBulletsPerShot));
        return new CardAPI.ShipProfile(shipId, shipName, stats);
    }

    /**
     * Existing required methods stay small. Default hooks make advanced mechanics
     * opt-in, so a basic host adapter does not need to implement every card at once.
     */
    public interface Host {
        void applyCardModifiers(CardAPI.EffectSnapshot modifiers);
        void applyEffectiveBaseStats(java.util.Map<String, Double> baseStats);
        default void spawnTemporaryAlly(CardAPI.AllyEvent event) { }
        void restorePlayerHealth(int amount);
        void jumpToLevel(int level);

        default void spawnManagedAlly(CardAPI.TemporaryAlly ally) { }
        default void applyAllyAction(CardAPI.AllyAction action) { }
        default void spawnProjectilePattern(CardAPI.ProjectilePattern pattern) { }
        default void fireLaserBeam(CardAPI.LaserBeam beam) { }
        default void redirectProjectile(CardAPI.CombatTarget target) { }
    }

    public static void synchronize(CardAPI api, Host host) {
        if (api == null || host == null || !api.isRunning()) return;
        host.applyCardModifiers(api.getActiveEffects());
        host.applyEffectiveBaseStats(api.getEffectiveBaseStats());
    }

    /** Legacy enemy-defeat callback for hosts that only consume a simple ally event. */
    public static void onEnemyDefeated(CardAPI api, Host host, String enemyTypeId) {
        if (api == null || host == null || !api.isRunning()) return;
        int heal = api.rollLifestealOnEnemyDefeated();
        if (heal > 0) host.restorePlayerHealth(heal);
        CardAPI.AllyEvent ally = api.rollNecromancyOnEnemyDefeated(enemyTypeId);
        if (ally != null) host.spawnTemporaryAlly(ally);
    }

    /**
     * Full enemy-defeat callback. Health is clamped in the module, and a successful
     * Necromancy proc creates an eight-second run-managed ally controller.
     */
    public static CardAPI.TemporaryAlly onEnemyDefeated(CardAPI api, Host host,
            CardAPI.EnemyBlueprint defeatedEnemy, long nowMillis,
            int currentHealth, int maxHealth) {
        if (api == null || host == null || !api.isRunning()) return null;
        CardAPI.LifestealResult lifesteal = api.rollLifestealOnEnemyDefeated(currentHealth, maxHealth);
        if (lifesteal.getRestoredHealth() > 0) host.restorePlayerHealth(lifesteal.getRestoredHealth());
        CardAPI.TemporaryAlly ally = api.trySummonTemporaryAlly(defeatedEnemy, nowMillis);
        if (ally != null) host.spawnManagedAlly(ally);
        return ally;
    }

    /** Call once per frame (or fixed update) while the run is active. */
    public static List<CardAPI.AllyAction> updateAllies(CardAPI api, Host host,
            long nowMillis, double playerX, double playerY, List<CardAPI.CombatTarget> hostiles) {
        if (api == null || host == null || !api.isRunning()) return Collections.emptyList();
        List<CardAPI.AllyAction> actions = api.updateTemporaryAllies(
                nowMillis, playerX, playerY, hostiles);
        for (CardAPI.AllyAction action : actions) host.applyAllyAction(action);
        return actions;
    }

    /** Sends the complete multi-projectile direction pattern to the host firing code. */
    public static CardAPI.ProjectilePattern createProjectilePattern(CardAPI api, Host host,
            double originX, double originY, double aimX, double aimY) {
        if (api == null || !api.isRunning()) return null;
        CardAPI.ProjectilePattern pattern = api.createProjectilePattern(originX, originY, aimX, aimY);
        if (host != null) host.spawnProjectilePattern(pattern);
        return pattern;
    }

    /** Picks the nearest unhit hostile target and asks the host to redirect the projectile. */
    public static CardAPI.CombatTarget selectRicochetTarget(CardAPI.RicochetTracker tracker,
            Host host, double projectileX, double projectileY,
            List<CardAPI.CombatTarget> candidates, double maxDistance) {
        if (tracker == null) return null;
        CardAPI.CombatTarget target = tracker.selectNextTarget(
                projectileX, projectileY, candidates, maxDistance);
        if (target != null && host != null) host.redirectProjectile(target);
        return target;
    }

    /**
     * Releases a charged laser and supplies its piercing beam geometry to the host.
     * A null result means the player released early or supplied an invalid aim/range.
     */
    public static CardAPI.LaserBeam releaseLaser(CardAPI.LaserCharge charge, Host host,
            long nowMillis, double originX, double originY, double aimX, double aimY,
            double range, double width, double damageMultiplier) {
        if (charge == null) return null;
        CardAPI.LaserBeam beam = charge.releaseBeam(nowMillis, originX, originY,
                aimX, aimY, range, width, damageMultiplier);
        if (beam != null && host != null) host.fireLaserBeam(beam);
        return beam;
    }

    /** Doom only works while equipped and consumes itself after a valid forward boss jump. */
    public static CardAPI.DoomResult activateDoom(CardAPI api, Host host,
            int currentLevel, List<Integer> bossLevels) {
        if (api == null || !api.isRunning()) {
            return new CardAPI.DoomResult(false, -1, "Card System is not running.");
        }
        CardAPI.DoomResult result = api.activateDoom(currentLevel, bossLevels);
        if (result.isActivated() && host != null) host.jumpToLevel(result.getDestinationLevel());
        return result;
    }
}
