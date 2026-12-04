package entity;

import java.awt.Color;
import java.util.Set;

import engine.Cooldown;
import engine.Core;
import cardsystem.CardAPI;
import engine.DrawManager.SpriteType;

/**
 * Implements a ship, to be controlled by the player.
 *
 * @author <a href="mailto:RobertoIA1987@gmail.com">Roberto Izquierdo Amo</a>
 *
 */
public class Ship extends Entity {

	/** Speed of the bullets shot by the ship. */
	private static final int BULLET_SPEED = -6;
	/** Distance in px from the ship's center to each barrel of a two-way ship. */
	private static final int BARREL_OFFSET = 8;

	/**
	 * Types of player ships. Each type has its own speed, shooting interval
	 * and sprite.
	 */
	/**
	 * Types of player ships. Each type has its own speed, shooting interval
	 * and sprite.
	 */
	public enum ShipType {
		/** Standard ship. */
		STANDARD(2, 750, SpriteType.Ship),
		/** Ship with a high movement speed. */
		FAST_MOVE(4, 750, SpriteType.ShipFastMove),
		/** Ship that shoots a bullet from each of its two barrels. */
		TWO_WAY(1, 1000, SpriteType.ShipTwoWay),
		/** Ship with a high rate of fire. */
		FAST_ATTACK(2, 375, SpriteType.ShipFastAttack),
		/** Ship with a large projectile. */
		BIG_BULLET(2, 1000, SpriteType.ShipBigBullet);

		/** Movement of the ship for each unit of time. */
		private final int speed;
		/** Time between shots, in milliseconds. */
		private final int shootingInterval;
		/** Sprite of the ship while it is not destroyed. */
		private final SpriteType idleSprite;

		/**
		 * Constructor, establishes the properties of the ship type.
		 *
		 * @param speed
		 *            Movement of the ship for each unit of time.
		 * @param shootingInterval
		 *            Time between shots, in milliseconds.
		 * @param idleSprite
		 *            Sprite of the ship while it is not destroyed.
		 */
		ShipType(final int speed, final int shootingInterval,
				 final SpriteType idleSprite) {
			this.speed = speed;
			this.shootingInterval = shootingInterval;
			this.idleSprite = idleSprite;
		}

		/**
		 * Read-only stats, so the Shop and Customize screens can show them
		 * without keeping their own copy (GoG - Currency System).
		 *
		 * @return Movement of the ship for each unit of time.
		 */
		public int getSpeed() {
			return this.speed;
		}

		/** @return Time between shots, in milliseconds. */
		public int getShootingInterval() {
			return this.shootingInterval;
		}

		/** @return Bullets fired per shot. */
		public int getBulletsPerShot() {
			return this == TWO_WAY ? 2 : 1;
		}

		/** @return Sprite of the ship while it is not destroyed. */
		public SpriteType getIdleSprite() {
			return this.idleSprite;
		}
	}

	/** Type of this ship. */
	private final ShipType type;
	/** Sprite drawn while the ship is not destroyed: the type's own, or a shape skin's. */
	private SpriteType idleSprite;

	/**
	 * AUTHORED BY: VFX TEAM (effection)
	 *
	 * Blink settings for low health.
	 */
	private static final int BLINK_INTERVAL = 200;
	private static final Color BASE_COLOR = Color.GREEN;
	private static final Color BLINK_COLOR = new Color(255, 60, 60);

	/** Colour of the ship when not blinking; changed by skins (GoG). */
	private Color skinColor = BASE_COLOR;

