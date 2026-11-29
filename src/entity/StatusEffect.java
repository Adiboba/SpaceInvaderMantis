package entity;

/**
 * Timed status effects on enemies and bosses (SCRUM-60).
 * Bosses are never fully frozen: freeze only slows them.
 */
public final class StatusEffect {

	/** A slowed boss acts on 1 frame out of this many (2 = half speed). */
	public static final int BOSS_SLOW_FRAMES = 2;

	private int frameCounter = 0;

	/**
	 * Call once per frame.
	 *
	 * @param frozen true while the freeze item is active
	 * @return true when the boss may move this frame
	 */
	public boolean canAct(final boolean frozen) {
		if (!frozen) {
			frameCounter = 0;
			return true;
		}
		frameCounter++;
		return frameCounter % BOSS_SLOW_FRAMES == 0;
	}
}
