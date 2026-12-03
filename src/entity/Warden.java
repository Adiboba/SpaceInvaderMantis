package entity;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import engine.Cooldown;
import engine.Core;
import engine.DrawManager;
import engine.DrawManager.SpriteType;
import engine.GameSettings;

/**
 * The level 5 boss, WARDEN-5 (SCRUM-120): a ring turret that guards the
 * first sector.
 *
 * Attacks:
 * - a bullet ring: it stops, its pods glow for a moment, then it fires a
 *   fan of 9 bullets that spreads over the whole lower screen;
 * - below half HP (phase 2) every ring is followed by a second, offset
 *   ring, and now and then it sweeps a bullet spiral from its chin, with
 *   two mirrored arms.
 *
 * All bullets fly downward (speed above 0), so they are enemy bullets for
 * the screen. Attacks advance in update(), which the screen skips while
 * the boss is frozen; shoot() only releases bullets that are ready.
 */
public class Warden extends Entity implements Boss {

	/** Health points of the whole fight. */
	public static final int MAX_HP = 24;
	/** Phase 2 starts at or below this much health. */
	public static final int PHASE_TWO_HP = MAX_HP / 2;
	private static final int POINTS_HIT = 100;
	private static final int POINTS_KILL = 1500;

	/** Art pixels are drawn this many screen pixels wide. */
	private static final int SCALE = 2;
	private static final int IMAGE_WIDTH = WardenArt.W * SCALE;
	private static final int IMAGE_HEIGHT = WardenArt.H * SCALE;
	/** Hitbox is the ring, not the fins: art pixels 8-56 by 4-44. */
	private static final int BOX_LEFT = 8 * SCALE;
	private static final int BOX_TOP = 4 * SCALE;
	private static final int BOX_WIDTH = 48 * SCALE;
	private static final int BOX_HEIGHT = 40 * SCALE;
	/** Top of the art: below the item slots and the boss health bar. */
	private static final int IMAGE_TOP = 84;
	private static final int FRAME_TIME = 120;

	/** Sideways speed in pixels per frame. */
	private static final double SPEED = 1.4;
	private static final double SPEED_PHASE_TWO = 2.2;

	/** Bullet ring: wait between rings (base +/- variance), and the charge before each one. */
	public static final int RING_INTERVAL = 2600;
	public static final int RING_VARIANCE = 400;
	public static final int RING_INTERVAL_PHASE_TWO = 2000;
	public static final int RING_VARIANCE_PHASE_TWO = 300;
	public static final int CHARGE_TIME = 700;
	/** Phase 2: wait before the offset second ring. */
	public static final int SECOND_RING_DELAY = 300;
	/** Phase 2 spiral: wait between spirals, how long one lasts, time per shot. */
	public static final int SPIRAL_INTERVAL = 5000;
	public static final int SPIRAL_TIME = 1600;
	public static final int SPIRAL_STEP = 90;
	/** Pause when phase 2 starts; the boss takes no damage meanwhile. */
	public static final int TRANSITION_TIME = 900;

	/** First ring: {sideways, down} speed of each bullet, left to right. */
	private static final int[][] RING = { { -4, 2 }, { -3, 3 }, { -2, 4 }, { -1, 5 },
			{ 0, 5 }, { 1, 5 }, { 2, 4 }, { 3, 3 }, { 4, 2 } };
	/** Phase 2 second ring, aimed between the gaps of the first. */
	private static final int[][] OFFSET_RING = { { -4, 3 }, { -3, 4 }, { -1, 4 },
			{ 1, 4 }, { 3, 4 }, { 4, 3 } };

	/** Bullets in the first ring and in the phase 2 offset ring. */
	public static final int RING_BULLETS = 9;
	public static final int OFFSET_RING_BULLETS = 6;

	private static final Color BULLET_COLOR = new Color(255, 176, 64);
	private static final Color AIM_COLOR = new Color(255, 150, 40, 200);
	private static final Color AIM_DIM = new Color(255, 150, 40, 80);
	private static final int AIM_BLINK = 90;
	/** Aim lines run from this far out of the core to this far. */
	private static final int AIM_START = 52;
	private static final int AIM_END = 92;
	private static final Color FLASH = new Color(255, 255, 255, 120);

	/** What the boss is doing. */
	enum State { MOVING, CHARGING, TRANSITION }

	private int hp = MAX_HP;
	private boolean destroyed = false;
	private boolean phaseTwo = false;
	private State state = State.MOVING;

	private double x;
	private double speedX = SPEED;
	private boolean started = false;

