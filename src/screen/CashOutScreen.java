package screen;

import java.awt.event.KeyEvent;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import cardsystem.CardAPI;
import cardsystem.CardUI;

import engine.Core;
import engine.DiamondManager;
import engine.GameState;

/**
 * Shown right after a level is cleared, when there is a next level to play
 * and diamonds are riding on the decision. This is the "push your luck"
 * choice that keeps diamonds from being handed out for free: the player
 * either banks the diamonds earned so far and ends the run, or risks them
 * all by continuing for a bigger payout on the next level.
 *
 * Opened directly by Core between levels, not from the main menu, so it
 * needs no MenuItem entry.
 *
 * @author GoG - Currency System
 */
public class CashOutScreen extends Screen {

	/** Milliseconds before the screen accepts a choice. */
	private static final int CHOICE_DELAY = 500;

	/** Level that was just cleared. */
	private final int clearedLevel;
	/** Level the player would move to if they choose to continue. */
	private final int nextLevel;
	/** Diamonds earned so far this run, still unbanked. */
	private final int pendingDiamonds;
	/** True once the player has chosen to cash out. */
	private boolean cashedOut;
	/** True when the player requested the Card System screen. */
	private boolean openedCards;
	/** Card artwork renderer used for the always-visible loadout preview. */
	private final CardUI cardUI;
	/** Mouse edge state for the visible Cards button. */
	private boolean mouseWasDown;
	private Rectangle cardsButtonBounds;
	/** True once SPACE and ESC have both been released since the screen
	 * opened, so a key still held from the level (e.g. SPACE for shooting)
	 * can't make the decision by accident. */
	private boolean keysReleased;

	/**
	 * Constructor, establishes the properties of the screen.
	 *
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second, frame rate at which the game is run.
	 * @param gameState
	 *            Game state going into the next level: its level is the
	 *            level about to be played if the player continues, and its
	 *            pending diamonds are what is at stake.
	 */
	public CashOutScreen(final int width, final int height, final int fps,
			final GameState gameState) {
		super(width, height, fps);

		this.nextLevel = gameState.getLevel();
		this.clearedLevel = this.nextLevel - 1;
		this.pendingDiamonds = gameState.getPendingDiamonds();
		this.cashedOut = false;
		this.openedCards = false;
		this.cardUI = new CardUI();
		this.cardUI.loadAssets(new java.io.File("src/cardsystem"));
		this.mouseWasDown = inputManager.isMousePressed();
		this.keysReleased = false;
		this.inputDelay = Core.getCooldown(CHOICE_DELAY);
		this.inputDelay.reset();
	}

	/**
	 * Starts the action.
	 *
	 * @return Next screen code (unused: Core opens this screen directly).
	 */
	public final int run() {
		super.run();
		return this.returnCode;
	}

	/**
	 * Updates the elements on screen and checks for events.
	 */
	protected final void update() {
		super.update();
		draw();

		boolean spaceDown = inputManager.isKeyDown(KeyEvent.VK_SPACE);
		boolean escapeDown = inputManager.isKeyDown(KeyEvent.VK_ESCAPE);
		boolean cardsDown = inputManager.isKeyDown(KeyEvent.VK_C);

		if (!this.keysReleased) {
			this.keysReleased = !spaceDown && !escapeDown && !cardsDown;
			return;
		}
		if (!this.inputDelay.checkFinished())
			return;

		if (escapeDown) {
			// Bank what's been earned so far, then end the run.
			DiamondManager.getInstance().addDiamonds(this.pendingDiamonds);
			this.cashedOut = true;
			this.isRunning = false;
			this.logger.info("Cashed out " + this.pendingDiamonds
					+ " diamonds, balance: "
					+ DiamondManager.getInstance().getDiamonds());
		} else if (cardsDown) {
			// Open run-only card inventory without changing the cash-out decision.
			this.openedCards = true;
			this.isRunning = false;
		} else if (spaceDown) {
			// Push on: diamonds stay pending, at risk.
			this.isRunning = false;
			this.logger.info("Continuing with " + this.pendingDiamonds
					+ " diamonds at risk.");
		}

		boolean mouseDown = inputManager.isMousePressed();
		boolean mouseClicked = mouseDown && !this.mouseWasDown;
		this.mouseWasDown = mouseDown;
		if (mouseClicked && this.cardsButtonBounds != null
				&& this.cardsButtonBounds.contains(inputManager.getMouseX(), inputManager.getMouseY())) {
			this.openedCards = true;
			this.isRunning = false;
		}
	}

