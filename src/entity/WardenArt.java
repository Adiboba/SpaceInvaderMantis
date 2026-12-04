package entity;

import java.awt.Color;
import java.awt.image.BufferedImage;

/**
 * Colour pixel art of the level 5 boss, WARDEN-5 (SCRUM-120): a ring
 * turret with eight emitter pods that turn around a hexagon core and one
 * big eye. The pods glow while it charges a bullet ring; in phase 2 the
 * eye and the chin lens turn red. Frames are drawn once and cached.
 */
final class WardenArt extends BossPixelArt {

	/** Canvas size of one frame, in art pixels. */
	static final int W = 64;
	static final int H = 48;
	/** Number of idle animation frames; the pods turn 1/8 of a lap per loop. */
	static final int FRAMES = 6;
	/** Chin lens where the spiral comes out, in canvas pixels. */
	static final int LENS_X = 32;
	static final int LENS_Y = 46;
	/** Centre of the ring, in canvas pixels. */
	static final int CORE_X = 32;
	static final int CORE_Y = 24;

	private static final int PODS = 8;

	private static final Color OUT = c(0x0b0c22);
	private static final Color K0 = c(0x060716);
	private static final Color[] TEAL = { c(0x0e2a33), c(0x175463), c(0x2a8a9a), c(0x5fc4cf), c(0xb5f2f2) };
	private static final Color[] STEEL = { c(0x3a3f5c), c(0x6b7194), c(0xa9aecb), c(0xe4e7f5) };
	private static final Color[] AMBER = { c(0x4a2205), c(0x9a4a0c), c(0xf08a1c), c(0xffc35a), c(0xfff0c0) };
	private static final Color[] RED = { c(0x45091a), c(0x8c1128), c(0xd02a3c), c(0xff6467), c(0xffc4c0) };

	/** Cached frames: [phase 2][charging][frame]. */
	private static final BufferedImage[][][] CACHE = new BufferedImage[2][2][FRAMES];

	private WardenArt() {
		super(W, H, W / 2, 0);
	}

	/**
	 * Returns one frame.
	 *
	 * @param frame
	 *            Frame index; wraps around.
	 * @param phase2
	 *            True for the red phase 2 look.
	 * @param charging
	 *            True while a bullet ring charges: the pods glow.
	 * @return The frame, W x H art pixels with a transparent background.
	 */
	static synchronized BufferedImage frame(final int frame,
			final boolean phase2, final boolean charging) {
		int i = Math.floorMod(frame, FRAMES);
		int p = phase2 ? 1 : 0;
		int c = charging ? 1 : 0;
		if (CACHE[p][c][i] == null)
			CACHE[p][c][i] = new WardenArt().draw(i, phase2, charging);
		return CACHE[p][c][i];
	}

	private BufferedImage draw(final int frame, final boolean phase2,
			final boolean charging) {
		Color[] eye = phase2 ? RED : AMBER;
		fins();
		ring();
		pods(frame, charging, eye);
		core();
		eye(frame, eye);
		chin(eye);
		outline(OUT);
		return this.img;
	}

	/** Two swept fins on the sides. */
	private void fins() {
		bevelM(poly(12, 20, 0, 12, 0, 28, 10, 34), STEEL, 1);
		lineM(2, 15, 9, 21, STEEL[0]);
	}

	/** The armoured ring, open in the middle. */
	private void ring() {
		bevel(oval(8, 4, 48, 40), TEAL, 1);
		flat(oval(15, 10, 34, 28), K0);
		bevel(oval(17, 12, 30, 24), TEAL, 0);
		flat(oval(19, 14, 26, 20), K0);
	}

	/** Eight pods on the ring, turned a little further each frame. */
	private void pods(final int frame, final boolean charging,
			final Color[] eye) {
		double turn = Math.PI * 2 / PODS * frame / FRAMES;
		for (int k = 0; k < PODS; k++) {
			double a = Math.PI * 2 * k / PODS + turn;
			int x = (int) Math.round(CORE_X + Math.cos(a) * 21);
			int y = (int) Math.round(CORE_Y + Math.sin(a) * 17);
			bevel(oval(x - 3, y - 3, 7, 7), charging ? eye : STEEL, 2);
			put(x, y, charging ? eye[4] : STEEL[0]);
		}
	}

	/** Hexagon core in the middle of the ring. */
	private void core() {
		bevel(poly(CORE_X - 10, CORE_Y, CORE_X - 5, CORE_Y - 9, CORE_X + 5,
				CORE_Y - 9, CORE_X + 10, CORE_Y, CORE_X + 5, CORE_Y + 9,
				CORE_X - 5, CORE_Y + 9), TEAL, 2);
	}

	/** One big eye that glances left and right. */
	private void eye(final int frame, final Color[] eye) {
		int look = frame < 2 ? -1 : (frame < 4 ? 0 : 1);
		flat(oval(CORE_X - 6, CORE_Y - 5, 12, 10), K0);
		flat(oval(CORE_X - 4 + look, CORE_Y - 4, 8, 8), eye[1]);
		flat(oval(CORE_X - 3 + look, CORE_Y - 3, 6, 6), eye[2]);
		put(CORE_X - 1 + look, CORE_Y - 1, eye[4]);
		put(CORE_X + look, CORE_Y - 1, eye[3]);
		put(CORE_X - 1 + look, CORE_Y, eye[3]);
	}

	/** Chin cannon under the ring, with a lit lens. */
	private void chin(final Color[] eye) {
		bevelM(poly(27, 40, 32, 40, 32, 47, 29, 47), STEEL, 1);
		put(LENS_X - 1, LENS_Y, eye[3]);
		put(LENS_X, LENS_Y, eye[3]);
	}
}
