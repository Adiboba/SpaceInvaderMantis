package screen;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import engine.Achievement;
import engine.AchievementManager;
import engine.Cooldown;
import engine.Core;
import engine.DrawManager;
import gear.GearSystem;

/**
 * Implements the achievements screen, split into pages.
 * Page 1 shows normal achievements, page 2 shows tier achievements.
 */
public class AchievementsScreen extends Screen {
    /** Size of the text in the achievements list. */
    private static final float ACHIEVEMENT_FONT_SIZE = 12f;
    /**
	 * Colour of the row the player has selected.
	 */
	private static final Color SELECTED = Color.GREEN;
	/**
	 * Colour of rows that are not selected.
	 */
	private static final Color UNSELECTED = Color.WHITE;
	/**
	 * Colour of secondary text and locked items.
	 */
	private static final Color MUTED = Color.GRAY;
	/**
	 * Colour of an unlocked achievement's icon.
	 */
	private static final Color UNLOCKED = Color.YELLOW;
	/**
	 * Colour of a locked achievement's icon.
	 */
	private static final Color LOCKED = Color.DARK_GRAY;
	/**
	 * Vertical position of the page label.
	 */
	private static final int PAGE_LABEL_Y = 150;
	/**
	 * Vertical position of the first row.
	 */
	private static final int FIRST_ROW_Y = 190;
	/**
	 * Vertical distance between rows.
	 */
	private static final int ROW_SPACING = 82;
	/**
	 * Horizontal position of the trophy icon.
	 */
	private static final int TROPHY_X = 38;
	/**
	 * Horizontal position of the name and description.
	 */
	private static final int TEXT_X = 92;
	/**
	 * Horizontal position of the status area.
	 */
	private static final int STATUS_X = 390;
	/**
	 * Time between selection moves, in milliseconds.
	 */
	private static final int SELECTION_INTERVAL = 200;
	/**
	 * Name of each page, in page order.
	 */
	private static final String[] PAGE_NAMES = {"Normal", "Tier"};

	/**
	 * Scroll function
	 */
	private int scrollOffset;
	/**
	 * Achievements on each page, in page order.
	 */
	private List<List<Achievement>> pages;
	/**
	 * Index of the page currently shown.
	 */
	private int currentPage;
	/**
	 * Enemies defeated across all games.
	 */
	private int totalKills;
	/**
	 * Index of the selected row on the current page.
	 */
	private int selected;
	/**
	 * Stops the selection moving on every frame.
	 */
	private Cooldown selectionCooldown;
	private boolean mouseWasDown;

	/**
	 * Constructor, establishes the properties of the screen.
	 *
	 * @param width  Screen width.
	 * @param height Screen height.
	 * @param fps    Frames per second.
	 */
	public AchievementsScreen(final int width, final int height,
							  final int fps) {
		super(width, height, fps);
		// Return to the main menu when this screen closes.
		this.returnCode = 1;
		AchievementManager manager = Core.getAchievementManager();
		manager.recordGearCollection(GearSystem.getInstance().getOwnedGearIds());
		this.pages = new ArrayList<List<Achievement>>();
		this.pages.add(manager.getNormalAchievements());
		this.pages.add(manager.getTierAchievements());
		this.totalKills = manager.getTotalEnemiesKilled();
		this.currentPage = 0;
		this.selected = 0;
		this.scrollOffset = 0;
		this.selectionCooldown = Core.getCooldown(SELECTION_INTERVAL);
		this.selectionCooldown.reset();
	}

	/**
	 * Starts the screen.
	 *
	 * @return Next screen code.
	 */
	@Override
	public final int run() {
		super.run();
		return this.returnCode;
	}

	/**
	 * Draws the screen and checks for keyboard input.
	 */
	@Override
	protected final void update() {
		super.update();
		draw();
		if (this.inputDelay.checkFinished()
				&& this.selectionCooldown.checkFinished()) {
			if (this.inputManager.isKeyDown(KeyEvent.VK_UP)
					|| this.inputManager.isKeyDown(KeyEvent.VK_W)) {
				if (this.selected > 0) {
					this.selected--;
					this.selectionCooldown.reset();
				}
			}
			if (this.inputManager.isKeyDown(KeyEvent.VK_DOWN)
					|| this.inputManager.isKeyDown(KeyEvent.VK_S)) {
				if (this.selected
						< this.pages.get(this.currentPage).size() - 1) {
					this.selected++;
					this.selectionCooldown.reset();
				}
			}
			if (this.inputManager.isKeyDown(KeyEvent.VK_LEFT)
					|| this.inputManager.isKeyDown(KeyEvent.VK_A)) {
				if (this.currentPage > 0) {
					this.currentPage--;
					this.selected = 0;
					this.scrollOffset = 0;
					this.selectionCooldown.reset();
				}
			}
			if (this.inputManager.isKeyDown(KeyEvent.VK_RIGHT)
					|| this.inputManager.isKeyDown(KeyEvent.VK_D)) {
				if (this.currentPage < this.pages.size() - 1) {
					this.currentPage++;
					this.selected = 0;
					this.scrollOffset = 0;
					this.selectionCooldown.reset();
				}
			}
			int visibleRows = getVisibleRows();

			if (this.selected < this.scrollOffset) {
				this.scrollOffset = this.selected;
			} else if (this.selected >= this.scrollOffset + visibleRows) {
				this.scrollOffset = this.selected - visibleRows + 1;
			}
		}
		boolean mouseDown = this.inputManager.isMousePressed();
		if (mouseDown) {
			int mouseX = this.inputManager.getMouseX();
			int mouseY = this.inputManager.getMouseY();
			java.awt.Rectangle track = scrollbarArea();
			if (track.contains(mouseX, mouseY)) {
				int maxScroll = Math.max(0,
						this.pages.get(this.currentPage).size() - getVisibleRows());
				float ratio = (float) (mouseY - track.y) / Math.max(1, track.height);
				this.scrollOffset = Math.max(0, Math.min(maxScroll,
						Math.round(ratio * maxScroll)));
				this.selected = Math.min(this.pages.get(this.currentPage).size() - 1,
						this.scrollOffset);
			}
		}
		this.mouseWasDown = mouseDown;
		if (this.inputManager.isKeyDown(KeyEvent.VK_ESCAPE)
				&& this.inputDelay.checkFinished()) {
			this.isRunning = false;
		}
	}

