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
 * The level 20 boss, ECLIPSE PRIME (SCRUM-123): a crowned black sun that
 * does not stay dead.
 *
 * - Laser sweep: red lines show the arc for a moment, then a beam from its
 *   eye sweeps from the player's side to just past its own centre. Getting
 *   to the other side in time is the dodge.
 * - Burst: an aimed spread of bullets between lasers.
 * - Heal nodes: at half HP two green crystals appear on the sides and heal
 *   it 1 HP each, every 1.2 s, until they are shot down (3 hits each).
 * - Revive: at 0 HP the screen goes dark for 2 s and it comes back with
 *   half its health, enraged: faster, immune to freeze, every other laser
 *   is a scissor (two beams closing in from both sides, only the middle
 *   is safe), wider bursts, and three heal nodes at half HP again.
 *
 * Bullets fly downward (speed above 0), so they are enemy bullets. The
 * laser is not a bullet: the screen checks it through hitsPlayer().
 */
public class EclipsePrime extends Entity implements Boss {

	/** Health of the first life, and of the second after the revive. */
	public static final int MAX_HP = 40;
	public static final int REVIVE_HP = MAX_HP / 2;
	/** The dark pause of the revive. */
	public static final int REVIVE_TIME = 2000;
	private static final int POINTS_HIT = 150;
	private static final int POINTS_KILL = 5000;

	/** Wait between attacks (base +/- variance). */
	public static final int ATTACK_INTERVAL = 2000;
	public static final int ATTACK_VARIANCE = 300;
	public static final int ATTACK_INTERVAL_ENRAGED = 1500;
	public static final int ATTACK_VARIANCE_ENRAGED = 200;
	/** Laser: warning time and sweep time. */
	public static final int LASER_WARN_TIME = 900;
	public static final int LASER_WARN_TIME_ENRAGED = 700;
	public static final int SWEEP_TIME = 1500;
	public static final int SWEEP_TIME_ENRAGED = 1300;
	/** A sweep starts this far out on the player's side (degrees from straight down)... */
	public static final double SWEEP_FROM = 60;
	/** ...and ends this far past the middle, on the other side. */
	public static final double SWEEP_PAST = 5;
	/** Scissor beams close in from here to here, on both sides. */
	public static final double SCISSOR_FROM = 62;
	public static final double SCISSOR_TO = 10;
	public static final int BEAM_WIDTH = 14;
	/** Bullets in a burst, before and after the revive. */
	public static final int BURST_BULLETS = 3;
	public static final int BURST_BULLETS_ENRAGED = 5;
	private static final int BURST_SPEED = 6;

	/** Heal nodes: hits to break one, how often they heal, and where. */
	public static final int NODE_HP = 3;
	public static final int NODE_HEAL_INTERVAL = 1200;
	private static final int[][] NODE_SPOTS = { { 90, 300 }, { 450, 300 },
			{ 270, 350 } };
	public static final int NODES = 2;
	public static final int NODES_ENRAGED = 3;
	private static final int POINTS_NODE_HIT = 20;
	private static final int POINTS_NODE_KILL = 200;

	/** Art pixels are drawn this many screen pixels wide. */
	private static final int SCALE = 2;
	private static final int IMAGE_WIDTH = EclipsePrimeArt.W * SCALE;
	private static final int IMAGE_HEIGHT = EclipsePrimeArt.H * SCALE;
	/** Hitbox is the sun, not the blades: art pixels 24-64 by 6-46. */
	private static final int BOX_LEFT = 24 * SCALE;
	private static final int BOX_TOP = 6 * SCALE;
	private static final int BOX_WIDTH = 40 * SCALE;
	private static final int BOX_HEIGHT = 40 * SCALE;
	/** Top of the art: below the item slots and the boss health bar. */
	private static final int IMAGE_TOP = 84;
	private static final int FRAME_TIME = 110;
	private static final int NODE_SCALE = 3;
	private static final int NODE_WIDTH = EclipsePrimeArt.NODE_W * NODE_SCALE;
	private static final int NODE_HEIGHT = EclipsePrimeArt.NODE_H * NODE_SCALE;

