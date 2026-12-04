package screen;


import java.awt.Color;
import java.awt.Font;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

import cardsystem.CardAPI;
import cardsystem.CardIntegration;
import cardsystem.CardUI;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import engine.soundEngine.MenuSounds;
import engine.CoinDropManager;
import engine.Cooldown;
import engine.Core;
import engine.DrawManager;
import engine.CurrencyManager;
import engine.GameSettings;
import engine.GameState;
import engine.KeyBindings;
import engine.Achievement;
import engine.DamageDimEffect;
import engine.LightningChain;
import engine.GameEvents;
import engine.GlitchEffect;
import engine.PurchaseManager;
import engine.MeteorManager;
import engine.BlockField;
import engine.StageBackground;
import engine.PlayerZone;
import engine.DashBonus;
import engine.SlashChant;
import engine.ScreenShake;
import engine.PointsEffect;
import engine.PlayerSounds;
import engine.soundEngine.ItemSounds;
import entity.Bullet;
import entity.BulletPool;
import entity.Coin;
import entity.CoinPool;
import entity.EnemyShip;
import entity.Boss;
import entity.FinalBoss;
import entity.Dreadnought;
import entity.Eclipse;
import entity.EclipsePrime;
import entity.HiveWarden;
import entity.Warden;
import entity.EnemyShipFormation;
import entity.Entity;
import entity.Particle;
import entity.Ship;
import gear.GearAPI.GearSet;
import gear.GearSystem;
import entity.StatusEffect;
import item.ItemSystem;
import item.ItemAPI.EventType;
import item.ItemAPI.ItemEvent;

/**
 * Implements the game screen, where the action happens.
 *
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 *
 */
public class GameScreen extends Screen {

	/** Milliseconds until the screen accepts user input. */
	private static final int INPUT_DELAY = 6000;
	/** Bonus score for each life remaining at the end of the level. */
	private static final int LIFE_SCORE = 100;
	/** Minimum time between bonus ship's appearances. */
	private static final int BONUS_SHIP_INTERVAL = 20000;
	/** Maximum variance in the time between bonus ship's appearances. */
	private static final int BONUS_SHIP_VARIANCE = 10000;
	/** Time until bonus ship explosion disappears. */
	private static final int BONUS_SHIP_EXPLOSION = 500;
	/** Time from finishing the level to screen change. */
	private static final int SCREEN_CHANGE_INTERVAL = 1500;
	// Game over animation timings. AUTHORED BY: VFX TEAM (Effection)
	/** Pause after the player ship explodes, before enemies disappear. */
	private static final int GAME_OVER_PAUSE = 500;
	/** Time between the first enemy rows starting to shrink on game over. */
	private static final int GAME_OVER_ROW_INTERVAL_START = 400;
	/** Fastest time between enemy rows starting to shrink on game over. */
	private static final int GAME_OVER_ROW_INTERVAL_MIN = 250;
	/** Reduction of the row interval after each enemy row starts. */
	private static final int GAME_OVER_ROW_INTERVAL_STEP = 50;
	/** Time an enemy takes to shrink and fade out on game over. */
	private static final int GAME_OVER_SHRINK_DURATION = 450;
	/** Time after the last enemy disappears before the banner appears. */
	private static final int GAME_OVER_LAST_ROW_HOLD = 400;
	/** Text of the game over banner. */
	private static final String GAME_OVER_TEXT = "GAME OVER";
	/** Time between each letter of the game over banner appearing. */
	private static final int GAME_OVER_TYPE_INTERVAL = 100;
	/** Time the game over banner stays on or off while blinking. */
	private static final int GAME_OVER_BLINK_INTERVAL = 200;
	/** Number of times the game over banner blinks. */
	private static final int GAME_OVER_BLINK_COUNT = 3;
	/** Time the game over banner stays steady before fading out. */
	private static final int GAME_OVER_TEXT_HOLD = 600;
	/** Time the fade to black takes before the game over menu. */
	private static final int GAME_OVER_FADE_DURATION = 800;
	/** How long an achievement unlock popup remains visible. */
	private static final int ACHIEVEMENT_POPUP_INTERVAL = 3000;
	/** Time used for the popup to slide in. */
	private static final int ACHIEVEMENT_POPUP_SLIDE_IN = 250;
	/** Time used for the popup to slide out. */
	private static final int ACHIEVEMENT_POPUP_SLIDE_OUT = 350;
	/** Height of the interface separation line. */
	private static final int SEPARATION_LINE_HEIGHT = 40;
	/** Lives at or below this value start the glitch. */
	private static final int LOW_HEALTH_LIVES = 1;
	/** The standard run life cap; Lifesteal restores one missing life. */
	private static final int CARD_LIFE_CAP = 3;
	/** Maximum distance for a Ricochet Rounds target search. */
	private static final double CARD_RICOCHET_RANGE = 220.0;
	/** Low-life effect duration (ms). */
	private static final int LOW_HEALTH_EFFECT_DURATION = 5000;
	/** Coins awarded when a regular enemy's drop chance succeeds. */
	private static final int COIN_VALUE = 1;
	/** Coins guaranteed when the special bonus ship is destroyed. */
	private static final int BONUS_COIN_VALUE = 5;
	/** Delay before the extra score boost popup follows the normal one (ms, Team CS). */
	private static final int SCORE_BOOST_POPUP_DELAY = 250;
	/** The extra score boost popup starts this much lower, so the two can be told apart (px, Team CS). */
	private static final int SCORE_BOOST_POPUP_OFFSET_Y = 14;
	/** Minimum time between two pause-key toggles, to debounce the key. */
	private static final int PAUSE_KEY_DEBOUNCE = 200;
	/** Minimum time between two pause-menu cursor moves. */
	private static final int PAUSE_SELECTION_DEBOUNCE = 200;

	/**
	 * Options listed in the pause menu, in the order they are drawn.
	 */
	private enum PauseOption {
		/** Closes the pause menu and continues the level. */
		RESUME("Resume"),
		/** Opens the run's card collection and loadout manager. */
		CARDS("Cards"),
		/** Restarts the current level from the beginning. */
		RESTART("Restart"),
		/** Ends the run and returns to the score / main menu flow. */
		QUIT("Quit to menu");

		/** Text drawn for this option. */
		private final String label;

		PauseOption(final String label) {
			this.label = label;
		}

		/**
		 * @return Text drawn for this option.
		 */
		private String getLabel() {
			return this.label;
		}

		/**
		 * @return Option below this one, wrapping around to the top.
		 */
		private PauseOption next() {
			PauseOption[] values = values();
			return values[(this.ordinal() + 1) % values.length];
		}

		/**
		 * @return Option above this one, wrapping around to the bottom.
		 */
		private PauseOption previous() {
			PauseOption[] values = values();
			return values[(this.ordinal() - 1 + values.length) % values.length];
		}
	}

	/** Current game difficulty settings. */
	private GameSettings gameSettings;
	/** Current difficulty level number. */
	private int level;
	/** Formation of enemy ships. */
	private EnemyShipFormation enemyShipFormation;
	/** Player's ship. */
	private Ship ship;
	/** Warp In effect, null if not bought. AUTHORED BY: VFX TEAM (Effection) */
	private engine.WarpIn warpIn;
	/** Bonus enemy ship that appears sometimes. */
	private EnemyShip enemyShipSpecial;
	/** Prevents the same special ship kill from being awarded by multiple sources. */
	private boolean specialShipDefeatProcessed;
	/** Minimum time between bonus ship appearances. */
	private Cooldown enemyShipSpecialCooldown;
	/** Time until bonus ship explosion disappears. */
	private Cooldown enemyShipSpecialExplosionCooldown;
	/** Time from finishing the level to screen change. */
	private Cooldown screenFinishedCooldown;

	// Game over animation state. AUTHORED BY: VFX TEAM (Effection)
	/** Time until the next enemy row explodes on game over. */
	private Cooldown gameOverRowCooldown;
	/** Current time between enemy rows starting to shrink on game over. */
	private int gameOverRowInterval;
	/** Enemies shrinking on game over, with the moment each one started. */
	private Map<EnemyShip, Long> shrinkingEnemies;
	/** Moment the last enemy disappeared, 0 while enemies remain. */
	private long gameOverLastEnemyGone;
	/** Moment the game over banner starts appearing. */
	private long gameOverBannerStart;
	/** Checks if the game over sequence is playing. */
	private boolean gameOverActive;
	/** Checks if the game over banner is shown. */
	private boolean showGameOverText;

	/** Time until the achievement unlock popup closes. */
	private Cooldown achievementPopupCooldown;
	/** Achievement currently shown in the unlock popup. */
	private Achievement unlockedAchievement;
	/** Achievements waiting to be shown in the unlock popup. */
	private Queue<Achievement> achievementPopupQueue;
	/** Time when the current achievement popup started. */
	private long achievementPopupStartedAt;
	/** Set of all bullets fired by on screen ships. */
	private Set<Bullet> bullets;
	/** Per-projectile Ricochet state; removed whenever its bullet is recycled. */
	private final Map<Bullet, CardAPI.RicochetTracker> cardRicochetTrackers =
			new HashMap<Bullet, CardAPI.RicochetTracker>();
	/** Hold-to-charge controller used while Laser Conversion is equipped. */
	private CardAPI.LaserCharge cardLaserCharge;
	/** Briefly displayed beam from the most recent successful Laser Conversion. */
	private CardAPI.LaserBeam activeCardLaserBeam;
	private long activeCardLaserBeamUntil;
	private double cardLaserChargeProgress;
	/** Doom skips to a boss by returning a GameState immediately before its destination. */
	private int doomDestinationLevel;
	private boolean doomKeyWasDown;
	private String cardNotice = "";
	private long cardNoticeUntil;
	/** Set of coins currently dropped and falling on screen. */
	private Set<Coin> coins;
	/** Coins picked up since this level (or its last restart) began. They
	 * are already banked in CurrencyManager, so a restart has to take them
	 * back, or restarting would be a free coin farm. */
	private int coinsCollectedThisLevel;
	/** Decides, with a low configurable chance, whether a kill drops a
	 * coin, so currency income doesn't scale 1:1 with kills. */
	private CoinDropManager coinDropManager;
	/** Current score. */
	private int score;
	/** Player lives left. */
	private int lives;
	/** Total bullets shot by the player. */
	private int bulletsShot;
	/** Total ships destroyed by the player. */
	private int shipsDestroyed;
	/** Total coins collected by the player. */
	private int coinsCollected;
	/** Moment the game starts. */
	private long gameStartTime;
	/** Checks if the level is finished. */
	private boolean levelFinished;
	/** Sparkles from destroyed ships. AUTHORED BY: VFX TEAM (Effection) */
	private List<Particle> particles = new ArrayList<Particle>();
	/** Colors the sparkles can have. AUTHORED BY: VFX TEAM (Effection) */
	private static final Color[] SPARKLE_COLORS = { Color.WHITE,
			Color.YELLOW, Color.ORANGE, Color.CYAN };
	/** Checks if a bonus life is received. */
	private boolean bonusLife;
	/** Timer for the low-life effect. */
	private Cooldown lowHealthTimer;
	/** Lives in the last frame. */
	private int prevLives;
	/** True while the low-life effect is on. */
	private boolean lowHealthActive;

