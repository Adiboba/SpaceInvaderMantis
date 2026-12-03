package entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

/**
 * Colour pixel art of the level 25 boss, the Grinmaw Dreadnought: an
 * armoured war-saucer with crab-arm pylons, horns, a grinning dome and a
 * reactor core. Every armour part is shaded from its own mask (bright top
 * rim, light face, dark underside) and the whole sprite gets a dark outline.
 * Frames are drawn once and cached.
 */
final class DreadnoughtArt {

	/** Canvas size of one frame, in art pixels. */
	static final int W = 160;
	static final int H = 80;
	/** Number of idle animation frames. */
	static final int FRAMES = 6;
	/** Chin laser lens, in canvas pixels. */
	static final int LENS_X = 80;
	static final int LENS_Y = 78;
	/** Missile ports on the two pylons, in canvas pixels. */
	static final int PORT_LEFT_X = 27;
	static final int PORT_RIGHT_X = 132;
	static final int PORT_Y = 52;

	/** Design x of the centre line; design space is shifted by OX on the canvas. */
	private static final int CX = 72;
	private static final int OX = 8;

	private static final Color OUT = c(0x0b0c22);
	private static final Color[] BLUE = { c(0x18205c), c(0x23318c), c(0x3247bb), c(0x5a70e2), c(0x9cadff) };
	private static final Color[] VIO = { c(0x2c2260), c(0x483a92), c(0x7262c4), c(0xa597ee), c(0xddd6ff) };
	private static final Color[] RED = { c(0x45091a), c(0x8c1128), c(0xd02a3c), c(0xff6467), c(0xffc4c0) };
	private static final Color[] STEEL = { c(0x5d6288), c(0x9ca2c8), c(0xd6daf2), c(0xf7f8ff) };
	private static final Color K0 = c(0x060716);
	private static final Color K1 = c(0x101436);
	private static final Color K2 = c(0x1b2150);
	/** Reactor colours: calm cyan in phase 1, overloaded red-orange in phase 2. */
	private static final Color[] CYAN = { c(0x08303f), c(0x0d7f97), c(0x2fd2ea), c(0xaaf8ff), c(0xffffff) };
	private static final Color[] HOT = { c(0x3a0710), c(0x9c1420), c(0xff4a3a), c(0xffb07a), c(0xffffff) };
	private static final Color YEL = c(0xffd23f);
	private static final Color GRN = c(0x4cff7a);

	/** Cached frames: [phase 1 or 2][frame]. */
	private static final BufferedImage[][] CACHE = new BufferedImage[2][FRAMES];

	private BufferedImage img;
	private int f;
	private double t;
	private boolean overload;

	private DreadnoughtArt() {
	}

	private static Color c(final int rgb) {
		return new Color(rgb);
	}

	/**
	 * Returns one idle frame.
	 *
	 * @param frame
	 *            Frame index; wraps around.
	 * @param phase2
	 *            True for the overloaded phase 2 look.
	 * @return The frame, W x H art pixels with a transparent background.
	 */
	static synchronized BufferedImage frame(final int frame, final boolean phase2) {
		int i = Math.floorMod(frame, FRAMES);
		int p = phase2 ? 1 : 0;
		if (CACHE[p][i] == null)
			CACHE[p][i] = new DreadnoughtArt().draw(i, phase2);
		return CACHE[p][i];
	}

	private BufferedImage draw(final int frame, final boolean phase2) {
		this.f = frame;
		this.t = frame / (double) FRAMES;
		this.overload = phase2;
		this.img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
		rearFins();
		pylon(false);
		pylon(true);
		skirt();
		saucer();
		deck();
		dome();
		core();
		chin();
		rimLights();
		outline();
		return this.img;
	}

	// ---------------------------------------------------------------- raster

	/** Design-space pixel. */
	private void px(final int x, final int y, final Color col) {
		put(x + OX, y, col);
	}

	/** Canvas-space pixel. */
	private void put(final int x, final int y, final Color col) {
		if (x >= 0 && y >= 0 && x < W && y < H)
			this.img.setRGB(x, y, col.getRGB());
	}

