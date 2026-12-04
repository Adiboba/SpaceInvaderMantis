package entity;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;

/**
 * Colour pixel art of the level 20 boss, ECLIPSE PRIME (SCRUM-123): a
 * crowned black sun with four crescent blades and one laser eye, plus the
 * heal node crystals it calls in. The eye burns white while a laser
 * charges; after the revive the corona turns blood red and the moon
 * cracks. Frames are drawn once and cached.
 */
final class EclipsePrimeArt extends BossPixelArt {

	/** Canvas size of one frame, in art pixels. */
	static final int W = 88;
	static final int H = 56;
	/** Number of animation frames; the corona rays turn and flicker. */
	static final int FRAMES = 6;
	/** The laser eye, in canvas pixels. */
	static final int EYE_X = 44;
	static final int EYE_Y = 26;
	/** Canvas size of a heal node, in art pixels. */
	static final int NODE_W = 10;
	static final int NODE_H = 12;

	private static final int RAYS = 16;

	private static final Color OUT = c(0x050309);
	private static final Color K0 = c(0x020105);
	private static final Color[] VOID = { c(0x0a0714), c(0x17112a), c(0x2a2148), c(0x463b74), c(0x7a6eb0) };
	private static final Color[] PALE = { c(0x5a2a3a), c(0xb0607a), c(0xf0a8b8), c(0xffe0e8), c(0xffffff) };
	private static final Color[] BLOOD = { c(0x3a0408), c(0x7a0a14), c(0xc81424), c(0xff4848), c(0xffb0a0) };
	private static final Color[] STEEL = { c(0x24263a), c(0x4a4e6e), c(0x868cb0), c(0xd0d4ec) };
	private static final Color[] HOT = { c(0x8c6a7a), c(0xd8c0cc), c(0xfff0f4), c(0xffffff) };
	private static final Color[] JADE = { c(0x0a3a24), c(0x167a48), c(0x2cc878), c(0x8affbe), c(0xe0fff0) };
	private static final Color GOLD = c(0xffc860);

	/** Cached frames: [enraged][charging][frame]. */
	private static final BufferedImage[][][] CACHE = new BufferedImage[2][2][FRAMES];
	private static final BufferedImage[] NODE = new BufferedImage[FRAMES];

	private EclipsePrimeArt(final int w, final int h) {
		super(w, h, w / 2, 0);
	}

	/**
	 * Returns one boss frame.
	 *
	 * @param frame
	 *            Frame index; wraps around.
	 * @param enraged
	 *            True after the revive: red corona, cracked moon.
	 * @param charging
	 *            True while a laser charges or fires: the eye burns white.
	 * @return The frame, W x H art pixels with a transparent background.
	 */
	static synchronized BufferedImage frame(final int frame,
			final boolean enraged, final boolean charging) {
		int i = Math.floorMod(frame, FRAMES);
		int e = enraged ? 1 : 0;
		int c = charging ? 1 : 0;
		if (CACHE[e][c][i] == null)
			CACHE[e][c][i] = new EclipsePrimeArt(W, H).draw(i, enraged, charging);
		return CACHE[e][c][i];
	}

	/**
	 * Returns one heal node frame: a green crystal that pulses.
	 *
	 * @param frame
	 *            Frame index; wraps around.
	 * @return The frame, NODE_W x NODE_H art pixels.
	 */
	static synchronized BufferedImage node(final int frame) {
		int i = Math.floorMod(frame, FRAMES);
		if (NODE[i] == null)
			NODE[i] = new EclipsePrimeArt(NODE_W, NODE_H).drawNode(i);
		return NODE[i];
	}

	private BufferedImage draw(final int frame, final boolean enraged,
			final boolean charging) {
		Color[] corona = enraged ? BLOOD : PALE;
		blades(charging ? HOT : STEEL);
		rays(frame, corona);
		bevel(oval(EYE_X - 19, EYE_Y - 19, 38, 38), corona, 2);
		bevel(oval(EYE_X - 16, EYE_Y - 16, 32, 32), VOID, 1);
		flat(oval(EYE_X - 13, EYE_Y - 14, 28, 28), VOID[0]);
		if (enraged)
			cracks();
		crown(enraged);
		eye(frame, charging, enraged);
		outline(OUT);
		return this.img;
	}

