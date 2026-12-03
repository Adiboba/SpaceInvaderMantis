package engine;

/**
 * The strip at the bottom of the screen where the ship may also move up and
 * down, on levels 11-20 (SCRUM-92). The ship's normal row is the bottom of
 * the zone; the top stays below the Debris Field blocks.
 */
public final class PlayerZone {

	/** How far above its normal row the ship may fly, in pixels. */
	public static final int ZONE_HEIGHT = 120;

	private final int top;
	private final int bottom;

	/**
	 * Creates the zone.
	 *
	 * @param shipStartY
	 *            The ship's normal row, which becomes the zone's bottom.
	 */
	public PlayerZone(final int shipStartY) {
		this.bottom = shipStartY;
		this.top = shipStartY - ZONE_HEIGHT;
	}

	/** @return Highest Y the ship may reach. */
	public int getTop() {
		return this.top;
	}

	/** @return Lowest Y the ship may reach (its normal row). */
	public int getBottom() {
		return this.bottom;
	}

	/**
	 * Moves the ship one frame up or down, kept inside the zone.
	 *
	 * @param y
	 *            Current Y of the ship.
	 * @param speed
	 *            Pixels the ship moves per frame.
	 * @param up
	 *            Whether the up key is held.
	 * @param down
	 *            Whether the down key is held.
	 * @return The ship's new Y.
	 */
	public int move(final int y, final int speed, final boolean up,
			final boolean down) {
		int next = y;
		if (up)
			next -= speed;
		if (down)
			next += speed;
		return Math.max(this.top, Math.min(this.bottom, next));
	}
}
