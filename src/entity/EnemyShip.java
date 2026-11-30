package entity;

import java.awt.Color;

import engine.Cooldown;
import engine.Core;
import engine.DrawManager.SpriteType;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;

/**
 * Implements a enemy ship, to be destroyed by the player.
 * 
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 * 
 */
public class EnemyShip extends Entity {
	
	/** Point value of a type A enemy. */
	private static final int A_TYPE_POINTS = 10;
	/** Point value of a type B enemy. */
	private static final int B_TYPE_POINTS = 20;
	/** Point value of a type C enemy. */
	private static final int C_TYPE_POINTS = 30;
	/** Point value of a bonus enemy. */
	private static final int BONUS_TYPE_POINTS = 100;
	/** Weaver and Lancer are worth more: they are harder to dodge. */
	private static final int WEAVER_POINTS = 30;
	private static final int LANCER_POINTS = 40;
	/** How long a Lancer glows red before firing (SCRUM-28). */
	public static final int LANCER_CHARGE_MILLIS = 1000;

	/** Cooldown between sprite changes. */
	private Cooldown animationCooldown;
	/** Checks if the ship has been hit by a bullet. */
	private boolean isDestroyed;
	/** Remaining health; ordinary and bonus ships start with one hit point. */
	private int health = 1;
	/** Starting health, retained for temporary card-ally blueprints. */
	private int maxHealth = 1;
	/** Values of the ship, in points, when destroyed. */
	private int pointValue;
	/** How long the explosion flickers after a hit, in milliseconds. */
	private static final int FLICKER_TIME = 150;
	/** Time between each flicker on/off switch, in milliseconds. */
	private static final int FLICKER_INTERVAL = 50;
	/** How long the explosion takes to fade away, in milliseconds. */
	private static final int FADE_TIME = 300;
	/** Moment the ship was destroyed. */
	private long destroyedAt;
	/** Running while a Lancer charges; null when it is not charging. */
	private Cooldown chargeCooldown;

	/**
	 * Constructor, establishes the ship's properties.
	 * 
	 * @param positionX
	 *            Initial position of the ship in the X axis.
	 * @param positionY
	 *            Initial position of the ship in the Y axis.
	 * @param spriteType
	 *            Sprite type, image corresponding to the ship.
	 */
	public EnemyShip(final int positionX, final int positionY,
			final SpriteType spriteType) {
		super(positionX, positionY, 12 * 2, 8 * 2, Color.WHITE);

		this.spriteType = spriteType;
		this.animationCooldown = Core.getCooldown(500);
		this.isDestroyed = false;

		switch (this.spriteType) {
		case EnemyShipA1:
		case EnemyShipA2:
			this.pointValue = A_TYPE_POINTS;
			break;
		case EnemyShipB1:
		case EnemyShipB2:
			this.pointValue = B_TYPE_POINTS;
			break;
		case EnemyShipC1:
		case EnemyShipC2:
			this.pointValue = C_TYPE_POINTS;
			break;
		case EnemyShipD1:
		case EnemyShipD2:
			this.pointValue = WEAVER_POINTS;
			break;
		case EnemyShipE1:
		case EnemyShipE2:
			this.pointValue = LANCER_POINTS;
			break;
		default:
			this.pointValue = 0;
			break;
		}
	}

	/** Creates an ordinary enemy with configurable health and the same sprite. */
	public EnemyShip(final int positionX, final int positionY,
			final SpriteType spriteType, final int health) {
		this(positionX, positionY, spriteType);
		if (health < 1)
			throw new IllegalArgumentException("Enemy health must be positive");
		this.health = health;
		this.maxHealth = health;
		if (health > 1)
			setColor(Color.YELLOW);
	}

	/**
	 * Applies damage and reports a lethal hit. The formation/caller still owns
	 * destruction and rewards, so a surviving hit cannot remove a shooter.
	 */
	public final boolean takeDamage(final int damage) {
		if (damage <= 0 || this.isDestroyed || this.health == 0)
			return false;
		this.health = Math.max(0, this.health - damage);
		if (this.health == 1)
			setColor(Color.WHITE);
		return this.health == 0;
	}

	/** @return Remaining hit points. */
	public final int getHealth() {
		return this.health;
	}

	/** @return Starting health before this enemy took damage. */
	public final int getMaxHealth() {
		return this.maxHealth;
	}

	/**
	 * Constructor, establishes the ship's properties for a special ship, with
	 * known starting properties.
	 */
	public EnemyShip() {
		super(-32, 60, 16 * 2, 7 * 2, Color.RED);

		this.spriteType = SpriteType.EnemyShipSpecial;
		this.isDestroyed = false;
		this.pointValue = BONUS_TYPE_POINTS;
	}

