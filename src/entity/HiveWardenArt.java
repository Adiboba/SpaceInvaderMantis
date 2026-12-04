package entity;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Colour pixel art of the level 15 boss, HIVE WARDEN (SCRUM-122): a swarm
 * queen with a glowing honeycomb abdomen, plus her shield drones and the
 * shield bubble they hold up. In phase 2 the abdomen burns red. Frames are
 * drawn once and cached.
 */
final class HiveWardenArt extends BossPixelArt {

	/** Canvas size of one queen frame, in art pixels. */
	static final int W = 72;
	static final int H = 52;
	/** Number of animation frames; the wings flutter and the core pulses. */
	static final int FRAMES = 4;
	/** Centre of the abdomen core, in canvas pixels. */
	static final int CORE_X = 36;
	static final int CORE_Y = 32;
	/** Tip of the stinger, where volleys come out. */
	static final int STINGER_Y = 50;
	/** Canvas size of one drone frame, in art pixels. */
	static final int DRONE_W = 12;
	static final int DRONE_H = 10;
	/** Size of the shield bubble, in screen pixels. */
	static final int SHIELD_W = 228;
	static final int SHIELD_H = 112;

	private static final Color OUT = c(0x0c0614);
	private static final Color[] CHITIN = { c(0x1e0b2a), c(0x3d1752), c(0x6a2a84), c(0xa24cb8), c(0xdc9ae8) };
	private static final Color[] WING = { c(0x4a5a8a), c(0x7a8cc0), c(0xb0c4ee), c(0xe2ecff) };
	private static final Color[] AMBER = { c(0x5a2a04), c(0xa45a0a), c(0xf09a1c), c(0xffcf5a), c(0xfff4c4) };
	private static final Color[] EMBER = { c(0x4a0a08), c(0x941c10), c(0xe0441c), c(0xff8a4a), c(0xffd8b8) };
	private static final Color EYE = c(0x6dff8a);
	private static final Color EYE_RED = c(0xff4a5a);

	private static final BufferedImage[][] QUEEN = new BufferedImage[2][FRAMES];
	private static final BufferedImage[][] DRONE = new BufferedImage[2][FRAMES];
	private static final BufferedImage[] SHIELD = new BufferedImage[2];

	private HiveWardenArt(final int w, final int h) {
		super(w, h, w / 2, 0);
	}

	/**
	 * Returns one queen frame.
	 *
	 * @param frame
	 *            Frame index; wraps around.
	 * @param phase2
	 *            True for the red phase 2 look.
	 * @return The frame, W x H art pixels with a transparent background.
	 */
	static synchronized BufferedImage queen(final int frame,
			final boolean phase2) {
		int i = Math.floorMod(frame, FRAMES);
		int p = phase2 ? 1 : 0;
		if (QUEEN[p][i] == null)
			QUEEN[p][i] = new HiveWardenArt(W, H).drawQueen(i, phase2);
		return QUEEN[p][i];
	}

	/**
	 * Returns one drone frame.
	 *
	 * @param frame
	 *            Frame index; wraps around.
	 * @param phase2
	 *            True for red eyes.
	 * @return The frame, DRONE_W x DRONE_H art pixels.
	 */
	static synchronized BufferedImage drone(final int frame,
			final boolean phase2) {
		int i = Math.floorMod(frame, FRAMES);
		int p = phase2 ? 1 : 0;
		if (DRONE[p][i] == null)
			DRONE[p][i] = new HiveWardenArt(DRONE_W, DRONE_H).drawDrone(i, phase2);
		return DRONE[p][i];
	}

	/**
	 * Returns the shield bubble, drawn at screen size.
	 *
	 * @param flash
	 *            True for the bright look when a shot is blocked.
	 * @return A see-through SHIELD_W x SHIELD_H image.
	 */
	static synchronized BufferedImage shield(final boolean flash) {
		int f = flash ? 1 : 0;
		if (SHIELD[f] == null)
			SHIELD[f] = drawShield(flash);
		return SHIELD[f];
	}

