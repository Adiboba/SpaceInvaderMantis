package screen;

import java.awt.event.KeyEvent;

import engine.Cooldown;
import engine.Core;
import engine.SavedRun;
import engine.soundEngine.MenuSounds;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;

/**
 * Implements the title screen.
 * 
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 * 
 */
public class TitleScreen extends Screen {

	/** Milliseconds between changes in user selection. */
	private static final int SELECTION_TIME = 200;

	/** Time between changes in user selection. */
	private Cooldown selectionCooldown;
	/** Menu item the cursor is on. */
	private MenuItem selected;
	/** Item the cursor was on when the menu last closed. */
	private static MenuItem lastSelected = MenuItem.first();
	/** Whether the exit confirmation is open. */
	private boolean showingExitConfirm;
	/** Whether the cursor in the confirmation is on Yes. */
	private boolean exitConfirmYes;
	/**
	 * Whether the open confirmation asks to delete the saved run before a
	 * new one starts (SCRUM-18), instead of asking to close the game.
	 */
	private boolean newRunConfirm;
	/** Whether Escape was held during the previous update. */
	private boolean escapeWasDown;
	/** Stars behind the menu, kept between visits so they don't jump. */
	private static Starfield starfield;
	/** Whether Space or Enter was held during the previous update. */
	private boolean confirmWasDown;
    /** Whether the next cursor move by key should make a sound. */
    private boolean moveSoundReady = true;
    /** Hold-to-repeat state for up and down. */
    private final KeyRepeat upRepeat = new KeyRepeat();
    private final KeyRepeat downRepeat = new KeyRepeat();

    /** Turns a held key into steps that get faster. Used by all menus. */
    static final class KeyRepeat {
        private static final int FIRST_DELAY = 300;
        private static final int START_INTERVAL = 150;
        private static final int MIN_INTERVAL = 50;
        private static final int SPEED_UP = 20;
        /** A longer gap between calls means the menu wasn't watching the key. */
        private static final int MAX_GAP = 100;

        private boolean held;
        private long lastCall;
        private long nextStep;
        private int interval;

        /** Call every frame. Returns true when the cursor should move. */
        boolean step(final boolean down) {
            final long now = System.currentTimeMillis();
            if (now - this.lastCall > MAX_GAP)
                this.held = false;
            this.lastCall = now;
            if (!down) {
                this.held = false;
                return false;
            }
            if (!this.held) {
                this.held = true;
                this.nextStep = now + FIRST_DELAY;
                this.interval = START_INTERVAL;
                return true;
            }
            if (now < this.nextStep)
                return false;
            this.nextStep = now + this.interval;
            this.interval = Math.max(MIN_INTERVAL, this.interval - SPEED_UP);
            return true;
        }
    }
	/**
	 * Constructor, establishes the properties of the screen.
	 * 
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second, frame rate at which the game is run.
	 */
	public TitleScreen(final int width, final int height, final int fps) {
		super(width, height, fps);

		// Starts where the cursor was when the menu last closed, unless
		// that item is hidden now (Continue after its run ended).
		this.selected = lastSelected.isVisible() ? lastSelected
				: MenuItem.first();
		this.selectionCooldown = Core.getCooldown(SELECTION_TIME);
		this.selectionCooldown.reset();
		this.escapeWasDown = this.inputManager.isKeyDown(KeyEvent.VK_ESCAPE);
		this.confirmWasDown =
				(this.inputManager.isKeyDown(KeyEvent.VK_SPACE)
				|| this.inputManager.isKeyDown(KeyEvent.VK_ENTER));
		if (starfield == null)
			starfield = new Starfield(width, height);

		// Title music; does nothing if it is already playing.
		SoundManager.getInstance().playBgm(Sound.BGM_TITLE);
	}