	private void pxM(final int x, final int y, final Color col) {
		px(x, y, col);
		px(2 * CX - 1 - x, y, col);
	}

	private static Polygon poly(final int... xy) {
		Polygon p = new Polygon();
		for (int i = 0; i < xy.length; i += 2)
			p.addPoint(xy[i], xy[i + 1]);
		return p;
	}

	private static Polygon mirror(final Polygon p) {
		Polygon m = new Polygon();
		for (int i = 0; i < p.npoints; i++)
			m.addPoint(2 * CX - p.xpoints[i], p.ypoints[i]);
		return m;
	}

	private static Shape oval(final double x, final double y, final double w, final double h) {
		return new Ellipse2D.Double(x, y, w, h);
	}

	/** Pixel mask of a shape, in canvas space. */
	private static boolean[][] mask(final Shape s) {
		BufferedImage m = new BufferedImage(W, H, BufferedImage.TYPE_BYTE_BINARY);
		Graphics2D g = m.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setColor(Color.WHITE);
		g.translate(OX, 0);
		g.fill(s);
		g.dispose();
		boolean[][] r = new boolean[W][H];
		for (int x = 0; x < W; x++)
			for (int y = 0; y < H; y++)
				r[x][y] = (m.getRGB(x, y) & 0xffffff) != 0;
		return r;
	}

	private static boolean in(final boolean[][] m, final int x, final int y) {
		return x >= 0 && y >= 0 && x < W && y < H && m[x][y];
	}

	private void flat(final Shape s, final Color col) {
		boolean[][] m = mask(s);
		for (int x = 0; x < W; x++)
			for (int y = 0; y < H; y++)
				if (m[x][y])
					put(x, y, col);
	}

	private void flatM(final Polygon p, final Color col) {
		flat(p, col);
		flat(mirror(p), col);
	}

	/**
	 * Bevel shading from the part's own mask, lit from the upper left: top
	 * edge brightest, next row light, bottom two rows dark, left edge light,
	 * right edge dark, the rest the base tone.
	 */
	private void bevel(final Shape s, final Color[] pal, final int base) {
		boolean[][] m = mask(s);
		Color dark = pal[Math.max(0, base - 1)];
		Color mid = pal[base];
		Color light = pal[Math.min(pal.length - 1, base + 1)];
		Color hi = pal[Math.min(pal.length - 1, base + 2)];
		for (int x = 0; x < W; x++)
			for (int y = 0; y < H; y++) {
				if (!m[x][y])
					continue;
				Color col = mid;
				if (!in(m, x, y - 1))
					col = hi;
				else if (!in(m, x, y - 2))
					col = light;
				else if (!in(m, x, y - 3) && in(m, x, y + 3))
					col = ((x + y) % 2 == 0) ? light : mid;
				else if (!in(m, x, y + 1) || !in(m, x, y + 2))
					col = dark;
				else if (!in(m, x - 1, y))
					col = light;
				else if (!in(m, x + 1, y))
					col = dark;
				put(x, y, col);
			}
	}

	private void bevelM(final Polygon p, final Color[] pal, final int base) {
		bevel(p, pal, base);
		bevel(mirror(p), pal, base);
	}

	private void line(final int x0, final int y0, final int x1, final int y1, final Color col) {
		int n = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
		for (int i = 0; i <= n; i++)
			px(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, col);
	}

	private void lineM(final int x0, final int y0, final int x1, final int y1, final Color col) {
		line(x0, y0, x1, y1, col);
		line(2 * CX - 1 - x0, y0, 2 * CX - 1 - x1, y1, col);
	}

	private static int xs(final boolean right, final int x) {
		return right ? 2 * CX - 1 - x : x;
	}

	// ----------------------------------------------------- parts, back to front

	/** Two tall swept fins behind the dome, tipped red. */
	private void rearFins() {
		bevelM(poly(52, 30, 36, 3, 42, 1, 60, 26), VIO, 1);
		bevelM(poly(37, 4, 42, 1, 44, 7, 40, 8), RED, 2);
		lineM(41, 10, 53, 25, VIO[0]);
	}