	/** Minimum time between shots. */
	private Cooldown shootingCooldown;
	/** Time spent inactive between hits. */
	private Cooldown destructionCooldown;
	/** Extra shots per second from items, added to the base rate (Team CS). */
	private double itemFireRateBonus;
	/** Extra bullet speed from items, added to the base speed (Team CS). */
	private double itemBulletSpeedBonus;
	/** Extra movement speed from items, added to the base speed (Team CS). */
	private int itemMovementSpeedBonus;
	/** Multiplicative firing-rate bonus from equipped cards. */
	private double cardFireRateMultiplier = 1.0;
	/** Multiplicative projectile dimensions bonus from equipped cards. */
	private double cardProjectileSizeMultiplier = 1.0;
	/** Multiplicative projectile-size bonus from equipped gear. */
	private double gearProjectileSizeMultiplier = 1.0;
	/** Multiplicative fire-rate bonus from equipped gear. */
	private double gearFireRateMultiplier = 1.0;
	/** Multiplicative movement-speed bonus from equipped gear. */
	private double gearMovementSpeedMultiplier = 1.0;
	/** Multiplicative bullet-speed bonus from equipped gear. */
	private double gearProjectileSpeedMultiplier = 1.0;
	/** Part of a pixel left over from the last move, so decimal speeds add up (SCRUM-81). */
	private double moveCarry = 0.0;
	/** Same, for up/down moves on levels 11-20. */
	private double verticalCarry = 0.0;
	/** Multiplicative projectile speed bonus from equipped cards. */
	private double cardProjectileSpeedMultiplier = 1.0;
	/** Additive Griffin Blessing bonuses to the selected ship's base stats. */
	private int cardMovementSpeedBonus;
	private double cardFiringRateBonus;
	private int cardAdditionalBulletsPerShot;

	/**
	 * AUTHORED BY: VFX TEAM (effection)
	 *
	 * Blink state for low health.
	 */
	private Cooldown blinkCooldown;
	private boolean blinking;
	private boolean blinkOn;

	/**
	 * Constructor, establishes the ship's properties.
	 *
	 * @param positionX
	 *            Initial position of the ship in the X axis.
	 * @param positionY
	 *            Initial position of the ship in the Y axis.
	 */
	public Ship(final int positionX, final int positionY) {
		this(positionX, positionY, ShipType.STANDARD);
	}

	/**
	 * Constructor, establishes the ship's properties.
	 *
	 * @param positionX
	 *            Initial position of the ship in the X axis.
	 * @param positionY
	 *            Initial position of the ship in the Y axis.
	 * @param type
	 *            Type of the ship, which defines its speed and sprite.
	 */
	public Ship(final int positionX, final int positionY, final ShipType type) {
		super(positionX, positionY, 13 * 2, 8 * 2, Color.GREEN);

		this.type = type;
		this.idleSprite = type.idleSprite;
		this.spriteType = this.idleSprite;
		this.shootingCooldown = Core.getCooldown(type.shootingInterval);
		this.destructionCooldown = Core.getCooldown(1000);

		/**
		 * AUTHORED BY: VFX TEAM (effection)
		 */
		this.blinkCooldown = Core.getCooldown(BLINK_INTERVAL);
	}

	/**
	 * Moves the ship speed uni ts right, or until the right screen border is
	 * reached.
	 */
	public final void moveRight() {
		this.positionX += nextStep();
	}

	/**
	 * Moves the ship speed units left, or until the left screen border is
	 * reached.
	 */
	public final void moveLeft() {
		this.positionX -= nextStep();
	}

	/** Whole pixels for this frame's move; the leftover fraction carries over. */
	private int nextStep() {
		this.moveCarry += getExactSpeed();
		int step = (int) this.moveCarry;
		this.moveCarry -= step;
		return step;
	}

	/**
	 * Whole pixels for this frame's up/down move, with its own leftover
	 * fraction, so gear speed bonuses count vertically too.
	 *
	 * @return Pixels to move up or down this frame.
	 */
	public final int nextVerticalStep() {
		this.verticalCarry += getExactSpeed();
		int step = (int) this.verticalCarry;
		this.verticalCarry -= step;
		return step;
	}

