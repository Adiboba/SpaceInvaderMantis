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
 * The level 10 boss, ECLIPSE (SCRUM-121): a dark moon with two crescent
 * blades.
 *
 * Attacks, taken in turns:
 * - a giant slash: a red column fills down the screen where the player
 *   was, then a blade cuts the whole column. Standing in it costs a life;
 *   stepping out in time is the dodge;
 * - a dash: an arrow shows where it will go, then it rushes sideways to
 *   the player's x, dropping shards on the way, and fires a bullet fan
 *   when it stops. It rests for a moment after, an opening to hit it.
 * Below half HP (phase 2) the slash cuts two columns, the warnings get
 * shorter and every dash is followed by a second one.
 *
 * Shards and fans fly downward (speed above 0), so they are enemy bullets.
 * The slash is not a bullet: the screen checks it through hitsPlayer().
 */
public class Eclipse extends Entity implements Boss {

	/** Health points of the whole fight. */
	public static final int MAX_HP = 32;
	/** Phase 2 starts at or below this much health. */
	public static final int PHASE_TWO_HP = MAX_HP / 2;
	private static final int POINTS_HIT = 120;
	private static final int POINTS_KILL = 2500;

	/** Art pixels are drawn this many screen pixels wide. */
	private static final int SCALE = 2;
	private static final int IMAGE_WIDTH = EclipseArt.W * SCALE;
	private static final int IMAGE_HEIGHT = EclipseArt.H * SCALE;
	/** Hitbox is the moon and corona, not the blades: art pixels 20-60 by 2-42. */
	private static final int BOX_LEFT = 20 * SCALE;
	private static final int BOX_TOP = 2 * SCALE;
	private static final int BOX_WIDTH = 40 * SCALE;
	private static final int BOX_HEIGHT = 40 * SCALE;
	/** Top of the art: below the item slots and the boss health bar. */
	private static final int IMAGE_TOP = 84;
	private static final int FRAME_TIME = 110;

	/** Sideways patrol speed in pixels per frame. */
	private static final double SPEED = 1.2;
	private static final double SPEED_PHASE_TWO = 1.8;

	/** Wait between attacks (base +/- variance). */
	public static final int ATTACK_INTERVAL = 2200;
	public static final int ATTACK_VARIANCE = 300;
	public static final int ATTACK_INTERVAL_PHASE_TWO = 1600;
	public static final int ATTACK_VARIANCE_PHASE_TWO = 200;
	/** Slash: warning time, how long the blade cuts, and the column width. */
	public static final int SLASH_WARN_TIME = 900;
	public static final int SLASH_WARN_TIME_PHASE_TWO = 650;
	public static final int SLASH_TIME = 240;
	public static final int SLASH_WIDTH = 60;
	/** Dash: warning time, speed in pixels per frame, gap between shards. */
	public static final int DASH_WARN_TIME = 600;
	public static final int DASH_WARN_TIME_PHASE_TWO = 450;
	public static final int DASH_SPEED = 12;
	public static final int DASH_SHARD_GAP = 40;
	/** Rest after a dash; the boss holds still. */
	public static final int RECOVER_TIME = 500;
	/** Pause when phase 2 starts; the boss takes no damage meanwhile. */
	public static final int TRANSITION_TIME = 900;

	/** Fan after a dash: {sideways, down} speed of each bullet. */
	private static final int[][] FAN = { { -3, 4 }, { -1, 5 }, { 0, 5 },
			{ 1, 5 }, { 3, 4 } };
	private static final int[][] FAN_PHASE_TWO = { { -4, 3 }, { -3, 4 },
			{ -1, 5 }, { 0, 5 }, { 1, 5 }, { 3, 4 }, { 4, 3 } };
	/** Bullets in a fan, in phase 1 and 2. */
	public static final int FAN_BULLETS = 5;
	public static final int FAN_BULLETS_PHASE_TWO = 7;
	private static final int SHARD_SPEED = 4;

	private static final Color BULLET_COLOR = new Color(255, 96, 120);
	private static final Color WARN_FILL = new Color(255, 40, 60, 70);
	private static final Color WARN_EDGE = new Color(255, 60, 80, 220);
	private static final Color WARN_EDGE_DIM = new Color(255, 60, 80, 90);
	private static final Color BLADE_OUTER = new Color(255, 70, 100, 170);
	private static final Color BLADE_CORE = new Color(255, 240, 245, 235);
	private static final Color DASH_ARROW = new Color(255, 200, 90, 210);
	private static final Color DASH_ARROW_DIM = new Color(255, 200, 90, 90);
	private static final Color SPEED_LINE = new Color(255, 255, 255, 110);
	private static final Color FLASH = new Color(255, 255, 255, 120);
	private static final int BLINK = 90;

