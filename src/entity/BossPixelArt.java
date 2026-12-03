package entity;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

/**
 * Shared toolkit for code-drawn boss pixel art (SCRUM-117), taken out of
 * the level 25 Grinmaw art so every boss is drawn the same way. A subclass
 * paints one frame onto {@link #img}: parts are shapes in "design space"
 * (shifted right by offsetX on the canvas, mirrored around centreX), each
 * shaded from its own mask with {@link #bevel}, and {@link #outline} puts a
 * dark edge around the finished sprite.
 */
abstract class BossPixelArt {

	/** Canvas size, in art pixels. */
	protected final int width;
	protected final int height;
	/** Design x of the centre line that mirrored parts flip around. */
	protected final int centreX;
	/** Design space is shifted this far right on the canvas. */
	protected final int offsetX;
	/** The frame being painted, transparent until parts are drawn. */
	protected final BufferedImage img;

	/**
	 * Starts an empty frame.
	 *
	 * @param width
	 *            Canvas width, in art pixels.
	 * @param height
	 *            Canvas height, in art pixels.
	 * @param centreX
	 *            Design x of the mirror line.
	 * @param offsetX
	 *            Shift from design space to the canvas.
	 */
	protected BossPixelArt(final int width, final int height,
			final int centreX, final int offsetX) {
		this.width = width;
		this.height = height;
		this.centreX = centreX;
		this.offsetX = offsetX;
		this.img = new BufferedImage(width, height,
				BufferedImage.TYPE_INT_ARGB);
	}

	/** @return Colour from a 0xRRGGBB value. */
	protected static Color c(final int rgb) {
		return new Color(rgb);
	}

	/** @return Polygon from x, y pairs. */
	protected static Polygon poly(final int... xy) {
		Polygon p = new Polygon();
		for (int i = 0; i < xy.length; i += 2)
			p.addPoint(xy[i], xy[i + 1]);
		return p;
	}

	/** @return Ellipse inside the given box. */
	protected static Shape oval(final double x, final double y,
			final double w, final double h) {
		return new Ellipse2D.Double(x, y, w, h);
	}

	// ---------------------------------------------------------------- pixels

	/** Sets a design-space pixel. */
	protected final void px(final int x, final int y, final Color col) {
		put(x + this.offsetX, y, col);
	}

	/** Sets a canvas pixel; pixels off the canvas are ignored. */
	protected final void put(final int x, final int y, final Color col) {
		if (x >= 0 && y >= 0 && x < this.width && y < this.height)
			this.img.setRGB(x, y, col.getRGB());
	}

	/** Sets a design-space pixel and its mirror image. */
	protected final void pxM(final int x, final int y, final Color col) {
		px(x, y, col);
		px(2 * this.centreX - 1 - x, y, col);
	}

	/** @return x mirrored to the right half when right is true. */
	protected final int xs(final boolean right, final int x) {
		return right ? 2 * this.centreX - 1 - x : x;
	}

	/** @return Polygon mirrored around the centre line. */
	protected final Polygon mirror(final Polygon p) {
		Polygon m = new Polygon();
		for (int i = 0; i < p.npoints; i++)
			m.addPoint(2 * this.centreX - p.xpoints[i], p.ypoints[i]);
		return m;
	}

	// ----------------------------------------------------------------- masks

	/** @return Pixel mask of a design-space shape, in canvas space. */
	protected final boolean[][] mask(final Shape s) {
		BufferedImage m = new BufferedImage(this.width, this.height,
				BufferedImage.TYPE_BYTE_BINARY);
		Graphics2D g = m.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setColor(Color.WHITE);
		g.translate(this.offsetX, 0);
		g.fill(s);
		g.dispose();
		boolean[][] r = new boolean[this.width][this.height];
		for (int x = 0; x < this.width; x++)
			for (int y = 0; y < this.height; y++)
				r[x][y] = (m.getRGB(x, y) & 0xffffff) != 0;
		return r;
	}

	/** @return True if (x, y) is inside the mask. */
	protected final boolean in(final boolean[][] m, final int x,
			final int y) {
		return x >= 0 && y >= 0 && x < this.width && y < this.height
				&& m[x][y];
	}

	// ----------------------------------------------------------------- parts

	/** Fills a shape with one colour. */
	protected final void flat(final Shape s, final Color col) {
		boolean[][] m = mask(s);
		for (int x = 0; x < this.width; x++)
			for (int y = 0; y < this.height; y++)
				if (m[x][y])
					put(x, y, col);
	}

	/** Fills a polygon and its mirror image with one colour. */
	protected final void flatM(final Polygon p, final Color col) {
		flat(p, col);
		flat(mirror(p), col);
	}

	/**
	 * Bevel shading from the part's own mask, lit from the upper left: top
	 * edge brightest, next row light, bottom two rows dark, left edge light,
	 * right edge dark, the rest the base tone.
	 *
	 * @param s
	 *            Part shape, in design space.
	 * @param pal
	 *            Palette from dark to light.
	 * @param base
	 *            Index of the part's base tone in the palette.
	 */
	protected final void bevel(final Shape s, final Color[] pal,
			final int base) {
		boolean[][] m = mask(s);
		Color dark = pal[Math.max(0, base - 1)];
		Color mid = pal[base];
		Color light = pal[Math.min(pal.length - 1, base + 1)];
		Color hi = pal[Math.min(pal.length - 1, base + 2)];
		for (int x = 0; x < this.width; x++)
			for (int y = 0; y < this.height; y++) {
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

	/** Bevels a polygon and its mirror image. */
	protected final void bevelM(final Polygon p, final Color[] pal,
			final int base) {
		bevel(p, pal, base);
		bevel(mirror(p), pal, base);
	}

	/** Draws a design-space line. */
	protected final void line(final int x0, final int y0, final int x1,
			final int y1, final Color col) {
		int n = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
		for (int i = 0; i <= n; i++)
			px(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, col);
	}

	/** Draws a design-space line and its mirror image. */
	protected final void lineM(final int x0, final int y0, final int x1,
			final int y1, final Color col) {
		line(x0, y0, x1, y1, col);
		line(xs(true, x0), y0, xs(true, x1), y1, col);
	}

	/**
	 * Puts a 1-pixel outline around everything painted so far.
	 *
	 * @param col
	 *            Outline colour.
	 */
	protected final void outline(final Color col) {
		boolean[][] solid = new boolean[this.width][this.height];
		for (int x = 0; x < this.width; x++)
			for (int y = 0; y < this.height; y++)
				solid[x][y] = (this.img.getRGB(x, y) >>> 24) != 0;
		for (int x = 0; x < this.width; x++)
			for (int y = 0; y < this.height; y++)
				if (!solid[x][y] && (in(solid, x - 1, y)
						|| in(solid, x + 1, y) || in(solid, x, y - 1)
						|| in(solid, x, y + 1)))
					this.img.setRGB(x, y, col.getRGB());
	}
}