	/** A crab-arm pylon with two facets, three big horns and two missile ports. */
	private void pylon(final boolean right) {
		Polygon[] parts = {
				poly(40, 33, 14, 18, 4, 22, 8, 36, 34, 44),
				poly(34, 44, 8, 36, 6, 52, 16, 66, 36, 54),
				poly(36, 44, 8, 36, 8, 39, 34, 47),
				poly(30, 47, 13, 42, 12, 53, 19, 61, 31, 53) };
		if (right)
			for (int i = 0; i < parts.length; i++)
				parts[i] = mirror(parts[i]);
		bevel(parts[0], VIO, 2);
		bevel(parts[1], BLUE, 2);
		bevel(parts[2], RED, 2);
		bevel(parts[3], VIO, 3);
		seam(right, 14, 24, 32, 37);
		seam(right, 22, 22, 36, 31);
		seam(right, 17, 49, 25, 60);
		port(right, 19, 50);
		port(right, 25, 55);
		horn(right, 11, 22, -10, -19, 11);
		horn(right, 6, 37, -17, -4, 11);
		horn(right, 9, 54, -14, 11, 10);
		px(xs(right, 28), 38, YEL);
		px(xs(right, 30), 39, GRN);
	}

	private void seam(final boolean right, final int x0, final int y0, final int x1, final int y1) {
		line(xs(right, x0), y0, xs(right, x1), y1, OUT);
	}

	private void port(final boolean right, final int x, final int y) {
		Polygon rim = poly(x - 3, y - 2, x + 3, y - 3, x + 4, y + 2, x - 2, y + 3);
		Polygon hole = poly(x - 2, y - 1, x + 2, y - 2, x + 3, y + 1, x - 1, y + 2);
		if (right) {
			rim = mirror(rim);
			hole = mirror(hole);
		}
		bevel(rim, RED, 1);
		flat(hole, K0);
		px(xs(right, x), y, RED[3]);
		px(xs(right, x + 1), y, RED[2]);
	}

	/** A big horn: base centre (x, y), tip offset (dx, dy), base width w. */
	private void horn(final boolean right, final int x, final int y, final int dx, final int dy, final int w) {
		double len = Math.hypot(dx, dy);
		double nx = -dy / len;
		double ny = dx / len;
		int ax = (int) Math.round(x + nx * w / 2);
		int ay = (int) Math.round(y + ny * w / 2);
		int bx = (int) Math.round(x - nx * w / 2);
		int by = (int) Math.round(y - ny * w / 2);
		int tx = x + dx;
		int ty = y + dy;
		Polygon cone = poly(ax, ay, bx, by, tx, ty);
		if (right)
			cone = mirror(cone);
		bevel(cone, RED, 2);
		int sx0 = (x + ax) / 2;
		int sy0 = (y + ay) / 2;
		line(xs(right, sx0), sy0, xs(right, (sx0 + tx * 2) / 3), (sy0 + ty * 2) / 3, RED[3]);
		for (int k = 1; k <= 2; k++) {
			double s = k / 3.0;
			int px0 = (int) Math.round(ax + (tx - ax) * s);
			int py0 = (int) Math.round(ay + (ty - ay) * s);
			int px1 = (int) Math.round(bx + (tx - bx) * s);
			int py1 = (int) Math.round(by + (ty - by) * s);
			line(xs(right, px0), py0, xs(right, px1), py1, RED[0]);
		}
		px(xs(right, tx), ty, RED[4]);
	}

	/** The armoured skirt under the saucer, narrowing to the chin. */
	private void skirt() {
		bevelM(poly(30, 40, 52, 66, 72, 70, 72, 40), BLUE, 1);
		bevelM(poly(38, 46, 50, 60, 56, 60, 46, 46), VIO, 2);
		for (int i = 0; i < 3; i++) {
			int x = 33 + i * 4;
			int y = 45 + i * 5;
			bevelM(poly(x, y, x + 4, y - 1, x + 5, y + 2, x + 1, y + 3), RED, 2);
		}
	}

