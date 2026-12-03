package entity;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import engine.Cooldown;
import engine.Core;
import engine.DrawManager;
import engine.DrawManager.SpriteType;
import engine.GameSettings;

/**
 * The level 25 boss, the Grinmaw Dreadnought: a big armoured war-saucer
 * with colour pixel art.
 *
 * Attacks:
 * - a chin laser every 2 to 3 seconds, straight down, after a blinking
 *   warning line so the player can step aside;
 * - homing missiles from the pylon ports now and then, slower than normal
 *   bullets, that steer toward the player until they pass the ship's height;
 * - single shots from the pylons in between.
 *
 * Below half health it overloads into phase 2: the reactor turns red, the
 * eyes go white-hot, the laser splits into a fan of three beams that comes
 * every 1.5 to 2.3 seconds, missiles
 * come more often, it moves faster and freeze no longer slows it.
 */
public class Dreadnought extends Entity implements Boss {

	/** Health points of the whole fight. */
	public static final int MAX_HP = 90;
	/** Phase 2 starts at or below this much health. */
	public static final int PHASE_TWO_HP = MAX_HP / 2;
	/** Points for each hit and for the kill. */
	private static final int POINTS_HIT = 300;
	private static final int POINTS_KILL = 8000;

	/** Art pixels are drawn this many screen pixels wide. */
	private static final int SCALE = 2;
	private static final int IMAGE_WIDTH = DreadnoughtArt.W * SCALE;
	private static final int IMAGE_HEIGHT = DreadnoughtArt.H * SCALE;
	/** The hitbox is the hull, not the horn tips: art pixels 18-142 by 2-78. */
	private static final int BOX_LEFT = 18 * SCALE;
	private static final int BOX_TOP = 2 * SCALE;
	private static final int BOX_WIDTH = 124 * SCALE;
	private static final int BOX_HEIGHT = 76 * SCALE;
	/** Top of the art: below the item slots and the boss health bar. */
	private static final int IMAGE_TOP = 96;
	/** Time per idle animation frame. */
	private static final int FRAME_TIME = 140;

	/** Sideways speed in pixels per frame. */
	private static final double SPEED = 1.6;
	private static final double SPEED_PHASE_TWO = 2.6;

	/** Laser: wait between lasers (2 to 3 s; 1.5 to 2.3 s in phase 2), warning and beam time. */
	static final int LASER_INTERVAL = 2500;
	static final int LASER_VARIANCE = 500;
	static final int LASER_INTERVAL_PHASE_TWO = 1900;
	static final int LASER_VARIANCE_PHASE_TWO = 400;
	static final int LASER_WARNING_TIME = 900;
	static final int LASER_FIRE_TIME = 550;
	/** Half the width of the deadly part of a beam. */
	private static final int BEAM_HALF_WIDTH = 16;
	/** Phase 2 side beams lean this much sideways per pixel down (about 22 degrees). */
	private static final double FAN_SLOPE = 0.4;
	private static final int WARNING_BLINK = 90;

	/** Missiles: wait between launches and how many may fly at once. */
	private static final int MISSILE_INTERVAL = 7000;
	private static final int MISSILE_VARIANCE = 1500;
	private static final int MISSILE_INTERVAL_PHASE_TWO = 4500;
	private static final int MISSILE_VARIANCE_PHASE_TWO = 1000;
	private static final int MAX_MISSILES = 2;
	private static final int MAX_MISSILES_PHASE_TWO = 3;
	/** Missile fall speed; normal enemy bullets move 5 pixels per frame. */
	static final double MISSILE_SPEED = 4.5;
	private static final double MISSILE_TURN = 0.24;
	private static final double MISSILE_MAX_SIDE_SPEED = 3.0;
	/** Missiles stop steering this far above the player, so they can be dodged. */
	private static final int MISSILE_LOCK_DISTANCE = 40;
	private static final int MISSILE_WIDTH = 8;
	private static final int MISSILE_HEIGHT = 16;

