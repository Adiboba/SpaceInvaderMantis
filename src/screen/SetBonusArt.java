package screen;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import engine.DrawManager;
import engine.SlashChant;
import entity.Entity;

/**
 * Drawing for the set bonuses (SCRUM-84): the chant speech box, the slash,
 * the set shield and the cooldown bars. Built only from DrawManager's boxes
 * and text, so DrawManager itself doesn't change.
 */
final class SetBonusArt {

	/** Set A (dash and shield) colour. */
	static final Color SET_A_COLOR = new Color(120, 200, 255);
	/** Set B (chant and slash) colour. */
	static final Color SET_B_COLOR = new Color(230, 40, 40);

	/** The speech box is this many times the ship's size. */
	private static final int BOX_SCALE = 2;
	/** Gap between the ship and the box, in pixels. */
	private static final int BOX_GAP = 6;
	/** Thickness of the box's black border, in pixels. */
	private static final int BORDER = 2;
	/** Largest and smallest text size tried in the box. */
	private static final float MAX_TEXT = 10f, MIN_TEXT = 6f;
	/** Pixels around the set shield. */
	private static final int SHIELD_PADDING = 8;

	private SetBonusArt() {
	}

	/**
	 * Draws the chant as a manga speech box at 2 o'clock from the ship, about
	 * twice the ship's size, with a tail pointing at the ship. If there is no
	 * room on the right, it goes to 10 o'clock instead.
	 *
	 * @param dm          Where to draw.
	 * @param ship        The chanting ship.
	 * @param line        Index of the line being chanted.
	 * @param screenWidth Screen width, to keep the box on screen.
	 */
	static void drawChantBox(final DrawManager dm, final Entity ship,
			final int line, final int screenWidth) {
		String text = SlashChant.LINES[line];
		int boxW = ship.getWidth() * BOX_SCALE;
		int boxH = ship.getHeight() * BOX_SCALE;
		float size = MAX_TEXT;
		List<String> rows = wrap(dm, text, size, boxW - 2 * (BORDER + 2));
		while (size > MIN_TEXT && (rows == null
				|| rows.size() * lineHeight(size) > boxH - 2 * (BORDER + 1))) {
			size -= 0.5f;
			rows = wrap(dm, text, size, boxW - 2 * (BORDER + 2));
		}
		if (rows == null) // a word longer than the box: just widen the box
			rows = wrap(dm, text, size, Integer.MAX_VALUE);
		for (String row : rows)
			boxW = Math.max(boxW, dm.getSizedStringWidth(row, size) + 2 * (BORDER + 3));
		boxH = Math.max(boxH, rows.size() * lineHeight(size) + 2 * (BORDER + 2));

		boolean right = ship.getPositionX() + ship.getWidth() + BOX_GAP + boxW
				< screenWidth - 2;
		int boxX = right ? ship.getPositionX() + ship.getWidth() + BOX_GAP
				: ship.getPositionX() - BOX_GAP - boxW;
		int boxY = Math.max(2, ship.getPositionY() - BOX_GAP - boxH);

		// Tail: a stepped point from the box's bottom corner to the ship's top corner.
		int tipX = right ? ship.getPositionX() + ship.getWidth() - 2
				: ship.getPositionX() + 2;
		int tipY = ship.getPositionY() - 1;
		int baseX = right ? boxX + 6 : boxX + boxW - 6;
		int baseY = boxY + boxH;
		int steps = Math.max(Math.abs(tipX - baseX), Math.abs(tipY - baseY));
		for (int pass = 0; pass < 2; pass++) // black outline first, then white over it
			for (int i = 0; i <= steps; i++) {
				int x = baseX + (tipX - baseX) * i / Math.max(1, steps);
				int y = baseY + (tipY - baseY) * i / Math.max(1, steps);
				int w = Math.max(1, 7 - 6 * i / Math.max(1, steps));
				if (pass == 0)
					dm.fillBox(x - w / 2 - 1, y - 1, w + 2, 3, Color.BLACK);
				else
					dm.fillBox(x - w / 2, y, w, 1, Color.WHITE);
			}

		// The box: black border, white inside.
		dm.fillBox(boxX, boxY, boxW, boxH, Color.BLACK);
		dm.fillBox(boxX + BORDER, boxY + BORDER, boxW - 2 * BORDER,
				boxH - 2 * BORDER, Color.WHITE);
		// Close the gap where the tail meets the box.
		int gapX = right ? boxX + 3 : boxX + boxW - 9;
		dm.fillBox(gapX, boxY + boxH - BORDER, 6, BORDER, Color.WHITE);

		int textTop = boxY + (boxH - rows.size() * lineHeight(size)) / 2;
		for (int i = 0; i < rows.size(); i++) {
			String row = rows.get(i);
			int x = boxX + (boxW - dm.getSizedStringWidth(row, size)) / 2;
			int baseline = textTop + (i + 1) * lineHeight(size) - 2;
			dm.drawSizedString(row, x, baseline, Color.BLACK, size);
		}
	}

