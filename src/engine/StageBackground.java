package engine;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

import entity.Boss;

/**
 * Gameplay background (SCRUM-119): one look per 5-level sector, with
 * scrolling stars on top. Sector 1 is a blue nebula, 2 an asteroid belt,
 * 3 a hive nebula, 4 a red eclipse and 5 a metal gate. During a boss
 * fight red edges pulse, and they grow stronger and the sky darkens once
 * the boss is below half HP. Each sector's backdrop is drawn once and
 * cached, so a frame costs one drawImage plus the stars.
 */
public final class StageBackground {

	/** Levels per sector. */
	public static final int SECTOR_LEVELS = 5;
	/** Number of sectors; later levels reuse the last one. */
	public static final int SECTORS = 5;

	/** What the boss fight adds on top of the sky. */
	public enum Mood {
		/** No boss, or the boss is dead. */
		CALM,
		/** Boss alive: red edges pulse. */
		BOSS,
		/** Boss below half HP: darker sky, stronger pulse. */
		ENRAGED
	}

	/** Stars on screen. */
	private static final int STAR_COUNT = 60;
	/** Pixels per frame for the far, middle and near star layers. */
	private static final float[] LAYER_SPEED = { 0.3f, 0.6f, 1.1f };
	/** Brightness of the far, middle and near star layers. */
	private static final float[] LAYER_BRIGHTNESS = { 0.35f, 0.6f, 0.9f };
	/** Time for one red pulse during a boss fight, in milliseconds. */
	private static final double PULSE_SPEED = 400.0;
	/** Darkening laid over the sky once the boss is below half HP. */
	private static final Color ENRAGED_SHADE = new Color(0, 0, 0, 80);

	/** Top and bottom sky colour of each sector. */
	private static final Color[][] SKY = {
			{ new Color(8, 14, 40), new Color(2, 4, 14) },
			{ new Color(24, 16, 12), new Color(6, 5, 8) },
			{ new Color(8, 22, 14), new Color(6, 4, 14) },
			{ new Color(36, 6, 10), new Color(6, 2, 4) },
			{ new Color(16, 18, 26), new Color(4, 5, 8) } };
	/** Star tint of each sector. */
	private static final Color[] STAR_TINT = { new Color(200, 220, 255),
			new Color(255, 226, 196), new Color(210, 255, 210),
			new Color(255, 200, 190), new Color(220, 228, 240) };

	/** Cached backdrop per sector. */
	private static final BufferedImage[] BACKDROPS = new BufferedImage[SECTORS];
	/** Cached red edge glow for boss fights. */
	private static BufferedImage bossGlow;

	private final int width;
	private final int height;
	private final int sector;
	private final Color[] starColors = new Color[LAYER_SPEED.length];
	private final int[] starX = new int[STAR_COUNT];
	private final float[] starY = new float[STAR_COUNT];
	private final int[] starLayer = new int[STAR_COUNT];

	/**
	 * Sets up the background of a level.
	 *
	 * @param level
	 *            Level number, starting at 1.
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 */
	public StageBackground(final int level, final int width,
			final int height) {
		this.width = width;
		this.height = height;
		this.sector = sectorOf(level);
		Color tint = STAR_TINT[this.sector];
		for (int i = 0; i < LAYER_SPEED.length; i++)
			this.starColors[i] = scale(tint, LAYER_BRIGHTNESS[i]);
		Random random = new Random(level);
		for (int i = 0; i < STAR_COUNT; i++) {
			this.starX[i] = random.nextInt(width);
			this.starY[i] = random.nextInt(height);
			this.starLayer[i] = random.nextInt(LAYER_SPEED.length);
		}
	}

	/**
	 * @param level
	 *            Level number, starting at 1.
	 * @return Sector of the level, from 0 to SECTORS - 1.
	 */
	public static int sectorOf(final int level) {
		int sector = (Math.max(1, level) - 1) / SECTOR_LEVELS;
		return Math.min(sector, SECTORS - 1);
	}

	/**
	 * @param boss
	 *            Boss of the level, or null.
	 * @return What the boss fight adds to the background.
	 */
	public static Mood moodOf(final Boss boss) {
		if (boss == null || boss.isDestroyed() || boss.getHp() <= 0)
			return Mood.CALM;
		return boss.getHp() * 2 <= boss.getMaxHp() ? Mood.ENRAGED : Mood.BOSS;
	}

	/** @return Sector of this background, from 0 to SECTORS - 1. */
	public int getSector() {
		return this.sector;
	}