	/** Pylon shots between the big attacks. */
	private static final int BULLET_SPEED = 5;
	private static final int MIN_SHOT_INTERVAL = 700;

	/**
	 * After a laser or missile hits, they cannot hit again for this long: the
	 * ship explodes for 1 s, then gets 1 s to move before the next hit counts.
	 */
	static final int PLAYER_GRACE_TIME = 2000;

	/** Overload pause between phase 1 and phase 2. */
	static final int TRANSITION_TIME = 1400;

	/** States of the chin laser. */
	enum Laser { IDLE, WARNING, FIRING }

	private static final Color WARNING_COLOR = new Color(255, 60, 60, 220);
	private static final Color WARNING_DIM = new Color(255, 60, 60, 90);
	private static final Color MISSILE_OUTLINE = new Color(11, 12, 34);
	private static final Color BEAM_GLOW = new Color(255, 40, 60, 90);
	private static final Color BEAM_BODY = new Color(255, 110, 110);
	private static final Color BEAM_CORE = new Color(255, 240, 240);
	private static final Color MISSILE_BODY = new Color(208, 42, 60);
	private static final Color MISSILE_TIP = new Color(247, 248, 255);
	private static final Color MISSILE_FLAME = new Color(255, 210, 63);
	private static final Color FLASH = new Color(255, 255, 255, 120);

	private int hp = MAX_HP;
	private boolean destroyed = false;
	private boolean phaseTwo = false;
	private boolean transitioning = false;

	/** Exact position; the entity position is this rounded. */
	private double x;
	private double speedX = SPEED;
	private int screenWidth;
	private int screenHeight;

	private int targetX;
	private int targetY;
	private boolean hasTarget = false;

	private Laser laser = Laser.IDLE;
	private Cooldown laserCooldown =
			Core.getVariableCooldown(LASER_INTERVAL, LASER_VARIANCE);
	private final Cooldown laserStepCooldown = Core.getCooldown(LASER_WARNING_TIME);
	private final Cooldown transitionCooldown = Core.getCooldown(TRANSITION_TIME);
	private Cooldown missileCooldown =
			Core.getVariableCooldown(MISSILE_INTERVAL, MISSILE_VARIANCE);
	private Cooldown shootCooldown;
	private boolean started = false;

	private final List<Missile> missiles = new ArrayList<Missile>();
	private boolean leftPortNext = true;
	/** When a laser or missile last hit the player; 0 = never. */
	private long playerHitAt = 0;

	/** A homing missile, moved and drawn by the boss itself. */
	private static final class Missile {
		private double x;
		private double y;
		private double speedX;

		private Missile(final double x, final double y) {
			this.x = x;
			this.y = y;
		}
	}

