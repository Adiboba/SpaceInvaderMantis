package entity;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import engine.Cooldown;
import engine.Core;
import engine.DrawManager;
import engine.DrawManager.SpriteType;
import engine.GameSettings;

/**
 * The level 15 boss, HIVE WARDEN (SCRUM-122): a swarm queen guarded by
 * shield drones.
 *
 * - Shield: drones circle the queen and hold up a shield bubble. While
 *   one drone lives, shots at the queen are blocked; the drones must be
 *   shot down first (2 hits each).
 * - Heal: every few seconds the drones still alive heal the queen, 2 HP
 *   each. Green beams warn a second before. Killing drones fast cuts it.
 * - Exposed: with every drone down the shield drops for a few seconds,
 *   then a new wave of drones flies out.
 * - The queen fires zigzag volleys from her stinger the whole time.
 * Below half HP (phase 2) a wave has 6 drones that also shoot, the
 * volleys are wider and faster, and the queen burns red.
 *
 * Drones take player bullets through hitPart(); everything the boss fires
 * flies downward (speed above 0), so it is enemy fire for the screen.
 */
public class HiveWarden extends Entity implements Boss {

	/** Health points of the whole fight. */
	public static final int MAX_HP = 36;
	/** Phase 2 starts at or below this much health. */
	public static final int PHASE_TWO_HP = MAX_HP / 2;
	private static final int POINTS_HIT = 120;
	private static final int POINTS_KILL = 3000;

	/** Drones per wave, hits to kill one, and the points they give. */
	public static final int DRONES = 4;
	public static final int DRONES_PHASE_TWO = 6;
	public static final int DRONE_HP = 2;
	public static final int POINTS_DRONE_HIT = 20;
	public static final int POINTS_DRONE_KILL = 150;
	/** HP each living drone heals, and how often. */
	public static final int HEAL_PER_DRONE = 2;
	public static final int HEAL_TIME = 5000;
	/** Green beams show this long before a heal. */
	public static final int HEAL_WARN = 1000;
	/** How long the shield stays down once every drone is shot. */
	public static final int EXPOSED_TIME = 4500;
	public static final int EXPOSED_TIME_PHASE_TWO = 4000;
	/** Zigzag volleys from the stinger. */
	public static final int VOLLEY_INTERVAL = 1500;
	public static final int VOLLEY_INTERVAL_PHASE_TWO = 1100;
	/** Phase 2: one drone fires, in turns, this often. */
	public static final int DRONE_SHOT_INTERVAL = 700;
	/** Pause when phase 2 starts; the boss takes no damage meanwhile. */
	public static final int TRANSITION_TIME = 900;

	/** Art pixels are drawn this many screen pixels wide. */
	private static final int SCALE = 2;
	private static final int IMAGE_WIDTH = HiveWardenArt.W * SCALE;
	private static final int IMAGE_HEIGHT = HiveWardenArt.H * SCALE;
	/** Hitbox is the body, not the wings: art pixels 20-52 by 6-46. */
	private static final int BOX_TOP = 6 * SCALE;
	private static final int BOX_WIDTH = 32 * SCALE;
	private static final int BOX_HEIGHT = 40 * SCALE;
	/** Top of the art: below the item slots and the boss health bar. */
	private static final int IMAGE_TOP = 84;
	private static final int FRAME_TIME = 90;

	/** Drone orbit around the queen, in screen pixels. */
	private static final int ORBIT_RX = 104;
	private static final int ORBIT_RY = 44;
	private static final int ORBIT_Y = 26 * SCALE;
	private static final double ORBIT_SPEED = 0.016;
	private static final double ORBIT_SPEED_PHASE_TWO = 0.026;
	/** New drones fly out from the queen over this long. */
	private static final int SPAWN_TIME = 500;
	/** Drones are drawn a bit bigger than the queen's pixels, to be fair targets. */
	private static final int DRONE_SCALE = 3;
	private static final int DRONE_WIDTH = HiveWardenArt.DRONE_W * DRONE_SCALE;
	private static final int DRONE_HEIGHT = HiveWardenArt.DRONE_H * DRONE_SCALE;

	/** Sideways speed in pixels per frame. */
	private static final double SPEED = 1.0;
	private static final double SPEED_PHASE_TWO = 1.5;

