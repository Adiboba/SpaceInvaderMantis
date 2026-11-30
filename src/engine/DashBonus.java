package engine;

/**
 * Set A's 3-piece bonus, part 1 (SCRUM-84): double-tap a move key to dash
 * that way. GameScreen moves the ship; this class only decides when.
 * Times are passed in, so tests don't have to wait.
 */
public final class DashBonus {

	/** Most time between the two taps of a double-tap, in ms. */
	public static final long DOUBLE_TAP_MS = 250;
	/** Time after a dash before the next one, in ms. */
	public static final long COOLDOWN_MS = 2000;
	/** How far a dash moves the ship, in pixels. */
	public static final int DISTANCE = 80;

	/** A direction to dash. */
	public enum Direction {
		LEFT(-1, 0), RIGHT(1, 0), UP(0, -1), DOWN(0, 1);

		/** -1, 0 or 1 on each axis. */
		public final int dx, dy;

		Direction(final int dx, final int dy) {
			this.dx = dx;
			this.dy = dy;
		}
	}

	/** Whether each key was down last frame, in Direction order. */
	private final boolean[] wasDown = new boolean[4];
	/** When each key was last pressed, or 0 for never. */
	private final long[] lastPress = new long[4];
	/** When the last dash happened, or 0 for never. */
	private long lastDash;

	/**
	 * Call once per frame with the move keys held this frame.
	 *
	 * @param now   Current time in ms.
	 * @param left  Whether the left key is held. The same for right, up and down.
	 * @return The direction to dash this frame, or null.
	 */
	public Direction update(final long now, final boolean left,
			final boolean right, final boolean up, final boolean down) {
		boolean[] isDown = { left, right, up, down };
		Direction dash = null;
		for (Direction d : Direction.values()) {
			int i = d.ordinal();
			boolean pressed = isDown[i] && !this.wasDown[i];
			this.wasDown[i] = isDown[i];
			if (!pressed)
				continue;
			boolean doubleTap = this.lastPress[i] != 0
					&& now - this.lastPress[i] <= DOUBLE_TAP_MS;
			this.lastPress[i] = now;
			if (doubleTap && dash == null && isReady(now)) {
				dash = d;
				this.lastDash = now;
				this.lastPress[i] = 0; // a third tap starts a new double-tap
			}
		}
		return dash;
	}

	/** @return Whether a dash can happen now. */
	public boolean isReady(final long now) {
		return this.lastDash == 0 || now - this.lastDash >= COOLDOWN_MS;
	}

	/** @return How much of the cooldown is over, from 0 to 1 (1 = ready). */
	public double readiness(final long now) {
		if (isReady(now))
			return 1;
		return (now - this.lastDash) / (double) COOLDOWN_MS;
	}

	/** @return When the last dash happened, or 0 for never. */
	public long getLastDash() {
		return this.lastDash;
	}
}
