package engine;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import entity.Block;

/**
 * Pixel art of the Debris Field blocks (SCRUM-118): slim textured plates
 * instead of flat boxes. Rock is a cratered asteroid slab that cracks per
 * hit, mirror is a framed glass panel with a moving shine, volatile is a
 * fuel canister with hazard stripes. Art is drawn at half size, scaled 2x
 * and cached, so a block costs one drawImage per frame.
 */
public final class BlockArt {

	/** Art pixels are this many screen pixels wide. */
	private static final int SCALE = 2;
	/** Art size, in art pixels. */
	private static final int W = Block.WIDTH / SCALE;
	private static final int H = Block.HEIGHT / SCALE;
	/** Time for the mirror shine to cross the glass once. */
	private static final int SHINE_PERIOD = 1600;
	/** Time for one volatile glow pulse. */
	private static final double GLOW_SPEED = 150.0;

	private static final Color OUTLINE = new Color(14, 12, 24);
	/** Shades from dark underside to light top rim. */
	private static final Color[] ROCK = { new Color(74, 64, 62),
			new Color(128, 116, 106), new Color(178, 166, 150) };
	private static final Color CRATER = new Color(96, 86, 82);
	private static final Color CRACK = new Color(28, 22, 26);
	private static final Color[] GLASS = { new Color(36, 104, 146),
			new Color(104, 200, 238), new Color(214, 246, 255) };
	private static final Color FRAME = new Color(158, 168, 190);
	private static final Color[] FUEL = { new Color(140, 40, 20),
			new Color(226, 92, 34), new Color(255, 176, 96) };
	private static final Color HAZARD = new Color(255, 212, 64);
	private static final Color HAZARD_DARK = new Color(34, 28, 22);
	private static final Color SHINE = new Color(255, 255, 255, 170);

	/** Rock art by hits left (index 0 = one hit left). */
	private static final BufferedImage[] ROCK_ART = new BufferedImage[Block.ROCK_HITS];
	private static BufferedImage mirrorArt;
	private static BufferedImage volatileArt;

	/** Not instantiated: art is static and cached. */
	private BlockArt() {
	}

	/**
	 * Draws a block, with the mirror shine and the volatile glow.
	 *
	 * @param g
	 *            Graphics to draw on.
	 * @param block
	 *            Block to draw.
	 * @param now
	 *            Current time in milliseconds, for the animations.
	 */
	public static void draw(final Graphics g, final Block block,
			final long now) {
		int x = block.getPositionX();
		int y = block.getPositionY();
		g.drawImage(image(block), x, y, null);
		if (block.getType() == Block.Type.MIRROR) {
			// A diagonal shine sweeps left to right across the glass.
			int start = x - Block.HEIGHT + (int) (now % SHINE_PERIOD)
					* (Block.WIDTH + Block.HEIGHT) / SHINE_PERIOD;
			g.setColor(SHINE);
			for (int i = 0; i < Block.HEIGHT - 6; i++) {
				int px = start + i;
				if (px > x + 3 && px < x + Block.WIDTH - 5)
					g.fillRect(px, y + Block.HEIGHT - 4 - i, 2, 1);
			}
		} else if (block.getType() == Block.Type.VOLATILE) {
			// Pulsing warning glow around the canister.
			int alpha = (int) (70 + 60 * Math.sin(now / GLOW_SPEED));
			g.setColor(new Color(255, 96, 32, alpha));
			g.drawRect(x - 1, y - 1, Block.WIDTH + 1, Block.HEIGHT + 1);
		}
	}

	/**
	 * Returns the cached art of a block.
	 *
	 * @param block
	 *            Block to look up.
	 * @return Image of Block.WIDTH x Block.HEIGHT screen pixels.
	 */
	public static synchronized BufferedImage image(final Block block) {
		switch (block.getType()) {
		case MIRROR:
			if (mirrorArt == null)
				mirrorArt = scaled(mirror());
			return mirrorArt;
		case VOLATILE:
			if (volatileArt == null)
				volatileArt = scaled(fuel());
			return volatileArt;
		default:
			int hits = Math.max(1, Math.min(Block.ROCK_HITS,
					block.getHitsLeft()));
			if (ROCK_ART[hits - 1] == null)
				ROCK_ART[hits - 1] = scaled(rock(hits));
			return ROCK_ART[hits - 1];
		}
	}