	/** Whether the player has taken actual damage during this run. */
	private boolean tookDamage;
	/** Dims the screen when the player is hit. */
	private DamageDimEffect damageDim;
	/** Lightning Chain kill effect. AUTHORED BY: VFX TEAM (Effection) */
	private LightningChain lightningChain;
	/** Test switch: java -Dvfx.lightning=true turns it on without buying. */
	private static final boolean LIGHTNING_ON = Boolean.getBoolean("vfx.lightning");
	/** True when Lightning Chain is bought and switched on (or the test switch is on). */
	private boolean lightningOn;
	/** Glitch effect for low health. */
	private GlitchEffect glitch;
	/** Screen shake when an enemy is destroyed. */
	private ScreenShake screenShake;
	/** True if Comet Trail is bought and switched on. AUTHORED BY: VFX TEAM (Effection) */
	private boolean cometTrailOn;
	/** Bonus meteor and its diamonds. AUTHORED BY: VFX TEAM (Effection) */
	private MeteorManager meteors;
	/** Debris Field blocks between the player and the enemies (SCRUM-91). */
	private BlockField debris;
	/** Sky and stars behind the level, one look per sector (SCRUM-119). */
	private StageBackground background;
	/** Up/down area for the ship on levels 11-20, else null (SCRUM-92). */
	private PlayerZone playerZone;
	/** Set A bonus (SCRUM-84): dash on double-tap, else null. */
	private DashBonus dashBonus;
	/** Set A bonus (SCRUM-84): whether this level's shield is still up. */
	private boolean setShieldUp;
	/** Where the last dash started, for its trail. */
	private int dashFromX, dashFromY;
	/** Set B bonus (SCRUM-84): chant and slash, else null. */
	private SlashChant slashChant;
	/** Points shown when enemies are destroyed. AUTHORED BY: VFX TEAM (Effection) */
	private PointsEffect pointsEffect;
	/** Ghost Trail ship effect, null if not bought or switched off. AUTHORED BY: VFX TEAM (Effection) */
	private engine.GhostTrail ghostTrail;
	/** Diamonds earned this run but not yet cashed out; lost on death,
	 * banked into DiamondManager only when the player cashes out. */
	private int pendingDiamonds;
	/** Levels cleared alive during the current run. */
	private int levelsCompletedRun;
	/** Score boost popups waiting to be shown (Team CS): {due time, x, y, points, bonus ship 1/0}. */
	private List<long[]> scoreBoostPopups;
	/** Item system of this run (Team CS). Kept across levels by ItemSystem. */
	private ItemSystem items;
	/** Item slot keys (1-9) held last frame, so holding a key uses it once. */
	private boolean[] itemSlotKeysHeld = new boolean[9];
	/** Skin chosen in Customize; animated skins change colour each frame (GoG). */
	private shop.Skin skin;
	/** Keys the player chose in Settings for moving, shooting, pause and items. */
	private final KeyBindings keyBindings = KeyBindings.getInstance();
	/** Whether gameplay is currently paused. */
	private boolean paused;
	/** Wall-clock time when the current pause began. */
	private long pauseStartedAt;
	/** Whether the level-start countdown was running when the game paused. */
	private boolean countdownPaused;
	/** Space held when pausing must be released before selecting a menu option. */
	private boolean pauseSpaceReleased;
	/** Debounces the pause key so holding it doesn't toggle every frame. */
	private Cooldown pauseKeyCooldown;
	/** Debounces cursor moves in the pause menu. */
	private Cooldown pauseSelectionCooldown;
	/** Option the cursor is on in the pause menu. */
	private PauseOption pauseSelection;
    private final TitleScreen.KeyRepeat pauseUpRepeat = new TitleScreen.KeyRepeat();
    private final TitleScreen.KeyRepeat pauseDownRepeat = new TitleScreen.KeyRepeat();
    /** Pixel-art renderer used by the paused loadout preview. */
	private final CardUI cardUI;
	/** Whether the "Quit to menu?" confirmation is open (SCRUM-9). */
	private boolean quitConfirmOpen;
	/** Whether the cursor is on Yes in the quit confirmation; No otherwise. */
	private boolean quitConfirmYes;
	/**
	 * Set after Space opens or closes the quit confirmation, so the same
	 * press is not read again as a choice. Cleared once Space is released.
	 */
	private boolean waitForSpaceRelease;
	/**
	 * Whether Space was down last frame, so only a fresh press skips the
	 * level countdown (SCRUM-59). Tracked on paused frames too, so the
	 * press that picks Resume doesn't skip it as well.
	 */
	private boolean countdownSpaceWasDown;
	/**
	 * Set when Space skips the countdown, so that press isn't also read as
	 * SHOOT on the following frames. Cleared once Space is released.
	 */
	private boolean skipPressHeld;
	/** Score the level started with, restored by "Restart". */
	private final int initialScore;
	/** Lives the level started with (bonus life included), restored by
	 * "Restart". */
	private final int initialLives;
	/** Total items used when the current level attempt began. */
	private int itemsUsedAtLevelStart;
	/** Bullets-shot count the level started with, restored by "Restart". */
	private final int initialBulletsShot;
	/** Ships-destroyed count the level started with, restored by
	 * "Restart". */
	private final int initialShipsDestroyed;
	/** Pending diamonds the level started with, restored by "Restart". */
	private final int initialPendingDiamonds;
	/** Levels cleared this run when the level started, for Continue. */
	private final int initialLevelsCompletedRun;
	/** Lives when the player chose "Quit to menu", kept for Continue (SCRUM-18). */
	private int livesAtQuit;

	/** Boss encounter; normal stages use enemyShipFormation instead. */
	private Boss midBoss;
	/** True if the level 20 boss was reviving at the last boss hit sound. */
	private boolean bossWasReviving;
	/** Freeze slows the boss instead of stopping it (SCRUM-60). */
	private final StatusEffect bossStatus = new StatusEffect();

	/**
	 * Constructor, establishes the properties of the screen.
	 *
	 * @param gameState
	 *            Current game state.
	 * @param gameSettings
	 *            Current game settings.
	 * @param bonusLife
	 *            Checks if a bonus life is awarded this level.
	 * @param width
	 *            Screen width.
	 * @param height
	 *            Screen height.
	 * @param fps
	 *            Frames per second, frame rate at which the game is run.
	 */
	public GameScreen(final GameState gameState,
					  final GameSettings gameSettings, final boolean bonusLife,
					  final int width, final int height, final int fps) {
		super(width, height, fps);
		this.cardUI = new CardUI();
		this.cardUI.loadAssets();

		this.gameSettings = gameSettings;
		this.bonusLife = bonusLife;
		this.level = gameState.getLevel();
		this.score = gameState.getScore();
		this.lives = gameState.getLivesRemaining();
		if (this.bonusLife)
			this.lives++;
		this.bulletsShot = gameState.getBulletsShot();
		this.shipsDestroyed = gameState.getShipsDestroyed();
		this.pendingDiamonds = gameState.getPendingDiamonds();
		this.levelsCompletedRun = gameState.getLevelsCompletedRun();
		this.coinsCollected = gameState.getCoinsCollected();
		this.tookDamage = false;



		// Snapshot of how the level started, so "Restart" has something to
		// come back to.
		this.initialScore = this.score;
		this.initialLives = this.lives;
		this.initialBulletsShot = this.bulletsShot;
		this.initialShipsDestroyed = this.shipsDestroyed;
		this.initialPendingDiamonds = this.pendingDiamonds;
		this.initialLevelsCompletedRun = this.levelsCompletedRun;
	}

	/**
	 * Initializes basic screen properties, and adds necessary elements.
	 */
	public final void initialize() {
		super.initialize();
		this.itemsUsedAtLevelStart =
				Core.getAchievementManager().getTotalItemsUsed();
		SoundManager.getInstance().playBgm(levelBgm());

		// Initialize the player in both boss and normal stages.
		this.ship = new Ship(this.width / 2, this.height - 42,
				Core.getSelectedShipType());
		// SCRUM-81: each equipped gear boosts one stat; two pieces on the same stat add up.
		java.util.EnumMap<gear.GearAPI.GearStat, Double> gearBonus =
				new java.util.EnumMap<>(gear.GearAPI.GearStat.class);
		for (gear.GearAPI.GearSlot slot : gear.GearAPI.GearSlot.values()) {
			gear.GearAPI.GearInfo piece = GearSystem.getInstance()
					.getEquipped(this.ship.getType(), slot);
			if (piece != null)
				gearBonus.merge(piece.stat, piece.statBonus, Double::sum);
		}
		this.ship.setGearBonuses(
				gearBonus.getOrDefault(gear.GearAPI.GearStat.MOVE_SPEED, 0.0),
				gearBonus.getOrDefault(gear.GearAPI.GearStat.FIRE_RATE, 0.0),
				gearBonus.getOrDefault(gear.GearAPI.GearStat.BULLET_SIZE, 0.0),
				gearBonus.getOrDefault(gear.GearAPI.GearStat.BULLET_SPEED, 0.0));

		// Distinct mid-boss and final boss encounters.
		if (engine.BossIntro.forLevel(this.level) != null) {
			this.midBoss = createBoss();
			this.bossWasReviving = false;
		} else {
			this.enemyShipFormation = new EnemyShipFormation(this.gameSettings);
			this.enemyShipFormation.attach(this);
		}
		// Skin chosen in Customize (GoG - Currency System).
		this.skin = PurchaseManager.getInstance().getSelectedSkin();
		this.ship.setSkinColor(this.skin.getColor());
		// Ship look chosen in Customize (A1): only the sprite changes.
		shop.ShapeSkin shape = PurchaseManager.getInstance()
				.getSelectedShape(this.ship.getType());
		this.ship.setShapeSprite(shape == null ? null : shape.getSprite());
		// Appears each 10-30 seconds.
		this.enemyShipSpecial = null;
		this.specialShipDefeatProcessed = false;
		this.enemyShipSpecialCooldown = Core.getVariableCooldown(
				BONUS_SHIP_INTERVAL, BONUS_SHIP_VARIANCE);
		this.enemyShipSpecialCooldown.reset();
		this.enemyShipSpecialExplosionCooldown = Core
				.getCooldown(BONUS_SHIP_EXPLOSION);
		this.screenFinishedCooldown = Core.getCooldown(SCREEN_CHANGE_INTERVAL);
		this.lowHealthTimer = Core.getCooldown(LOW_HEALTH_EFFECT_DURATION);
		this.prevLives = this.lives;
		this.lowHealthActive = false;
		this.bullets = new HashSet<Bullet>();
		this.cometTrailOn = PurchaseManager.getInstance().isEffectOn("comet_trail"); // AUTHORED BY: VFX TEAM (Effection)
		this.damageDim = new DamageDimEffect(900, 0.75f,
				new java.awt.Color(150, 0, 0));  //new update dim effect
		GameEvents.subscribe(GameEvents.Type.PLAYER_HIT, this.damageDim);
		this.lightningChain = new LightningChain(); // AUTHORED BY: VFX TEAM (Effection)
		this.lightningOn = LIGHTNING_ON || PurchaseManager.getInstance().isEffectOn("lightning_chain");   // Lightning Chain, on unless switched off in Customize.
		GameEvents.subscribe(GameEvents.Type.PLAYER_HIT, this.lightningChain);
		this.glitch = new GlitchEffect();
		this.screenShake = new ScreenShake();
		this.meteors = new MeteorManager(this.level, this.width, this.height,SEPARATION_LINE_HEIGHT);
		this.debris = new BlockField(this.level, this.width, this.height);
		this.background = new StageBackground(this.level, this.width, this.height);
		this.playerZone = this.gameSettings.isVerticalMovement()
				? new PlayerZone(this.ship.getPositionY()) : null;
		// Set bonuses (SCRUM-84): a ship with a whole set equipped gets its bonus.
		GearSet activeSet = GearSystem.getInstance().getActiveSet(this.ship.getType());
		this.dashBonus = activeSet == GearSet.A ? new DashBonus() : null;
		this.setShieldUp = activeSet == GearSet.A; // one shield per level
		this.slashChant = activeSet == GearSet.B ? new SlashChant() : null;
		if (activeSet != null)
			this.logger.info("Set " + activeSet + " bonus is on.");
		this.pointsEffect = new PointsEffect(SEPARATION_LINE_HEIGHT);
		this.scoreBoostPopups = new ArrayList<long[]>(); // Item System (Team CS)
		// Warp In effect, null if not bought or switched off. AUTHORED BY: VFX TEAM (Effection) */
		if (PurchaseManager.getInstance().isEffectOn("warp_in")) {
			this.warpIn = new engine.WarpIn();
			this.warpIn.startLevel(INPUT_DELAY);
		}
		if (PurchaseManager.getInstance().isEffectOn("ghost_trail"))		// Ghost Trail, on unless switched off in Customize. AUTHORED BY: VFX TEAM (Effection)
			this.ghostTrail = new engine.GhostTrail();
		this.coins = new HashSet<Coin>();
		this.coinsCollectedThisLevel = 0;
		this.achievementPopupQueue = new LinkedList<Achievement>();
		this.coinDropManager = new CoinDropManager();
		this.pauseKeyCooldown = Core.getCooldown(PAUSE_KEY_DEBOUNCE);
		this.pauseSelectionCooldown = Core.getCooldown(PAUSE_SELECTION_DEBOUNCE);
		this.pauseSelection = PauseOption.RESUME;
		this.pauseStartedAt = 0;
		this.quitConfirmOpen = false;
		this.quitConfirmYes = false;
		this.waitForSpaceRelease = false;
		this.countdownPaused = false;
		// SCRUM-59: Space held from the previous screen must not skip the countdown.
		this.countdownSpaceWasDown = inputManager.isKeyDown(KeyEvent.VK_SPACE);
		this.skipPressHeld = false;
		// SCRUM-57: a click outside the window while in a menu must not pause the new level.
		inputManager.consumeFocusLost();

		// Item System (Team CS): level 1 starts a new run, later levels keep
		// it, and so does Continue (SCRUM-18).
		this.items = ItemSystem.forLevel(this.level);
		this.items.beginLevel(this.level, this.width, this.ship,
				new ItemSystem.GameHooks() {
					public int getLives() { return lives; }
					public void addLife() { lives++; }
					public void addScore(final int points) { GameScreen.this.addScore(points); }
				});

		// Special input delay / countdown.
		this.gameStartTime = System.currentTimeMillis();
		this.inputDelay = Core.getCooldown(INPUT_DELAY);
		this.inputDelay.reset();
	}

