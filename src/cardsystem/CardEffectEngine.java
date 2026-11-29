package cardsystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Computes equipped-only modifiers and owns small per-projectile/per-shot state helpers. */
public final class CardEffectEngine {
    public static final long BASE_LASER_CHARGE_MILLIS = 3000L;
    public static final long MIN_LASER_CHARGE_MILLIS = 1500L;
    public static final long NECROMANCY_ALLY_DURATION_MILLIS = 8000L;
    public static final int MAX_RICOCHET_BOUNCES = 3;
    public static final int MAX_SPREAD_PROJECTILES = 5;

    public CardAPI.EffectSnapshot calculate(CardManager manager) {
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

        if (manager != null) {
            for (CardCatalog.CardDefinition definition : catalogCards(manager)) {
                int stacks = manager.equippedStacks(definition.getId());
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
                        ricochetChance = Math.min(0.75, definition.getValuePerStack() * stacks);
                        ricochetBounces = Math.min(MAX_RICOCHET_BOUNCES, stacks);
                        break;
                    case LASER_CONVERSION:
                        laserEnabled = true;
                        laserCharge = Math.max(MIN_LASER_CHARGE_MILLIS,
                                BASE_LASER_CHARGE_MILLIS - (stacks - 1) * (long) definition.getValuePerStack());
                        break;
                    case LIFESTEAL:
                        lifestealChance = Math.min(0.50, definition.getValuePerStack() * stacks);
                        lifestealHeal = 1;
                        break;
                    case TRIPLE_SPACE_SHOT:
                        spreadProjectiles = Math.min(MAX_SPREAD_PROJECTILES, 3 + Math.max(0, stacks - 1));
                        break;
                    case NECROMANCY:
                        necromancyChance = Math.min(0.30, definition.getValuePerStack() * stacks);
                        break;
                    case GRIFFIN_BLESSING: griffin = true; break;
                    case DOOM: // Doom is activated explicitly through CardAPI.
                    default: break;
                }
            }
        }
        return new CardAPI.EffectSnapshot(fireRate, projectileSize, projectileSpeed,
                shieldDuration, freezeDuration, score, luck, ricochetChance,
                ricochetBounces, laserEnabled, laserCharge, lifestealChance,
                lifestealHeal, spreadProjectiles, necromancyChance,
                necromancyChance > 0.0 ? NECROMANCY_ALLY_DURATION_MILLIS : 0L, griffin);
    }

    /* Iterate definitions through the manager so this engine does not own a second catalogue. */
    private List<CardCatalog.CardDefinition> catalogCards(CardManager manager) {
        return manager.getDefinitions();
    }

    public int rollLifestealOnEnemyDefeated(CardAPI.EffectSnapshot effects, Random random) {
        if (effects == null || effects.getLifestealChance() <= 0.0) return 0;
        Random source = random == null ? new Random() : random;
        return source.nextDouble() < effects.getLifestealChance() ? effects.getLifestealHeal() : 0;
    }

    public CardAPI.AllyEvent rollNecromancyOnEnemyDefeated(CardAPI.EffectSnapshot effects,
            String enemyTypeId, Random random) {
        if (effects == null || effects.getNecromancyChance() <= 0.0 || enemyTypeId == null) return null;
        Random source = random == null ? new Random() : random;
        if (source.nextDouble() >= effects.getNecromancyChance()) return null;
        return new CardAPI.AllyEvent(enemyTypeId, effects.getAllyDurationMillis());
    }

    public CardAPI.RicochetTracker createRicochetTracker(CardAPI.EffectSnapshot effects, Random random) {
        if (effects == null || effects.getRicochetChance() <= 0.0 || effects.getRicochetMaxBounces() <= 0) return null;
        Random source = random == null ? new Random() : random;
        if (source.nextDouble() >= effects.getRicochetChance()) return null;
        return new CardAPI.RicochetTracker(effects.getRicochetMaxBounces());
    }

    public CardAPI.LaserCharge createLaserCharge(CardAPI.EffectSnapshot effects) {
        return new CardAPI.LaserCharge(effects == null || !effects.isLaserEnabled() ? 0L : effects.getLaserChargeMillis());
    }
}
