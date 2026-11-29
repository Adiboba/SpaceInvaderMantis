package cardsystem;

import java.util.Map;

/**
 * Small game-facing boundary. The Card System itself imports no game classes;
 * the host project implements Host and forwards the returned results to its
 * Ship, Bullet, enemy, score and level-transition code.
 */
public final class CardIntegration {
    private CardIntegration() { }

    public interface Host {
        void applyCardModifiers(CardAPI.EffectSnapshot modifiers);
        void applyEffectiveBaseStats(Map<String, Double> baseStats);
        void spawnTemporaryAlly(CardAPI.AllyEvent event);
        void restorePlayerHealth(int amount);
        void jumpToLevel(int level);
    }

    /** Synchronize values only when the host changes ship, equips a card or begins a level. */
    public static void synchronize(CardAPI api, Host host) {
        if (api == null || host == null || !api.isRunning()) return;
        host.applyCardModifiers(api.getActiveEffects());
        host.applyEffectiveBaseStats(api.getEffectiveBaseStats());
    }

    /** Call once when an enemy is defeated; all proc chances are calculated inside the module. */
    public static void onEnemyDefeated(CardAPI api, Host host, String enemyTypeId) {
        if (api == null || host == null || !api.isRunning()) return;
        int heal = api.rollLifestealOnEnemyDefeated();
        if (heal > 0) host.restorePlayerHealth(heal);
        CardAPI.AllyEvent ally = api.rollNecromancyOnEnemyDefeated(enemyTypeId);
        if (ally != null) host.spawnTemporaryAlly(ally);
    }

    /** Doom only works when equipped and consumes itself after a valid forward boss jump. */
    public static CardAPI.DoomResult activateDoom(CardAPI api, Host host,
            int currentLevel, java.util.List<Integer> bossLevels) {
        if (api == null || !api.isRunning()) {
            return new CardAPI.DoomResult(false, -1, "Card System is not running.");
        }
        CardAPI.DoomResult result = api.activateDoom(currentLevel, bossLevels);
        if (result.isActivated() && host != null) host.jumpToLevel(result.getDestinationLevel());
        return result;
    }
}