	/**
	 * Starts the 5 s low-life effect when lives become 1. Stops on timeout
	 * or life gain.
	 * AUTHORED BY: VFX TEAM (Effection)
	 */
	private void updateLowHealthEffect() {
		boolean lowHealth = this.lives > 0 && this.lives <= LOW_HEALTH_LIVES;
		if (lowHealth && this.lives != this.prevLives)
			this.lowHealthTimer.reset();
		this.prevLives = this.lives;
		this.lowHealthActive = lowHealth && !this.lowHealthTimer.checkFinished();
	}

	/**
	 * Starts the action.
	 *
	 * @return Next screen code.
	 */
	public final int run() {
		try {
			super.run();
		} finally {
			GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.damageDim);
			GameEvents.unsubscribe(GameEvents.Type.PLAYER_HIT, this.lightningChain);
		}

		this.items.endLevel(); // Item System (Team CS)


		awardLifeBonus();
		this.logger.info("Screen cleared with a score of " + this.score);

		return this.returnCode;
	}

	/** Awards extra lives without treating a lost life as a penalty. */
	private void awardLifeBonus() {
		if (this.lives > 1)
			addScore((long) LIFE_SCORE * (this.lives - 1));
	}

	/** Adds earned points without overflowing the score into a negative value. */
	private void addScore(final long points) {
		if (points < 0)
			throw new IllegalArgumentException("Score award must not be negative");
		long total = this.score + points;
		if (total > Integer.MAX_VALUE) {
			this.logger.warning("Score reached the maximum supported value.");
			this.score = Integer.MAX_VALUE;
		} else {
			this.score = (int) total;
		}
	}

	/** Difference between a card-modified profile value and the live ship's base value. */
	private static double statBonus(final Map<String, Double> stats, final String key,
									final double baseValue) {
		Double effective = stats == null ? null : stats.get(key);
		return effective == null ? 0.0 : effective.doubleValue() - baseValue;
	}

	/**
	 * Updates the elements on screen and checks for events.
	 */
	protected final void update() {
		super.update();
		// Item System (Team CS): item bonuses on top of the base fire rate,
		// bullet speed and movement speed (stacks and the boost item).
		this.ship.setItemBonuses(
				this.items.fireRateBonus(this.ship.getBaseFireRate()),
				this.items.bulletSpeedBonus(),
				this.items.movementSpeedBonus(this.ship.getBaseSpeed()));
		// Card effects are layered on top of Item System bonuses; neither
		// system overwrites the other's modifiers.
		CardAPI cardApi = Core.getCardSystem().api();
		CardAPI.EffectSnapshot cardEffects = cardApi.getActiveEffects();
		if (cardEffects.isLaserEnabled()) {
			if (this.cardLaserCharge == null
					|| this.cardLaserCharge.getChargeMillis() != cardEffects.getLaserChargeMillis())
				this.cardLaserCharge = cardApi.createLaserCharge();
		} else if (this.cardLaserCharge != null) {
			this.cardLaserCharge.cancel();
			this.cardLaserCharge = null;
			this.cardLaserChargeProgress = 0.0;
		}
		this.ship.setCardBonuses(cardEffects.getFireRateMultiplier(),
				cardEffects.getProjectileSizeMultiplier(),
				cardEffects.getProjectileSpeedMultiplier());
		Map<String, Double> effectiveShipStats = cardApi.getEffectiveBaseStats();
		this.ship.setCardBaseStatBonuses(
				statBonus(effectiveShipStats, "movementSpeed", this.ship.getBaseSpeed()),
				statBonus(effectiveShipStats, "firingRate", this.ship.getBaseFireRate()),
				statBonus(effectiveShipStats, "bulletsPerShot", this.ship.getType().getBulletsPerShot()));
		this.items.setCardDurationMultipliers(cardEffects.getShieldDurationMultiplier(),
				cardEffects.getFreezeDurationMultiplier());
		// Animated skins (GoG); plain skins return the same colour.
		this.ship.setSkinColor(this.skin.colorAt(System.currentTimeMillis()));

		boolean spaceDown = inputManager.isKeyDown(KeyEvent.VK_SPACE);
		if (!spaceDown)
			this.skipPressHeld = false;
		if (handlePauseInput()) {
			this.countdownSpaceWasDown = spaceDown;
			draw();
			return;
		}
		boolean freshSpace = spaceDown && !this.countdownSpaceWasDown;
		this.countdownSpaceWasDown = spaceDown;
		if (freshSpace && skipCountdown()) {
			draw();
			return;
		}

		boolean doomDown = inputManager.isKeyDown(this.keyBindings.getKey(KeyBindings.Action.DOOM));
		boolean newDoomPress = doomDown && !this.doomKeyWasDown;
		this.doomKeyWasDown = doomDown;
		CardAPI.CardInfo doomCard = cardApi.getCard("doom");
		if (newDoomPress && doomCard != null && doomCard.isEquipped()
				&& tryActivateDoom(cardApi)) {
			draw();
			return;
		}

		if (this.inputDelay.checkFinished() && !this.levelFinished) {

			if (!this.ship.isDestroyed()) {
				boolean moveRight = inputManager.isKeyDown(
						this.keyBindings.getKey(KeyBindings.Action.MOVE_RIGHT));
				boolean moveLeft = inputManager.isKeyDown(
						this.keyBindings.getKey(KeyBindings.Action.MOVE_LEFT));

				boolean isRightBorder = this.ship.getPositionX()
						+ this.ship.getWidth() + this.ship.getSpeed() > this.width - 1;
				boolean isLeftBorder = this.ship.getPositionX()
						- this.ship.getSpeed() < 1;

				if (moveRight && !isRightBorder) {
					this.ship.moveRight();
				}
				if (moveLeft && !isLeftBorder) {
					this.ship.moveLeft();
				}
				boolean moveUp = inputManager.isKeyDown(
						this.keyBindings.getKey(KeyBindings.Action.MOVE_UP));
				boolean moveDown = inputManager.isKeyDown(
						this.keyBindings.getKey(KeyBindings.Action.MOVE_DOWN));
				if (this.dashBonus != null) // Set A dash (SCRUM-84)
					dash(this.dashBonus.update(System.currentTimeMillis(),
							moveLeft, moveRight, moveUp, moveDown));
				if (this.playerZone != null) // Up/down on levels 11-20 (SCRUM-92)
					this.ship.setPositionY(this.playerZone.move(
							this.ship.getPositionY(), this.ship.nextVerticalStep(),
							inputManager.isKeyDown(this.keyBindings
									.getKey(KeyBindings.Action.MOVE_UP)),
							inputManager.isKeyDown(this.keyBindings
									.getKey(KeyBindings.Action.MOVE_DOWN))));
				// Set B chant (SCRUM-84): standing still and holding SHOOT chants instead of shooting.
				int shootKey = this.keyBindings.getKey(KeyBindings.Action.SHOOT);
				// SCRUM-59: the Space press that skipped the countdown doesn't shoot.
				boolean shootHeld = inputManager.isKeyDown(shootKey)
						&& !(this.skipPressHeld && shootKey == KeyEvent.VK_SPACE);
				boolean chanting = this.slashChant != null
						&& this.slashChant.update(System.currentTimeMillis(),
						!moveLeft && !moveRight && !moveUp && !moveDown,
						shootHeld);
				if (chanting && this.slashChant.tryRelease(
						System.currentTimeMillis(),
						this.ship.getPositionX() + this.ship.getWidth() / 2,
						this.ship.getPositionY()))
					this.screenShake.trigger();
				long nowMillis = System.currentTimeMillis();
				if (this.cardLaserCharge != null && this.cardLaserCharge.isEnabled()) {
					if (shootHeld) {
						this.cardLaserCharge.press(nowMillis);
						this.cardLaserChargeProgress = this.cardLaserCharge.getChargeProgress(nowMillis);
					} else if (this.cardLaserCharge.isPressed()) {
						this.cardLaserChargeProgress = 0.0;
						double originX = this.ship.getPositionX() + this.ship.getWidth() / 2.0;
						CardAPI.LaserBeam beam = this.cardLaserCharge.releaseBeam(nowMillis,
								originX, this.ship.getPositionY(), originX,
								SEPARATION_LINE_HEIGHT, 900.0, 18.0, 1.5);
						if (beam != null) fireCardLaser(beam);
					}
				}
				if (shootHeld && !chanting) {
					// Generate one normalized direction per Triple Space Shot projectile.
					int bulletsBefore = this.bullets.size();
					Set<Bullet> bulletsBeforeSet = new HashSet<Bullet>(this.bullets);
					CardAPI.ProjectilePattern pattern = cardEffects.getSpreadProjectiles() > 1
							? cardApi.createProjectilePattern(
							this.ship.getPositionX() + this.ship.getWidth() / 2.0,
							this.ship.getPositionY(),
							this.ship.getPositionX() + this.ship.getWidth() / 2.0,
							this.ship.getPositionY() - 100.0) : null;
					if (this.ship.shoot(this.bullets, pattern)) {
						this.bulletsShot += this.bullets.size() - bulletsBefore;
						for (Bullet fired : this.bullets) {
							if (!bulletsBeforeSet.contains(fired) && fired.getSpeed() < 0) {
								CardAPI.RicochetTracker tracker = cardApi.createRicochetTracker();
								if (tracker != null) this.cardRicochetTrackers.put(fired, tracker);
							}
						}
					}
				}
				useItemSlots(); // Item System (Team CS)
			}

			if (this.enemyShipSpecial != null) {
				if (!this.enemyShipSpecial.isDestroyed())
					this.enemyShipSpecial.move(this.items.enemiesFrozen() ? 0 : 2, 0);
				else if (this.enemyShipSpecialExplosionCooldown.checkFinished())
					this.enemyShipSpecial = null;

			}
			if (this.enemyShipSpecial == null
					&& this.enemyShipSpecialCooldown.checkFinished()) {
				this.enemyShipSpecial = new EnemyShip();
				this.specialShipDefeatProcessed = false;
				this.enemyShipSpecialCooldown.reset();
				this.logger.info("A special ship appears");
			}
			if (this.enemyShipSpecial != null
					&& this.enemyShipSpecial.getPositionX() > this.width) {
				this.enemyShipSpecial = null;
				this.logger.info("The special ship has escaped");
			}

			this.ship.update();
			if (this.slashChant != null) // Set B slash flies and cuts (SCRUM-84)
				updateSlash();
			if (this.midBoss != null) {
				if (this.bossStatus.canAct(this.items.enemiesFrozen()
						&& !this.midBoss.isFreezeImmune())) {
					this.midBoss.update();
					this.midBoss.moveBoss(this.width, this.height, this.gameSettings);
				}
				this.midBoss.setTarget(
						this.ship.getPositionX() + this.ship.getWidth() / 2,
						this.ship.getPositionY() + this.ship.getHeight() / 2);
				this.midBoss.shoot(this.bullets, this.gameSettings);
			} else {
				if (!this.items.enemiesFrozen())
					this.enemyShipFormation.update();
				this.enemyShipFormation.shoot(this.bullets);
				this.meteors.trySpawn(this.enemyShipFormation, this.ship); // VFX meteor needs a normal formation.
				this.debris.crush(this.enemyShipFormation);
			}
			updateLowHealthEffect();
			this.ship.setBlinking(this.lowHealthActive);
		}

		// Item System (Team CS): drops fall/expire, pickups, effect timers.
		this.items.update(this.ship, this.inputDelay.checkFinished()
				&& !this.levelFinished && this.lives > 0
				&& !this.ship.isDestroyed());
		manageCollisions();
		updateCardAllies();
		showScoreBoostPopups(); // Item System (Team CS)
		cleanBullets();
		updateParticles(); // AUTHORED BY: VFX TEAM (Effection)
		this.lightningChain.update();
		updateCoins();
		this.pendingDiamonds += this.meteors.update(this.ship, this.lives > 0); // VFX TEAM (Effection): updates the meteor and its diamonds, returns the diamonds to be added to pending
		handleItemEvents();
		updateAchievementPopup();
		this.background.update(); // Stage background stars (SCRUM-119)
		draw();

		// Game over sequence, only when the player runs out of lives. AUTHORED BY: VFX TEAM (Effection)
		if (this.lives == 0 && !this.levelFinished)
			startGameOverSequence();
		if (this.gameOverActive) {
			updateGameOverSequence();
			return;
		}

		boolean isCleared = this.midBoss != null
				? this.midBoss.isDestroyed() : this.enemyShipFormation.isEmpty();
		if ((isCleared || this.lives == 0)
				&& !this.levelFinished) {
			this.levelFinished = true;
			this.screenFinishedCooldown.reset();

			// Level cleared alive: level N is worth N diamonds, kept pending
			// until cashed out (see engine.DiamondManager), and coins still
			// falling are collected so the last kills' drops aren't lost.
			if (isCleared && this.lives > 0) {
				this.levelsCompletedRun++; // Sharpshooter tiers (Mantis)
				SoundManager.getInstance().stopBgm();
				SoundManager.getInstance().playSfx(Sound.VICTORY);
				this.pendingDiamonds += this.level;
				collectRemainingCoins();
				this.pendingDiamonds += this.meteors.collectRemaining(); // VFX TEAM (Effection): collects remaining diamonds from the meteor and adds them to pending
				showUnlockedAchievements(Core.getAchievementManager()
						.recordFlawlessLevelCompleted(this.tookDamage));
				showUnlockedAchievements(Core.getAchievementManager()
						.recordLevelChallengeAchievements(
								this.level, this.lives,
								Core.getAchievementManager().getTotalItemsUsed()
										== this.itemsUsedAtLevelStart));
				showUnlockedAchievement(Core.getAchievementManager()
						.recordLevelCompleted(this.level));
				showUnlockedAchievement(Core.getAchievementManager().recordRunCoins(this.coinsCollected));

				showUnlockedAchievement(Core.getAchievementManager()
						.recordLevelCompleted(
								this.level,
								Core.getShipId(this.ship.getType()),
								true));

				// Last level cleared alive: the game is beaten.
				if (this.level == Core.getNumLevels())
					showUnlockedAchievement(Core.getAchievementManager()
							.recordGameWon(Core.getSelectedShipId()));
			}
		}

		if (this.levelFinished && this.screenFinishedCooldown.checkFinished()
				&& this.unlockedAchievement == null
				&& this.achievementPopupQueue.isEmpty())
			this.isRunning = false;

	}

	/**
	 * Starts the game over sequence: the player ship explodes, then after a
	 * pause the remaining enemies shrink away row by row.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void startGameOverSequence() {
		SoundManager.getInstance().stopBgm();
		SoundManager.getInstance().playSfx(Sound.GAME_OVER);
		this.levelFinished = true;
		this.gameOverActive = true;

		// Shows the player ship explosion; it stays since the ship is no
		// longer updated.
		this.ship.update();

		BulletPool.recycle(this.bullets);
		this.bullets.clear();
		this.meteors.clear(); // VFX TEAM (Effection):

		// Clears explosions left from enemies shot just before.
		if (this.enemyShipFormation != null)
			this.enemyShipFormation.removeDestroyed();
		this.shrinkingEnemies = new LinkedHashMap<EnemyShip, Long>();
		if (this.midBoss != null)
			this.midBoss.destroy();

		this.gameOverRowInterval = GAME_OVER_ROW_INTERVAL_START;
		this.gameOverRowCooldown = Core.getCooldown(GAME_OVER_PAUSE);
		this.gameOverRowCooldown.reset();
		this.logger.info("Game over, starting disappear sequence.");
	}

	/**
	 * Makes the next enemy row start shrinking, speeding up after each row,
	 * shows the game over banner once no enemies are left, then ends the
	 * screen.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void updateGameOverSequence() {
		long now = System.currentTimeMillis();
		if (this.showGameOverText) {
			if (now - this.gameOverBannerStart
					>= getGameOverFadeStart() + GAME_OVER_FADE_DURATION)
				this.isRunning = false;
			return;
		}

		// Clears a bonus ship explosion (shot just before game over) after
		// its usual time, as gameplay does, since that update no longer runs.
		if (this.enemyShipSpecial != null
				&& this.enemyShipSpecial.isDestroyed()
				&& this.enemyShipSpecialExplosionCooldown.checkFinished())
			this.enemyShipSpecial = null;

		// Removes enemies that finished shrinking.
		Iterator<Long> starts = this.shrinkingEnemies.values().iterator();
		while (starts.hasNext())
			if (now - starts.next() >= GAME_OVER_SHRINK_DURATION)
				starts.remove();

		if (!this.gameOverRowCooldown.checkFinished())
			return;

		List<EnemyShip> row = this.enemyShipFormation == null
				? java.util.Collections.<EnemyShip>emptyList()
				: this.enemyShipFormation.removeBottomRow();
		if (!row.isEmpty()) {
			for (EnemyShip enemyShip : row)
				this.shrinkingEnemies.put(enemyShip, now);
			this.gameOverRowCooldown = Core.getCooldown(
					this.gameOverRowInterval);
			this.gameOverRowCooldown.reset();
			this.gameOverRowInterval = Math.max(GAME_OVER_ROW_INTERVAL_MIN,
					this.gameOverRowInterval - GAME_OVER_ROW_INTERVAL_STEP);
		} else if (this.enemyShipSpecial != null
				&& !this.enemyShipSpecial.isDestroyed()) {
			// The bonus ship sits above the formation, so it goes last.
			this.shrinkingEnemies.put(this.enemyShipSpecial, now);
			this.enemyShipSpecial = null;
		} else if (this.shrinkingEnemies.isEmpty()) {
			// Short beat on the empty screen before the banner.
			if (this.gameOverLastEnemyGone == 0)
				this.gameOverLastEnemyGone = now;
			if (now - this.gameOverLastEnemyGone >= GAME_OVER_LAST_ROW_HOLD) {
				this.enemyShipSpecial = null;
				this.showGameOverText = true;
				this.gameOverBannerStart = now;
			}
		}
	}

	/**
	 * Draws the enemies shrinking and fading away on game over.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void drawShrinkingEnemies() {
		long now = System.currentTimeMillis();
		for (Map.Entry<EnemyShip, Long> entry
				: this.shrinkingEnemies.entrySet()) {
			double progress = (double) (now - entry.getValue())
					/ GAME_OVER_SHRINK_DURATION;
			drawManager.drawEntityShrunk(entry.getKey(), 1 - progress);
		}
	}

	/**
	 * Gets the time, from the banner start, when the fade to black begins.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 *
	 * @return Milliseconds after the banner starts.
	 */
	private int getGameOverFadeStart() {
		return GAME_OVER_TEXT.length() * GAME_OVER_TYPE_INTERVAL
				+ GAME_OVER_BLINK_COUNT * GAME_OVER_BLINK_INTERVAL * 2
				+ GAME_OVER_TEXT_HOLD;
	}

	/**
	 * Draws the game over banner: typed out letter by letter, then blinking,
	 * then the screen fades to black.
	 * AUTHORED BY: VFX TEAM (Effection)
	 * Any further inquiries please contact us.
	 */
	private void drawGameOverSequence() {
		long elapsed = System.currentTimeMillis() - this.gameOverBannerStart;
		int typeTime = GAME_OVER_TEXT.length() * GAME_OVER_TYPE_INTERVAL;
		int blinkTime = GAME_OVER_BLINK_COUNT * GAME_OVER_BLINK_INTERVAL * 2;

		if (elapsed < typeTime) {
			drawManager.drawGameOverBanner(this, GAME_OVER_TEXT,
					(int) (elapsed / GAME_OVER_TYPE_INTERVAL) + 1);
		} else {
			long blinkElapsed = elapsed - typeTime;
			boolean visible = blinkElapsed >= blinkTime
					|| (blinkElapsed / GAME_OVER_BLINK_INTERVAL) % 2 == 1;
			if (visible)
				drawManager.drawGameOverBanner(this, GAME_OVER_TEXT,
						GAME_OVER_TEXT.length());
		}

		long fadeElapsed = elapsed - getGameOverFadeStart();
		if (fadeElapsed > 0)
			drawManager.drawFadeOverlay(this, (int) (fadeElapsed * 255
					/ GAME_OVER_FADE_DURATION));
	}

	/** Returns whether this frame was handled by the pause menu. */
	private boolean handlePauseInput() {
		// SCRUM-57: clicking outside the window or alt-tabbing during a level opens
		// the pause menu. It never resumes on its own; the player picks Resume.
		boolean focusLost = inputManager.consumeFocusLost();
		if (focusLost && !this.paused && !this.levelFinished) {
			togglePause();
			this.logger.info("Game paused: window lost focus");
		} else if (inputManager.isKeyDown(
				this.keyBindings.getKey(KeyBindings.Action.PAUSE))
				&& this.pauseKeyCooldown.checkFinished()) {
			togglePause();
			this.logger.info(this.paused ? "Game paused" : "Game resumed");
		}
		if (this.paused) {
			updatePauseMenu();
			return true;
		}
		return false;
	}

	/** Opens the pause menu, or closes it and resumes when it is already open. */
	private void togglePause() {
		if (this.paused)
			resumeGameplay();
		else {
			this.paused = true;
			if (this.cardLaserCharge != null) this.cardLaserCharge.cancel();
			this.cardLaserChargeProgress = 0.0;
			this.pauseStartedAt = System.currentTimeMillis();
			this.countdownPaused = !this.inputDelay.checkFinished();
			this.pauseSpaceReleased = !inputManager.isKeyDown(KeyEvent.VK_SPACE);
		}
		this.pauseKeyCooldown.reset();
		// Ghost Trail starts fresh after a pause. AUTHORED BY: VFX TEAM (Effection)
		if (this.ghostTrail != null)
			this.ghostTrail.clear();
		this.pauseSelection = PauseOption.RESUME;
		this.quitConfirmOpen = false;
	}

	/**
	 * Handles cursor movement and selection while the pause menu is open.
	 */
	private void updatePauseMenu() {
		if (!inputManager.isKeyDown(KeyEvent.VK_SPACE))
			this.pauseSpaceReleased = true;
		if (!this.pauseSelectionCooldown.checkFinished())
			return;
		// Ignore input until the Space press that opened or closed the
		// quit confirmation has been released.
		if (this.waitForSpaceRelease) {
			if (inputManager.isKeyDown(KeyEvent.VK_SPACE))
				return;
			this.waitForSpaceRelease = false;
		}

		if (this.quitConfirmOpen) {
			updateQuitConfirm();
			return;
		}

        boolean up = this.pauseUpRepeat.step(inputManager.isKeyDown(KeyEvent.VK_UP)
                || inputManager.isKeyDown(KeyEvent.VK_W));
        boolean down = this.pauseDownRepeat.step(inputManager.isKeyDown(KeyEvent.VK_DOWN)
                || inputManager.isKeyDown(KeyEvent.VK_S));

        if (up) {
            this.pauseSelection = this.pauseSelection.previous();
            MenuSounds.playMove();
        } else if (down) {
            this.pauseSelection = this.pauseSelection.next();
            MenuSounds.playMove();
		} else if (this.pauseSpaceReleased
				&& inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
			this.pauseSelectionCooldown.reset();
			confirmPauseSelection();
		}
	}

	/**
	 * Carries out whichever pause menu option the cursor was on.
	 */
	private void confirmPauseSelection() {
		switch (this.pauseSelection) {
			case RESUME:
				resumeGameplay();
				break;
			case CARDS:
				openCardSystem();
				break;
			case RESTART:
				restartLevel();
				break;
			case QUIT:
				// SCRUM-9: ask first, so a wrong press doesn't end the run.
				// The cursor starts on No, the safe answer.
				this.quitConfirmOpen = true;
				this.quitConfirmYes = false;
				this.waitForSpaceRelease = true;
				break;
			default:
				break;
		}
	}
	/** Opens card management without resuming or resetting the gameplay pause. */
	private void openCardSystem() {
		if (!Core.getCardSystem().isRunning())
			return;
		CardSystemScreen cardScreen = new CardSystemScreen(this.width,
				this.height, this.fps, Core.getCardSystem().api());
		cardScreen.initialize();
		cardScreen.run();
		// The original pause timestamp remains intact, so all gameplay timers
		// are shifted by the full pause duration when Resume is eventually chosen.
		this.waitForSpaceRelease = true;
		this.pauseSpaceReleased = false;
		this.pauseSelectionCooldown.reset();
		this.quitConfirmOpen = false;
	}

	/**
	 * Handles input while the "Quit to menu?" confirmation is open. Uses the
	 * same keys as the pause menu: W/S or the arrow keys move between Yes
	 * and No, and Space picks the highlighted answer (SCRUM-9).
	 */
	private void updateQuitConfirm() {
		if (inputManager.isKeyDown(KeyEvent.VK_UP)
				|| inputManager.isKeyDown(KeyEvent.VK_W)
				|| inputManager.isKeyDown(KeyEvent.VK_DOWN)
				|| inputManager.isKeyDown(KeyEvent.VK_S)) {
			// Only two answers, so up and down both switch between them.
			this.quitConfirmYes = !this.quitConfirmYes;
			MenuSounds.playMove();
			this.pauseSelectionCooldown.reset();
		} else if (inputManager.isKeyDown(KeyEvent.VK_SPACE)) {
			this.pauseSelectionCooldown.reset();
			if (this.quitConfirmYes) {
				quitToMenu();
			} else {
				// No: close the confirmation and show the pause menu again,
				// with the cursor still on "Quit to menu".
				this.quitConfirmOpen = false;
				this.waitForSpaceRelease = true;
			}
		}
	}

	/**
	 * Leaves the level and goes back to the title screen (SCRUM-8). Core
	 * keeps the run so it can be continued later (SCRUM-18). Continue
	 * restarts this level, so the coins picked up in it are taken back, like
	 * Restart; otherwise every quit and continue would pay them out again.
	 */
	private void quitToMenu() {
		this.quitConfirmOpen = false;
		refundCoinsCollectedThisLevel();
		this.livesAtQuit = this.lives;
		this.lives = 0;
		this.returnCode = 1;
		this.paused = false;
		this.isRunning = false;
	}

	/**
	 * Ends the level-start countdown now, so the level begins straight
	 * away (SCRUM-59). Does nothing once the countdown is over.
	 *
	 * @return True if the countdown was running and has been skipped.
	 */
	private boolean skipCountdown() {
		if (this.inputDelay.checkFinished() || this.levelFinished)
			return false;
		this.inputDelay.finish();
		this.skipPressHeld = true;
		this.gameStartTime = System.currentTimeMillis() - INPUT_DELAY;
		// The level-start warp lands on "GO!", which is now; until then it
		// hides the ship. A fresh WarpIn has nothing planned but still plays
		// the respawn warp after a lost life.
		if (this.warpIn != null)
			this.warpIn = new engine.WarpIn();
		this.logger.info("Countdown skipped");
		return true;
	}

	/** Resumes the level without consuming paused cooldown time. */
	private void resumeGameplay() {
		if (this.paused) {
			long pausedMilliseconds = System.currentTimeMillis() - this.pauseStartedAt;
			this.ship.resumeAfterPause(pausedMilliseconds);
			if (this.countdownPaused) {
				this.inputDelay.delayBy(pausedMilliseconds);
				this.gameStartTime += pausedMilliseconds;
				this.enemyShipSpecialCooldown.delayBy(pausedMilliseconds);
				if (this.warpIn != null)
					this.warpIn.delayBy(pausedMilliseconds);
			}
			if (this.midBoss != null)
				this.midBoss.resumeAfterPause(pausedMilliseconds);
			if (this.enemyShipFormation != null) // Lancer charge (SCRUM-28)
				this.enemyShipFormation.resumeAfterPause(pausedMilliseconds);
		}
		this.paused = false;
		this.pauseStartedAt = 0;
		this.countdownPaused = false;
	}
	/**
	 * Picks the background music for the current level: one theme per boss,
	 * the normal game music otherwise.
	 *
	 * @return Music track for this level.
	 */
	private Sound levelBgm() {
		if (engine.BossIntro.forLevel(this.level) == null)
			return Sound.BGM_GAME;
		switch (this.level) {
			case 5:
				return Sound.BGM_BOSS_LEVEL5;
			case 10:
				return Sound.BGM_BOSS_LEVEL10;
			case 15:
				return Sound.BGM_BOSS_LEVEL15;
			default:
				return Sound.BGM_BOSS_LEVEL20;
		}
	}

	/**
	 * Plays the boss sound after the boss took damage: its death sound if
	 * that hit emptied its HP, otherwise its hit sound. The level 20 boss
	 * only counts as destroyed after its revive, so its death sound plays
	 * on the real final hit.
	 */
	private void playBossDamageSound() {
		// Level 20 boss: stay silent while it revives (it can't take damage),
		// but still sound the hit that starts the revive.
		boolean reviving = this.midBoss.isReviving();
		boolean wasReviving = this.bossWasReviving;
		this.bossWasReviving = reviving;
		if (reviving && wasReviving)
			return;
		Sound sound;
		if (this.midBoss.isDestroyed()) {
			switch (this.level) {
				case 5: sound = Sound.BOSS_LEVEL5_DEATH; break;
				case 10: sound = Sound.BOSS_LEVEL10_DEATH; break;
				case 15: sound = Sound.BOSS_LEVEL15_DEATH; break;
				case 20: case 25: sound = Sound.BOSS_LEVEL20_DEATH; break;
				default: return;
			}
		} else {
			switch (this.level) {
				case 5: sound = Sound.BOSS_LEVEL5_HIT; break;
				case 10: sound = Sound.BOSS_LEVEL10_HIT; break;
				case 15: sound = Sound.BOSS_LEVEL15_HIT; break;
				case 20: case 25: sound = Sound.BOSS_LEVEL20_HIT; break;
				default: return;
			}
		}
		SoundManager.getInstance().playSfx(sound);
	}

	/**
	 * Builds the boss of a boss level (SCRUM-93): stage 5 WARDEN-5
	 * (SCRUM-120), stage 10 ECLIPSE (SCRUM-121), stage 15 HIVE WARDEN
	 * (SCRUM-122) and stage 20 ECLIPSE PRIME (SCRUM-123).
	 *
	 * @return The boss for the current level.
	 */
	private Boss createBoss() {
		switch (this.level) {
			case 5:
				return new Warden(this.width / 2);
			case 10:
				return new Eclipse(this.width / 2);
			case 15:
				return new HiveWarden(this.width / 2);
			case 20:
				return new EclipsePrime(this.width / 2);
			case 25:
				return new Dreadnought(this.width / 2, this.width);
			default:
				return new FinalBoss(this.width / 2 - 24, 60,
						DrawManager.SpriteType.FinalBoss1);
		}
	}

	/**
	 * Restarts the current level: score, lives, bullets shot, ships
	 * destroyed and pending diamonds go back to what they were when the
	 * level began, and every on-screen element is rebuilt from scratch.
	 */
	private void restartLevel() {
		this.score = this.initialScore;
		this.lives = this.initialLives;
		this.bulletsShot = this.initialBulletsShot;
		this.shipsDestroyed = this.initialShipsDestroyed;
		this.pendingDiamonds = this.initialPendingDiamonds;
		refundCoinsCollectedThisLevel();
		this.tookDamage = false; // a restarted level can still be flawless
		this.levelFinished = false;
		initialize();
		this.paused = false;
	}

	/**
	 * Draws the elements associated with the screen.
	 */
	/** Draws the set bonus effects around the ship (SCRUM-84). */
	private void drawSetBonus() {
		long now = System.currentTimeMillis();
		boolean shipShown = !this.ship.isDestroyed() && !this.levelFinished;
		if (this.dashBonus != null) {
			long sinceDash = now - this.dashBonus.getLastDash();
			if (this.dashBonus.getLastDash() != 0 && sinceDash < 150)
				SetBonusArt.drawDashTrail(drawManager, this.ship,
						this.dashFromX, this.dashFromY, sinceDash / 150.0);
			if (this.setShieldUp && shipShown)
				SetBonusArt.drawSetShield(drawManager, this.ship);
			if (shipShown)
				SetBonusArt.drawCooldownBar(drawManager, this.ship,
						this.dashBonus.readiness(now), SetBonusArt.SET_A_COLOR);
		}
		if (this.slashChant != null) {
			if (this.slashChant.isSlashActive() && !this.levelFinished)
				SetBonusArt.drawSlash(drawManager, this.slashChant);
			if (this.slashChant.isChanting() && shipShown)
				SetBonusArt.drawChantBox(drawManager, this.ship,
						this.slashChant.getLine(now), this.width);
			if (shipShown)
				SetBonusArt.drawCooldownBar(drawManager, this.ship,
						this.slashChant.readiness(now), SetBonusArt.SET_B_COLOR);
		}
	}

	/** Draws the eight equipped card copies below the pause menu. */
	private void drawPausedCardLoadout() {
		if (!Core.getCardSystem().isRunning())
			return;
		CardAPI api = Core.getCardSystem().api();
		Graphics2D graphics = drawManager.getBackBufferGraphics2D();
		graphics.setColor(Color.GREEN);
		graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
		String title = "CURRENT LOADOUT  " + api.getEquippedCount() + "/"
				+ api.getLoadoutCapacity();
		int titleWidth = graphics.getFontMetrics().stringWidth(title);
		int titleY = this.height * 2 / 3 + 10;
		graphics.drawString(title, (this.width - titleWidth) / 2, titleY);
		this.cardUI.drawLoadout(graphics, api.getLoadoutSlots(), api,
				18, titleY + 7, this.width - 36, 42);
	}

	/** Draws living Necromancy allies as small friendly pixel ships. */
	private void drawCardAllies() {
		CardAPI api = Core.getCardSystem().api();
		if (!api.isRunning() || api.getStatus().getActiveAllies() == 0) return;
		Graphics2D graphics = drawManager.getBackBufferGraphics2D();
		for (CardAPI.TemporaryAllySnapshot ally : api.getActiveAllies()) {
			int x = (int) Math.round(ally.getX());
			int y = (int) Math.round(ally.getY());
			int[] xs = { x, x + 7, x + 14, x + 10, x + 4 };
			int[] ys = { y + 12, y, y + 12, y + 16, y + 16 };
			graphics.setColor(new Color(94, 245, 184));
			graphics.fillPolygon(xs, ys, xs.length);
			graphics.setColor(new Color(220, 255, 245));
			graphics.drawPolygon(xs, ys, xs.length);
			graphics.drawLine(x + 7, y + 5, x + 7, y + 13);
		}
	}

	/** Briefly renders the last piercing beam and its charge progress. */
	private void drawCardLaserBeam() {
		if (this.activeCardLaserBeam == null
				|| System.currentTimeMillis() > this.activeCardLaserBeamUntil) {
			this.activeCardLaserBeam = null;
			return;
		}
		Graphics2D graphics = drawManager.getBackBufferGraphics2D();
		graphics.setStroke(new BasicStroke(6.0f));
		graphics.setColor(new Color(65, 210, 255, 120));
		graphics.drawLine((int) Math.round(this.activeCardLaserBeam.getStartX()),
				(int) Math.round(this.activeCardLaserBeam.getStartY()),
				(int) Math.round(this.activeCardLaserBeam.getEndX()),
				(int) Math.round(this.activeCardLaserBeam.getEndY()));
		graphics.setStroke(new BasicStroke(2.0f));
		graphics.setColor(new Color(230, 255, 255, 230));
		graphics.drawLine((int) Math.round(this.activeCardLaserBeam.getStartX()),
				(int) Math.round(this.activeCardLaserBeam.getStartY()),
				(int) Math.round(this.activeCardLaserBeam.getEndX()),
				(int) Math.round(this.activeCardLaserBeam.getEndY()));
	}

	/** Keeps active card controls visible without taking over the HUD. */
	private void drawCardIndicators() {
		Graphics2D graphics = drawManager.getBackBufferGraphics2D();
		long now = System.currentTimeMillis();
		if (this.cardLaserCharge != null && this.cardLaserCharge.isPressed()) {
			int barWidth = Math.min(150, this.width / 3);
			int barX = (this.width - barWidth) / 2;
			int barY = 92;
			graphics.setColor(new Color(15, 22, 38, 220));
			graphics.fillRect(barX, barY, barWidth, 9);
			graphics.setColor(new Color(80, 210, 255));
			graphics.fillRect(barX + 1, barY + 1,
					Math.max(0, Math.min(barWidth - 2,
							(int) Math.round((barWidth - 2) * this.cardLaserChargeProgress))), 7);
			graphics.setColor(Color.WHITE);
			graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 9));
			String chargingLabel = "LASER CHARGING";
			graphics.drawString(chargingLabel, (this.width
					- graphics.getFontMetrics().stringWidth(chargingLabel)) / 2, barY - 4);
		}
		if (this.cardNotice != null && !this.cardNotice.isEmpty() && now <= this.cardNoticeUntil) {
			graphics.setColor(new Color(160, 245, 205));
			graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
			graphics.drawString(this.cardNotice, (this.width
							- graphics.getFontMetrics().stringWidth(this.cardNotice)) / 2,
					this.height - 58);
		}
		CardAPI api = Core.getCardSystem().api();
		CardAPI.CardInfo doom = api.isRunning() ? api.getCard("doom") : null;
		if (doom != null && doom.isEquipped() && !this.levelFinished) {
			graphics.setColor(new Color(235, 170, 190));
			graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 9));
			graphics.drawString(this.keyBindings.keyName(KeyBindings.Action.DOOM)
					+ ": ACTIVATE DOOM", this.width - 154, 94);
		}
	}

	private void draw() {
		drawManager.initDrawing(this);
		drawManager.drawStageBackground(this.background, this.midBoss); // SCRUM-119

		if (!this.paused) {
			// Screen shake: move game world only. AUTHORED BY: VFX TEAM (Effection)
			this.screenShake.update();
			drawManager.setWorldOffset(this.screenShake.getOffsetX(),
					this.screenShake.getOffsetY());

			// Ship, enemies, bullets and falling coins are hidden while
			// paused, so the pause menu isn't cluttered by the frozen
			// battlefield behind it - only the top HUD stays visible.
			// Warp In draws the ship itself while it beams in. AUTHORED BY: VFX TEAM (Effection)
			boolean warping = this.warpIn != null
					&& this.warpIn.update(this.ship, this.lives > 0);
			// Ghost Trail behind the ship, gone once the level ends (game over or level clear).
			// AUTHORED BY: VFX TEAM (Effection)
			if (this.ghostTrail != null && (this.levelFinished || warping))
				this.ghostTrail.clear();
			else if (this.ghostTrail != null)
				this.ghostTrail.draw(drawManager, this.ship,
						this.skin.colorAt(System.currentTimeMillis()),
						engine.GhostTrail.isBoosting(this.items));
			if (!warping)
				drawManager.drawEntity(this.ship, this.ship.getPositionX(),
						this.ship.getPositionY());
			drawManager.drawWarpIn(this.warpIn, this.ship,
					this.skin.colorAt(System.currentTimeMillis()),
					SEPARATION_LINE_HEIGHT);
			if (this.warpIn != null && this.warpIn.takeImpact())
				this.screenShake.trigger();
			drawManager.drawItemShield(this.ship, this.items); // Item System (Team CS)
			drawSetBonus(); // SCRUM-84
			if (this.enemyShipSpecial != null)
				drawManager.drawEntity(this.enemyShipSpecial,
						this.enemyShipSpecial.getPositionX(),
						this.enemyShipSpecial.getPositionY());

			if (this.midBoss != null) {
				if (this.midBoss.isVisible()
						&& !this.midBoss.drawSelf(drawManager))
					drawManager.drawEntity((Entity) this.midBoss,
							this.midBoss.getPositionX(), this.midBoss.getPositionY());
				this.midBoss.drawWarnings(drawManager);
			} else {
				this.enemyShipFormation.draw();
			}
			drawCardAllies();

			// Hit sparkles move with the game world.
			drawManager.drawParticles(this, this.particles,
					SEPARATION_LINE_HEIGHT);
			drawManager.drawLightningChain(this.lightningChain);

			for (Bullet bullet : this.bullets) {
				// Comet trail, player bullets only. AUTHORED BY: VFX TEAM (Effection)
				if (this.cometTrailOn && bullet.getSpeed() < 0)
					drawManager.drawBulletTrail(bullet);
				drawManager.drawEntity(bullet, bullet.getPositionX(),
						bullet.getPositionY());
			}
			drawCardLaserBeam();
			// Stop shake offset before full-screen dim.
			drawManager.setWorldOffset(0, 0);
			// Damage dim (under HUD, so score/lives stay bright). AUTHORED BY: VFX TEAM (Effection)
			drawManager.drawDamageDim(this, this.damageDim);

			// Coins are part of the game world, so they shake too.
			drawManager.setWorldOffset(this.screenShake.getOffsetX(),
					this.screenShake.getOffsetY());
			for (Coin coin : this.coins)
				drawManager.drawCoin(coin, coin.getPositionX(),
						coin.getPositionY());
			this.meteors.draw(drawManager); // VFX TEAM (Effection): draws the meteor and its diamonds
			this.debris.draw(drawManager); // Debris Field (SCRUM-91)
			if (this.playerZone != null) // Zone boundary (SCRUM-92)
				drawManager.drawHorizontalLine(this,
						this.playerZone.getTop() - 2);
			drawManager.drawItemDrops(this.items); // Item System (Team CS)
			// HUD must stay still: remove shake offset.
			drawManager.setWorldOffset(0, 0);
		}

		// Points popups (above the dim, under the HUD). AUTHORED BY: VFX TEAM (Effection)
		drawManager.drawPointsEffect(this, this.pointsEffect);

		// Interface.
		drawManager.drawScore(this, this.score);
		drawManager.drawLives(this, this.lives);
		drawManager.drawLevel(this, this.level);
		// Explicit Y (36, not the 25 default): the level indicator now
		// sits centred at y=14, and the coin icon is tall enough that at
		// y=25 it climbs into the level text above it. Dropping it to its
		// own row below clears both.
		drawManager.drawCoinBalance(this, CurrencyManager.getInstance()
				.getCoins(), 36);
		drawManager.drawDiamonds(this,
				engine.DiamondManager.getInstance().getDiamonds(), this.score);
		drawManager.drawHorizontalLine(this, SEPARATION_LINE_HEIGHT - 1);
		drawManager.drawItemHud(this, this.items); // Item System (Team CS)
		drawCardIndicators();
		// Boss health bar: fixed overlay a row below the item HUD slots
		// (y 43-75, Team CS), so the two never collide.
		drawManager.drawBossHealthBar(this, this.midBoss, 82);
		// Low-health glitch (covers game + HUD). AUTHORED BY: VFX TEAM (Effection)
		this.glitch.setEnabled(this.lowHealthActive && !this.levelFinished);
		drawManager.drawGlitch(this, this.glitch);

		if (this.paused) {
			if (this.quitConfirmOpen) {
				drawManager.drawQuitConfirm(this, this.quitConfirmYes);
			} else {
				String[] options = { PauseOption.RESUME.getLabel(),
						PauseOption.CARDS.getLabel(),
						PauseOption.RESTART.getLabel(),
						PauseOption.QUIT.getLabel() };
				drawManager.drawPauseMenu(this, options,
						this.pauseSelection.ordinal());
				drawPausedCardLoadout();
			}
			drawManager.drawKeyHints(this,
					"w+s / arrows to move, space to select, "
							+ this.keyBindings.keyName(KeyBindings.Action.PAUSE)
							+ " to resume");
		}

		// Countdown to game start (skipped while paused, so the pause menu
		// stays visible instead of being painted over).
		if (!this.paused && !this.inputDelay.checkFinished()) {
			int countdown = (int) ((INPUT_DELAY
					- (System.currentTimeMillis()
					- this.gameStartTime)) / 1000);
			engine.BossIntro bossIntro = engine.BossIntro.forLevel(this.level);
			if (bossIntro != null && this.midBoss != null && countdown >= 4)
				// Boss intro card instead of "Level N" (SCRUM-94).
				drawManager.drawBossIntro(this, bossIntro,
						this.midBoss.getMaxHp());
			else
				drawManager.drawCountDown(this, this.level, countdown,
						this.bonusLife);
			drawManager.drawHorizontalLine(this, this.height / 2 - this.height
					/ 12);
			drawManager.drawHorizontalLine(this, this.height / 2 + this.height
					/ 12);
			drawManager.drawItemHint(this, this.items); // Item System (Team CS)
			drawManager.drawKeyHints(this, "space to skip, "
					+ this.keyBindings.keyName(KeyBindings.Action.PAUSE)
					+ " to pause");
		}


		// Game over animation. AUTHORED BY: VFX TEAM (Effection)
		if (this.shrinkingEnemies != null)
			drawShrinkingEnemies();
		if (this.showGameOverText)
			drawGameOverSequence();

		// Draw the notification after every gameplay and HUD element.
		if (this.unlockedAchievement != null)
			drawManager.drawAchievementUnlocked(this, this.unlockedAchievement,
					System.currentTimeMillis() - this.achievementPopupStartedAt,
					ACHIEVEMENT_POPUP_INTERVAL, ACHIEVEMENT_POPUP_SLIDE_IN,
					ACHIEVEMENT_POPUP_SLIDE_OUT);

		drawManager.completeDrawing(this);
	}

	/**
	 * Scatters sparkles from the center of a destroyed ship.
	 * Must be called BEFORE the ship is destroyed, while its position and
	 * size are still valid.
	 * AUTHORED BY: VFX TEAM (Effection)
	 *
	 * @param ship
	 *            Ship that was destroyed.
	 */
	private void spawnSparkles(final EnemyShip ship) {
		float centerX = ship.getPositionX() + ship.getWidth() / 2f;
		float centerY = ship.getPositionY() + ship.getHeight() / 2f;
		for (int i = 0; i < 14; i++) {
			Color color = SPARKLE_COLORS[(int) (Math.random()
					* SPARKLE_COLORS.length)];
			this.particles.add(new Particle(centerX, centerY, color));
		}
	}

	/**
	 * Moves the sparkles and removes the ones that faded away or left the
	 * play area. Called every frame, outside the levelFinished gate, so
	 * sparkles keep fading after a level ends instead of piling up.
	 * Removal happens after the update loop, never during iteration.
	 * AUTHORED BY: VFX TEAM (Effection)
	 */
	private void updateParticles() {
		for (Particle particle : this.particles)
			particle.update();
		this.particles.removeIf(particle -> particle.isDead()
				|| !particle.isInside(0, SEPARATION_LINE_HEIGHT,
				this.width, this.height));
	}

	/**
	 * Cleans bullets that go off screen.
	 */
	private void cleanBullets() {
		Set<Bullet> recyclable = new HashSet<Bullet>();
		for (Bullet bullet : this.bullets) {
			bullet.update();
			if (bullet.getPositionY() < SEPARATION_LINE_HEIGHT
					|| bullet.getPositionY() > this.height
					|| bullet.getPositionX() + bullet.getWidth() < 0
					|| bullet.getPositionX() > this.width)
				recyclable.add(bullet);
		}
		this.bullets.removeAll(recyclable);
		for (Bullet bullet : recyclable) this.cardRicochetTrackers.remove(bullet);
		BulletPool.recycle(recyclable);
	}

	/**
	 * Manages collisions between bullets and ships.
	 */
	private void manageCollisions() {
		Set<Bullet> recyclable = new HashSet<Bullet>();
		for (Bullet bullet : this.bullets) {
			if (this.debris.absorb(bullet)) { // Debris Field (SCRUM-91)
				recyclable.add(bullet);
				continue;
			}
			// Ricochet projectiles remain friendly even when a bounce sends them downward.
			if (bullet.getSpeed() > 0 && !this.cardRicochetTrackers.containsKey(bullet)) {
				if (checkCollision(bullet, this.ship) && !this.levelFinished) {
					recyclable.add(bullet);
					hitPlayer();
				}
			} else {
				if (this.midBoss != null) {
					// Boss parts such as shield drones take the shot first (SCRUM-122).
					int partPoints = this.midBoss.isDestroyed() ? -1
							: this.midBoss.hitPart(bullet);
					if (partPoints >= 0) {
						addCardAdjustedScore(partPoints);
						recyclable.add(bullet);
					} else if (this.midBoss != null
							&& !this.midBoss.isDestroyed()
							&& checkCollision(bullet, (Entity) this.midBoss)) {
						addCardAdjustedScore(this.midBoss.manageCollisionsBoss(bullet));
						playBossDamageSound();
						if (this.midBoss.isDestroyed()) {
							this.shipsDestroyed++;
							this.screenShake.trigger();
							showUnlockedAchievement(Core.getAchievementManager()
									.recordBossDefeated());
							showUnlockedAchievement(Core.getAchievementManager()
									.recordEnemyDefeated());
						}
						if (!tryCardRicochet(bullet, "card-boss")) recyclable.add(bullet);
					}
				} else {
					boolean hasRicochet = this.cardRicochetTrackers.containsKey(bullet);
					for (EnemyShip enemyShip : this.enemyShipFormation) {
						if (!enemyShip.isDestroyed()
								&& checkCollision(bullet, enemyShip)) {
							boolean defeated = enemyShip.takeDamage(1);
							if (defeated) {
								defeatEnemy(enemyShip);
							} else {
								SoundManager.getInstance().playSfx(Sound.ENEMY_HIT);
							}
							// Normal wide projectiles preserve the existing multi-target
							// behaviour. Ricochet projectiles redirect once, then seek
							// their next target on a later frame.
							boolean ricocheted = tryCardRicochet(bullet, enemyShip);
							if (ricocheted) break;
							recyclable.add(bullet);
							if (hasRicochet) break;
						}
					}
				}
				if (this.enemyShipSpecial != null
						&& !this.enemyShipSpecial.isDestroyed()
						&& checkCollision(bullet, this.enemyShipSpecial)) {
					EnemyShip special = this.enemyShipSpecial;
					defeatSpecialShip(special);
					if (!tryCardRicochet(bullet, special)) recyclable.add(bullet);
				}
				// Bonus meteor: only player bullets hit it. VFX TEAM (Effection)
				if (!recyclable.contains(bullet) && this.meteors.tryHit(bullet))
					recyclable.add(bullet);
			}
		}
		this.bullets.removeAll(recyclable);
		for (Bullet bullet : recyclable) this.cardRicochetTrackers.remove(bullet);
		BulletPool.recycle(recyclable);
		this.debris.releaseShrapnel(this.bullets); // Debris Field (SCRUM-91)
		// Lasers and missiles of the level 25 boss hit like bullets.
		if (this.midBoss != null && !this.levelFinished
				&& this.midBoss.hitsPlayer(this.ship))
			hitPlayer();
	}

	/**
	 * Takes a life from the player for an enemy hit, unless the ship is
	 * already exploding or a shield blocks the hit.
	 */
	private void hitPlayer() {
		if (this.ship.isDestroyed()
				|| this.items.tryBlockHit() // Shield item (Team CS)
				|| tryBlockWithSetShield()) // Set A shield (SCRUM-84)
			return;
		this.ship.destroy();
		if (this.slashChant != null) // a hit breaks the Set B chant (SCRUM-84)
			this.slashChant.cancel();
		this.lives--;
		PlayerSounds.playHit(this.lives);
		this.tookDamage = true; // Survivor tiers (Mantis)
		GameEvents.emit(GameEvents.Type.PLAYER_HIT, this.lives); // AUTHORED BY: VFX TEAM (Effection)
		this.logger.info("Hit on player ship, " + this.lives
				+ " lives remaining.");
	}

	/**
	 * Gives the rewards for a formation enemy that was just killed and removes
	 * it: score, sparkles, coin drop, achievements. Used by bullets and by the
	 * Set B slash (SCRUM-84).
	 */
	private void defeatEnemy(final EnemyShip enemyShip) {
		if (enemyShip == this.enemyShipSpecial) {
			defeatSpecialShip(enemyShip);
			return;
		}
		int itemAdjustedScore = this.items.scoreFor(enemyShip.getPointValue());
		addCardAdjustedScore(itemAdjustedScore);
		this.shipsDestroyed++;
		spawnSparkles(enemyShip);
		this.enemyShipFormation.destroy(enemyShip);
		if (this.lightningOn) // Lightning Chain. AUTHORED BY: VFX TEAM (Effection)
			this.lightningChain.onKill(
					enemyShip.getPositionX() + enemyShip.getWidth() / 2,
					enemyShip.getPositionY() + enemyShip.getHeight() / 2,
					aliveEnemyCenters());
		this.screenShake.trigger();
		this.pointsEffect.spawn(
				enemyShip.getPositionX() + enemyShip.getWidth() / 2,
				enemyShip.getPositionY() + enemyShip.getHeight() / 2,
				enemyShip.getPointValue());
		queueScoreBoostPopup(enemyShip, false); // Item System (Team CS)
		maybeDropCoin(enemyShip);
		this.items.onEnemyDefeated(enemyShip, false);
		applyCardEnemyDefeatEffects(enemyShip);
		showUnlockedAchievement(Core.getAchievementManager()
				.recordEnemyDefeated());
	}

	/**
	 * Handles a special-ship kill from bullets, Laser Conversion or Necromancy.
	 * The one-shot guard prevents duplicate score, drops and achievement credit
	 * when multiple attack sources resolve against the same ship in one frame.
	 */
	private void defeatSpecialShip(final EnemyShip special) {
		if (special == null || special != this.enemyShipSpecial
				|| this.specialShipDefeatProcessed) return;
		this.specialShipDefeatProcessed = true;
		addCardAdjustedScore(this.items.scoreFor(special.getPointValue()));
		this.shipsDestroyed++;
		spawnSparkles(special);
		special.destroy();
		this.screenShake.trigger();
		this.pointsEffect.spawnBonus(
				special.getPositionX() + special.getWidth() / 2,
				special.getPositionY() + special.getHeight() / 2,
				special.getPointValue());
		queueScoreBoostPopup(special, true);
		dropCoin(special, BONUS_COIN_VALUE);
		this.items.onEnemyDefeated(special, true);
		applyCardEnemyDefeatEffects(special);
		showUnlockedAchievement(Core.getAchievementManager().recordEnemyDefeated());
		this.enemyShipSpecialExplosionCooldown.reset();
	}

	/** Applies Score Matrix to all score earned from enemy and boss hits. */
	private void addCardAdjustedScore(final int baseScore) {
		double multiplier = Core.getCardSystem().api()
				.getActiveEffects().getScoreMultiplier();
		addScore((int) Math.round(baseScore * multiplier));
	}

	/** Applies the two enemy-defeat card procs to the game's life counter and ally manager. */
	private void applyCardEnemyDefeatEffects(final EnemyShip enemyShip) {
		CardAPI api = Core.getCardSystem().api();
		CardAPI.EffectSnapshot effects = api.getActiveEffects();
		if (effects.getLifestealChance() > 0.0) {
			CardAPI.LifestealResult result = api.rollLifestealOnEnemyDefeated(
					this.lives, CARD_LIFE_CAP);
			if (result.getRestoredHealth() > 0) {
				this.lives = result.getResultingHealth();
				this.cardNotice = "LIFESTEAL +" + result.getRestoredHealth() + " LIFE";
				this.cardNoticeUntil = System.currentTimeMillis() + 1600L;
			}
		}
		if (effects.getNecromancyChance() > 0.0 && enemyShip != null) {
			double x = enemyShip.getPositionX() + enemyShip.getWidth() / 2.0;
			double y = enemyShip.getPositionY() + enemyShip.getHeight() / 2.0;
			CardAPI.EnemyBlueprint blueprint = new CardAPI.EnemyBlueprint(
					enemyShip.getSpriteType().name(), x, y,
					Math.max(1, enemyShip.getMaxHealth()), 1,
					110.0, 900L, 26.0, 260.0);
			CardAPI.TemporaryAlly ally = api.trySummonTemporaryAlly(
					blueprint, System.currentTimeMillis());
			if (ally != null) {
				this.cardNotice = "NECROMANCY - ALLY SUMMONED";
				this.cardNoticeUntil = System.currentTimeMillis() + 1600L;
			}
		}
	}

	/** Stable identity string for one live enemy object. */
	private static String cardEnemyTargetId(final EnemyShip enemyShip) {
		return "card-enemy-" + System.identityHashCode(enemyShip);
	}

	/** Builds fresh hostile snapshots for Ricochet, laser and temporary-ally targeting. */
	private List<CardAPI.CombatTarget> cardHostileTargets() {
		List<CardAPI.CombatTarget> targets = new ArrayList<CardAPI.CombatTarget>();
		if (this.enemyShipFormation != null) {
			for (EnemyShip enemyShip : this.enemyShipFormation) {
				if (enemyShip == null || enemyShip.isDestroyed() || enemyShip.getHealth() <= 0) continue;
				targets.add(new CardAPI.CombatTarget(cardEnemyTargetId(enemyShip),
						enemyShip.getPositionX() + enemyShip.getWidth() / 2.0,
						enemyShip.getPositionY() + enemyShip.getHeight() / 2.0,
						Math.max(enemyShip.getWidth(), enemyShip.getHeight()) / 2.0, true, true));
			}
		}
		if (this.enemyShipSpecial != null && !this.enemyShipSpecial.isDestroyed()) {
			EnemyShip special = this.enemyShipSpecial;
			targets.add(new CardAPI.CombatTarget(cardEnemyTargetId(special),
					special.getPositionX() + special.getWidth() / 2.0,
					special.getPositionY() + special.getHeight() / 2.0,
					Math.max(special.getWidth(), special.getHeight()) / 2.0, true, true));
		}
		if (this.midBoss != null && !this.midBoss.isDestroyed()) {
			Entity boss = (Entity) this.midBoss;
			targets.add(new CardAPI.CombatTarget("card-boss",
					boss.getPositionX() + boss.getWidth() / 2.0,
					boss.getPositionY() + boss.getHeight() / 2.0,
					Math.max(boss.getWidth(), boss.getHeight()) / 2.0, true, true));
		}
		return targets;
	}

	private EnemyShip findCardEnemy(final String targetId) {
		if (targetId == null) return null;
		if (this.enemyShipFormation != null) {
			for (EnemyShip enemyShip : this.enemyShipFormation)
				if (targetId.equals(cardEnemyTargetId(enemyShip)) && !enemyShip.isDestroyed()) return enemyShip;
		}
		if (this.enemyShipSpecial != null && !this.enemyShipSpecial.isDestroyed()
				&& targetId.equals(cardEnemyTargetId(this.enemyShipSpecial))) return this.enemyShipSpecial;
		return null;
	}

	/** Redirects a Ricochet projectile to the nearest unhit hostile after a collision. */
	private boolean tryCardRicochet(final Bullet bullet, final EnemyShip hitEnemy) {
		return hitEnemy != null && tryCardRicochet(bullet, cardEnemyTargetId(hitEnemy));
	}

	/** Handles both ordinary enemies and the boss target's stable ID. */
	private boolean tryCardRicochet(final Bullet bullet, final String hitId) {
		CardAPI.RicochetTracker tracker = this.cardRicochetTrackers.get(bullet);
		if (tracker == null || hitId == null) return false;
		if (tracker.getHitTargets().isEmpty()) tracker.rememberInitialHit(hitId);
		CardAPI.CombatTarget next = tracker.selectNextTarget(
				bullet.getPositionX() + bullet.getWidth() / 2.0,
				bullet.getPositionY() + bullet.getHeight() / 2.0,
				cardHostileTargets(), CARD_RICOCHET_RANGE);
		if (next == null) {
			this.cardRicochetTrackers.remove(bullet);
			return false;
		}
		double dx = next.getX() - (bullet.getPositionX() + bullet.getWidth() / 2.0);
		double dy = next.getY() - (bullet.getPositionY() + bullet.getHeight() / 2.0);
		double distance = Math.sqrt(dx * dx + dy * dy);
		if (distance <= 0.0001) return false;
		double speed = Math.max(1.0, Math.sqrt(
				bullet.getSpeedX() * bullet.getSpeedX() + bullet.getSpeed() * bullet.getSpeed()));
		bullet.setSpeedX((int) Math.round(speed * dx / distance));
		bullet.setSpeed((int) Math.round(speed * dy / distance));
		return true;
	}

	/** Fires and resolves one piercing Laser Conversion beam against live targets. */
	private void fireCardLaser(final CardAPI.LaserBeam beam) {
		this.activeCardLaserBeam = beam;
		this.activeCardLaserBeamUntil = System.currentTimeMillis() + 220L;
		List<String> hitIds = beam.findHitTargets(cardHostileTargets());
		for (String targetId : hitIds) {
			if ("card-boss".equals(targetId)) {
				if (this.midBoss != null && !this.midBoss.isDestroyed()) {
					addCardAdjustedScore(this.midBoss.manageCollisionsBoss(null));
					playBossDamageSound();
					if (this.midBoss.isDestroyed()) {
						this.shipsDestroyed++;
						showUnlockedAchievement(Core.getAchievementManager().recordBossDefeated());
						showUnlockedAchievement(Core.getAchievementManager().recordEnemyDefeated());
					}
				}
				continue;
			}
			EnemyShip enemyShip = findCardEnemy(targetId);
			if (enemyShip != null && enemyShip.takeDamage(
					Math.max(1, (int) Math.round(beam.getDamageMultiplier())))) {
				if (enemyShip == this.enemyShipSpecial) {
					defeatSpecialShip(enemyShip);
				} else {
					defeatEnemy(enemyShip);
				}
			}
		}
	}

	/** Advances Necromancy allies and applies their returned attack actions to real enemies. */
	private void updateCardAllies() {
		CardAPI api = Core.getCardSystem().api();
		if (!api.isRunning() || api.getStatus().getActiveAllies() == 0) return;
		List<CardAPI.AllyAction> actions = api.updateTemporaryAllies(
				System.currentTimeMillis(),
				this.ship.getPositionX() + this.ship.getWidth() / 2.0,
				this.ship.getPositionY() + this.ship.getHeight() / 2.0,
				cardHostileTargets());
		for (CardAPI.AllyAction action : actions) {
			if (action.getType() != CardAPI.AllyAction.Type.ATTACK) continue;
			if ("card-boss".equals(action.getTargetId())) {
				if (this.midBoss != null && !this.midBoss.isDestroyed()) {
					addCardAdjustedScore(this.midBoss.manageCollisionsBoss(null));
					playBossDamageSound();
					if (this.midBoss.isDestroyed()) {
						this.shipsDestroyed++;
						showUnlockedAchievement(Core.getAchievementManager().recordBossDefeated());
						showUnlockedAchievement(Core.getAchievementManager().recordEnemyDefeated());
					}
				}
				continue;
			}
			EnemyShip target = findCardEnemy(action.getTargetId());
			if (target != null && target.takeDamage(action.getDamage())) defeatEnemy(target);
		}
	}

	/** Handles the deliberate F-key activation of the equipped single-use Doom card. */
	private boolean tryActivateDoom(final CardAPI api) {
		CardAPI.DoomResult result = api.activateDoom(this.level,
				CardIntegration.getCampaignBossLevels());
		this.cardNotice = result.getMessage();
		this.cardNoticeUntil = System.currentTimeMillis() + 2400L;
		if (!result.isActivated()) return false;
		this.doomDestinationLevel = result.getDestinationLevel();
		this.levelFinished = true;
		this.screenFinishedCooldown.reset();
		if (this.cardLaserCharge != null) this.cardLaserCharge.cancel();
		this.cardLaserChargeProgress = 0.0;
		return true;
	}

	/** Moves the Set B slash and cuts what it reaches (SCRUM-84). */
	private void updateSlash() {
		this.slashChant.moveSlash(System.currentTimeMillis(), SEPARATION_LINE_HEIGHT);
		if (!this.slashChant.isSlashActive())
			return;
		if (this.midBoss != null) {
			Entity boss = (Entity) this.midBoss;
			if (!this.midBoss.isDestroyed()
					&& this.slashChant.touches(boss.getPositionX(), boss.getPositionY(),
					boss.getWidth(), boss.getHeight())
					&& this.slashChant.takeBossHit()) {
				// Heavy damage, not a kill: a few hits at once, like that many bullets.
				for (int i = 0; i < SlashChant.BOSS_DAMAGE && !this.midBoss.isDestroyed(); i++)
					addCardAdjustedScore(this.midBoss.manageCollisionsBoss(null));
				playBossDamageSound();
				this.screenShake.trigger();
				if (this.midBoss.isDestroyed()) {
					this.shipsDestroyed++;
					showUnlockedAchievement(Core.getAchievementManager()
							.recordBossDefeated());
					showUnlockedAchievement(Core.getAchievementManager()
							.recordEnemyDefeated());
				}
			}
			return;
		}
		for (EnemyShip enemyShip : this.enemyShipFormation)
			if (!enemyShip.isDestroyed()
					&& this.slashChant.touches(enemyShip.getPositionX(),
					enemyShip.getPositionY(), enemyShip.getWidth(),
					enemyShip.getHeight())
					&& enemyShip.takeDamage(enemyShip.getHealth()))
				defeatEnemy(enemyShip);
	}

	/** Uses this level's Set A shield on a hit, if it is still up (SCRUM-84). */
	private boolean tryBlockWithSetShield() {
		if (!this.setShieldUp)
			return false;
		this.setShieldUp = false;
		this.screenShake.trigger();
		this.logger.info("Set shield blocked a hit.");
		return true;
	}

	/** Moves the ship by a Set A dash, kept on screen and in the zone (SCRUM-84). */
	private void dash(final DashBonus.Direction direction) {
		if (direction == null)
			return;
		this.dashFromX = this.ship.getPositionX();
		this.dashFromY = this.ship.getPositionY();
		if (direction.dx != 0) {
			int x = this.ship.getPositionX() + direction.dx * DashBonus.DISTANCE;
			this.ship.setPositionX(Math.max(1,
					Math.min(this.width - this.ship.getWidth() - 1, x)));
		}
		if (direction.dy != 0 && this.playerZone != null) // up/down only where the ship may move vertically
			this.ship.setPositionY(this.playerZone.move(this.ship.getPositionY(),
					DashBonus.DISTANCE, direction.dy < 0, direction.dy > 0));
		if (this.slashChant != null)
			this.slashChant.cancel();
	}

	/**
	 * @return Centers of all enemies that are still alive.
	 *         AUTHORED BY: VFX TEAM (Effection)
	 */
	private java.util.List<java.awt.Point> aliveEnemyCenters() {
		java.util.List<java.awt.Point> centers = new java.util.ArrayList<java.awt.Point>();
		for (EnemyShip e : this.enemyShipFormation)
			if (!e.isDestroyed())
				centers.add(new java.awt.Point(e.getPositionX() + e.getWidth() / 2,
						e.getPositionY() + e.getHeight() / 2));
		return centers;
	}

	/**
	 * Rolls the coin-drop chance for a just-destroyed regular enemy and, if
	 * it succeeds, drops a coin at its position. A coin does not drop on
	 * every kill on purpose: see {@link CoinDropManager} for why.
	 *
	 * @param destroyedEnemy
	 *            Enemy ship that was just destroyed.
	 */
	private void maybeDropCoin(final EnemyShip destroyedEnemy) {
		if (this.coinDropManager.rollForDrop())
			dropCoin(destroyedEnemy, COIN_VALUE);
	}

	/**
	 * Drops a coin worth the given value from the center of a destroyed
	 * enemy. Used directly for the special ship, which always pays out.
	 *
	 * @param destroyedEnemy
	 *            Enemy ship that was just destroyed.
	 * @param value
	 *            Coins awarded when the coin is collected.
	 */
	private void dropCoin(final EnemyShip destroyedEnemy, final int value) {
		this.coins.add(CoinPool.getCoin(
				destroyedEnemy.getPositionX() + destroyedEnemy.getWidth() / 2,
				destroyedEnemy.getPositionY() + destroyedEnemy.getHeight() / 2,
				value));
	}

	/**
	 * Moves falling coins, hands coins touched by the ship to the
	 * CurrencyManager, updates coins collected in the current run, and recycles coins that leave the screen.
	 */
	private void updateCoins() {
		Set<Coin> recyclable = new HashSet<Coin>();
		for (Coin coin : this.coins) {
			coin.update();
			if (this.lives > 0 && !this.ship.isDestroyed()
					&& checkCollision(coin, this.ship)) {
				CurrencyManager.getInstance().addCoins(coin.getValue());
				SoundManager.getInstance().playSfx(Sound.COIN_PICKUP);
				this.coinsCollectedThisLevel += coin.getValue();
				this.coinsCollected += coin.getValue();
				recyclable.add(coin);
				this.logger.info("Coin collected, balance: "
						+ CurrencyManager.getInstance().getCoins());
			} else if (coin.getPositionY() > this.height) {
				recyclable.add(coin);
			}
		}
		this.coins.removeAll(recyclable);
		CoinPool.recycle(recyclable);
	}

	/**
	 * Undoes this attempt's coin income when the level is restarted, the
	 * same way score and pending diamonds go back to their starting values,
	 * and returns coins still falling to the pool instead of dropping them.
	 * Never takes more than the current balance, so it can't go negative.
	 */
	private void refundCoinsCollectedThisLevel() {
		CurrencyManager wallet = CurrencyManager.getInstance();
		int refund = Math.min(this.coinsCollectedThisLevel, wallet.getCoins());
		if (refund > 0) {
			wallet.trySpend(refund);
			this.logger.info("Took back " + refund
					+ " coins from this level, balance: " + wallet.getCoins());
		}
		// This level's coins no longer count toward the run total.
		this.coinsCollected = Math.max(0,
				this.coinsCollected - this.coinsCollectedThisLevel);
		this.coinsCollectedThisLevel = 0;
		CoinPool.recycle(this.coins);
		this.coins.clear();
	}

	/**
	 * Collects every coin still on screen at once, used when the level is
	 * cleared so drops from the last enemies aren't lost.
	 */
	private void collectRemainingCoins() {
		if (this.coins.isEmpty())
			return;
		int total = 0;
		for (Coin coin : this.coins)
			total += coin.getValue();
		CurrencyManager.getInstance().addCoins(total);
		this.coinsCollectedThisLevel += total;
		this.coinsCollected += total;
		this.logger.info("Level cleared, collected " + total
				+ " remaining coins, balance: "
				+ CurrencyManager.getInstance().getCoins());
		CoinPool.recycle(this.coins);
		this.coins.clear();
	}

	/**
	 * Uses an item slot when its key is pressed (Team CS). The keys come
	 * from KeyBindings (1-4 by default); holding a key uses the slot once.
	 */
	private void useItemSlots() {
		int slots = Math.min(this.itemSlotKeysHeld.length,
				this.items.api().getView().slots.size());
		for (int slot = 0; slot < slots; slot++) {
			int key = this.keyBindings.getItemKey(slot);
			boolean down = key >= 0 && inputManager.isKeyDown(key);
			if (down && !this.itemSlotKeysHeld[slot])
				this.items.useSlot(slot);
			this.itemSlotKeysHeld[slot] = down;
		}
	}

	/**
	 * While a score boost is on, the normal points popup shows the base
	 * points and a second popup with the extra points follows a moment
	 * later, a little lower (Team CS). The score itself already includes
	 * the extra points.
	 *
	 * @param enemy
	 *            Enemy that was just destroyed.
	 * @param bonusShip
	 *            Whether it is the bonus ship (uses its own popup style).
	 */
	private void queueScoreBoostPopup(final EnemyShip enemy,
									  final boolean bonusShip) {
		int extra = this.items.scoreBonus(enemy.getPointValue());
		if (extra <= 0)
			return;
		this.scoreBoostPopups.add(new long[] {
				System.currentTimeMillis() + SCORE_BOOST_POPUP_DELAY,
				enemy.getPositionX() + enemy.getWidth() / 2,
				enemy.getPositionY() + enemy.getHeight() / 2
						+ SCORE_BOOST_POPUP_OFFSET_Y, extra,
				bonusShip ? 1 : 0 });
	}

	/** Shows the queued score boost popups whose time has come (Team CS). */
	private void showScoreBoostPopups() {
		long now = System.currentTimeMillis();
		Iterator<long[]> iterator = this.scoreBoostPopups.iterator();
		while (iterator.hasNext()) {
			long[] popup = iterator.next();
			if (popup[0] > now)
				continue;
			if (popup[4] == 1)
				this.pointsEffect.spawnBonus((int) popup[1], (int) popup[2],
						(int) popup[3]);
			else
				this.pointsEffect.spawn((int) popup[1], (int) popup[2],
						(int) popup[3]);
			iterator.remove();
		}
	}

	/**
	 * Takes this frame's item events (Team CS) so they don't pile up. The
	 * item system logs them itself; sound and effects can hook in here.
	 */
	private void handleItemEvents() {
		for (ItemEvent event : this.items.drainEvents()) {
			if (event.type == EventType.ITEM_COLLECTED
					|| event.type == EventType.ITEM_USED)
				ItemSounds.play(event.itemId);
		}
	}

	/**
	 * Displays a popup when an enemy defeat unlocks an achievement.
	 *
	 * @param achievement Newly unlocked achievement, if any.
	 */
	private void showUnlockedAchievement(final Achievement achievement) {
		if (achievement != null)
			this.achievementPopupQueue.add(achievement);
	}

	/** Queues every achievement unlocked by one completed level. */
	private void showUnlockedAchievements(
			final List<Achievement> unlockedAchievements) {
		this.achievementPopupQueue.addAll(unlockedAchievements);
	}

	/** Advances the unlock-popup queue without interrupting gameplay. */
	private void updateAchievementPopup() {
		if (this.unlockedAchievement == null) {
			startNextAchievementPopup();
			return;
		}

		if (System.currentTimeMillis() - this.achievementPopupStartedAt
				>= ACHIEVEMENT_POPUP_INTERVAL) {
			this.unlockedAchievement = null;
			startNextAchievementPopup();
		}
	}

	/** Starts the next queued unlock notification, if there is one. */
	private void startNextAchievementPopup() {
		if (!this.achievementPopupQueue.isEmpty()) {
			this.unlockedAchievement = this.achievementPopupQueue.remove();
			this.achievementPopupStartedAt = System.currentTimeMillis();
		}
	}

	/**
	 * Checks if two entities are colliding.
	 *
	 * @param a
	 *            First entity, the bullet.
	 * @param b
	 *            Second entity, the ship.
	 * @return Result of the collision test.
	 */
	private boolean checkCollision(final Entity a, final Entity b) {
		// Calculate center point of the entities in both axis.
		int centerAX = a.getPositionX() + a.getWidth() / 2;
		int centerAY = a.getPositionY() + a.getHeight() / 2;
		int centerBX = b.getPositionX() + b.getWidth() / 2;
		int centerBY = b.getPositionY() + b.getHeight() / 2;
		// Calculate maximum distance without collision.
		int maxDistanceX = a.getWidth() / 2 + b.getWidth() / 2;
		int maxDistanceY = a.getHeight() / 2 + b.getHeight() / 2;
		// Calculates distance.
		int distanceX = Math.abs(centerAX - centerBX);
		int distanceY = Math.abs(centerAY - centerBY);

		return distanceX < maxDistanceX && distanceY < maxDistanceY;
	}

	/**
	 * State to restart this level with when the player picks Continue
	 * (SCRUM-18): the lives the player had when quitting, and everything
	 * else (score, stats, pending diamonds, coins) as the level started, the
	 * same way Restart resets them.
	 *
	 * @return State for SavedRun, with no lives if the player quit with none.
	 */
	public final GameState getContinueState() {
		return new GameState(this.level, this.initialScore, this.livesAtQuit,
				this.initialBulletsShot, this.initialShipsDestroyed,
				this.initialPendingDiamonds, this.initialLevelsCompletedRun,
				this.coinsCollected);
	}

	/**
	 * Returns a GameState object representing the status of the game.
	 *
	 * @return Current game state.
	 */
	public final GameState getGameState() {
		int nextTransitionLevel = this.doomDestinationLevel > 0
				? this.doomDestinationLevel - 1 : this.level;
		return new GameState(nextTransitionLevel, this.score, this.lives,
				this.bulletsShot, this.shipsDestroyed, this.pendingDiamonds,
				this.levelsCompletedRun, this.coinsCollected);
	}
}