	/**
	 * @return Number of rows shown on the current page, at most
	 * {@link AchievementManager#ACHIEVEMENTS_PER_PAGE}.
	 */
	private int getVisibleRows() {
		int available = getHeight() - FIRST_ROW_Y - 105;
		// Keep four rows visible so both Normal and Tier pages have room
		// to scroll, including the current five-item Normal page.
		return Math.max(1, Math.min(4, available / ROW_SPACING + 1));
	}

	private int getRowCount() {
		int remaining = this.pages.get(this.currentPage).size() - this.scrollOffset;
		return Math.min(remaining, getVisibleRows());
	}

	/** Track for the achievement-list scrollbar. */
	private java.awt.Rectangle scrollbarArea() {
		return new java.awt.Rectangle(getWidth() - 16, FIRST_ROW_Y,
				7, getHeight() - FIRST_ROW_Y - 112);
	}

	/** Draws a proportional scrollbar thumb when the page overflows. */
	private void drawScrollbar() {
		int total = this.pages.get(this.currentPage).size();
		int visible = getVisibleRows();
		if (total <= visible) return;
		java.awt.Rectangle track = scrollbarArea();
		this.drawManager.fillBox(track.x, track.y, track.width, track.height,
				new Color(35, 35, 35));
		int thumbHeight = Math.max(24, track.height * visible / total);
		int maxScroll = total - visible;
		int thumbY = track.y + (track.height - thumbHeight) * this.scrollOffset
				/ Math.max(1, maxScroll);
		this.drawManager.fillBox(track.x, thumbY, track.width, thumbHeight, SELECTED);
	}

	/**
	 * Draws the title, the page label, the current page's rows, and the
	 * key hints.
	 */
	private void draw() {
		this.drawManager.initDrawing(this);
		this.drawManager.drawScreenTitle(
				this, MenuItem.ACHIEVEMENTS.getTitle());

		String pageLabel = "< " + PAGE_NAMES[this.currentPage] + "  "
				+ (this.currentPage + 1) + "/" + this.pages.size() + " >";
		this.drawManager.drawMenuRow(this, pageLabel, PAGE_LABEL_Y, false);

		List<Achievement> page = this.pages.get(this.currentPage);
		if (page.isEmpty()) {
			this.drawManager.drawRegularString("No achievements yet.",
					TEXT_X, FIRST_ROW_Y + 24, MUTED);
		} else {
			for (int i = 0; i < getRowCount(); i++) {
				int achievementIndex = this.scrollOffset + i;

				drawAchievement(
						page.get(achievementIndex),
						FIRST_ROW_Y + i * ROW_SPACING,
						achievementIndex == this.selected);
			}

		}
		drawScrollbar();

		this.drawManager.drawKeyHints(this,
				"left right page, up down move, esc back");
		this.drawManager.completeDrawing(this);
	}

	/**
	 * Draws a single achievement row.
	 *
	 * @param achievement Achievement to draw.
	 * @param positionY   Vertical position of the row's top edge.
	 * @param isSelected  Whether this row is currently highlighted.
	 */
	private void drawAchievement(final Achievement achievement,
								 final int positionY, final boolean isSelected) {

		Color trophyColor = achievement.isUnlocked()
				? achievement.getIconColor() : LOCKED;

		if (achievement.getSpriteType() == DrawManager.SpriteType.FleetMaster) {
			trophyColor = achievement.isUnlocked()
					? Color.WHITE : Color.GRAY;
		}

		Color nameColor = isSelected ? SELECTED : UNSELECTED;

		DrawManager.SpriteType icon = achievement.getSpriteType();

		if (icon == null)
			icon = DrawManager.SpriteType.FirstFlight;

		AchievementManager manager = Core.getAchievementManager();

		if (icon == DrawManager.SpriteType.FleetMaster) {
			this.drawManager.drawSmallSprite(
					icon, TROPHY_X, positionY, trophyColor);
		} else if (icon == DrawManager.SpriteType.CloverOutline) {
			this.drawManager.drawCloverSprite(TROPHY_X, positionY, trophyColor,
					achievement.getFillColor(), achievement.isUnlocked());
		} else {
			this.drawManager.drawSprite(
					icon, TROPHY_X, positionY, trophyColor);
		}

        this.drawManager.drawMediumString(
                achievement.getName(),
                TEXT_X, positionY + 12, nameColor);

		this.drawManager.drawSmallString(
				manager.getRequirementText(achievement),
				TEXT_X, positionY + 42, MUTED);

        String status = manager.getProgressText(achievement);
        this.drawManager.drawMediumString(
                status,
                getWidth() - 30 - this.drawManager.getMediumStringWidth(status),
                positionY + 8,
                achievement.isUnlocked() ? SELECTED : MUTED);
	}
}