	private static final int BULLET_SPEED = 4;
	private static final int VOLLEY_GAP = 18;
	private static final int ZIGZAG_FRAMES = 12;
	private static final int ZIGZAG_SPEED_X = 2;

	private static final Color BULLET_COLOR = new Color(255, 200, 70);
	private static final Color DRONE_BULLET_COLOR = new Color(120, 255, 150);
	private static final Color HEAL_BEAM = new Color(110, 255, 140, 170);
	private static final Color HEAL_BEAM_DIM = new Color(110, 255, 140, 60);
	private static final Color HEAL_FLASH = new Color(200, 255, 210, 230);
	private static final Color FLASH = new Color(255, 255, 255, 120);
	private static final int SHIELD_FLASH_TIME = 120;
	private static final int HEAL_FLASH_TIME = 250;
	private static final int BLINK = 90;

	private int hp = MAX_HP;
	private boolean destroyed = false;
	private boolean phaseTwo = false;
	private boolean transition = false;
	private boolean started = false;

	private double x;
	private double speedX = SPEED;

	/** Orbit angle of drone 0; the others are spaced evenly. */
	private double angle = 0;
	/** HP of each drone in the wave; 0 means shot down. */
	private int[] droneHp = new int[0];
	private long spawnStart;
	private long healStart;
	private long healFlashUntil;
	private long shieldFlashUntil;
	private int droneShotIndex = 0;

	private final Cooldown healCooldown = Core.getCooldown(HEAL_TIME);
	private final Cooldown exposedCooldown = Core.getCooldown(EXPOSED_TIME);
	private final Cooldown volleyCooldown = Core.getCooldown(VOLLEY_INTERVAL);
	private final Cooldown droneShotCooldown = Core.getCooldown(DRONE_SHOT_INTERVAL);
	private final Cooldown stepCooldown = Core.getCooldown(TRANSITION_TIME);

	/** Bullets ready to leave: {x, y, down speed, zigzag 1/0, drone 1/0}. */
	private final List<int[]> ready = new ArrayList<int[]>();