	private BufferedImage drawQueen(final int frame, final boolean phase2) {
		Color[] glow = phase2 ? EMBER : AMBER;
		boolean up = frame % 2 == 0;
		// Wings flutter between two poses.
		bevelM(up ? poly(30, 12, 6, 0, 0, 8, 4, 20, 26, 20)
				: poly(30, 14, 4, 6, 0, 16, 6, 26, 26, 22), WING, 1);
		lineM(28, 15, up ? 6 : 5, up ? 6 : 12, WING[0]);
		lineM(28, 17, up ? 5 : 4, up ? 14 : 19, WING[0]);
		// Legs.
		lineM(27, 28, 18, 36, CHITIN[1]);
		lineM(18, 36, 16, 44, CHITIN[1]);
		lineM(28, 34, 22, 42, CHITIN[1]);
		lineM(22, 42, 21, 48, CHITIN[1]);
		abdomen(frame, glow);
		bevel(oval(26, 9, 20, 16), CHITIN, 2);
		lineM(29, 17, 33, 21, CHITIN[1]);
		head(phase2);
		bevel(poly(33, 43, 39, 43, 36, STINGER_Y + 1), CHITIN, 2);
		outline(OUT);
		return this.img;
	}

	/** The honeycomb abdomen with a pulsing core. */
	private void abdomen(final int frame, final Color[] glow) {
		bevel(oval(21, 20, 30, 26), glow, 2);
		// Honeycomb cells: a dark dot grid, every other row shifted.
		boolean[][] inside = mask(oval(22, 21, 28, 24));
		for (int y = 23; y < 44; y += 4)
			for (int x = 22 + ((y / 4) % 2) * 2; x < 50; x += 4)
				if (in(inside, x, y))
					put(x, y, glow[1]);
		int r = frame % 2 == 0 ? 4 : 3;
		flat(oval(CORE_X - r, CORE_Y - r, 2 * r, 2 * r), glow[3]);
		put(CORE_X - 1, CORE_Y - 1, glow[4]);
		put(CORE_X, CORE_Y - 1, glow[4]);
	}

	/** Head with three pairs of eyes, mandibles and antennae. */
	private void head(final boolean phase2) {
		Color eye = phase2 ? EYE_RED : EYE;
		lineM(33, 3, 28, 0, CHITIN[3]);
		bevel(oval(28, 1, 16, 12), CHITIN, 2);
		pxM(32, 5, eye);
		pxM(31, 7, eye);
		pxM(33, 8, eye);
		lineM(32, 11, 30, 14, CHITIN[0]);
	}

	private BufferedImage drawDrone(final int frame, final boolean phase2) {
		boolean up = frame % 2 == 0;
		bevelM(up ? poly(5, 4, 1, 0, 0, 3) : poly(5, 4, 0, 4, 1, 7),
				WING, 2);
		bevel(oval(3, 2, 6, 7), CHITIN, 2);
		put(5, 4, phase2 ? EYE_RED : EYE);
		put(6, 4, phase2 ? EYE_RED : EYE);
		put(5, 8, AMBER[3]);
		put(6, 8, AMBER[3]);
		outline(OUT);
		return this.img;
	}

	private static BufferedImage drawShield(final boolean flash) {
		BufferedImage s = new BufferedImage(SHIELD_W, SHIELD_H,
				BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = s.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		int a = flash ? 2 : 1;
		g.setColor(new Color(110, 230, 255, 22 * a));
		g.fillOval(2, 2, SHIELD_W - 4, SHIELD_H - 4);
		// Hexagon cells, clipped to the bubble.
		g.setClip(new java.awt.geom.Ellipse2D.Double(2, 2, SHIELD_W - 4,
				SHIELD_H - 4));
		g.setColor(new Color(150, 240, 255, 34 * a));
		g.setStroke(new BasicStroke(1f));
		int hw = 14;
		int hh = 12;
		for (int row = 0; row * hh < SHIELD_H + hh; row++)
			for (int col = 0; col * hw * 1.5 < SHIELD_W + hw; col++) {
				int cx = (int) (col * hw * 1.5);
				int cy = row * hh + (col % 2) * hh / 2;
				int[] xs = { cx - hw / 2, cx - hw / 4, cx + hw / 4, cx + hw / 2,
						cx + hw / 4, cx - hw / 4 };
				int[] ys = { cy, cy - hh / 2, cy - hh / 2, cy, cy + hh / 2,
						cy + hh / 2 };
				g.drawPolygon(xs, ys, 6);
			}
		g.setClip(null);
		g.setColor(new Color(170, 245, 255, flash ? 230 : 150));
		g.setStroke(new BasicStroke(2f));
		g.drawOval(2, 2, SHIELD_W - 4, SHIELD_H - 4);
		g.dispose();
		return s;
	}
}