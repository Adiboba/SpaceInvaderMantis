package engine;

/**
 * Name card shown before a boss fight (SCRUM-94): the boss's name, title,
 * health and number of phases. One row per boss level, so a new boss
 * (SCRUM-93) only needs one more line in BOSSES.
 */
public final class BossIntro {

	/** Every boss card, by the level the boss appears on. */
	private static final BossIntro[] BOSSES = {
			new BossIntro(5, "WARDEN-5", "Keeper of the Outer Ring", 1),
			new BossIntro(10, "ECLIPSE", "Lord of the Void Fleet", 1),
			new BossIntro(15, "HIVE WARDEN", "Mother of the Weaver swarm", 1),
			new BossIntro(20, "ECLIPSE PRIME", "It does not stay dead", 2),
			new BossIntro(25, "GRINMAW", "Dreadnought of the Last Gate", 2) };

	private final int level;
	private final String name;
	private final String title;
	private final int phases;

	/**
	 * Creates a boss card.
	 *
	 * @param level
	 *            Level the boss appears on.
	 * @param name
	 *            Short boss name, shown big.
	 * @param title
	 *            One-line title under the name.
	 * @param phases
	 *            How many phases the fight has.
	 */
	private BossIntro(final int level, final String name, final String title,
			final int phases) {
		this.level = level;
		this.name = name;
		this.title = title;
		this.phases = phases;
	}

	/**
	 * Finds the card for a level.
	 *
	 * @param level
	 *            Level number, starting at 1.
	 * @return The boss card, or null when the level has no boss.
	 */
	public static BossIntro forLevel(final int level) {
		for (BossIntro boss : BOSSES)
			if (boss.level == level)
				return boss;
		return null;
	}

	/** @return Level the boss appears on. */
	public int getLevel() {
		return this.level;
	}

	/** @return Short boss name, shown big. */
	public String getName() {
		return this.name;
	}

	/** @return One-line title under the name. */
	public String getTitle() {
		return this.title;
	}

	/** @return How many phases the fight has. */
	public int getPhases() {
		return this.phases;
	}
}