	/**
	 * Shoots a bullet upwards. A two-way ship shoots one bullet from each of
	 * its two barrels instead.
	 *
	 * @param bullets
	 *            List of bullets on screen, to add the new bullet.
	 * @return Checks if the bullet was shot correctly.
	 */
	public final boolean shoot(final Set<Bullet> bullets) {
		return shoot(bullets, null);
	}

	/** Fires the Card System's normalized spread pattern when Triple Space Shot is active. */
	public final boolean shoot(final Set<Bullet> bullets,
			final CardAPI.ProjectilePattern pattern) {
		if (this.shootingCooldown.checkFinished()) {
			this.shootingCooldown.reset();
			final int centerX = positionX + this.width / 2;
			final int bulletSpeed = (int) Math.round((BULLET_SPEED
					- this.itemBulletSpeedBonus) * this.cardProjectileSpeedMultiplier
					* this.gearProjectileSpeedMultiplier);
			if (pattern != null && pattern.getProjectileCount() > 1) {
				final int speedMagnitude = Math.max(1, Math.abs(bulletSpeed));
				final int projectileWidth = Math.max(1, (int) Math.round(
						Bullet.DEFAULT_WIDTH * this.cardProjectileSizeMultiplier * this.gearProjectileSizeMultiplier));
				final int projectileHeight = Math.max(1, (int) Math.round(
						Bullet.DEFAULT_HEIGHT * this.cardProjectileSizeMultiplier * this.gearProjectileSizeMultiplier));
				for (CardAPI.ProjectileDirection direction : pattern.getDirections()) {
					int vx = (int) Math.round(speedMagnitude * direction.getDirectionX());
					int vy = (int) Math.round(speedMagnitude * direction.getDirectionY());
					if (vx == 0 && vy == 0) vy = BULLET_SPEED;
					Bullet projectile = BulletPool.getCustomBullet(centerX, positionY,
							vy, projectileWidth, projectileHeight);
					projectile.setSpeedX(vx);
					bullets.add(projectile);
				}
				// Griffin's +2 bullets-per-shot stat remains additive to the spread.
				for (int i = 0; i < this.cardAdditionalBulletsPerShot; i++) {
					double angle = Math.toRadians(i % 2 == 0 ? -28.0 : 28.0);
					int vx = (int) Math.round(Math.sin(angle) * speedMagnitude);
					int vy = (int) Math.round(-Math.cos(angle) * speedMagnitude);
					Bullet projectile = BulletPool.getCustomBullet(centerX, positionY,
							vy, projectileWidth, projectileHeight);
					projectile.setSpeedX(vx);
					bullets.add(projectile);
				}
				return true;
			}
			final int bulletWidth = Math.max(1, (int) Math.round(
					Bullet.DEFAULT_WIDTH * this.cardProjectileSizeMultiplier * this.gearProjectileSizeMultiplier));
			final int bulletHeight = Math.max(1, (int) Math.round(
					Bullet.DEFAULT_HEIGHT * this.cardProjectileSizeMultiplier * this.gearProjectileSizeMultiplier));
			final int extraBullets = this.cardAdditionalBulletsPerShot;
			final int baseBullets = this.type.getBulletsPerShot();
			final int[] barrelOffsets = new int[baseBullets + extraBullets];
			if (this.type == ShipType.TWO_WAY) {
				barrelOffsets[0] = -BARREL_OFFSET;
				barrelOffsets[1] = BARREL_OFFSET;
			} else {
				barrelOffsets[0] = 0;
			}
			for (int i = 0; i < extraBullets; i++) {
				int layer = (i / 2) + (this.type == ShipType.TWO_WAY ? 2 : 1);
				barrelOffsets[baseBullets + i] = (i % 2 == 0 ? -1 : 1) * layer * BARREL_OFFSET;
			}
			final int projectileWidth = this.type == ShipType.BIG_BULLET
					? Math.max(1, (int) Math.round(18 * this.cardProjectileSizeMultiplier * this.gearProjectileSizeMultiplier))
					: bulletWidth;
			final int projectileHeight = this.type == ShipType.BIG_BULLET
					? Math.max(1, (int) Math.round(30 * this.cardProjectileSizeMultiplier * this.gearProjectileSizeMultiplier))
					: bulletHeight;
			for (int offset : barrelOffsets) {
				bullets.add(BulletPool.getCustomBullet(centerX + offset, positionY,
						bulletSpeed, projectileWidth, projectileHeight));
			}
			return true;
		}
		return false;
	}