	/**
	 * @return true if the player chose to cash out on this screen; false
	 *         if they chose to continue playing.
	 */
	public final boolean didCashOut() {
		return this.cashedOut;
	}

	/** @return true when the player asked to open card management. */
	public final boolean didOpenCards() {
		return this.openedCards;
	}

	/**
	 * Draws the elements associated with the screen.
	 */
	private void draw() {
		this.drawManager.initDrawing(this);

		this.drawManager.drawScreenTitle(this, "Level " + this.clearedLevel
				+ " clear!");

		this.drawManager.drawDiamondBalance(this, this.pendingDiamonds,
				this.height / 3);
		this.drawManager.drawCenteredRegularString(this,
				"Diamonds at risk", this.height / 3 + 25);

		this.drawManager.drawDiamondBalance(this, DiamondManager
				.getInstance().getDiamonds(), this.height / 2);
		this.drawManager.drawCenteredRegularString(this,
				"Diamonds banked", this.height / 2 + 25);

		drawRiskPreview(this.height / 2 + 85);

		if (Core.getCardSystem().isRunning()) {
			CardAPI cardApi = Core.getCardSystem().api();
			drawManager.drawCenteredRegularString(this, "CURRENT CARD LOADOUT", this.height / 2 + 145);
			Graphics2D graphics = drawManager.getBackBufferGraphics2D();
			this.cardUI.drawLoadout(graphics, cardApi.getLoadoutSlots(), cardApi,
					18, this.height / 2 + 155, this.width - 36, 42);
			drawCardsButton(graphics);
		}

        drawManager.drawKeyHints(this,
                "space risk it on level " + nextLevel
                        + "\nc cards / click CARDS\nesc cash out and end run");

		this.drawManager.completeDrawing(this);
	}

	/**
	 * Diamonds the player would have pending after clearing the next level:
	 * what is at risk now plus that level's reward (level N is worth N).
	 *
	 * @return Pending diamonds if the next level is cleared.
	 */
	private void drawCardsButton(Graphics2D graphics) {
		int buttonWidth = 130;
		int buttonHeight = 30;
		int x = (this.width - buttonWidth) / 2;
		int y = this.height / 2 + 205;
		this.cardsButtonBounds = new Rectangle(x, y, buttonWidth, buttonHeight);
		graphics.setColor(new Color(28, 43, 55));
		graphics.fillRect(x, y, buttonWidth, buttonHeight);
		graphics.setColor(new Color(93, 210, 154));
		graphics.drawRect(x, y, buttonWidth, buttonHeight);
		graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
		FontMetrics metrics = graphics.getFontMetrics();
		String label = "CARDS";
		graphics.drawString(label, x + (buttonWidth - metrics.stringWidth(label)) / 2,
				y + (buttonHeight + metrics.getAscent()) / 2 - 2);
	}

	final int diamondsIfNextLevelCleared() {
		return (int) Math.min(Integer.MAX_VALUE,
				(long) this.pendingDiamonds + this.nextLevel);
	}

	/**
	 * Draws what continuing is worth, so the player can weigh the risk
	 * instead of guessing: the next level's reward, the pending total if
	 * they clear it, and whether that total would be banked automatically
	 * because it is the final level.
	 *
	 * @param positionY
	 *            Y position of the first line.
	 */
	private void drawRiskPreview(final int positionY) {
		this.drawManager.drawCenteredRegularString(this, "Clear level "
				+ this.nextLevel + " for +" + this.nextLevel + " diamonds",
				positionY);
		String outcome = this.nextLevel >= Core.getNumLevels()
				? "Final level: auto-banks "
						+ diamondsIfNextLevelCleared()
				: "Then " + diamondsIfNextLevelCleared() + " at risk";
		this.drawManager.drawCenteredRegularString(this, outcome,
				positionY + 25);
	}
}