	/**
	 * Starts the action.
	 * 
	 * @return Next screen code.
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

		final boolean escapeDown =
				this.inputManager.isKeyDown(KeyEvent.VK_ESCAPE);
		final boolean escapePressed = escapeDown && !this.escapeWasDown;
		this.escapeWasDown = escapeDown;

		final boolean confirmDown =
				this.inputManager.isKeyDown(KeyEvent.VK_SPACE)
				|| this.inputManager.isKeyDown(KeyEvent.VK_ENTER);
		final boolean confirmPressed = confirmDown && !this.confirmWasDown;
		this.confirmWasDown = confirmDown;

		starfield.update();
		draw();

		if (!this.inputDelay.checkFinished()) {
			return;
		}

		if (escapePressed) {
			if (this.showingExitConfirm) {
				closeExitConfirm();
			} else {
				openExitConfirm();
			}
			return;
		}

		if (this.showingExitConfirm) {
			updateExitConfirm(confirmPressed);
		} else {
			updateMenu(confirmPressed);
		}

		if (inputManager.isMouseMoved()) {
			if (this.showingExitConfirm) {
				final Boolean answer = drawManager.exitConfirmAnswerAt(this,
						inputManager.getMouseX(), inputManager.getMouseY());
                if (answer != null && answer.booleanValue() != this.exitConfirmYes) {
                    this.exitConfirmYes = answer;
                    MenuSounds.playMove();
                }
			} else {
                MenuItem item = drawManager.menuItemAt(this,
                        inputManager.getMouseY());
                if (item != null && item != this.selected) {
                    this.selected = item;
                    MenuSounds.playMove();

				}
			}
		}

	}

	/**
	 * Handles input while the menu has focus.
	 */
	private void updateMenu(final boolean confirmPressed) {
        // Re-arm the move sound once every navigation key is released.
        if (!inputManager.isKeyDown(KeyEvent.VK_UP)
                && !inputManager.isKeyDown(KeyEvent.VK_W)
                && !inputManager.isKeyDown(KeyEvent.VK_DOWN)
                && !inputManager.isKeyDown(KeyEvent.VK_S))
            this.moveSoundReady = true;

        final boolean up = this.upRepeat.step(inputManager.isKeyDown(KeyEvent.VK_UP)
                || inputManager.isKeyDown(KeyEvent.VK_W));
        final boolean down = this.downRepeat.step(inputManager.isKeyDown(KeyEvent.VK_DOWN)
                || inputManager.isKeyDown(KeyEvent.VK_S));
        if (up) {
            this.selected = this.selected.previous();
            playKeyMoveSound();
        }
        if (down) {
            this.selected = this.selected.next();
            playKeyMoveSound();
        }
		if (confirmPressed)
			confirm();
		if (inputManager.isMousePressed()) {
			final MenuItem item = drawManager.menuItemAt(this,
					inputManager.getMouseY());
			if (item != null) {
				this.selected = item;
				confirm();
			}
		}
	}

    /** Plays the move sound once per key press, not while the key is held. */
    private void playKeyMoveSound() {
        if (this.moveSoundReady) {
            MenuSounds.playMove();
            this.moveSoundReady = false;
        }
    }

	/**
	 * Handles input while the exit confirmation is open. The cursor starts on
	 * No, so a second Space or Enter press cannot close the game by accident.
	 * Yes sits left of No, so left and A choose Yes while right and D choose
	 * No, the way the arrows move the cursor in the menu. Pressing towards
	 * the answer already chosen leaves it where it is.
	 */
	private void updateExitConfirm(final boolean confirmPressed) {
		if (this.selectionCooldown.checkFinished()) {
			final boolean yesKeyDown = inputManager.isKeyDown(KeyEvent.VK_LEFT)
					|| inputManager.isKeyDown(KeyEvent.VK_A);
			final boolean noKeyDown = inputManager.isKeyDown(KeyEvent.VK_RIGHT)
					|| inputManager.isKeyDown(KeyEvent.VK_D);

			// One side at a time, and only when it changes the answer, so
			// both sides held cancel out and pressing the side already
			// chosen does nothing.
			if (yesKeyDown != noKeyDown
					&& this.exitConfirmYes != yesKeyDown) {
				this.exitConfirmYes = yesKeyDown;
                MenuSounds.playMove();
				this.selectionCooldown.reset();
			}
		}
		if (confirmPressed)
			answerExitConfirm();

		if (inputManager.isMousePressed()) {
			final Boolean answer = drawManager.exitConfirmAnswerAt(this,
					inputManager.getMouseX(), inputManager.getMouseY());
			if (answer != null) {
				this.exitConfirmYes = answer;
				answerExitConfirm();
			}
		}
	}