	private final Cooldown ringCooldown = Core.getCooldown(RING_INTERVAL);
	private final Cooldown stepCooldown = Core.getCooldown(CHARGE_TIME);
	private final Cooldown secondRingCooldown = Core.getCooldown(SECOND_RING_DELAY);
	private final Cooldown spiralCooldown = Core.getCooldown(SPIRAL_INTERVAL);
	private final Cooldown spiralTimeCooldown = Core.getCooldown(SPIRAL_TIME);
	private final Cooldown spiralStepCooldown = Core.getCooldown(SPIRAL_STEP);
	private boolean secondRingDue = false;
	private boolean spiralling = false;
	private int spiralIndex = 0;
	private int spiralDirection = 1;

	/** Bullets ready to leave: {x, y, sideways speed, down speed}. */
	private final List<int[]> ready = new ArrayList<int[]>();

	/**
	 * Creates the boss in the middle of the screen.
	 *
	 * @param centerX
	 *            Horizontal centre to start at.
	 */
	public Warden(final int centerX) {
		super(centerX - IMAGE_WIDTH / 2 + BOX_LEFT, IMAGE_TOP + BOX_TOP,
				BOX_WIDTH, BOX_HEIGHT, Color.WHITE);
		this.spriteType = SpriteType.MidBoss1;
		this.x = this.positionX;
	}

	// ------------------------------------------------------------ Boss basics

	@Override
	public final int getHp() {
		return this.hp;
	}

	@Override
	public final int getMaxHp() {
		return MAX_HP;
	}

	@Override
	public final boolean isDestroyed() {
		return this.destroyed;
	}

	/** @return True once below half HP. */
	public final boolean isPhaseTwo() {
		return this.phaseTwo;
	}

	/** @return True while the pods glow before a ring. */
	public final boolean isCharging() {
		return this.state == State.CHARGING;
	}

	@Override
	public final void destroy() {
		this.destroyed = true;
		this.spriteType = SpriteType.Explosion;
		this.ready.clear();
		this.spiralling = false;
	}

	@Override
	public final int manageCollisionsBoss(final Bullet bullet) {
		if (this.destroyed || this.state == State.TRANSITION)
			return 0;
		this.hp--;
		if (this.hp <= 0) {
			destroy();
			return POINTS_HIT + POINTS_KILL;
		}
		if (!this.phaseTwo && this.hp <= PHASE_TWO_HP) {
			this.state = State.TRANSITION;
			this.spiralling = false;
			this.stepCooldown.setDuration(TRANSITION_TIME);
			this.stepCooldown.reset();
		}
		return POINTS_HIT;
	}

	// ------------------------------------------------------------- per frame

	@Override
	public final void update() {
		if (this.destroyed)
			return;
		if (!this.started) {
			// Timers start with the fight, not when the boss is built.
			this.started = true;
			restartRingWait();
		}
		switch (this.state) {
		case TRANSITION:
			if (this.stepCooldown.checkFinished())
				startPhaseTwo();
			return;
		case CHARGING:
			if (this.stepCooldown.checkFinished()) {
				fireRing(RING);
				this.state = State.MOVING;
				restartRingWait();
				if (this.phaseTwo) {
					this.secondRingDue = true;
					this.secondRingCooldown.reset();
				}
			}
			break;
		default:
			if (!this.spiralling && this.ringCooldown.checkFinished()) {
				this.state = State.CHARGING;
				this.stepCooldown.setDuration(CHARGE_TIME);
				this.stepCooldown.reset();
			}
			break;
		}
		if (this.secondRingDue && this.secondRingCooldown.checkFinished()) {
			this.secondRingDue = false;
			fireRing(OFFSET_RING);
		}
		if (this.phaseTwo)
			updateSpiral();
	}

	@Override
	public final void moveBoss(final int screenWidth, final int screenHeight,
			final GameSettings settings) {
		// Holds still while charging, so the ring comes from where it glowed.
		if (this.destroyed || this.state != State.MOVING)
			return;
		double minX = BOX_LEFT;
		double maxX = Math.max(minX, screenWidth - IMAGE_WIDTH + BOX_LEFT);
		this.x += this.speedX;
		if (this.x <= minX) {
			this.x = minX;
			this.speedX = Math.abs(this.speedX);
		} else if (this.x >= maxX) {
			this.x = maxX;
			this.speedX = -Math.abs(this.speedX);
		}
		this.positionX = (int) Math.round(this.x);
	}

	@Override
	public final boolean shoot(final Set<Bullet> bullets,
			final GameSettings settings) {
		if (this.destroyed || this.ready.isEmpty())
			return false;
		for (int[] b : this.ready) {
			Bullet bullet = BulletPool.getBullet(b[0], b[1], b[3]);
			bullet.setSpeedX(b[2]);
			bullet.setColor(BULLET_COLOR);
			bullets.add(bullet);
		}
		this.ready.clear();
		return true;
	}