	/** Sideways patrol speed in pixels per frame. */
	private static final double SPEED = 1.2;
	private static final double SPEED_ENRAGED = 2.0;

	private static final Color BULLET_COLOR = new Color(255, 120, 150);
	private static final Color WARN_LINE = new Color(255, 50, 70, 220);
	private static final Color WARN_LINE_DIM = new Color(255, 50, 70, 80);
	private static final Color BEAM_OUTER = new Color(255, 60, 90, 170);
	private static final Color BEAM_CORE = new Color(255, 240, 245, 240);
	private static final Color NODE_LINK = new Color(90, 255, 150, 90);
	private static final Color NODE_LINK_FLASH = new Color(200, 255, 220, 220);
	private static final Color REVIVE_DARKNESS = new Color(0, 0, 0, 190);
	private static final Color REVIVE_EYE = new Color(255, 40, 60);
	private static final int BLINK = 90;
	private static final int HEAL_FLASH_TIME = 200;

	/** What the boss is doing. */
	enum State { MOVING, LASER_WARN, LASER, REVIVING }

	private int hp = MAX_HP;
	private boolean destroyed = false;
	private boolean enraged = false;
	private State state = State.MOVING;
	private boolean started = false;

	private double x;
	private double speedX = SPEED;
	private int screenWidth = 540;
	private int screenHeight = 720;
	private int targetX = 270;
	private int targetY = 680;

	private final Cooldown attackCooldown = Core.getCooldown(ATTACK_INTERVAL);
	private final Cooldown stepCooldown = Core.getCooldown(LASER_WARN_TIME);
	private final Cooldown nodeHealCooldown = Core.getCooldown(NODE_HEAL_INTERVAL);
	private boolean laserNext = true;
	private boolean scissorNext = true;

	/** Beams of the current laser: start and end angle, degrees from straight down. */
	private double[] beamFrom = new double[0];
	private double[] beamTo = new double[0];
	private long sweepStart;
	private int sweepTime = SWEEP_TIME;
	/** One hit per laser. */
	private boolean beamHit = false;

	/** HP of each heal node; 0 means broken. */
	private int[] nodeHp = new int[0];
	private boolean nodesUsed = false;
	private long healFlashUntil;

	/** Bullets ready to leave: {x, y, sideways speed, down speed}. */
	private final List<int[]> ready = new ArrayList<int[]>();