	/**
	 * Acts on the answer the cursor is on. Every way of answering - Space,
	 * Enter or a mouse click - goes through here.
	 */
	private void answerExitConfirm() {
		if (!this.exitConfirmYes) {
			closeExitConfirm();
			return;
		}
		if (this.newRunConfirm) {
			// Core deletes the saved run when the new run starts.
			SoundManager.getInstance().stopBgm();
			lastSelected = MenuItem.PLAY;
			this.returnCode = MenuItem.PLAY.getCode();
		} else
			this.returnCode = MenuItem.EXIT.getCode();
		this.isRunning = false;
	}

	/**
	 * Closes the confirmation and hands focus back to the menu.
	 */
	private void closeExitConfirm() {
		this.showingExitConfirm = false;
		this.exitConfirmYes = false;
		this.selectionCooldown.reset();
	}

	/**
	 * Keys the player can use right now.
	 *
	 * @return Line drawn at the bottom of the screen.
	 */
	private String keyHints() {
		if (this.showingExitConfirm)
			return "arrows to choose, space ok, esc cancel";

		return "w+s/arrows move, space select, esc exit";
	}

	/**
	 * Chooses the item the cursor is on and closes the screen, so Core opens
	 * the screen behind it. Every way of choosing an item - Space, Enter or a
	 * mouse click - goes through here. Disabled items are ignored, and Exit
	 * opens the confirmation instead of closing the game, so every way of
	 * choosing Exit is confirmed.
	 */
	private void confirm() {
		if (!this.selected.isEnabled())
			return;

		if (this.selected == MenuItem.EXIT) {
			openExitConfirm();
			return;
		}

		// A new run deletes the saved one, so ask first (SCRUM-18).
		if (this.selected == MenuItem.PLAY && SavedRun.exists()) {
			openConfirm(true);
			return;
		}

		// The title music only belongs to the menu, so stop it when a game starts.
		if (this.selected == MenuItem.PLAY
				|| this.selected == MenuItem.CONTINUE) {
			SoundManager.getInstance().stopBgm();
		}

		lastSelected = this.selected;
		this.returnCode = this.selected.getCode();
		this.isRunning = false;
	}

	/**
	 * Draws the elements associated with the screen.
	 */
	private void draw() {
		drawManager.initDrawing(this);

		drawManager.drawStarfield(this, starfield);
		drawManager.drawTitle(this);
		drawManager.drawMenu(this, this.selected);
		drawManager.drawKeyHints(this, keyHints());

		// Drawn last so it sits over the menu.
		if (this.showingExitConfirm)
			drawManager.drawExitConfirm(this, this.newRunConfirm
					? "Delete saved run?" : "Really quit?",
					this.exitConfirmYes);

		drawManager.completeDrawing(this);
	}

	/**
	 * Opens the exit confirmation with No selected.
	 */
	private void openExitConfirm() {
		openConfirm(false);
	}

	/**
	 * Opens a Yes / No confirmation with No selected.
	 *
	 * @param newRun
	 *            True to ask about deleting the saved run before a new run,
	 *            false to ask about closing the game.
	 */
	private void openConfirm(final boolean newRun) {
		this.showingExitConfirm = true;
		this.newRunConfirm = newRun;
		this.exitConfirmYes = false;
		this.selectionCooldown.reset();
	}

	/**
	 * Puts the cursor on an item the next time the title screen opens, e.g.
	 * on Continue right after quitting a run (SCRUM-18).
	 *
	 * @param item
	 *            Item to select.
	 */
	public static void selectNextTime(final MenuItem item) {
		lastSelected = item;
	}
}