	/**
	 * @param i
	 *            Star index.
	 * @return Vertical position of the star.
	 */
	public int getStarY(final int i) {
		return (int) this.starY[i];
	}

	/** Moves the stars down, wrapping to the top. */
	public void update() {
		for (int i = 0; i < STAR_COUNT; i++) {
			this.starY[i] += LAYER_SPEED[this.starLayer[i]];
			if (this.starY[i] >= this.height)
				this.starY[i] -= this.height;
		}
	}

	/**
	 * Draws the sky, the stars and the boss fight glow.
	 *
	 * @param g
	 *            Graphics to draw on.
	 * @param mood
	 *            What the boss fight adds.
	 * @param now
	 *            Current time in milliseconds, for the pulse.
	 */
	public void draw(final Graphics g, final Mood mood, final long now) {
		g.drawImage(backdrop(this.sector, this.width, this.height), 0, 0,
				null);
		if (mood == Mood.ENRAGED) {
			g.setColor(ENRAGED_SHADE);
			g.fillRect(0, 0, this.width, this.height);
		}
		for (int i = 0; i < STAR_COUNT; i++) {
			int layer = this.starLayer[i];
			g.setColor(this.starColors[layer]);
			int size = layer == LAYER_SPEED.length - 1 ? 2 : 1;
			g.fillRect(this.starX[i], (int) this.starY[i], size, size);
		}
		if (mood != Mood.CALM)
			drawBossGlow((Graphics2D) g, mood, now);
	}

	/** Red edges that pulse while a boss is alive. */
	private void drawBossGlow(final Graphics2D g, final Mood mood,
			final long now) {
		double pulse = (Math.sin(now / PULSE_SPEED) + 1) / 2;
		float alpha = (float) (mood == Mood.ENRAGED ? 0.45 + 0.35 * pulse
				: 0.2 + 0.2 * pulse);
		Composite old = g.getComposite();
		g.setComposite(AlphaComposite.SrcOver.derive(alpha));
		g.drawImage(glow(this.width, this.height), 0, 0, null);
		g.setComposite(old);
	}

	/**
	 * Returns the cached backdrop of a sector, drawing it the first time.
	 *
	 * @param sector
	 *            Sector, from 0 to SECTORS - 1.
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @return Backdrop image of width x height.
	 */
	static synchronized BufferedImage backdrop(final int sector,
			final int width, final int height) {
		BufferedImage img = BACKDROPS[sector];
		if (img == null || img.getWidth() != width
				|| img.getHeight() != height) {
			img = paintBackdrop(sector, width, height);
			BACKDROPS[sector] = img;
		}
		return img;
	}