	/**
	 * Getter for the score bonus if this ship is destroyed.
	 * 
	 * @return Value of the ship.
	 */
	public final int getPointValue() {
		return this.pointValue;
	}

	/**
	 * Moves the ship the specified distance.
	 * 
	 * @param distanceX
	 *            Distance to move in the X axis.
	 * @param distanceY
	 *            Distance to move in the Y axis.
	 */
	public final void move(final int distanceX, final int distanceY) {
		this.positionX += distanceX;
		this.positionY += distanceY;
	}

	/** True for the Weaver enemy, which fires zigzag bullets. */
	public final boolean isWeaver() {
		return this.spriteType == SpriteType.EnemyShipD1
				|| this.spriteType == SpriteType.EnemyShipD2;
	}

	/** True for the Lancer enemy, which charges before firing a lance. */
	public final boolean isLancer() {
		return this.spriteType == SpriteType.EnemyShipE1
				|| this.spriteType == SpriteType.EnemyShipE2;
	}

	/** Starts the Lancer's warning glow; it fires when the charge ends. */
	public final void startCharge() {
		this.chargeCooldown = Core.getCooldown(LANCER_CHARGE_MILLIS);
		this.chargeCooldown.reset();
		setColor(Color.RED);
	}
	/**
	 * Keeps a charging Lancer's warning from running out during a pause.
	 *
	 * @param pausedMilliseconds
	 *            How long the game was paused.
	 */
	public final void delayCharge(final long pausedMilliseconds) {
		if (this.chargeCooldown != null)
			this.chargeCooldown.delayBy(pausedMilliseconds);
	}

	/** True while the Lancer is glowing and about to fire. */
	public final boolean isCharging() {
		return this.chargeCooldown != null;
	}

	/**
	 * Ends the charge once its time is up.
	 *
	 * @return true exactly once, on the frame the Lancer should fire
	 */
	public final boolean finishCharge() {
		if (this.chargeCooldown == null
				|| !this.chargeCooldown.checkFinished())
			return false;
		this.chargeCooldown = null;
		setColor(Color.WHITE);
		return true;
	}

	/**
	 * Updates attributes, mainly used for animation purposes.
	 */
	public final void update() {
		if (this.animationCooldown.checkFinished()) {
			this.animationCooldown.reset();

			switch (this.spriteType) {
			case EnemyShipA1:
				this.spriteType = SpriteType.EnemyShipA2;
				break;
			case EnemyShipA2:
				this.spriteType = SpriteType.EnemyShipA1;
				break;
			case EnemyShipB1:
				this.spriteType = SpriteType.EnemyShipB2;
				break;
			case EnemyShipB2:
				this.spriteType = SpriteType.EnemyShipB1;
				break;
			case EnemyShipC1:
				this.spriteType = SpriteType.EnemyShipC2;
				break;
			case EnemyShipC2:
				this.spriteType = SpriteType.EnemyShipC1;
				break;
			case EnemyShipD1:
				this.spriteType = SpriteType.EnemyShipD2;
				break;
			case EnemyShipD2:
				this.spriteType = SpriteType.EnemyShipD1;
				break;
			case EnemyShipE1:
				this.spriteType = SpriteType.EnemyShipE2;
				break;
			case EnemyShipE2:
				this.spriteType = SpriteType.EnemyShipE1;
				break;
			default:
				break;
			}
		}
	}

	/**
	 * Destroys the ship, causing an explosion.
	 */
	public final void destroy() {
		if (!this.isDestroyed) {
			this.health = 0;
			this.isDestroyed = true;
			this.spriteType = SpriteType.Explosion;
			this.destroyedAt = System.currentTimeMillis();
			SoundManager.getInstance().playSfx(Sound.ENEMY_EXPLOSION);
		}
	}
	
	/** Opacity: 1 = visible, 0 = invisible. Flickers first, then fades. */
	public final float getAlpha() {
		if (!this.isDestroyed)
			return 1f;
		long elapsed = System.currentTimeMillis() - this.destroyedAt;
		if (elapsed < FLICKER_TIME)
			return (elapsed / FLICKER_INTERVAL) % 2 == 0 ? 1f : 0.2f;
		long fading = elapsed - FLICKER_TIME;
		if (fading >= FADE_TIME)
			return 0f;
		return 1f - fading / (float) FADE_TIME;
	}
	
	/** True when the flicker + fade animation is over. */
	public final boolean isFadeFinished() {
		return this.isDestroyed && System.currentTimeMillis()
			- this.destroyedAt >= FLICKER_TIME + FADE_TIME;
	}

	/**
	 * Checks if the ship has been destroyed.
	 *
	 * @return True if the ship has been destroyed.
	 */
	public final boolean isDestroyed() {
		return this.isDestroyed;
	}
}