	/** A crescent: one oval with an offset oval cut out of it. */
	private static Shape crescent(final double x, final double y,
			final double w, final double h, final double cut) {
		Area a = new Area(oval(x, y, w, h));
		a.subtract(new Area(oval(x + cut, y - 3, w, h)));
		return a;
	}

	/** Two pairs of crescent blades, a big outer pair and a short inner one. */
	private void blades(final Color[] pal) {
		bevel(crescent(1, 6, 30, 52, 6), pal, 1);
		bevel(crescent(W - 31, 6, 30, 52, -6), pal, 1);
		bevel(crescent(12, 14, 20, 34, 5), pal, 1);
		bevel(crescent(W - 32, 14, 20, 34, -5), pal, 1);
		lineM(4, 16, 3, 34, BLOOD[2]);
		bevelM(poly(10, 22, 26, 18, 28, 28, 12, 30), STEEL, 1);
	}

	/** Long corona rays, turning a little each frame. */
	private void rays(final int frame, final Color[] corona) {
		double turn = Math.PI * 2 / RAYS * frame / FRAMES;
		for (int k = 0; k < RAYS; k++) {
			double a = Math.PI * 2 * k / RAYS + turn;
			int reach = 24 + ((k + frame) % 3 == 0 ? 3 : (k % 2 == 0 ? 1 : 0));
			line((int) Math.round(EYE_X + Math.cos(a) * 18),
					(int) Math.round(EYE_Y + Math.sin(a) * 18),
					(int) Math.round(EYE_X + Math.cos(a) * reach),
					(int) Math.round(EYE_Y + Math.sin(a) * reach), corona[3]);
			put((int) Math.round(EYE_X + Math.cos(a) * reach),
					(int) Math.round(EYE_Y + Math.sin(a) * reach), corona[4]);
		}
	}

	/** Three crown spikes on top of the sun. */
	private void crown(final boolean enraged) {
		Color[] pal = enraged ? BLOOD : STEEL;
		bevel(poly(EYE_X - 3, EYE_Y - 15, EYE_X + 3, EYE_Y - 15, EYE_X, 0), pal, 1);
		bevelM(poly(EYE_X - 12, EYE_Y - 10, EYE_X - 7, EYE_Y - 14, EYE_X - 13, 3), pal, 1);
		put(EYE_X, 5, GOLD);
	}

	/** Red cracks across the moon after the revive. */
	private void cracks() {
		line(EYE_X - 10, EYE_Y - 8, EYE_X - 4, EYE_Y - 2, BLOOD[2]);
		line(EYE_X - 4, EYE_Y - 2, EYE_X - 7, EYE_Y + 6, BLOOD[2]);
		line(EYE_X + 9, EYE_Y - 9, EYE_X + 5, EYE_Y + 1, BLOOD[2]);
		line(EYE_X + 5, EYE_Y + 1, EYE_X + 10, EYE_Y + 9, BLOOD[2]);
	}

	/** The laser eye: a slit that opens wide and burns while charging. */
	private void eye(final int frame, final boolean charging,
			final boolean enraged) {
		Color[] glow = charging ? HOT : BLOOD;
		int open = charging ? 4 : (frame % 3 == 0 ? 1 : 2);
		flat(oval(EYE_X - 8, EYE_Y - open - 1, 16, 2 * open + 2), K0);
		flat(oval(EYE_X - 6, EYE_Y - open, 12, 2 * open), glow[1]);
		flat(oval(EYE_X - 3, EYE_Y - Math.max(1, open - 1), 6,
				2 * Math.max(1, open - 1)), glow[2]);
		put(EYE_X - 1, EYE_Y - 1, enraged ? BLOOD[4] : glow[3]);
		put(EYE_X, EYE_Y - 1, glow[3]);
	}

	private BufferedImage drawNode(final int frame) {
		int base = frame % 3 == 0 ? 3 : 2;
		bevel(poly(5, 0, 10, 5, 5, 12, 0, 5), JADE, base);
		bevel(poly(5, 3, 7, 5, 5, 9, 3, 5), JADE, base + 1);
		outline(OUT);
		return this.img;
	}
}