	/** What the boss is doing. */
	enum State { MOVING, SLASH_WARN, SLASHING, DASH_WARN, DASHING, RECOVER, TRANSITION }

	private int hp = MAX_HP;
	private boolean destroyed = false;
	private boolean phaseTwo = false;
	private State state = State.MOVING;
	private boolean started = false;

	private double x;
	private double speedX = SPEED;
	private int screenWidth = 540;
	private int screenHeight = 720;
	private int targetX = 270;

	private final Cooldown attackCooldown = Core.getCooldown(ATTACK_INTERVAL);
	private final Cooldown stepCooldown = Core.getCooldown(SLASH_WARN_TIME);
	/** Next attack: true for a slash, false for a dash. */
	private boolean slashNext = true;

	/** Centres of the slash columns, locked when the warning starts. */
	private int[] slashXs = new int[0];
	private long slashWarnStart;
	private int slashWarnTime;
	/** One hit per slash, even if the boss is frozen mid-cut. */
	private boolean slashHit = false;

	private int dashTargetX;
	private int dashesLeft = 0;
	private double dashTravelled = 0;

	/** Bullets ready to leave: {x, y, sideways speed, down speed}. */
	private final List<int[]> ready = new ArrayList<int[]>();

	/**
	 * Creates the boss in the middle of the screen.
	 *
	 * @param centerX
	 *            Horizontal centre to start at.
	 */
	public Eclipse(final int centerX) {
		super(centerX - IMAGE_WIDTH / 2 + BOX_LEFT, IMAGE_TOP + BOX_TOP,
				BOX_WIDTH, BOX_HEIGHT, Color.WHITE);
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

	/** @return True once below half HP. */
	public final boolean isPhaseTwo() {
		return this.phaseTwo;
	}

	/** @return True while the slash columns are shown, before the cut. */
	public final boolean isSlashWarning() {
		return this.state == State.SLASH_WARN;
	}

	/** @return True while the blade cuts. */
	public final boolean isSlashing() {
		return this.state == State.SLASHING;
	}

	/** @return True while the dash arrow is shown. */
	public final boolean isDashWarning() {
		return this.state == State.DASH_WARN;
	}

	/** @return True while the boss rushes sideways. */
	public final boolean isDashing() {
		return this.state == State.DASHING;
	}

	/** @return Centres of the current slash columns. */
	public final int[] getSlashXs() {
		return this.slashXs.clone();
	}

	/** @return Where the current dash ends, as the boss's centre x. */
	public final int getDashTargetX() {
		return this.dashTargetX;
	}

	/** @return Horizontal centre of the boss. */
	public final int getCenterX() {
		return this.positionX + BOX_WIDTH / 2;
	}

	@Override
	public final void setTarget(final int x, final int y) {
		this.targetX = x;
	}

	@Override
	public final void destroy() {
		this.destroyed = true;
		this.spriteType = SpriteType.Explosion;
		this.ready.clear();
		this.slashXs = new int[0];
		this.dashesLeft = 0;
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
			// Any attack in progress is called off for the flare.
			this.state = State.TRANSITION;
			this.slashXs = new int[0];
			this.dashesLeft = 0;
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
			restartAttackWait();
		}
		switch (this.state) {
		case TRANSITION:
			if (this.stepCooldown.checkFinished())
				startPhaseTwo();
			break;
		case SLASH_WARN:
			if (this.stepCooldown.checkFinished()) {
				this.state = State.SLASHING;
				this.slashHit = false;
				this.stepCooldown.setDuration(SLASH_TIME);
				this.stepCooldown.reset();
			}
			break;
		case SLASHING:
			if (this.stepCooldown.checkFinished()) {
				this.slashXs = new int[0];
				backToMoving();
			}
			break;
		case DASH_WARN:
			if (this.stepCooldown.checkFinished()) {
				this.state = State.DASHING;
				this.dashTravelled = 0;
			}
			break;
		case RECOVER:
			if (this.stepCooldown.checkFinished()) {
				if (this.dashesLeft > 0)
					startDashWarning();
				else
					backToMoving();
			}
			break;
		case MOVING:
			if (this.attackCooldown.checkFinished()) {
				if (this.slashNext)
					startSlash();
				else
					startDash();
				this.slashNext = !this.slashNext;
			}
			break;
		default:
			break; // DASHING moves in moveBoss()
		}
	}

