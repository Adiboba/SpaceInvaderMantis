package cardsystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Calculates equipped-only modifiers and advanced combat-card outcomes. */
public final class CardEffectEngine {
    public static final long BASE_LASER_CHARGE_MILLIS = 3000L;
    public static final long MIN_LASER_CHARGE_MILLIS = 1500L;
    public static final long NECROMANCY_ALLY_DURATION_MILLIS = 8000L;
    public static final int MAX_RICOCHET_BOUNCES = 4;
    public static final int MAX_SPREAD_PROJECTILES = 5;
    public static final int MAX_ACTIVE_ALLIES = 3;
    public static final double MAX_SPREAD_ANGLE_DEGREES = 40.0;
    public static final double LASER_BASE_RANGE = 900.0;
    public static final double LASER_BASE_WIDTH = 18.0;
    public static final double LASER_BASE_DAMAGE_MULTIPLIER = 1.5;

    public CardAPI.LifestealResult rollLifestealOnEnemyDefeated(CardAPI.EffectSnapshot effects,
            int currentHealth, int maxHealth, Random random) {
        int safeMax = Math.max(0, maxHealth);
        int safeCurrent = Math.max(0, Math.min(currentHealth, safeMax));
        double chance = effects == null ? 0.0 : effects.getLifestealChance();
        if (chance <= 0.0 || safeMax == 0 || safeCurrent >= safeMax) {
            return new CardAPI.LifestealResult(false, chance, 0, safeCurrent);
        }
        Random source = random == null ? new Random() : random;
        boolean triggered = source.nextDouble() < chance;
        int amount = triggered ? Math.min(effects.getLifestealHeal(), safeMax - safeCurrent) : 0;
        return new CardAPI.LifestealResult(triggered, chance, amount, safeCurrent + amount);
    }

    /** Legacy one-health-unit result. */
    public int rollLifestealOnEnemyDefeated(CardAPI.EffectSnapshot effects, Random random) {
        return rollLifestealOnEnemyDefeated(effects, 0, Integer.MAX_VALUE, random).getRestoredHealth();
    }

    public CardAPI.AllyEvent rollNecromancyOnEnemyDefeated(CardAPI.EffectSnapshot effects,
            String enemyTypeId, Random random) {
        if (effects == null || effects.getNecromancyChance() <= 0.0
                || enemyTypeId == null || enemyTypeId.trim().isEmpty()) return null;
        Random source = random == null ? new Random() : random;
        if (source.nextDouble() >= effects.getNecromancyChance()) return null;
        return new CardAPI.AllyEvent(enemyTypeId, effects.getAllyDurationMillis());
    }

    public CardAPI.TemporaryAlly createTemporaryAlly(CardAPI.EffectSnapshot effects,
            CardAPI.EnemyBlueprint defeatedEnemy, long nowMillis, String allyId, Random random) {
        if (effects == null || effects.getNecromancyChance() <= 0.0 || defeatedEnemy == null
                || allyId == null || allyId.trim().isEmpty()) return null;
        Random source = random == null ? new Random() : random;
        if (source.nextDouble() >= effects.getNecromancyChance()) return null;
        return new CardAPI.TemporaryAlly(allyId, defeatedEnemy, nowMillis,
                effects.getAllyDurationMillis());
    }

    /**
     * Creates a tracker for every projectile while Ricochet Rounds is equipped.
     * Ricochet no longer uses a random activation roll: the first eligible bounce
     * is guaranteed, and equipped copies determine the maximum bounce count.
     * The Random parameter is retained for API compatibility with the run facade.
     */
    public CardAPI.RicochetTracker createRicochetTracker(CardAPI.EffectSnapshot effects, Random random) {
        if (effects == null || effects.getRicochetMaxBounces() <= 0) return null;
        return new CardAPI.RicochetTracker(effects.getRicochetMaxBounces());
    }

    public CardAPI.LaserCharge createLaserCharge(CardAPI.EffectSnapshot effects) {
        return new CardAPI.LaserCharge(effects == null || !effects.isLaserEnabled()
                ? 0L : effects.getLaserChargeMillis());
    }

    public CardAPI.ProjectilePattern createProjectilePattern(CardAPI.EffectSnapshot effects,
            double originX, double originY, double aimX, double aimY) {
        double dx = aimX - originX;
        double dy = aimY - originY;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length <= 0.000001 || Double.isNaN(length) || Double.isInfinite(length)) {
            throw new IllegalArgumentException("Aim direction must be a finite non-zero vector");
        }
        int count = effects == null ? 1 : effects.getSpreadProjectiles();
        count = Math.max(1, Math.min(MAX_SPREAD_PROJECTILES, count));
        double baseAngle = Math.atan2(dy, dx);
        double spreadRadians = Math.toRadians(MAX_SPREAD_ANGLE_DEGREES);
        List<CardAPI.ProjectileDirection> directions = new ArrayList<CardAPI.ProjectileDirection>(count);
        for (int i = 0; i < count; i++) {
            double offset = count == 1 ? 0.0
                    : -spreadRadians / 2.0 + (spreadRadians * i / (count - 1));
            double angle = baseAngle + offset;
            directions.add(new CardAPI.ProjectileDirection(Math.cos(angle), Math.sin(angle),
                    Math.toDegrees(offset)));
        }
        return new CardAPI.ProjectilePattern(originX, originY, directions);
    }
}