	/**
	 * Draws the flying slash: a red crescent with a white core across its 3 columns.
	 *
	 * @param dm    Where to draw.
	 * @param chant The chant whose slash is flying.
	 */
	static void drawSlash(final DrawManager dm, final SlashChant chant) {
		int left = chant.getLeft();
		int half = SlashChant.WIDTH / 2;
		int center = left + half;
		int y = chant.getSlashY();
		for (int x = left; x < chant.getRight(); x += 2) {
			double t = (x - center) / (double) half;
			int bend = (int) (t * t * 16);
			int thick = (int) Math.round(7 * (1 - t * t)) + 2;
			dm.fillBox(x, y + bend + thick, 2, 6, new Color(120, 0, 0));
			dm.fillBox(x, y + bend, 2, thick, SET_B_COLOR);
			if (Math.abs(t) < 0.75)
				dm.fillBox(x, y + bend + 1, 2, Math.max(1, thick / 3), Color.WHITE);
		}
	}

	/** Draws the set shield: a double light-blue frame around the ship. */
	static void drawSetShield(final DrawManager dm, final Entity ship) {
		int x = ship.getPositionX() - SHIELD_PADDING;
		int y = ship.getPositionY() - SHIELD_PADDING;
		int w = ship.getWidth() + 2 * SHIELD_PADDING;
		int h = ship.getHeight() + 2 * SHIELD_PADDING;
		dm.drawBox(x, y, w, h, SET_A_COLOR);
		dm.drawBox(x + 2, y + 2, w - 4, h - 4, SET_A_COLOR.darker());
	}

	/** Draws fading streaks from where a dash started to the ship. */
	static void drawDashTrail(final DrawManager dm, final Entity ship,
			final int fromX, final int fromY, final double fade) {
		int toX = ship.getPositionX(), toY = ship.getPositionY();
		int alpha = (int) (200 * (1 - fade));
		Color c = new Color(SET_A_COLOR.getRed(), SET_A_COLOR.getGreen(),
				SET_A_COLOR.getBlue(), Math.max(0, alpha));
		for (int i = 0; i < 4; i++) {
			int x = fromX + (toX - fromX) * i / 4;
			int y = fromY + (toY - fromY) * i / 4;
			dm.fillBox(x, y + ship.getHeight() / 2 - 1, ship.getWidth(), 2, c);
			dm.fillBox(x + 4, y + 3, ship.getWidth() - 8, 1, c);
			dm.fillBox(x + 4, y + ship.getHeight() - 4, ship.getWidth() - 8, 1, c);
		}
	}

	/** Draws a thin cooldown bar under the ship, full when the bonus is ready. */
	static void drawCooldownBar(final DrawManager dm, final Entity ship,
			final double readiness, final Color color) {
		int y = ship.getPositionY() + ship.getHeight() + 4;
		int w = ship.getWidth();
		dm.fillBox(ship.getPositionX(), y, w, 2, new Color(40, 40, 40));
		dm.fillBox(ship.getPositionX(), y, (int) (w * readiness), 2,
				readiness >= 1 ? color : color.darker().darker());
	}

	private static int lineHeight(final float size) {
		return Math.round(size) + 2;
	}

	/** Splits text into rows no wider than width, or null if one word is wider. */
	private static List<String> wrap(final DrawManager dm, final String text,
			final float size, final int width) {
		List<String> rows = new ArrayList<String>();
		String row = "";
		for (String word : text.split(" ")) {
			String next = row.isEmpty() ? word : row + " " + word;
			if (dm.getSizedStringWidth(next, size) <= width) {
				row = next;
				continue;
			}
			if (row.isEmpty())
				return null;
			rows.add(row);
			row = word;
			if (dm.getSizedStringWidth(row, size) > width)
				return null;
		}
		rows.add(row);
		return rows;
	}
}
