package entity;

import java.awt.Color;

/**
 * One piece of the Debris Field (SCRUM-91): cover that sits between the
 * player and the enemies and stops bullets from both sides.
 */
public final class Block extends Entity {

	/** What a block does when a bullet hits it. */
	public enum Type {
		/** Breaks after a few hits and darkens as it cracks. */
		ROCK,
		/** Never breaks; bounces bullets off to the side. */
		MIRROR,
		/** Breaks in one hit and throws shrapnel up at the enemies. */
		VOLATILE
	}

	/** Width and height of every block, in pixels. */
	public static final int SIZE = 24;
	/** Hits a rock takes before it breaks. */
	public static final int ROCK_HITS = 3;

	/** Rock colours, from cracked (1 hit left) to whole (3 hits left). */
	private static final Color[] ROCK_COLORS = { new Color(95, 85, 80),
			new Color(135, 125, 118), new Color(175, 165, 155) };
	private static final Color MIRROR_COLOR = new Color(150, 230, 255);
	private static final Color VOLATILE_COLOR = new Color(255, 110, 40);

	private final Type type;
	private int hitsLeft;

	/**
	 * Creates a block.
	 *
	 * @param positionX
	 *            Left edge of the block.
	 * @param positionY
	 *            Top edge of the block.
	 * @param type
	 *            What the block does when hit.
	 */
	public Block(final int positionX, final int positionY, final Type type) {
		super(positionX, positionY, SIZE, SIZE, Color.WHITE);
		this.type = type;
		this.hitsLeft = type == Type.ROCK ? ROCK_HITS : 1;
		updateColor();
	}

	/** @return What the block does when hit. */
	public Type getType() {
		return this.type;
	}

	/** @return Hits left before the block breaks. */
	public int getHitsLeft() {
		return this.hitsLeft;
	}

	/** @return True once the block has broken. */
	public boolean isDestroyed() {
		return this.hitsLeft <= 0;
	}

	/**
	 * Takes one hit. Mirrors never break.
	 *
	 * @return True when this hit broke the block.
	 */
	public boolean hit() {
		if (this.type == Type.MIRROR || isDestroyed())
			return false;
		this.hitsLeft--;
		updateColor();
		return isDestroyed();
	}

	/** Picks the colour for the type and, for rocks, how cracked it is. */
	private void updateColor() {
		if (this.type == Type.MIRROR)
			setColor(MIRROR_COLOR);
		else if (this.type == Type.VOLATILE)
			setColor(VOLATILE_COLOR);
		else if (this.hitsLeft > 0)
			setColor(ROCK_COLORS[this.hitsLeft - 1]);
	}
}