	/** Keeps the shooting cooldown from advancing during a pause. */
	public final void resumeAfterPause(final long pausedMilliseconds) {
		this.shootingCooldown.delayBy(pausedMilliseconds);
	}

	/**
	 * Sets the bonuses items add on top of the base fire rate and bullet
	 * speed (Team CS - Item System). The base values stay unchanged; with
	 * both bonuses at 0 the ship shoots exactly as before.
	 *
	 * @param fireRateBonus
	 *            Extra shots per second.
	 * @param bulletSpeedBonus
	 *            Extra bullet speed in pixels per frame.
	 */
	public final void setItemBonuses(final double fireRateBonus,
									 final double bulletSpeedBonus) {
		setItemBonuses(fireRateBonus, bulletSpeedBonus, 0);
	}

	/**
	 * Same as {@link #setItemBonuses(double, double)}, plus extra movement
	 * speed (e.g. the boost item), added on top of the base speed and rounded
	 * to whole pixels per frame.
	 *
	 * @param fireRateBonus
	 *            Extra shots per second.
	 * @param bulletSpeedBonus
	 *            Extra bullet speed in pixels per frame.
	 * @param movementSpeedBonus
	 *            Extra movement speed in pixels per frame.
	 */
	public final void setItemBonuses(final double fireRateBonus,
									 final double bulletSpeedBonus, final double movementSpeedBonus) {
		this.itemMovementSpeedBonus = (int) Math.round(Math.max(0,
				movementSpeedBonus));
		this.itemBulletSpeedBonus = Math.max(0, bulletSpeedBonus);
		this.itemFireRateBonus = Math.max(0, fireRateBonus);
		updateShootingInterval();
	}

	/** Applies the currently equipped card's basic combat modifiers. */
	public final void setCardBonuses(final double fireRateMultiplier,
				final double projectileSizeMultiplier,
				final double projectileSpeedMultiplier) {
		this.cardFireRateMultiplier = Math.max(0.1, fireRateMultiplier);
		this.cardProjectileSizeMultiplier = Math.max(0.1, projectileSizeMultiplier);
		this.cardProjectileSpeedMultiplier = Math.max(0.1, projectileSpeedMultiplier);
		updateShootingInterval();
	}

	/** Applies percentage-based bonuses from the ship's equipped gear. */
	public final void setGearBonuses(final double movementSpeedBonus,
				final double fireRateBonus, final double projectileSizeBonus,
				final double projectileSpeedBonus) {
		this.gearMovementSpeedMultiplier = Math.max(1.0, 1.0 + movementSpeedBonus);
		this.gearFireRateMultiplier = Math.max(1.0, 1.0 + fireRateBonus);
		this.gearProjectileSizeMultiplier = Math.max(1.0, 1.0 + projectileSizeBonus);
		this.gearProjectileSpeedMultiplier = Math.max(1.0, 1.0 + projectileSpeedBonus);
		updateShootingInterval();
	}

	/** Applies the effective ship base-stat deltas produced by the Card System. */
	public final void setCardBaseStatBonuses(final double movementSpeedBonus,
				final double firingRateBonus, final double bulletsPerShotBonus) {
		this.cardMovementSpeedBonus = Math.max(0, (int) Math.round(movementSpeedBonus));
		this.cardFiringRateBonus = Math.max(0.0, firingRateBonus);
		this.cardAdditionalBulletsPerShot = Math.max(0, (int) Math.round(bulletsPerShotBonus));
		updateShootingInterval();
	}