	/**
	 * Creates the boss in the middle of the screen.
	 *
	 * @param centerX
	 *            Horizontal centre to start at.
	 */
	public EclipsePrime(final int centerX) {
		super(centerX - BOX_WIDTH / 2, IMAGE_TOP + BOX_TOP, BOX_WIDTH,
				BOX_HEIGHT, Color.WHITE);
		this.spriteType = SpriteType.FinalBoss1;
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

	@Override
	public final boolean isReviving() {
		return this.state == State.REVIVING;
	}

	/** Enraged after the revive: freeze no longer slows it. */
	@Override
	public final boolean isFreezeImmune() {
		return this.enraged;
	}

	/** @return True after the revive. */
	public final boolean isEnraged() {
		return this.enraged;
	}

	/** @return True while the laser arc is shown, before it fires. */
	public final boolean isLaserWarning() {
		return this.state == State.LASER_WARN;
	}

	/** @return True while a beam sweeps. */
	public final boolean isLasering() {
		return this.state == State.LASER;
	}

	/** @return Start angles of the current beams, degrees from straight down. */
	public final double[] getBeamStartAngles() {
		return this.beamFrom.clone();
	}

	/** @return Centres of the heal nodes still standing, as {x, y}. */
	public final int[][] getNodeCenters() {
		List<int[]> list = new ArrayList<int[]>();
		for (int i = 0; i < this.nodeHp.length; i++)
			if (this.nodeHp[i] > 0)
				list.add(NODE_SPOTS[i].clone());
		return list.toArray(new int[0][]);
	}

	/** @return Horizontal centre of the boss. */
	public final int getCenterX() {
		return this.positionX + BOX_WIDTH / 2;
	}

	@Override
	public final void setTarget(final int x, final int y) {
		this.targetX = x;
		this.targetY = y;
	}

	@Override
	public final void destroy() {
		this.destroyed = true;
		this.spriteType = SpriteType.Explosion;
		this.ready.clear();
		this.nodeHp = new int[0];
		this.beamFrom = new double[0];
		this.beamTo = new double[0];
	}

	@Override
	public final int manageCollisionsBoss(final Bullet bullet) {
		if (this.destroyed || this.state == State.REVIVING)
			return 0;
		this.hp--;
		if (this.hp <= 0) {
			if (this.enraged) {
				destroy();
				return POINTS_HIT + POINTS_KILL;
			}
			startRevive();
			return POINTS_HIT;
		}
		int lifeHp = this.enraged ? REVIVE_HP : MAX_HP;
		if (!this.nodesUsed && this.hp <= lifeHp / 2)
			spawnNodes();
		return POINTS_HIT;
	}

	/** A player bullet that touches a heal node chips it. */
	@Override
	public final int hitPart(final Bullet bullet) {
		if (this.destroyed || bullet == null)
			return -1;
		for (int i = 0; i < this.nodeHp.length; i++) {
			if (this.nodeHp[i] <= 0)
				continue;
			int[] c = NODE_SPOTS[i];
			if (bullet.getPositionX() + bullet.getWidth() > c[0] - NODE_WIDTH / 2
					&& bullet.getPositionX() < c[0] + NODE_WIDTH / 2
					&& bullet.getPositionY() + bullet.getHeight() > c[1] - NODE_HEIGHT / 2
					&& bullet.getPositionY() < c[1] + NODE_HEIGHT / 2) {
				this.nodeHp[i]--;
				return this.nodeHp[i] > 0 ? POINTS_NODE_HIT : POINTS_NODE_KILL;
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
			restartAttackWait();
		}
		switch (this.state) {
		case REVIVING:
			if (this.stepCooldown.checkFinished())
				finishRevive();
			return;
		case LASER_WARN:
			if (this.stepCooldown.checkFinished()) {
				this.state = State.LASER;
				this.beamHit = false;
				this.sweepStart = System.currentTimeMillis();
				this.stepCooldown.setDuration(this.sweepTime);
				this.stepCooldown.reset();
			}
			break;
		case LASER:
			if (this.stepCooldown.checkFinished()) {
				this.beamFrom = new double[0];
				this.beamTo = new double[0];
				backToMoving();
			}
			break;
		default:
			if (this.attackCooldown.checkFinished()) {
				if (this.laserNext)
					startLaser();
				else {
					fireBurst();
					restartAttackWait();
				}
				this.laserNext = !this.laserNext;
			}
			break;
		}
		if (alive(this.nodeHp) > 0 && this.nodeHealCooldown.checkFinished()) {
			int lifeHp = this.enraged ? REVIVE_HP : MAX_HP;
			this.hp = Math.min(lifeHp, this.hp + alive(this.nodeHp));
			this.healFlashUntil = System.currentTimeMillis() + HEAL_FLASH_TIME;
			this.nodeHealCooldown.reset();
		}
	}

	@Override
	public final void moveBoss(final int screenWidth, final int screenHeight,
			final GameSettings settings) {
		this.screenWidth = screenWidth;
		this.screenHeight = screenHeight;
		if (this.destroyed || this.state != State.MOVING)
			return; // holds still to aim and fire the laser, and to revive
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

	/** The beam hits a ship it sweeps across, once per laser. */
	@Override
	public final boolean hitsPlayer(final Entity ship) {
		if (this.destroyed || this.state != State.LASER || this.beamHit)
			return false;
		int ox = eyeX();
		int oy = eyeY();
		double sx = ship.getPositionX() + ship.getWidth() / 2.0;
		double sy = ship.getPositionY() + ship.getHeight() / 2.0;
		if (sy <= oy)
			return false;
		for (double angle : currentAngles()) {
			double rad = Math.toRadians(angle);
			double beamX = ox + Math.tan(rad) * (sy - oy);
			double reach = BEAM_WIDTH / 2.0 / Math.cos(rad) + ship.getWidth() / 2.0;
			if (Math.abs(sx - beamX) < reach) {
				this.beamHit = true;
				return true;
			}
		}
		return false;
	}

	@Override
	public final void resumeAfterPause(final long pausedMilliseconds) {
		this.attackCooldown.delayBy(pausedMilliseconds);
		this.stepCooldown.delayBy(pausedMilliseconds);
		this.nodeHealCooldown.delayBy(pausedMilliseconds);
		this.sweepStart += pausedMilliseconds;
	}

	// ---------------------------------------------------------------- attacks

	/** Shows the arc: a sweep on the player's side, or the enraged scissor. */
	private void startLaser() {
		if (this.enraged && this.scissorNext) {
			this.beamFrom = new double[] { -SCISSOR_FROM, SCISSOR_FROM };
			this.beamTo = new double[] { -SCISSOR_TO, SCISSOR_TO };
		} else {
			double side = this.targetX < eyeX() ? -1 : 1;
			this.beamFrom = new double[] { side * SWEEP_FROM };
			this.beamTo = new double[] { -side * SWEEP_PAST };
		}
		if (this.enraged)
			this.scissorNext = !this.scissorNext;
		this.sweepTime = this.enraged ? SWEEP_TIME_ENRAGED : SWEEP_TIME;
		this.state = State.LASER_WARN;
		this.stepCooldown.setDuration(this.enraged ? LASER_WARN_TIME_ENRAGED
				: LASER_WARN_TIME);
		this.stepCooldown.reset();
	}

	/** Beam angles right now, moving from start to end over the sweep. */
	private double[] currentAngles() {
		double t = this.state != State.LASER ? 0 : Math.min(1.0,
				(System.currentTimeMillis() - this.sweepStart)
						/ (double) this.sweepTime);
		double[] a = new double[this.beamFrom.length];
		for (int i = 0; i < a.length; i++)
			a[i] = this.beamFrom[i] + (this.beamTo[i] - this.beamFrom[i]) * t;
		return a;
	}

	/** An aimed spread from the eye. */
	private void fireBurst() {
		double dx = this.targetX - eyeX();
		double dy = Math.max(1, this.targetY - eyeY());
		double len = Math.hypot(dx, dy);
		int vx = (int) Math.round(dx / len * BURST_SPEED);
		int vy = Math.max(2, (int) Math.round(dy / len * BURST_SPEED));
		int side = (this.enraged ? BURST_BULLETS_ENRAGED : BURST_BULLETS) / 2;
		for (int k = -side; k <= side; k++)
			this.ready.add(new int[] { eyeX(), eyeY() + 16, vx + k, vy });
	}

	private void spawnNodes() {
		this.nodesUsed = true;
		this.nodeHp = new int[this.enraged ? NODES_ENRAGED : NODES];
		java.util.Arrays.fill(this.nodeHp, NODE_HP);
		this.nodeHealCooldown.reset();
	}

	/** At 0 HP the first time: dark pause, no damage, attacks called off. */
	private void startRevive() {
		this.hp = 0;
		this.state = State.REVIVING;
		this.nodeHp = new int[0];
		this.beamFrom = new double[0];
		this.beamTo = new double[0];
		this.ready.clear();
		this.stepCooldown.setDuration(REVIVE_TIME);
		this.stepCooldown.reset();
	}

	private void finishRevive() {
		this.enraged = true;
		this.hp = REVIVE_HP;
		this.nodesUsed = false;
		this.laserNext = true;
		this.speedX = Math.signum(this.speedX) * SPEED_ENRAGED;
		backToMoving();
	}

	private void backToMoving() {
		this.state = State.MOVING;
		restartAttackWait();
	}

	/**
	 * Waits base +/- variance until the next attack. Not Core's variable
	 * cooldown: that one can wait up to twice the base time.
	 */
	private void restartAttackWait() {
		int base = this.enraged ? ATTACK_INTERVAL_ENRAGED : ATTACK_INTERVAL;
		int variance = this.enraged ? ATTACK_VARIANCE_ENRAGED : ATTACK_VARIANCE;
		this.attackCooldown.setDuration(base - variance
				+ (int) (Math.random() * (2 * variance + 1)));
		this.attackCooldown.reset();
	}

	private static int alive(final int[] hps) {
		int n = 0;
		for (int h : hps)
			if (h > 0)
				n++;
		return n;
	}

	// ---------------------------------------------------------------- drawing

	private int imageX() {
		return this.positionX - BOX_LEFT;
	}

	private int imageY() {
		return this.positionY - BOX_TOP;
	}

	private int eyeX() {
		return imageX() + EclipsePrimeArt.EYE_X * SCALE;
	}

	private int eyeY() {
		return imageY() + EclipsePrimeArt.EYE_Y * SCALE;
	}

	@Override
	public final boolean drawSelf(final DrawManager drawManager) {
		if (this.destroyed)
			return false; // the screen draws the explosion sprite
		long now = System.currentTimeMillis();
		int frame = (int) ((now / FRAME_TIME) % EclipsePrimeArt.FRAMES);
		boolean charging = this.state == State.LASER_WARN
				|| this.state == State.LASER;
		drawManager.drawImage(EclipsePrimeArt.frame(frame, this.enraged, charging),
				imageX(), imageY(), IMAGE_WIDTH, IMAGE_HEIGHT);
		for (int[] c : getNodeCenters())
			drawManager.drawImage(EclipsePrimeArt.node(frame),
					c[0] - NODE_WIDTH / 2, c[1] - NODE_HEIGHT / 2,
					NODE_WIDTH, NODE_HEIGHT);
		return true;
	}

	/** Laser arcs and beams, node links, and the dark of the revive. */
	@Override
	public final void drawWarnings(final DrawManager drawManager) {
		if (this.destroyed)
			return;
		long now = System.currentTimeMillis();
		if (this.state == State.REVIVING) {
			drawManager.fillBox(0, 0, this.screenWidth, this.screenHeight,
					REVIVE_DARKNESS);
			if ((now / 250) % 2 == 0) // one red eye in the dark
				drawManager.fillBox(eyeX() - 4, eyeY() - 2, 8, 4, REVIVE_EYE);
			return;
		}
		Color link = now < this.healFlashUntil ? NODE_LINK_FLASH : NODE_LINK;
		for (int[] c : getNodeCenters())
			drawManager.drawBeam(c[0], c[1], eyeX(), eyeY(), 2f, link);
		int ox = eyeX();
		int oy = eyeY();
		int length = this.screenHeight * 2;
		if (this.state == State.LASER_WARN) {
			Color bright = (now / BLINK) % 2 == 0 ? WARN_LINE : WARN_LINE_DIM;
			for (int i = 0; i < this.beamFrom.length; i++) {
				drawRay(drawManager, ox, oy, this.beamFrom[i], length, 3f, bright);
				drawRay(drawManager, ox, oy, this.beamTo[i], length, 1f, WARN_LINE_DIM);
			}
		} else if (this.state == State.LASER) {
			for (double angle : currentAngles()) {
				drawRay(drawManager, ox, oy, angle, length, BEAM_WIDTH, BEAM_OUTER);
				drawRay(drawManager, ox, oy, angle, length, 5f, BEAM_CORE);
			}
		}
	}

	private static void drawRay(final DrawManager drawManager, final int ox,
			final int oy, final double angle, final int length,
			final float width, final Color color) {
		double rad = Math.toRadians(angle);
		drawManager.drawBeam(ox, oy, ox + (int) Math.round(Math.sin(rad) * length),
				oy + (int) Math.round(Math.cos(rad) * length), width, color);
	}
}