	@Override
	public final void resumeAfterPause(final long pausedMilliseconds) {
		this.ringCooldown.delayBy(pausedMilliseconds);
		this.stepCooldown.delayBy(pausedMilliseconds);
		this.secondRingCooldown.delayBy(pausedMilliseconds);
		this.spiralCooldown.delayBy(pausedMilliseconds);
		this.spiralTimeCooldown.delayBy(pausedMilliseconds);
		this.spiralStepCooldown.delayBy(pausedMilliseconds);
	}

	// ---------------------------------------------------------------- attacks

	private void fireRing(final int[][] directions) {
		int cx = imageX() + WardenArt.CORE_X * SCALE;
		int cy = imageY() + WardenArt.CORE_Y * SCALE;
		for (int[] d : directions)
			this.ready.add(new int[] { cx, cy, d[0], d[1] });
	}

	private void startPhaseTwo() {
		this.phaseTwo = true;
		this.state = State.MOVING;
		this.speedX = Math.signum(this.speedX) * SPEED_PHASE_TWO;
		restartRingWait();
		this.spiralCooldown.reset();
	}

	/**
	 * Waits base +/- variance until the next ring. Not Core's variable
	 * cooldown: that one can wait up to twice the base time.
	 */
	private void restartRingWait() {
		int base = this.phaseTwo ? RING_INTERVAL_PHASE_TWO : RING_INTERVAL;
		int variance = this.phaseTwo ? RING_VARIANCE_PHASE_TWO : RING_VARIANCE;
		this.ringCooldown.setDuration(base - variance
				+ (int) (Math.random() * (2 * variance + 1)));
		this.ringCooldown.reset();
	}

	/** Phase 2: a spiral sweeps the ring directions back and forth. */
	private void updateSpiral() {
		if (!this.spiralling) {
			if (this.state == State.MOVING && this.spiralCooldown.checkFinished()) {
				this.spiralling = true;
				this.spiralIndex = 0;
				this.spiralDirection = 1;
				this.spiralTimeCooldown.reset();
				this.spiralStepCooldown.reset();
			}
			return;
		}
		if (this.spiralTimeCooldown.checkFinished()) {
			this.spiralling = false;
			this.spiralCooldown.reset();
			return;
		}
		if (!this.spiralStepCooldown.checkFinished())
			return;
		this.spiralStepCooldown.reset();
		int lensX = imageX() + WardenArt.LENS_X * SCALE;
		int lensY = imageY() + WardenArt.LENS_Y * SCALE;
		int[] arm = RING[this.spiralIndex];
		int[] mirror = RING[RING.length - 1 - this.spiralIndex];
		this.ready.add(new int[] { lensX, lensY, arm[0], arm[1] });
		if (arm != mirror)
			this.ready.add(new int[] { lensX, lensY, mirror[0], mirror[1] });
		if (this.spiralIndex + this.spiralDirection < 0
				|| this.spiralIndex + this.spiralDirection >= RING.length)
			this.spiralDirection = -this.spiralDirection;
		this.spiralIndex += this.spiralDirection;
	}

	// ---------------------------------------------------------------- drawing

	private int imageX() {
		return this.positionX - BOX_LEFT;
	}

	private int imageY() {
		return this.positionY - BOX_TOP;
	}

	@Override
	public final boolean drawSelf(final DrawManager drawManager) {
		if (this.destroyed)
			return false; // the screen draws the explosion sprite
		long now = System.currentTimeMillis();
		int frame = (int) ((now / FRAME_TIME) % WardenArt.FRAMES);
		boolean red = this.phaseTwo
				|| (this.state == State.TRANSITION && (now / 120) % 2 == 0);
		BufferedImage image = WardenArt.frame(frame, red, isCharging());
		drawManager.drawImage(image, imageX(), imageY(), IMAGE_WIDTH,
				IMAGE_HEIGHT);
		if (this.state == State.TRANSITION && (now / 60) % 3 == 0)
			drawManager.fillBox(this.positionX, this.positionY, this.width,
					this.height, FLASH);
		return true;
	}

	/** While charging, short aim lines show where the ring will fly. */
	@Override
	public final void drawWarnings(final DrawManager drawManager) {
		if (this.destroyed || !isCharging())
			return;
		long now = System.currentTimeMillis();
		Color aim = (now / AIM_BLINK) % 2 == 0 ? AIM_COLOR : AIM_DIM;
		int cx = imageX() + WardenArt.CORE_X * SCALE;
		int cy = imageY() + WardenArt.CORE_Y * SCALE;
		for (int[] d : RING) {
			double len = Math.hypot(d[0], d[1]);
			int x0 = cx + (int) Math.round(d[0] / len * AIM_START);
			int y0 = cy + (int) Math.round(d[1] / len * AIM_START);
			int x1 = cx + (int) Math.round(d[0] / len * AIM_END);
			int y1 = cy + (int) Math.round(d[1] / len * AIM_END);
			drawManager.drawBeam(x0, y0, x1, y1, 2f, aim);
		}
	}
}
