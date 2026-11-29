package engine;

/**
 * Set B's 3-piece bonus (SCRUM-84): stand still and hold SPACE through a
 * three-line chant, two seconds per line, to release a slash that flies up and
 * cuts through the 3 columns in front of the ship. Then a cooldown.
 * GameScreen does the damage; this class keeps the timing and where the slash is.
 * Times are passed in, so tests don't have to wait.
 */
public final class SlashChant {

	/** The chant, one line per second. */
	public static final String[] LINES = { "SCALE OF THE DRAGONS", "RECOIL",
			"TWIN METEORS" };
	/**
	 * How long SPACE must be held while standing still before the chant
	 * starts, in ms. Until then SPACE shoots as usual, so a tap still fires.
	 */
	public static final long HOLD_MS = 500;
	/** How long each line takes, in ms. */
	public static final long LINE_MS = 2000;
	/** The whole chant, in ms. */
	public static final long CHANT_MS = LINE_MS * LINES.length;
	/** Time after a slash before the next chant can start, in ms. */
	public static final long COOLDOWN_MS = 10000;
	/** How many enemy columns the slash covers: the ship's and one each side. */
	public static final int COLUMNS = 3;
	/** Width of one enemy column (EnemyShipFormation's spacing), in pixels. */
	public static final int COLUMN_WIDTH = 40;
	/** Width the slash cuts, in pixels. */
	public static final int WIDTH = COLUMNS * COLUMN_WIDTH;
	/** How fast the slash flies up, in pixels per second. */
	public static final int SPEED = 900;
	/** How many hits a boss takes from one slash. */
	public static final int BOSS_DAMAGE = 2;

	/** When SPACE started being held while still, or -1. */
	private long holdStart = -1;
	/** When the current chant started, or -1 when not chanting. */
	private long chantStart = -1;
	/** When the last slash was released, or 0 for never. */
	private long lastSlash;
	/** Whether a slash is flying. */
	private boolean slashActive;
	/** Centre of the slash, and its leading (top) edge. */
	private int slashCenterX, slashY;
	/** When the slash was last moved. */
	private long slashMovedAt;
	/** Whether this slash already hit the boss. */
	private boolean bossHit;

	/**
	 * Call once per frame.
	 *
	 * @param now       Current time in ms.
	 * @param still     Whether no move key is held.
	 * @param spaceHeld Whether SPACE is held.
	 * @return true while chanting: the ship doesn't shoot normally then.
	 *         During the first HOLD_MS of a hold it is still false, so taps shoot.
	 */
	public boolean update(final long now, final boolean still,
			final boolean spaceHeld) {
		if (!still || !spaceHeld || !isReady(now)) {
			cancel();
			return false;
		}
		if (this.holdStart < 0)
			this.holdStart = now;
		if (this.chantStart < 0 && now - this.holdStart >= HOLD_MS)
			this.chantStart = now;
		return this.chantStart >= 0;
	}

	/**
	 * Releases the slash if the chant has just finished.
	 *
	 * @param now     Current time in ms.
	 * @param centerX Centre of the ship.
	 * @param top     Top of the ship: the slash starts there.
	 * @return true on the frame the slash is released.
	 */
	public boolean tryRelease(final long now, final int centerX,
			final int top) {
		if (this.chantStart < 0 || now - this.chantStart < CHANT_MS)
			return false;
		cancel();
		this.lastSlash = now;
		this.slashActive = true;
		this.slashCenterX = centerX;
		this.slashY = top;
		this.slashMovedAt = now;
		this.bossHit = false;
		return true;
	}

	/**
	 * Moves the flying slash up.
	 *
	 * @param now    Current time in ms.
	 * @param ceiling Y where the slash disappears.
	 */
	public void moveSlash(final long now, final int ceiling) {
		if (!this.slashActive)
			return;
		long elapsed = Math.max(0, now - this.slashMovedAt);
		this.slashMovedAt = now;
		this.slashY -= (int) (elapsed * SPEED / 1000);
		if (this.slashY < ceiling)
			this.slashActive = false;
	}

	/**
	 * Whether the flying slash has reached something.
	 *
	 * @param x      Left edge of the thing.
	 * @param y      Top edge.
	 * @param width  Width.
	 * @param height Height.
	 * @return true when it is inside the slash's columns and the slash is at or past its bottom.
	 */
	public boolean touches(final int x, final int y, final int width,
			final int height) {
		return this.slashActive && x + width > getLeft() && x < getRight()
				&& this.slashY <= y + height;
	}

	/** @return true once per slash, the first time it hits the boss. */
	public boolean takeBossHit() {
		if (this.bossHit)
			return false;
		this.bossHit = true;
		return true;
	}

	/** Stops the chant, for example when the ship is hit. */
	public void cancel() {
		this.holdStart = -1;
		this.chantStart = -1;
	}

	/** @return Whether a chant can start now. */
	public boolean isReady(final long now) {
		return !this.slashActive
				&& (this.lastSlash == 0 || now - this.lastSlash >= COOLDOWN_MS);
	}

	/** @return Whether the ship is chanting. */
	public boolean isChanting() {
		return this.chantStart >= 0;
	}

	/** @return Index in LINES of the line being chanted, 0 to 2. */
	public int getLine(final long now) {
		if (this.chantStart < 0)
			return 0;
		return (int) Math.min(LINES.length - 1,
				(now - this.chantStart) / LINE_MS);
	}

	/** @return How much of the cooldown is over, from 0 to 1 (1 = ready). */
	public double readiness(final long now) {
		if (this.lastSlash == 0)
			return 1;
		return Math.min(1, (now - this.lastSlash) / (double) COOLDOWN_MS);
	}

	/** @return Whether a slash is flying. */
	public boolean isSlashActive() {
		return this.slashActive;
	}

	/** @return Left edge of the slash's columns. */
	public int getLeft() {
		return this.slashCenterX - WIDTH / 2;
	}

	/** @return Right edge of the slash's columns. */
	public int getRight() {
		return this.slashCenterX + WIDTH / 2;
	}

	/** @return Leading (top) edge of the flying slash. */
	public int getSlashY() {
		return this.slashY;
	}
}
