package engine;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Difficulty of every level of the campaign, in play order (SCRUM-92).
 * Replaces the SETTINGS_LEVEL_n constants that used to live in Core: adding
 * a level is one more row here. Boss levels (5, 10, 15, 20, 25) still need a
 * row: the boss uses its speed and shooting frequency, not its formation.
 */
public final class LevelTable {

	/** One row per level: level 1 first. */
	private static final GameSettings[] LEVELS = {
			// Sector 1 (levels 1-5): learn the basics.
			new GameSettings(5, 2, 60, 2000),
			new GameSettings(5, 3, 50, 2500).withSpecialEnemies(1, 0),
			new GameSettings(5, 4, 40, 2000, true).withSpecialEnemies(1, 1),
			new GameSettings(6, 4, 30, 1500).withSpecialEnemies(2, 1),
			new GameSettings(5, 4, 5, 1000), // 5: mid boss
			// Sector 2 (levels 6-10): elites and faster fleets.
			new GameSettings(6, 3, 10, 1000, Math.round(6 * 3 * 0.20f))
					.withSpecialEnemies(2, 1),
			new GameSettings(6, 4, 5, 500).withSpecialEnemies(2, 2),
			new GameSettings(7, 4, 3, 500).withSpecialEnemies(3, 2),
			new GameSettings(7, 5, 1, 300, true, Math.round(7 * 5 * 0.20f))
					.withSpecialEnemies(3, 3),
			new GameSettings(5, 4, 8, 500), // 10: final boss of sector 2
			// Sector 3 (levels 11-15): the ship can now move up and down.
			new GameSettings(6, 4, 20, 1200, false, 4)
					.withSpecialEnemies(2, 2).withVerticalMovement(),
			new GameSettings(6, 5, 15, 1000, true, 5)
					.withSpecialEnemies(2, 2).withVerticalMovement(),
			new GameSettings(7, 4, 10, 900, false, 6)
					.withSpecialEnemies(3, 2).withVerticalMovement(),
			new GameSettings(7, 5, 8, 800, true, 7)
					.withSpecialEnemies(3, 3).withVerticalMovement(),
			new GameSettings(5, 4, 6, 600)
					.withVerticalMovement(), // 15: Hive Warden
			// Sector 4 (levels 16-20): everything at once.
			new GameSettings(7, 5, 4, 600, true, 8)
					.withSpecialEnemies(3, 3).withVerticalMovement(),
			new GameSettings(7, 5, 3, 500, false, 9)
					.withSpecialEnemies(4, 3).withVerticalMovement(),
			new GameSettings(7, 5, 2, 400, true, 10)
					.withSpecialEnemies(4, 3).withVerticalMovement(),
			new GameSettings(7, 5, 1, 300, true, 11)
					.withSpecialEnemies(4, 3).withVerticalMovement(),
			new GameSettings(5, 4, 9, 400)
					.withVerticalMovement(), // 20: Eclipse Prime
			// Sector 5 (levels 21-25): the last gate.
			new GameSettings(7, 5, 2, 380, false, 11)
					.withSpecialEnemies(4, 3).withVerticalMovement(),
			new GameSettings(7, 5, 1, 340, true, 12)
					.withSpecialEnemies(4, 3).withVerticalMovement(),
			new GameSettings(7, 5, 1, 300, false, 13)
					.withSpecialEnemies(3, 4).withVerticalMovement(),
			new GameSettings(7, 5, 1, 260, true, 14)
					.withSpecialEnemies(4, 3).withVerticalMovement(),
			new GameSettings(5, 4, 6, 1100)
					.withVerticalMovement() }; // 25: Grinmaw Dreadnought

	/** Not instantiated: the table is static data. */
	private LevelTable() {
	}

	/** @return Number of levels in the campaign. */
	public static int size() {
		return LEVELS.length;
	}

	/** @return Every level's settings, level 1 first (read-only). */
	public static List<GameSettings> all() {
		return Collections.unmodifiableList(Arrays.asList(LEVELS));
	}
}
