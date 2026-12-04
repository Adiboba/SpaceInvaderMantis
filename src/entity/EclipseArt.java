package entity;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;

/**
 * Colour pixel art of the level 10 boss, ECLIPSE (SCRUM-121): a dark moon
 * in front of a burning corona, with a red visor and two crescent blades
 * for wings. The blades glow white while it winds up a slash; in phase 2
 * the corona turns violet. Frames are drawn once and cached.
 */
final class EclipseArt extends BossPixelArt {

	/** Canvas size of one frame, in art pixels. */
	static final int W = 80;
	static final int H = 52;
	/** Number of animation frames; the corona rays turn and flicker. */
	static final int FRAMES = 6;
	/** Centre of the moon, in canvas pixels. */
	static final int CORE_X = 40;
	static final int CORE_Y = 22;
	/** Tip of the chin spike, where the bullet fan comes out. */
	static final int CHIN_Y = 44;

	private static final int RAYS = 12;

	private static final Color OUT = c(0x07060f);
	private static final Color K0 = c(0x030208);
	private static final Color[] VOID = { c(0x0d0b1c), c(0x1b1733), c(0x2e2852), c(0x4a4380), c(0x7c76b8) };
	private static final Color[] GOLD = { c(0x4a1f05), c(0x9a4a0c), c(0xf0901c), c(0xffc860), c(0xfff2c8) };
	private static final Color[] VIOLET = { c(0x2a0838), c(0x5a1270), c(0xa02cc0), c(0xe070ff), c(0xffd0ff) };
	private static final Color[] CRIMSON = { c(0x3a0614), c(0x7a0f2a), c(0xc8203e), c(0xff5a6a), c(0xffc8cc) };
	private static final Color[] STEEL = { c(0x2b2f45), c(0x555b7c), c(0x9096b8), c(0xd8dcf0) };
	private static final Color[] HOT = { c(0x8c6a7a), c(0xd8c0cc), c(0xfff0f4), c(0xffffff) };

	/** Cached frames: [phase 2][winding up][frame]. */
	private static final BufferedImage[][][] CACHE = new BufferedImage[2][2][FRAMES];

	private EclipseArt() {
		super(W, H, W / 2, 0);
	}

	/**
	 * Returns one frame.
	 *
	 * @param frame
	 *            Frame index; wraps around.
	 * @param phase2
	 *            True for the violet phase 2 corona.
	 * @param windup
	 *            True while a slash winds up: the blades glow.
	 * @return The frame, W x H art pixels with a transparent background.
	 */
	static synchronized BufferedImage frame(final int frame,
			final boolean phase2, final boolean windup) {
		int i = Math.floorMod(frame, FRAMES);
		int p = phase2 ? 1 : 0;
		int w = windup ? 1 : 0;
		if (CACHE[p][w][i] == null)
			CACHE[p][w][i] = new EclipseArt().draw(i, phase2, windup);
		return CACHE[p][w][i];
	}

	private BufferedImage draw(final int frame, final boolean phase2,
			final boolean windup) {
		Color[] corona = phase2 ? VIOLET : GOLD;
		blades(windup ? HOT : STEEL);
		mounts();
		rays(frame, corona);
		bevel(oval(CORE_X - 17, CORE_Y - 17, 34, 34), corona, 2);
		moon();
		visor(frame, phase2);
		chin();
		outline(OUT);
		return this.img;
	}

	/** A crescent: one oval with an offset oval cut out of it. */
	private static Shape crescent(final double x, final double cutX) {
		Area a = new Area(oval(x, 4, 28, 50));
		a.subtract(new Area(oval(cutX, 1, 28, 50)));
		return a;
	}

	/** Two crescent blades that curve down on the sides. */
	private void blades(final Color[] pal) {
		bevel(crescent(1, 7), pal, 1);
		bevel(crescent(W - 1 - 28, W - 7 - 28), pal, 1);
		lineM(4, 14, 3, 30, CRIMSON[2]);
	}

	/** Arms that hold the blades to the moon. */
	private void mounts() {
		bevelM(poly(8, 18, 24, 14, 26, 22, 10, 26), STEEL, 1);
	}

	/** Corona rays around the moon, turning a little each frame. */
	private void rays(final int frame, final Color[] corona) {
		double turn = Math.PI * 2 / RAYS * frame / FRAMES;
		for (int k = 0; k < RAYS; k++) {
			double a = Math.PI * 2 * k / RAYS + turn;
			int reach = 21 + ((k + frame) % 3 == 0 ? 2 : 0);
			int x1 = (int) Math.round(CORE_X + Math.cos(a) * reach);
			int y1 = (int) Math.round(CORE_Y + Math.sin(a) * reach);
			int x0 = (int) Math.round(CORE_X + Math.cos(a) * 16);
			int y0 = (int) Math.round(CORE_Y + Math.sin(a) * 16);
			line(x0, y0, x1, y1, corona[3]);
			put(x1, y1, corona[4]);
		}
	}

	/** The dark moon, a little off centre, so a thin light edge shows. */
	private void moon() {
		bevel(oval(CORE_X - 14, CORE_Y - 14, 28, 28), VOID, 1);
		flat(oval(CORE_X - 11, CORE_Y - 12, 24, 24), VOID[0]);
	}

	/** A red visor slit with an eye that sweeps left and right. */
	private void visor(final int frame, final boolean phase2) {
		flat(poly(CORE_X - 9, CORE_Y - 1, CORE_X + 9, CORE_Y - 1,
				CORE_X + 7, CORE_Y + 3, CORE_X - 7, CORE_Y + 3), K0);
		for (int x = CORE_X - 7; x <= CORE_X + 6; x++)
			put(x, CORE_Y + 1, CRIMSON[1]);
		int look = (frame < 3 ? frame : FRAMES - frame) * 2 - 3;
		Color hot = phase2 ? CRIMSON[4] : CRIMSON[3];
		put(CORE_X + look - 1, CORE_Y, CRIMSON[2]);
		put(CORE_X + look, CORE_Y, hot);
		put(CORE_X + look + 1, CORE_Y, CRIMSON[2]);
		put(CORE_X + look - 1, CORE_Y + 1, CRIMSON[2]);
		put(CORE_X + look, CORE_Y + 1, hot);
		put(CORE_X + look + 1, CORE_Y + 1, CRIMSON[2]);
	}

	/** A spike under the moon. */
	private void chin() {
		bevel(poly(CORE_X - 5, CORE_Y + 15, CORE_X + 5, CORE_Y + 15,
				CORE_X, CHIN_Y), STEEL, 1);
		put(CORE_X, CHIN_Y - 3, CRIMSON[3]);
	}
}