	/**
	 * Creates the boss centred on the screen.
	 *
	 * @param centerX
	 *            Horizontal centre of the screen.
	 * @param screenWidth
	 *            Width of the screen, until moveBoss reports it.
	 */
	public Dreadnought(final int centerX, final int screenWidth) {
		super(centerX - IMAGE_WIDTH / 2 + BOX_LEFT, IMAGE_TOP + BOX_TOP,
				BOX_WIDTH, BOX_HEIGHT, Color.WHITE);
		this.spriteType = SpriteType.FinalBoss1;
		this.x = this.positionX;
		this.screenWidth = screenWidth;
		this.screenHeight = 720;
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

	/** @return True once the boss has overloaded into phase 2. */
	public final boolean isPhaseTwo() {
		return this.phaseTwo;
	}

	@Override
	public final boolean isFreezeImmune() {
		return this.phaseTwo || this.transitioning;
	}

	@Override
	public final void destroy() {
		this.destroyed = true;
		this.spriteType = SpriteType.Explosion;
		this.laser = Laser.IDLE;
		this.transitioning = false;
		this.missiles.clear();
	}

	@Override
	public final int manageCollisionsBoss(final Bullet bullet) {
		if (this.destroyed || this.transitioning)
			return 0;
		this.hp--;
		if (this.hp <= 0) {
			destroy();
			return POINTS_HIT + POINTS_KILL;
		}
		if (!this.phaseTwo && this.hp <= PHASE_TWO_HP)
			startTransition();
		return POINTS_HIT;
	}

	@Override
	public final void setTarget(final int x, final int y) {
		this.targetX = x;
		this.targetY = y;
		this.hasTarget = true;
	}

	// ------------------------------------------------------------- per frame

	/** Runs the laser, missiles and the phase change. Skipped while frozen. */
	@Override
	public final void update() {
		if (this.destroyed)
			return;
		if (!this.started) {
			// Timers start with the fight, not when the boss is built.
			this.started = true;
			this.laserCooldown.reset();
			this.missileCooldown.reset();
		}
		if (this.transitioning) {
			if (this.transitionCooldown.checkFinished())
				finishTransition();
		} else {
			if (this.laser == Laser.IDLE && this.laserCooldown.checkFinished())
				startLaser();
			if (this.missileCooldown.checkFinished()) {
				this.missileCooldown.reset();
				launchMissile();
			}
		}
		moveMissiles();
	}

	@Override
	public final void moveBoss(final int screenWidth, final int screenHeight,
			final GameSettings settings) {
		this.screenWidth = screenWidth;
		this.screenHeight = screenHeight;
		// Hold still while aiming or firing, so the warning stays true.
		if (this.destroyed || this.transitioning || this.laser != Laser.IDLE)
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

	/**
	 * Pylon shots between the big attacks; held while the laser is out.
	 * Also moves a started laser along, since this runs even while the
	 * boss is frozen: a beam never hangs on screen.
	 */
	@Override
	public final boolean shoot(final Set<Bullet> bullets, final GameSettings settings) {
		advanceLaser();
		if (this.shootCooldown == null) {
			this.shootCooldown = Core.getCooldown(Math.max(MIN_SHOT_INTERVAL,
					settings.getShootingFrecuency()));
			this.shootCooldown.reset();
		}
		if (this.destroyed || this.transitioning || this.laser != Laser.IDLE
				|| !this.shootCooldown.checkFinished())
			return false;
		this.shootCooldown.reset();
		if (this.phaseTwo) {
			bullets.add(BulletPool.getBullet(portX(true), portY(), BULLET_SPEED));
			bullets.add(BulletPool.getBullet(portX(false), portY(), BULLET_SPEED));
		} else {
			bullets.add(BulletPool.getBullet(portX(this.leftPortNext), portY(), BULLET_SPEED));
			this.leftPortNext = !this.leftPortNext;
		}
		return true;
	}

	// ------------------------------------------------------------------ laser

	/** Starts the warning before a laser. */
	private void startLaser() {
		this.laser = Laser.WARNING;
		this.laserStepCooldown.setDuration(LASER_WARNING_TIME);
		this.laserStepCooldown.reset();
	}

	/** Warning turns into the beam, and the beam ends, on their timers. */
	private void advanceLaser() {
		if (this.destroyed || this.laser == Laser.IDLE
				|| !this.laserStepCooldown.checkFinished())
			return;
		if (this.laser == Laser.WARNING) {
			this.laser = Laser.FIRING;
			this.laserStepCooldown.setDuration(LASER_FIRE_TIME);
			this.laserStepCooldown.reset();
		} else {
			this.laser = Laser.IDLE;
			this.laserCooldown.reset();
		}
	}

	/** @return Sideways lean of each beam: one beam, or a fan of three in phase 2. */
	private double[] beamSlopes() {
		return this.phaseTwo ? new double[] { -FAN_SLOPE, 0, FAN_SLOPE }
				: new double[] { 0 };
	}

	private int lensX() {
		return imageX() + DreadnoughtArt.LENS_X * SCALE;
	}

	private int lensY() {
		return imageY() + DreadnoughtArt.LENS_Y * SCALE;
	}

	/**
	 * Checks if a beam crosses a box, by where the beam is at the box's
	 * middle height.
	 */
	private boolean beamHits(final double slope, final int left, final int top,
			final int width, final int height) {
		double centerY = top + height / 2.0;
		if (centerY < lensY())
			return false;
		double beamX = lensX() + slope * (centerY - lensY());
		double halfWidth = BEAM_HALF_WIDTH * Math.sqrt(1 + slope * slope);
		return Math.abs(left + width / 2.0 - beamX) < halfWidth + width / 2.0 - 2;
	}

	// --------------------------------------------------------------- missiles

	private int portX(final boolean left) {
		return imageX() + (left ? DreadnoughtArt.PORT_LEFT_X
				: DreadnoughtArt.PORT_RIGHT_X) * SCALE;
	}

	private int portY() {
		return imageY() + DreadnoughtArt.PORT_Y * SCALE;
	}

	private void launchMissile() {
		int max = this.phaseTwo ? MAX_MISSILES_PHASE_TWO : MAX_MISSILES;
		if (this.missiles.size() >= max)
			return;
		this.missiles.add(new Missile(portX(this.leftPortNext), portY()));
		this.leftPortNext = !this.leftPortNext;
	}

	private void moveMissiles() {
		Iterator<Missile> it = this.missiles.iterator();
		while (it.hasNext()) {
			Missile m = it.next();
			if (this.hasTarget && m.y < this.targetY - MISSILE_LOCK_DISTANCE) {
				double turn = (this.targetX - m.x) * 0.02;
				turn = Math.max(-MISSILE_TURN, Math.min(MISSILE_TURN, turn));
				m.speedX = Math.max(-MISSILE_MAX_SIDE_SPEED,
						Math.min(MISSILE_MAX_SIDE_SPEED, m.speedX + turn));
			}
			m.x += m.speedX;
			m.y += MISSILE_SPEED;
			if (m.y > this.screenHeight || m.x < -MISSILE_WIDTH
					|| m.x > this.screenWidth + MISSILE_WIDTH)
				it.remove();
		}
	}

	@Override
	public final boolean hitsPlayer(final Entity ship) {
		if (this.destroyed || System.currentTimeMillis() - this.playerHitAt < PLAYER_GRACE_TIME)
			return false; // missiles fly through a ship that was just hit
		int left = ship.getPositionX();
		int top = ship.getPositionY();
		int width = ship.getWidth();
		int height = ship.getHeight();
		boolean hit = false;
		Iterator<Missile> it = this.missiles.iterator();
		while (it.hasNext()) {
			Missile m = it.next();
			if (m.x + MISSILE_WIDTH / 2.0 > left && m.x - MISSILE_WIDTH / 2.0 < left + width
					&& m.y + MISSILE_HEIGHT / 2.0 > top && m.y - MISSILE_HEIGHT / 2.0 < top + height) {
				it.remove();
				hit = true;
			}
		}
		if (this.laser == Laser.FIRING)
			for (double slope : beamSlopes())
				if (beamHits(slope, left, top, width, height))
					hit = true;
		if (hit)
			this.playerHitAt = System.currentTimeMillis();
		return hit;
	}

	// ------------------------------------------------------------------ phase

	private void startTransition() {
		this.transitioning = true;
		this.laser = Laser.IDLE;
		this.transitionCooldown.reset();
	}

	private void finishTransition() {
		this.transitioning = false;
		this.phaseTwo = true;
		this.speedX = Math.signum(this.speedX) * SPEED_PHASE_TWO;
		this.missileCooldown = Core.getVariableCooldown(
				MISSILE_INTERVAL_PHASE_TWO, MISSILE_VARIANCE_PHASE_TWO);
		this.missileCooldown.reset();
		// Lasers come faster; the full wait first is a short breather before the first fan.
		this.laserCooldown = Core.getVariableCooldown(
				LASER_INTERVAL_PHASE_TWO, LASER_VARIANCE_PHASE_TWO);
		this.laserCooldown.reset();
	}

	@Override
	public final void resumeAfterPause(final long pausedMilliseconds) {
		this.laserCooldown.delayBy(pausedMilliseconds);
		this.laserStepCooldown.delayBy(pausedMilliseconds);
		this.transitionCooldown.delayBy(pausedMilliseconds);
		this.missileCooldown.delayBy(pausedMilliseconds);
		if (this.shootCooldown != null)
			this.shootCooldown.delayBy(pausedMilliseconds);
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
		int frame = (int) ((now / FRAME_TIME) % DreadnoughtArt.FRAMES);
		boolean overloaded = this.phaseTwo
				|| (this.transitioning && (now / 120) % 2 == 0);
		BufferedImage image = DreadnoughtArt.frame(frame, overloaded);
		int bob = frame < DreadnoughtArt.FRAMES / 2 ? 0 : SCALE;
		drawManager.drawImage(image, imageX(), imageY() + bob, IMAGE_WIDTH, IMAGE_HEIGHT);
		if (this.transitioning && (now / 60) % 3 == 0)
			drawManager.fillBox(this.positionX, this.positionY, this.width,
					this.height, FLASH);
		return true;
	}

	/** Draws the laser warning or beam, and the missiles. */
	@Override
	public final void drawWarnings(final DrawManager drawManager) {
		if (this.destroyed)
			return;
		long now = System.currentTimeMillis();
		int x0 = lensX();
		int y0 = lensY();
		int length = this.screenHeight - y0;
		if (this.laser == Laser.WARNING) {
			// A pulsing aim line, and a glow at the lens that grows as it charges.
			Color aim = (now / WARNING_BLINK) % 2 == 0 ? WARNING_COLOR : WARNING_DIM;
			for (double slope : beamSlopes())
				drawManager.drawBeam(x0, y0, (int) Math.round(x0 + slope * length),
						this.screenHeight, 3f, aim);
			int glow = 4 + (int) (now / 60 % 4) * 2;
			drawManager.fillBox(x0 - glow, y0 - glow / 2, 2 * glow, glow, WARNING_COLOR);
			drawManager.fillBox(x0 - 2, y0 - 1, 4, 3, BEAM_CORE);
		} else if (this.laser == Laser.FIRING) {
			float flicker = (now / 40) % 2 == 0 ? 0f : 2f;
			for (double slope : beamSlopes()) {
				int x1 = (int) Math.round(x0 + slope * length);
				drawManager.drawBeam(x0, y0, x1, this.screenHeight, 4f * BEAM_HALF_WIDTH - 4f + flicker, BEAM_GLOW);
				drawManager.drawBeam(x0, y0, x1, this.screenHeight, 2f * BEAM_HALF_WIDTH, BEAM_BODY);
				drawManager.drawBeam(x0, y0, x1, this.screenHeight, BEAM_HALF_WIDTH * 0.6f + flicker, BEAM_CORE);
			}
		}
		for (Missile m : this.missiles) {
			int mx = (int) Math.round(m.x) - MISSILE_WIDTH / 2;
			int my = (int) Math.round(m.y) - MISSILE_HEIGHT / 2;
			// Pointing down: flame on top, fins, red body, white nose.
			int flame = (int) ((now / 50) % 3);
			drawManager.fillBox(mx + 2, my - 5 - flame, 4, 5 + flame, MISSILE_FLAME);
			drawManager.fillBox(mx - 4, my - 1, MISSILE_WIDTH + 8, 7, MISSILE_OUTLINE);
			drawManager.fillBox(mx - 1, my - 1, MISSILE_WIDTH + 2, MISSILE_HEIGHT + 2, MISSILE_OUTLINE);
			drawManager.fillBox(mx - 3, my, 3, 5, MISSILE_BODY);
			drawManager.fillBox(mx + MISSILE_WIDTH, my, 3, 5, MISSILE_BODY);
			drawManager.fillBox(mx, my, MISSILE_WIDTH, MISSILE_HEIGHT - 4, MISSILE_BODY);
			drawManager.fillBox(mx + 2, my + 2, 2, MISSILE_HEIGHT - 8, BEAM_BODY);
			drawManager.fillBox(mx + 1, my + MISSILE_HEIGHT - 4, MISSILE_WIDTH - 2, 4, MISSILE_TIP);
		}
	}
}