	@Override
	public final void moveBoss(final int screenWidth, final int screenHeight,
			final GameSettings settings) {
		this.screenWidth = screenWidth;
		this.screenHeight = screenHeight;
		if (this.destroyed)
			return;
		if (this.state == State.DASHING) {
			dashStep();
			return;
		}
		if (this.state != State.MOVING)
			return; // holds still to wind up, cut and rest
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

	/** The blade hits a ship that stands in a column while it cuts. */
	@Override
	public final boolean hitsPlayer(final Entity ship) {
		if (this.destroyed || this.state != State.SLASHING || this.slashHit)
			return false;
		int left = ship.getPositionX();
		int right = left + ship.getWidth();
		if (ship.getPositionY() + ship.getHeight() < slashTop())
			return false;
		for (int sx : this.slashXs)
			if (right > sx - SLASH_WIDTH / 2 && left < sx + SLASH_WIDTH / 2) {
				this.slashHit = true;
				return true;
			}
		return false;
	}

	@Override
	public final void resumeAfterPause(final long pausedMilliseconds) {
		this.attackCooldown.delayBy(pausedMilliseconds);
		this.stepCooldown.delayBy(pausedMilliseconds);
		this.slashWarnStart += pausedMilliseconds;
	}

	// ---------------------------------------------------------------- attacks

	/** Locks one column on the player, two in phase 2. */
	private void startSlash() {
		int half = SLASH_WIDTH / 2;
		int first = clamp(this.targetX, half, this.screenWidth - half);
		if (!this.phaseTwo) {
			this.slashXs = new int[] { first };
		} else {
			// The second column mirrors the first; if they would touch, it
			// goes two widths away on the roomier side instead.
			int second = this.screenWidth - first;
			if (Math.abs(second - first) < SLASH_WIDTH + 20)
				second = first < this.screenWidth / 2 ? first + 2 * SLASH_WIDTH
						: first - 2 * SLASH_WIDTH;
			this.slashXs = new int[] { first,
					clamp(second, half, this.screenWidth - half) };
		}
		this.slashWarnTime = this.phaseTwo ? SLASH_WARN_TIME_PHASE_TWO
				: SLASH_WARN_TIME;
		this.slashWarnStart = System.currentTimeMillis();
		this.state = State.SLASH_WARN;
		this.stepCooldown.setDuration(this.slashWarnTime);
		this.stepCooldown.reset();
	}

	private void startDash() {
		this.dashesLeft = this.phaseTwo ? 2 : 1;
		startDashWarning();
	}

	/** Locks the dash end on the player's x and shows the arrow. */
	private void startDashWarning() {
		this.dashesLeft--;
		this.dashTargetX = clamp(this.targetX, IMAGE_WIDTH / 2,
				this.screenWidth - IMAGE_WIDTH / 2);
		this.state = State.DASH_WARN;
		this.stepCooldown.setDuration(this.phaseTwo ? DASH_WARN_TIME_PHASE_TWO
				: DASH_WARN_TIME);
		this.stepCooldown.reset();
	}

	/** One frame of the dash: move, drop shards, fire the fan on arrival. */
	private void dashStep() {
		int dx = this.dashTargetX - getCenterX();
		int step = Math.min(Math.abs(dx), DASH_SPEED) * Integer.signum(dx);
		this.x += step;
		this.positionX = (int) Math.round(this.x);
		this.dashTravelled += Math.abs(step);
		int tipY = imageY() + IMAGE_HEIGHT - 6;
		while (this.dashTravelled >= DASH_SHARD_GAP) {
			this.dashTravelled -= DASH_SHARD_GAP;
			this.ready.add(new int[] { getCenterX(), tipY, 0, SHARD_SPEED });
		}
		if (getCenterX() != this.dashTargetX)
			return;
		int chinY = imageY() + EclipseArt.CHIN_Y * SCALE;
		for (int[] d : this.phaseTwo ? FAN_PHASE_TWO : FAN)
			this.ready.add(new int[] { getCenterX(), chinY, d[0], d[1] });
		this.state = State.RECOVER;
		this.stepCooldown.setDuration(RECOVER_TIME);
		this.stepCooldown.reset();
	}

	private void backToMoving() {
		this.state = State.MOVING;
		restartAttackWait();
	}

	private void startPhaseTwo() {
		this.phaseTwo = true;
		this.speedX = Math.signum(this.speedX) * SPEED_PHASE_TWO;
		backToMoving();
	}

	/**
	 * Waits base +/- variance until the next attack. Not Core's variable
	 * cooldown: that one can wait up to twice the base time.
	 */
	private void restartAttackWait() {
		int base = this.phaseTwo ? ATTACK_INTERVAL_PHASE_TWO : ATTACK_INTERVAL;
		int variance = this.phaseTwo ? ATTACK_VARIANCE_PHASE_TWO
				: ATTACK_VARIANCE;
		this.attackCooldown.setDuration(base - variance
				+ (int) (Math.random() * (2 * variance + 1)));
		this.attackCooldown.reset();
	}

	private static int clamp(final int value, final int min, final int max) {
		return Math.max(min, Math.min(max, value));
	}

	// ---------------------------------------------------------------- drawing

	private int imageX() {
		return this.positionX - BOX_LEFT;
	}

	private int imageY() {
		return this.positionY - BOX_TOP;
	}

	/** Slash columns start just under the blade tips. */
	private int slashTop() {
		return imageY() + IMAGE_HEIGHT - 8;
	}

	@Override
	public final boolean drawSelf(final DrawManager drawManager) {
		if (this.destroyed)
			return false; // the screen draws the explosion sprite
		long now = System.currentTimeMillis();
		int frame = (int) ((now / FRAME_TIME) % EclipseArt.FRAMES);
		boolean violet = this.phaseTwo
				|| (this.state == State.TRANSITION && (now / 120) % 2 == 0);
		boolean windup = this.state == State.SLASH_WARN
				|| this.state == State.SLASHING;
		BufferedImage image = EclipseArt.frame(frame, violet, windup);
		drawManager.drawImage(image, imageX(), imageY(), IMAGE_WIDTH,
				IMAGE_HEIGHT);
		if (this.state == State.TRANSITION && (now / 60) % 3 == 0)
			drawManager.fillBox(this.positionX, this.positionY, this.width,
					this.height, FLASH);
		return true;
	}

	/** Slash columns, the blade itself, the dash arrow and speed lines. */
	@Override
	public final void drawWarnings(final DrawManager drawManager) {
		if (this.destroyed)
			return;
		long now = System.currentTimeMillis();
		boolean on = (now / BLINK) % 2 == 0;
		int top = slashTop();
		int half = SLASH_WIDTH / 2;
		switch (this.state) {
		case SLASH_WARN:
			// The red fill grows down the column as the cut comes closer.
			double progress = Math.min(1.0, (now - this.slashWarnStart)
					/ (double) Math.max(1, this.slashWarnTime));
			int fill = (int) ((this.screenHeight - top) * progress);
			Color edge = on ? WARN_EDGE : WARN_EDGE_DIM;
			for (int sx : this.slashXs) {
				drawManager.fillBox(sx - half, top, SLASH_WIDTH, fill, WARN_FILL);
				drawManager.drawBeam(sx - half, top, sx - half, this.screenHeight, 2f, edge);
				drawManager.drawBeam(sx + half, top, sx + half, this.screenHeight, 2f, edge);
			}
			break;
		case SLASHING:
			for (int sx : this.slashXs) {
				drawManager.drawBeam(sx, top, sx, this.screenHeight, SLASH_WIDTH, BLADE_OUTER);
				drawManager.drawBeam(sx, top, sx, this.screenHeight, SLASH_WIDTH * 0.4f, BLADE_CORE);
			}
			break;
		case DASH_WARN:
			int y = this.positionY + this.height / 2;
			int from = getCenterX();
			int to = this.dashTargetX;
			int dir = Integer.signum(to - from);
			Color arrow = on ? DASH_ARROW : DASH_ARROW_DIM;
			for (int sx = from; dir != 0 && (to - sx) * dir > 0; sx += dir * 24)
				drawManager.drawBeam(sx, y, sx + dir * Math.min(14, Math.abs(to - sx)), y, 4f, arrow);
			drawManager.drawBeam(to, y - 22, to, y + 22, 3f, arrow);
			break;
		case DASHING:
			int back = this.dashTargetX >= getCenterX() ? -1 : 1;
			int edgeX = back < 0 ? imageX() + 20 : imageX() + IMAGE_WIDTH - 20;
			for (int k = 0; k < 3; k++) {
				int ly = this.positionY + 16 + k * 24;
				drawManager.drawBeam(edgeX, ly, edgeX + back * (40 + k * 10), ly, 2f, SPEED_LINE);
			}
			break;
		default:
			break;
		}
	}
}