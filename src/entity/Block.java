package entity;

import java.awt.Color;

/**
 * One piece of the Debris Field (SCRUM-91): cover that sits between the
 * player and the enemies and stops bullets from both sides.
 */
public final class Block extends Entity {

	/** What a block does when a bullet hits it. */
	public enum Type {
		/** Breaks after a few hits and cracks a bit more each time. */
		ROCK,
		/** Never breaks; bounces bullets off to the side. */
		MIRROR,
		/** Breaks in one hit and throws shrapnel up at the enemies. */
		VOLATILE
	}

	/** Width and height of every block, in pixels: a slim plate (SCRUM-118). */
	public static final int WIDTH = 44;
	public static final int HEIGHT = 16;
	/** Hits a rock takes before it breaks. */
	public static final int ROCK_HITS = 3;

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
		super(positionX, positionY, WIDTH, HEIGHT, Color.WHITE);
		this.type = type;
		this.hitsLeft = type == Type.ROCK ? ROCK_HITS : 1;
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
		return isDestroyed();
	}

}