	/**
	 * Creates the boss in the middle of the screen.
	 *
	 * @param centerX
	 *            Horizontal centre to start at.
	 */
	public HiveWarden(final int centerX) {
		super(centerX - BOX_WIDTH / 2, IMAGE_TOP + BOX_TOP, BOX_WIDTH,
				BOX_HEIGHT, Color.MAGENTA);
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

	/** @return True while a drone lives: shots at the queen are blocked. */
	public final boolean isShielded() {
		return aliveDrones() > 0;
	}

	/** @return Number of drones still flying. */
	public final int aliveDrones() {
		int n = 0;
		for (int h : this.droneHp)
			if (h > 0)
				n++;
		return n;
	}

	/** @return Centres of the living drones, as {x, y}. */
	public final int[][] getDroneCenters() {
		int[][] centers = new int[aliveDrones()][];
		int k = 0;
		for (int i = 0; i < this.droneHp.length; i++)
			if (this.droneHp[i] > 0)
				centers[k++] = droneCenter(i);
		return centers;
	}

	@Override
	public final void destroy() {
		this.destroyed = true;
		this.spriteType = SpriteType.Explosion;
		this.ready.clear();
		this.droneHp = new int[0];
	}

	@Override
	public final int manageCollisionsBoss(final Bullet bullet) {
		if (this.destroyed || this.transition)
			return 0;
		if (isShielded()) {
			this.shieldFlashUntil = System.currentTimeMillis() + SHIELD_FLASH_TIME;
			return 0;
		}
		this.hp--;
		if (this.hp <= 0) {
			destroy();
			return POINTS_HIT + POINTS_KILL;
		}
		if (!this.phaseTwo && this.hp <= PHASE_TWO_HP) {
			this.transition = true;
			this.stepCooldown.setDuration(TRANSITION_TIME);
			this.stepCooldown.reset();
		}
		return POINTS_HIT;
	}

	/** A player bullet that touches a drone damages it. */
	@Override
	public final int hitPart(final Bullet bullet) {
		if (this.destroyed || bullet == null)
			return -1;
		int left = bullet.getPositionX();
		int top = bullet.getPositionY();
		for (int i = 0; i < this.droneHp.length; i++) {
			if (this.droneHp[i] <= 0)
				continue;
			int[] c = droneCenter(i);
			if (left + bullet.getWidth() > c[0] - DRONE_WIDTH / 2
					&& left < c[0] + DRONE_WIDTH / 2
					&& top + bullet.getHeight() > c[1] - DRONE_HEIGHT / 2
					&& top < c[1] + DRONE_HEIGHT / 2) {
				this.droneHp[i]--;
				if (this.droneHp[i] > 0)
					return POINTS_DRONE_HIT;
				if (aliveDrones() == 0) {
					this.exposedCooldown.setDuration(this.phaseTwo
							? EXPOSED_TIME_PHASE_TWO : EXPOSED_TIME);
					this.exposedCooldown.reset();
				}
				return POINTS_DRONE_KILL;
			}
		}
		return -1;
	}

	// ------------------------------------------------------------- per frame

	@Override
	public final void update() {
		if (this.destroyed)
			return;
		if (!this.started) {
			// Timers start with the fight, not when the boss is built.
			this.started = true;
			spawnWave();
			this.volleyCooldown.reset();
		}
		this.angle += this.phaseTwo ? ORBIT_SPEED_PHASE_TWO : ORBIT_SPEED;
		if (this.transition) {
			if (this.stepCooldown.checkFinished())
				startPhaseTwo();
			return;
		}
		if (isShielded()) {
			if (this.healCooldown.checkFinished())
				heal();
		} else if (this.exposedCooldown.checkFinished()) {
			spawnWave();
		}
		if (this.volleyCooldown.checkFinished()) {
			fireVolley();
			this.volleyCooldown.setDuration(this.phaseTwo
					? VOLLEY_INTERVAL_PHASE_TWO : VOLLEY_INTERVAL);
			this.volleyCooldown.reset();
		}
		if (this.phaseTwo && isShielded()
				&& this.droneShotCooldown.checkFinished()) {
			fireFromDrone();
			this.droneShotCooldown.reset();
		}
	}

	@Override
	public final void moveBoss(final int screenWidth, final int screenHeight,
			final GameSettings settings) {
		if (this.destroyed || this.transition)
			return;
		// The queen stays far enough in that her drones never leave the screen.
		double minX = ORBIT_RX + DRONE_WIDTH / 2 + 4 - BOX_WIDTH / 2;
		double maxX = Math.max(minX, screenWidth - ORBIT_RX - DRONE_WIDTH / 2
				- 4 - BOX_WIDTH / 2);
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
			Bullet bullet = BulletPool.getBullet(b[0], b[1], b[2]);
			if (b[3] == 1)
				bullet.setZigzag(ZIGZAG_FRAMES, ZIGZAG_SPEED_X);
			bullet.setColor(b[4] == 1 ? DRONE_BULLET_COLOR : BULLET_COLOR);
			bullets.add(bullet);
		}
		this.ready.clear();
		return true;
	}

	@Override
	public final void resumeAfterPause(final long pausedMilliseconds) {
		this.healCooldown.delayBy(pausedMilliseconds);
		this.exposedCooldown.delayBy(pausedMilliseconds);
		this.volleyCooldown.delayBy(pausedMilliseconds);
		this.droneShotCooldown.delayBy(pausedMilliseconds);
		this.stepCooldown.delayBy(pausedMilliseconds);
		this.spawnStart += pausedMilliseconds;
		this.healStart += pausedMilliseconds;
	}

	// ---------------------------------------------------------------- attacks

	/** A fresh wave of drones flies out and the shield goes up. */
	private void spawnWave() {
		this.droneHp = new int[this.phaseTwo ? DRONES_PHASE_TWO : DRONES];
		java.util.Arrays.fill(this.droneHp, DRONE_HP);
		this.spawnStart = System.currentTimeMillis();
		restartHeal();
	}

	/** Each living drone heals the queen, up to the top of this phase. */
	private void heal() {
		int cap = this.phaseTwo ? PHASE_TWO_HP : MAX_HP;
		this.hp = Math.min(cap, this.hp + aliveDrones() * HEAL_PER_DRONE);
		this.healFlashUntil = System.currentTimeMillis() + HEAL_FLASH_TIME;
		restartHeal();
	}

	private void restartHeal() {
		this.healStart = System.currentTimeMillis();
		this.healCooldown.setDuration(HEAL_TIME);
		this.healCooldown.reset();
	}