	/** The wide saucer: lower rim, main hull and a lit upper band. */
	private void saucer() {
		bevel(oval(10, 26, 124, 26), BLUE, 1);
		bevel(oval(14, 22, 116, 24), BLUE, 2);
		bevel(oval(22, 23, 100, 13), BLUE, 3);
		px(30, 27, STEEL[3]);
		px(31, 27, BLUE[4]);
		px(29, 28, BLUE[4]);
		for (int x = 14; x < 130; x++) {
			double dx = (x + 0.5 - CX) / 61.0;
			if (Math.abs(dx) > 1)
				continue;
			int y = (int) Math.round(39 + 12 * Math.sqrt(1 - dx * dx));
			px(x, y, BLUE[0]);
			px(x, y - 1, BLUE[0]);
		}
		for (int x = 18; x < 126; x++) {
			double dx = (x + 0.5 - CX) / 58.0;
			if (Math.abs(dx) > 1)
				continue;
			px(x, (int) Math.round(34 + 11 * Math.sqrt(1 - dx * dx)), BLUE[0]);
		}
	}

	/** A ring of lavender deck plates around the base of the dome. */
	private void deck() {
		bevel(oval(34, 18, 76, 20), VIO, 2);
		bevel(oval(40, 19, 64, 15), VIO, 3);
		for (int i = -3; i <= 3; i++) {
			int x = CX + i * 9;
			line(x, 20, x + (i * 2), 35, VIO[1]);
		}
		int[][] plates = { { 26, 33 }, { 37, 36 } };
		for (int[] p : plates) {
			bevelM(poly(p[0], p[1], p[0] + 7, p[1] - 1, p[0] + 8, p[1] + 2, p[0] + 1, p[1] + 3), RED, 2);
			pxM(p[0] + 3, p[1], RED[4]);
		}
	}

	/** Dome head: crest, antenna, angry slit eyes and a jagged steel grin. */
	private void dome() {
		Color tip = (this.f % 3 == 0) ? RED[4] : RED[2];
		bevel(oval(48, 8, 48, 30), BLUE, 2);
		bevel(oval(53, 10, 38, 12), BLUE, 3);
		bevel(poly(68, 5, 72, 3, 76, 5, 75, 13, 72, 15, 69, 13), VIO, 2);
		flat(poly(71, 0, 73, 0, 73, 3, 71, 3), STEEL[0]);
		px(71, 0, tip);
		px(72, 0, tip);
		px(58, 12, BLUE[4]);
		px(59, 12, STEEL[3]);
		px(58, 13, BLUE[4]);
		for (int x = 50; x <= 93; x++) {
			double dx = (x + 0.5 - CX) / 23.0;
			if (Math.abs(dx) <= 1)
				px(x, (int) Math.round(23 + 15 * Math.sqrt(1 - dx * dx)), OUT);
		}
		bevel(poly(51, 19, 72, 17, 93, 19, 92, 22, 72, 20, 52, 22), BLUE, 1);
		// Eyes: red slits in phase 1, white-hot in phase 2.
		Color[] eye = this.overload ? HOT : RED;
		Color hot = (this.f == 2 || this.f == 3) ? eye[4] : eye[3];
		flatM(poly(55, 20, 68, 23, 68, 29, 56, 26), RED[0]);
		flatM(poly(56, 21, 67, 24, 67, 28, 57, 25), K0);
		flatM(poly(57, 22, 66, 24, 66, 27, 58, 24), eye[1]);
		flatM(poly(59, 23, 66, 25, 66, 26, 60, 24), this.overload ? eye[3] : eye[2]);
		pxM(64, 25, hot);
		pxM(65, 25, hot);
		pxM(65, 24, this.overload ? eye[4] : eye[3]);
		// Grin: dark mouth band with interlocking teeth.
		boolean[][] mm = mask(oval(51, 22, 42, 16));
		for (int x = 0; x < W; x++)
			for (int y = 29; y <= 35; y++)
				if (mm[x][y])
					put(x, y, (y == 29 || y == 35) ? K0 : (this.overload ? RED[0] : K1));
		for (int x = 53; x <= 89; x += 3) {
			if (!mm[x + 1 + OX][30])
				continue;
			px(x, 30, STEEL[1]);
			px(x + 1, 30, STEEL[3]);
			px(x + 2, 30, STEEL[1]);
			px(x + 1, 31, STEEL[2]);
			px(x, 31, STEEL[0]);
			px(x + 1, 32, STEEL[0]);
		}
		for (int x = 54; x <= 88; x += 3) {
			if (!mm[x + 1 + OX][34])
				continue;
			px(x, 34, STEEL[0]);
			px(x + 1, 34, STEEL[2]);
			px(x + 2, 34, STEEL[0]);
			px(x + 1, 33, STEEL[1]);
		}
		bevel(poly(54, 36, 90, 36, 86, 39, 58, 39), BLUE, 1);
	}

