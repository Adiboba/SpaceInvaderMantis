package engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import entity.Block;
import entity.Bullet;
import entity.BulletPool;
import entity.EnemyShip;
import entity.Entity;

/**
 * Debris Field (SCRUM-91): scattered blocks between the player and the
 * enemies. Rocks crack and break, mirrors bounce bullets sideways, and
 * volatile blocks explode into shrapnel that flies up at the enemies.
 * GameScreen only calls this class; all block rules live here.
 */
public final class BlockField {

	/** Most blocks one level may have, so collision checks stay cheap. */
	public static final int MAX_BLOCKS = 15;
	/** Columns a layout row is split into. */
	private static final int SLOTS = 9;
	/** Distance of the lower block row from the bottom of the screen. */
	private static final int ROW_FROM_BOTTOM = 200;
	/** Vertical gap between two block rows. */
	private static final int ROW_GAP = 60;
	/** Sideways speed a mirror gives a bullet. */
	private static final int MIRROR_SIDE_SPEED = 4;
	/** Speed of shrapnel thrown by a volatile block (negative = up). */
	private static final int SHRAPNEL_SPEED = -6;
	/** Sideways speeds of the shrapnel pieces. */
	private static final int[] SHRAPNEL_SIDE_SPEEDS = { -3, -1, 1, 3 };

	/**
	 * Fixed layouts per level, lower row first: R = rock, M = mirror,
	 * V = volatile, . = empty. Fixed (not random) so no level is unwinnable.
	 * Levels 1-3 and the boss levels 5, 10 and 25 have no blocks.
	 * Levels 11-20 (SCRUM-92) mix all three types.
	 */
	private static final String[][] LAYOUTS = {
			{}, {}, {}, // levels 1-3
			{ "..R...R.." }, // level 4
			{}, // level 5 (boss)
			{ ".R..R..R." }, // level 6
			{ "R.R.V.R.R" }, // level 7
			{ "R.M.V.M.R" }, // level 8
			{ "R.V.R.V.R", ".M.R.R.M." }, // level 9
			{}, // level 10 (boss)
			{ "R..M.M..R" }, // level 11
			{ "R.V.R.V.R" }, // level 12
			{ ".R.M.M.R.", "V.......V" }, // level 13
			{ "RR.V.V.RR" }, // level 14
			{ "R.M.V.M.R" }, // level 15
			{ "R.V.M.V.R", ".R.R.R.R." }, // level 16
			{ "M.R.V.R.M", "R..V.V..R" }, // level 17
			{ "RVR.M.RVR" }, // level 18
			{ "R.V.M.V.R", "M.R.R.R.M" }, // level 19
			{ "R.R.V.R.R", ".M.....M." }, // level 20
			{ "M.V.R.V.M", ".R.....R." }, // level 21
			{ "RV.M.M.VR", "..R...R.." }, // level 22
			{ "M.RVRVR.M", "R...M...R" }, // level 23
			{ "RVM.R.MVR", ".M.V.V.M." }, // level 24
			{} // level 25 (boss: nothing stops its laser anyway)
	};

	private final List<Block> blocks = new ArrayList<Block>();
	/** Shrapnel waiting to be added: {x, y, sideSpeed} per piece. */
	private final List<int[]> pendingShrapnel = new ArrayList<int[]>();

	/**
	 * Builds the blocks for a level.
	 *
	 * @param level
	 *            Level number, starting at 1.
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 */
	public BlockField(final int level, final int width, final int height) {
		if (level < 1 || level > LAYOUTS.length)
			return;
		String[] rows = LAYOUTS[level - 1];
		int slotWidth = width / SLOTS;
		for (int row = 0; row < rows.length; row++) {
			int y = height - ROW_FROM_BOTTOM - row * ROW_GAP;
			for (int slot = 0; slot < rows[row].length(); slot++) {
				Block.Type type = typeOf(rows[row].charAt(slot));
				if (type != null && this.blocks.size() < MAX_BLOCKS)
					this.blocks.add(new Block(slot * slotWidth
							+ (slotWidth - Block.WIDTH) / 2, y, type));
			}
		}
	}

	/** @return Block type for a layout character, or null for a gap. */
	private static Block.Type typeOf(final char c) {
		switch (c) {
		case 'R':
			return Block.Type.ROCK;
		case 'M':
			return Block.Type.MIRROR;
		case 'V':
			return Block.Type.VOLATILE;
		default:
			return null;
		}
	}

	/** @return The blocks still standing (read-only). */
	public List<Block> getBlocks() {
		return Collections.unmodifiableList(this.blocks);
	}

	/**
	 * Checks one bullet (player or enemy) against the blocks.
	 *
	 * @param bullet
	 *            Bullet to check.
	 * @return True when a block stopped the bullet, so it must be removed.
	 */
	public boolean absorb(final Bullet bullet) {
		Iterator<Block> iterator = this.blocks.iterator();
		while (iterator.hasNext()) {
			Block block = iterator.next();
			if (!overlaps(bullet, block))
				continue;
			if (block.getType() == Block.Type.MIRROR) {
				// Bounce a straight bullet once; it keeps flying, sideways.
				if (bullet.getSpeedX() == 0)
					bullet.setSpeedX(centerX(bullet) < centerX(block)
							? -MIRROR_SIDE_SPEED : MIRROR_SIDE_SPEED);
				return false;
			}
			if (block.hit()) {
				iterator.remove();
				if (block.getType() == Block.Type.VOLATILE)
					for (int side : SHRAPNEL_SIDE_SPEEDS)
						this.pendingShrapnel.add(new int[] { centerX(block),
								block.getPositionY(), side });
			}
			return true;
		}
		return false;
	}

	/**
	 * Adds the shrapnel of blocks that exploded this frame. Call after the
	 * collision loop, never while iterating over the bullets.
	 *
	 * @param bullets
	 *            Game bullets to add the shrapnel to.
	 */
	public void releaseShrapnel(final Set<Bullet> bullets) {
		for (int[] piece : this.pendingShrapnel) {
			Bullet bullet = BulletPool.getBullet(piece[0], piece[1],
					SHRAPNEL_SPEED);
			bullet.setSpeedX(piece[2]);
			bullets.add(bullet);
		}
		this.pendingShrapnel.clear();
	}

	/**
	 * Enemies that fly into a block crush it.
	 *
	 * @param enemies
	 *            Enemies of the current formation.
	 */
	public void crush(final Iterable<EnemyShip> enemies) {
		if (this.blocks.isEmpty())
			return;
		for (EnemyShip enemy : enemies)
			if (!enemy.isDestroyed())
				this.blocks.removeIf(block -> overlaps(enemy, block));
	}

	/**
	 * Draws every block.
	 *
	 * @param drawManager
	 *            Draw manager of the game.
	 */
	public void draw(final DrawManager drawManager) {
		for (Block block : this.blocks)
			drawManager.drawBlock(block);
	}

	/** @return Horizontal centre of an entity. */
	private static int centerX(final Entity entity) {
		return entity.getPositionX() + entity.getWidth() / 2;
	}

	/** @return True when two entities overlap (same test as GameScreen). */
	private static boolean overlaps(final Entity a, final Entity b) {
		return Math.abs(centerX(a) - centerX(b)) < a.getWidth() / 2
				+ b.getWidth() / 2
				&& Math.abs((a.getPositionY() + a.getHeight() / 2)
						- (b.getPositionY() + b.getHeight() / 2)) < a
								.getHeight() / 2 + b.getHeight() / 2;
	}
}

