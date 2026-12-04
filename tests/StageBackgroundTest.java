import java.awt.image.BufferedImage;

import engine.DrawManager.SpriteType;
import engine.StageBackground;
import engine.StageBackground.Mood;
import entity.MidBoss;

/** Standalone checks for SCRUM-119: stage backgrounds per sector. */
public final class StageBackgroundTest {
	private static final int WIDTH = 540;
	private static final int HEIGHT = 720;
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	/** Background of a level drawn once with a mood. */
	private static BufferedImage render(int level, Mood mood) {
		BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		new StageBackground(level, WIDTH, HEIGHT).draw(img.getGraphics(), mood, 0);
		return img;
	}

	/** Average brightness of an image, 0 to 255. */
	private static double brightness(BufferedImage img) {
		long sum = 0;
		for (int y = 0; y < img.getHeight(); y += 4)
			for (int x = 0; x < img.getWidth(); x += 4) {
				int rgb = img.getRGB(x, y);
				sum += ((rgb >> 16) & 255) + ((rgb >> 8) & 255) + (rgb & 255);
			}
		return sum / 3.0 / ((img.getHeight() / 4) * (img.getWidth() / 4));
	}

	/** Average red minus blue in a box, to tell a red glow apart. */
	private static double redness(BufferedImage img, int x0, int y0, int w, int h) {
		long sum = 0;
		for (int y = y0; y < y0 + h; y += 2)
			for (int x = x0; x < x0 + w; x += 2) {
				int rgb = img.getRGB(x, y);
				sum += ((rgb >> 16) & 255) - (rgb & 255);
			}
		return sum / (double) ((h / 2) * (w / 2));
	}

	/** Redness of the whole screen. */
	private static double redness(BufferedImage img) {
		return redness(img, 0, 0, img.getWidth(), img.getHeight());
	}

	/** Redness of the bottom left corner, where the boss glow is strongest. */
	private static double cornerRedness(BufferedImage img) {
		return redness(img, 0, img.getHeight() - 60, 60, 60);
	}

	public static void main(String[] args) {
		// 1. One sector per 5 levels; later levels keep the last sector.
		check(StageBackground.sectorOf(1) == 0 && StageBackground.sectorOf(5) == 0, "levels 1-5 are sector 1");
		check(StageBackground.sectorOf(6) == 1 && StageBackground.sectorOf(10) == 1, "levels 6-10 are sector 2");
		check(StageBackground.sectorOf(16) == 3, "level 16 is sector 4");
		check(StageBackground.sectorOf(25) == 4 && StageBackground.sectorOf(30) == 4, "level 25 and later are sector 5");
		check(StageBackground.sectorOf(0) == 0, "a bad level number falls back to sector 1");

		// 2. Each sector looks different, and all stay dark so the game is readable.
		BufferedImage[] skies = new BufferedImage[StageBackground.SECTORS];
		for (int s = 0; s < skies.length; s++) {
			skies[s] = render(s * StageBackground.SECTOR_LEVELS + 1, Mood.CALM);
			check(brightness(skies[s]) < 40, "sector " + (s + 1) + " is too bright to play on");
		}
		for (int a = 0; a < skies.length; a++)
			for (int b = a + 1; b < skies.length; b++)
				check(Math.abs(brightness(skies[a]) - brightness(skies[b])) > 0.2
						|| Math.abs(redness(skies[a]) - redness(skies[b])) > 0.2,
						"sectors " + (a + 1) + " and " + (b + 1) + " look the same");

		// 3. Boss fight: red edges; below half HP the sky turns darker and redder.
		BufferedImage calm = render(20, Mood.CALM);
		BufferedImage boss = render(20, Mood.BOSS);
		BufferedImage enraged = render(20, Mood.ENRAGED);
		check(cornerRedness(boss) > cornerRedness(calm), "a boss fight adds a red glow");
		check(cornerRedness(enraged) > cornerRedness(boss), "the glow is stronger below half HP");
		int middle = enraged.getRGB(WIDTH / 2, HEIGHT / 2) & 0xFF0000;
		check(middle < (calm.getRGB(WIDTH / 2, HEIGHT / 2) & 0xFF0000)
				|| middle == 0, "the sky darkens below half HP");
		check(boss.getRGB(WIDTH / 2, HEIGHT / 2) == calm.getRGB(WIDTH / 2, HEIGHT / 2),
				"the glow stays on the edges, the middle is untouched");

		// 4. Mood follows the boss: none, alive, dead.
		check(StageBackground.moodOf(null) == Mood.CALM, "no boss means a calm sky");
		MidBoss warden = new MidBoss(100, 60, SpriteType.MidBoss1);
		check(StageBackground.moodOf(warden) == Mood.BOSS, "a full HP boss pulses");
		warden.destroy();
		check(StageBackground.moodOf(warden) == Mood.CALM, "a dead boss calms the sky");

		// 5. Stars scroll down and wrap inside the screen.
		StageBackground background = new StageBackground(3, WIDTH, HEIGHT);
		int before = background.getStarY(0);
		for (int i = 0; i < 10; i++)
			background.update();
		check(background.getStarY(0) != before, "stars move down");
		for (int i = 0; i < 2000; i++)
			background.update();
		check(background.getStarY(0) >= 0 && background.getStarY(0) < HEIGHT, "stars wrap inside the screen");

		System.out.println("StageBackgroundTest: " + checks + " checks passed");
	}
}