	private void startPhaseTwo() {
		this.transition = false;
		this.phaseTwo = true;
		this.speedX = Math.signum(this.speedX) * SPEED_PHASE_TWO;
		spawnWave();
		this.droneShotCooldown.reset();
	}

	/** Three zigzag bullets from the stinger, five in phase 2. */
	private void fireVolley() {
		int sx = getCenterX();
		int sy = imageY() + HiveWardenArt.STINGER_Y * SCALE;
		int side = this.phaseTwo ? 2 : 1;
		for (int k = -side; k <= side; k++)
			this.ready.add(new int[] { sx + k * VOLLEY_GAP, sy, BULLET_SPEED, 1, 0 });
	}

	/** Phase 2: the next living drone fires one straight shot. */
	private void fireFromDrone() {
		for (int tries = 0; tries < this.droneHp.length; tries++) {
			int i = this.droneShotIndex;
			this.droneShotIndex = (this.droneShotIndex + 1) % this.droneHp.length;
			if (this.droneHp[i] > 0) {
				int[] c = droneCenter(i);
				this.ready.add(new int[] { c[0], c[1] + DRONE_HEIGHT / 2,
						BULLET_SPEED, 0, 1 });
				return;
			}
		}
	}

	// ---------------------------------------------------------------- drawing

	/** @return Horizontal centre of the queen. */
	public final int getCenterX() {
		return this.positionX + BOX_WIDTH / 2;
	}

	private int imageX() {
		return getCenterX() - IMAGE_WIDTH / 2;
	}

	private int imageY() {
		return this.positionY - BOX_TOP;
	}

	/** Where drone i is now; new drones are still flying out. */
	private int[] droneCenter(final int i) {
		double out = Math.min(1.0, (System.currentTimeMillis() - this.spawnStart)
				/ (double) SPAWN_TIME);
		double a = this.angle + Math.PI * 2 * i / this.droneHp.length;
		int cx = getCenterX();
		int cy = imageY() + ORBIT_Y;
		return new int[] { cx + (int) Math.round(Math.cos(a) * ORBIT_RX * out),
				cy + (int) Math.round(Math.sin(a) * ORBIT_RY * out) };
	}

	@Override
	public final boolean drawSelf(final DrawManager drawManager) {
		if (this.destroyed)
			return false; // the screen draws the explosion sprite
		long now = System.currentTimeMillis();
		int frame = (int) ((now / FRAME_TIME) % HiveWardenArt.FRAMES);
		boolean red = this.phaseTwo || (this.transition && (now / 120) % 2 == 0);
		drawManager.drawImage(HiveWardenArt.queen(frame, red), imageX(),
				imageY(), IMAGE_WIDTH, IMAGE_HEIGHT);
		if (isShielded())
			drawManager.drawImage(HiveWardenArt.shield(now < this.shieldFlashUntil),
					getCenterX() - HiveWardenArt.SHIELD_W / 2,
					imageY() + IMAGE_HEIGHT / 2 - HiveWardenArt.SHIELD_H / 2,
					HiveWardenArt.SHIELD_W, HiveWardenArt.SHIELD_H);
		for (int[] c : getDroneCenters())
			drawManager.drawImage(HiveWardenArt.drone(frame, this.phaseTwo),
					c[0] - DRONE_WIDTH / 2, c[1] - DRONE_HEIGHT / 2,
					DRONE_WIDTH, DRONE_HEIGHT);
		if (this.transition && (now / 60) % 3 == 0)
			drawManager.fillBox(this.positionX, this.positionY, this.width,
					this.height, FLASH);
		return true;
	}

	/** Green beams from the drones to the queen just before a heal. */
	@Override
	public final void drawWarnings(final DrawManager drawManager) {
		if (this.destroyed || !isShielded())
			return;
		long now = System.currentTimeMillis();
		Color beam;
		float width;
		if (now < this.healFlashUntil) {
			beam = HEAL_FLASH;
			width = 4f;
		} else if (now - this.healStart >= HEAL_TIME - HEAL_WARN) {
			beam = (now / BLINK) % 2 == 0 ? HEAL_BEAM : HEAL_BEAM_DIM;
			width = 2f;
		} else {
			return;
		}
		int cx = getCenterX();
		int cy = imageY() + HiveWardenArt.CORE_Y * SCALE;
		for (int[] c : getDroneCenters())
			drawManager.drawBeam(c[0], c[1], cx, cy, width, beam);
	}
}