	/** Asteroid slab: craters, then one more crack per hit taken. */
	private static BufferedImage rock(final int hitsLeft) {
		BufferedImage img = plate(ROCK);
		int[][] craters = { { 4, 3 }, { 11, 4 }, { 17, 3 } };
		for (int[] c : craters) {
			put(img, c[0], c[1], CRATER);
			put(img, c[0] + 1, c[1], CRATER);
			put(img, c[0], c[1] + 1, ROCK[2]);
		}
		if (hitsLeft <= 2) {
			int[][] crack = { { 7, 1 }, { 7, 2 }, { 8, 3 }, { 8, 4 },
					{ 9, 5 }, { 10, 6 } };
			for (int[] p : crack)
				put(img, p[0], p[1], CRACK);
		}
		if (hitsLeft <= 1) {
			int[][] crack = { { 15, 6 }, { 15, 5 }, { 14, 4 }, { 15, 3 },
					{ 16, 2 }, { 16, 1 } };
			for (int[] p : crack)
				put(img, p[0], p[1], CRACK);
			// A chipped corner.
			put(img, W - 2, 1, null);
			put(img, W - 3, 1, null);
			put(img, W - 2, 2, null);
		}
		return img;
	}

	/** Glass panel in a metal frame, with two fixed glints. */
	private static BufferedImage mirror() {
		BufferedImage img = plate(GLASS);
		for (int y = 1; y < H - 1; y++) {
			put(img, 1, y, FRAME);
			put(img, W - 2, y, FRAME);
		}
		int[][] glints = { { 5, 5 }, { 6, 4 }, { 7, 3 }, { 15, 4 },
				{ 16, 3 } };
		for (int[] p : glints)
			put(img, p[0], p[1], GLASS[2]);
		return img;
	}

	/** Fuel canister: hazard stripes on both ends, a lit gauge between. */
	private static BufferedImage fuel() {
		BufferedImage img = plate(FUEL);
		for (int y = 1; y < H - 1; y++)
			for (int x = 1; x < W - 1; x++)
				if (x < 6 || x > W - 7)
					put(img, x, y, (x + y) % 4 < 2 ? HAZARD : HAZARD_DARK);
		for (int x = 8; x < W - 8; x++)
			put(img, x, 3, FUEL[2]);
		put(img, W / 2 - 1, 5, HAZARD);
		put(img, W / 2, 5, HAZARD);
		return img;
	}

	/**
	 * A plate with rounded corners, a dark outline, a light top rim and a
	 * dark underside.
	 *
	 * @param shades
	 *            Dark, body and light colour.
	 * @return Art-size image.
	 */
	private static BufferedImage plate(final Color[] shades) {
		BufferedImage img = new BufferedImage(W, H,
				BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < H; y++)
			for (int x = 0; x < W; x++) {
				boolean corner = (x == 0 || x == W - 1)
						&& (y == 0 || y == H - 1);
				if (corner)
					continue;
				if (x == 0 || y == 0 || x == W - 1 || y == H - 1)
					put(img, x, y, OUTLINE);
				else if (y == 1)
					put(img, x, y, shades[2]);
				else if (y == H - 2)
					put(img, x, y, shades[0]);
				else
					put(img, x, y, shades[1]);
			}
		return img;
	}

	/** Sets one art pixel; null clears it. */
	private static void put(final BufferedImage img, final int x,
			final int y, final Color color) {
		img.setRGB(x, y, color == null ? 0 : color.getRGB());
	}

	/** Scales art up SCALE times with hard pixel edges. */
	private static BufferedImage scaled(final BufferedImage art) {
		BufferedImage out = new BufferedImage(W * SCALE, H * SCALE,
				BufferedImage.TYPE_INT_ARGB);
		Graphics g = out.getGraphics();
		g.drawImage(art, 0, 0, W * SCALE, H * SCALE, null);
		g.dispose();
		return out;
	}
}