	private void updateShootingInterval() {
		double shotsPerSecond = (1000.0 / this.type.shootingInterval
				+ this.itemFireRateBonus + this.cardFiringRateBonus)
				* this.cardFireRateMultiplier * this.gearFireRateMultiplier;
		this.shootingCooldown.setDuration((int) Math.max(1, Math.round(1000.0 / shotsPerSecond)));
	}

	/**
	 * Paints the ship in a skin colour (GoG - Currency System). The
	 * low-health blink still flashes red and returns to this colour.
	 *
	 * @param color
	 *            Skin colour; null goes back to the standard green.
	 */
	public final void setSkinColor(final Color color) {
		this.skinColor = color == null ? BASE_COLOR : color;
		if (!this.blinkOn)
			setColor(this.skinColor);
	}

	/**
	 * Draws the ship with another shape (A1 - ship skins). Only the sprite
	 * changes: hitbox, speed and shooting stay those of the ship type.
	 *
	 * @param sprite
	 *            Sprite to use while the ship is not destroyed; null goes
	 *            back to the ship type's own sprite.
	 */
	public final void setShapeSprite(final SpriteType sprite) {
		this.idleSprite = sprite == null ? this.type.idleSprite : sprite;
		if (!isDestroyed())
			this.spriteType = this.idleSprite;
	}

	/** Equipped shape even while the ship is temporarily destroyed. */
	public final SpriteType getIdleSprite() {
		return this.idleSprite;
	}

	/**
	 * Updates status of the ship.
	 */
	public final void update() {
		if (!this.destructionCooldown.checkFinished())
			this.spriteType = SpriteType.ShipDestroyed;
		else
			this.spriteType = this.idleSprite;

		/**
		 * AUTHORED BY: VFX TEAM (effection)
		 *
		 * Toggle color each BLINK_INTERVAL ms.
		 */
		if (this.blinking && this.blinkCooldown.checkFinished()) {
			this.blinkOn = !this.blinkOn;
			setColor(this.blinkOn ? BLINK_COLOR : this.skinColor);
			this.blinkCooldown.reset();
		}
	}

	/**
	 * AUTHORED BY: VFX TEAM (effection)
	 *
	 * Turns low-health blinking on or off.
	 *
	 * @param blinking
	 *            True to start blinking.
	 */
	public final void setBlinking(final boolean blinking) {
		if (this.blinking == blinking)
			return;
		this.blinking = blinking;
		this.blinkOn = false;
		setColor(this.skinColor);
		this.blinkCooldown.reset();
	}

	/**
	 * Switches the ship to its destroyed state.
	 */
	public final void destroy() {
		this.destructionCooldown.reset();
	}

	/**
	 * Checks if the ship is destroyed.
	 *
	 * @return True if the ship is currently destroyed.
	 */
	public final boolean isDestroyed() {
		return !this.destructionCooldown.checkFinished();
	}

	/**
	 * Getter for the ship's speed.
	 *
	 * @return Speed of the ship, including any item bonus.
	 */
	public final int getSpeed() {
		return (int) Math.round(getExactSpeed());
	}

	/** @return Speed with decimals, so small gear bonuses still count. */
	public final double getExactSpeed() {
		return this.type.speed * this.gearMovementSpeedMultiplier
				+ this.itemMovementSpeedBonus + this.cardMovementSpeedBonus;
	}

	/**
	 * Base movement speed without item bonuses (Team CS - Item System).
	 *
	 * @return Base speed in pixels per frame.
	 */
	public final int getBaseSpeed() {
		return this.type.speed;
	}

	/**
	 * Base fire rate without item bonuses (Team CS - Item System).
	 *
	 * @return Base shots per second.
	 */
	public final double getBaseFireRate() {
		return 1000.0 / this.type.shootingInterval;
	}

	/**
	 * Getter for the ship's type.
	 *
	 * @return Type of the ship.
	 */
	public final ShipType getType() {
		return this.type;
	}
}