	/** Open reactor bay with console lights and a pulsing energy orb. */
	private void core() {
		Color[] orb = this.overload ? HOT : CYAN;
		double pulse = 0.5 + 0.5 * Math.sin(this.t * Math.PI * 2);
		bevelM(poly(56, 42, 72, 40, 72, 64, 61, 62, 53, 52), RED, 1);
		flatM(poly(58, 44, 72, 43, 72, 61, 62, 59, 56, 52), K0);
		flatM(poly(60, 45, 72, 44, 72, 47, 61, 48), K2);
		int[] ys = { 47, 50, 53, 56 };
		Color[] cs = this.overload
				? new Color[] { HOT[2], YEL, HOT[1], HOT[3] }
				: new Color[] { CYAN[2], GRN, CYAN[1], YEL };
		for (int i = 0; i < ys.length; i++) {
			Color col = ((i + this.f) % 4 == 0) ? orb[3] : cs[i];
			pxM(59, ys[i], col);
			pxM(60, ys[i], col);
		}
		int r = pulse > 0.6 ? 7 : 6;
		flat(oval(CX - r - 2, 52 - r - 2, 2 * r + 4, 2 * r + 4), orb[0]);
		flat(oval(CX - r - 1, 52 - r - 1, 2 * r + 2, 2 * r + 2), orb[1]);
		flat(oval(CX - r, 52 - r, 2 * r, 2 * r), orb[2]);
		flat(oval(CX - r + 2, 52 - r + 1, 2 * r - 5, 2 * r - 5), pulse > 0.3 ? orb[3] : orb[2]);
		flat(oval(CX - 3, 48, 3, 3), orb[4]);
		bevelM(poly(61, 49, 64, 48, 64, 51, 62, 52), VIO, 2);
		bevelM(poly(61, 56, 64, 55, 64, 58, 62, 58), VIO, 2);
	}

	/** Chin laser emitter: a tapered barrel with a glowing red lens. */
	private void chin() {
		bevelM(poly(66, 62, 72, 62, 72, 74, 69, 74), BLUE, 2);
		bevelM(poly(68, 72, 72, 72, 72, 78, 69, 78), RED, 1);
		Color lens = this.t < 0.5 ? RED[3] : RED[4];
		px(71, 77, lens);
		px(72, 77, lens);
		px(71, 76, RED[3]);
		px(72, 76, RED[3]);
	}

	/** Running lights along the rim, chasing outward. */
	private void rimLights() {
		Color[] lit = this.overload ? HOT : CYAN;
		int[][] spots = { { 22, 46 }, { 32, 49 }, { 43, 51 } };
		for (int i = 0; i < spots.length; i++) {
			Color on = (i == this.f % 3) ? lit[3] : lit[1];
			pxM(spots[i][0], spots[i][1], on);
			pxM(spots[i][0] + 1, spots[i][1], on);
		}
	}

	/** Dark 1-pixel outline around the whole sprite. */
	private void outline() {
		boolean[][] solid = new boolean[W][H];
		for (int x = 0; x < W; x++)
			for (int y = 0; y < H; y++)
				solid[x][y] = (this.img.getRGB(x, y) >>> 24) != 0;
		for (int x = 0; x < W; x++)
			for (int y = 0; y < H; y++)
				if (!solid[x][y] && (in(solid, x - 1, y) || in(solid, x + 1, y)
						|| in(solid, x, y - 1) || in(solid, x, y + 1)))
					this.img.setRGB(x, y, OUT.getRGB());
	}
}