	/** Paints one sector's backdrop. */
	private static BufferedImage paintBackdrop(final int sector,
			final int w, final int h) {
		BufferedImage img = new BufferedImage(w, h,
				BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		g.setPaint(new GradientPaint(0, 0, SKY[sector][0], 0, h,
				SKY[sector][1]));
		g.fillRect(0, 0, w, h);
		Random random = new Random(sector);
		switch (sector) {
		case 0: // Blue nebula
			cloud(g, w * 0.25f, h * 0.3f, w * 0.5f, new Color(40, 80, 200, 70));
			cloud(g, w * 0.75f, h * 0.55f, w * 0.45f, new Color(120, 60, 200, 55));
			cloud(g, w * 0.4f, h * 0.8f, w * 0.35f, new Color(30, 160, 200, 40));
			break;
		case 1: // Asteroid belt
			planet(g, -w * 0.15f, h * 0.72f, w * 0.45f,
					new Color(84, 54, 34), new Color(30, 18, 14));
			for (int i = 0; i < 70; i++) {
				float t = random.nextFloat();
				int x = (int) (t * w);
				int y = (int) (h * 0.15f + t * h * 0.35f
						+ random.nextGaussian() * 30);
				int size = 2 + random.nextInt(5);
				g.setColor(new Color(90 + random.nextInt(40), 70, 56, 120));
				g.fillOval(x, y, size + 1, size);
			}
			break;
		case 2: // Hive nebula
			cloud(g, w * 0.3f, h * 0.35f, w * 0.5f, new Color(50, 180, 80, 55));
			cloud(g, w * 0.7f, h * 0.7f, w * 0.5f, new Color(140, 50, 170, 55));
			g.setColor(new Color(120, 255, 140, 16));
			int r = 18;
			for (int row = 0; row * r * 1.5 < h + r; row++)
				for (int col = 0; col * r * 1.75 < w + r; col++)
					hexagon(g, (int) (col * r * 1.75 + (row % 2) * r * 0.87),
							(int) (row * r * 1.5), r);
			break;
		case 3: // Red eclipse
			cloud(g, w * 0.72f, h * 0.2f, w * 0.6f, new Color(255, 90, 30, 90));
			g.setColor(new Color(255, 140, 70, 120));
			g.setStroke(new BasicStroke(3f));
			int sun = (int) (w * 0.26f);
			g.drawOval((int) (w * 0.72f) - sun / 2, (int) (h * 0.2f) - sun / 2,
					sun, sun);
			g.setColor(new Color(8, 2, 4));
			g.fillOval((int) (w * 0.72f) - sun / 2 + 6,
					(int) (h * 0.2f) - sun / 2 + 4, sun - 4, sun - 4);
			break;
		default: // Metal gate
			g.setColor(new Color(60, 70, 90, 40));
			for (int y = 40; y < h; y += 48)
				g.drawLine(0, y, w, y);
			int ring = (int) (w * 0.8f);
			int cx = w / 2;
			int cy = (int) (h * 0.32f);
			g.setStroke(new BasicStroke(14f));
			g.setColor(new Color(70, 80, 100, 80));
			g.drawOval(cx - ring / 2, cy - ring / 2, ring, ring);
			g.setStroke(new BasicStroke(4f));
			g.setColor(new Color(120, 200, 255, 60));
			for (int i = 0; i < 12; i++) {
				double a = Math.PI * 2 * i / 12;
				int x = cx + (int) (Math.cos(a) * ring / 2);
				int y = cy + (int) (Math.sin(a) * ring / 2);
				g.fillRect(x - 4, y - 4, 8, 8);
			}
			cloud(g, cx, cy, ring * 0.45f, new Color(80, 160, 255, 35));
			break;
		}
		// Faint fixed dust behind the moving stars.
		for (int i = 0; i < 120; i++) {
			g.setColor(scale(STAR_TINT[sector], 0.15f + random.nextFloat() * 0.15f));
			g.fillRect(random.nextInt(w), random.nextInt(h), 1, 1);
		}
		g.dispose();
		return img;
	}

	/** Soft round cloud that fades out to its edge. */
	private static void cloud(final Graphics2D g, final float x,
			final float y, final float radius, final Color color) {
		Color clear = new Color(color.getRed(), color.getGreen(),
				color.getBlue(), 0);
		g.setPaint(new RadialGradientPaint(x, y, radius,
				new float[] { 0f, 1f }, new Color[] { color, clear }));
		g.fillRect((int) (x - radius), (int) (y - radius),
				(int) (radius * 2), (int) (radius * 2));
	}

	/** Planet lit from the top right. */
	private static void planet(final Graphics2D g, final float x,
			final float y, final float radius, final Color lit,
			final Color shadow) {
		g.setPaint(new RadialGradientPaint(x + radius * 0.4f,
				y - radius * 0.4f, radius * 1.6f, new float[] { 0f, 1f },
				new Color[] { lit, shadow }));
		g.fillOval((int) (x - radius), (int) (y - radius),
				(int) (radius * 2), (int) (radius * 2));
	}

	/** Outline of a hexagon with the given centre and radius. */
	private static void hexagon(final Graphics2D g, final int x,
			final int y, final int r) {
		int[] xs = new int[6];
		int[] ys = new int[6];
		for (int i = 0; i < 6; i++) {
			double a = Math.PI / 3 * i + Math.PI / 6;
			xs[i] = x + (int) Math.round(Math.cos(a) * r);
			ys[i] = y + (int) Math.round(Math.sin(a) * r);
		}
		g.drawPolygon(xs, ys, 6);
	}

	/** Cached red glow along the screen edges. */
	private static synchronized BufferedImage glow(final int w,
			final int h) {
		if (bossGlow == null || bossGlow.getWidth() != w
				|| bossGlow.getHeight() != h) {
			bossGlow = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = bossGlow.createGraphics();
			float radius = (float) Math.hypot(w, h) / 2;
			g.setPaint(new RadialGradientPaint(w / 2f, h / 2f, radius,
					new float[] { 0f, 0.6f, 1f },
					new Color[] { new Color(255, 0, 0, 0),
							new Color(255, 20, 20, 0),
							new Color(255, 30, 30, 150) }));
			g.fillRect(0, 0, w, h);
			g.dispose();
		}
		return bossGlow;
	}

	/** A colour with its brightness scaled. */
	private static Color scale(final Color c, final float f) {
		return new Color(Math.round(c.getRed() * f),
				Math.round(c.getGreen() * f), Math.round(c.getBlue() * f));
	}
}
