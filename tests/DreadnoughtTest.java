import java.awt.Color;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import engine.BossIntro;
import engine.Cooldown;
import engine.Core;
import engine.GameSettings;
import entity.Bullet;
import entity.Dreadnought;
import entity.Entity;

/** Standalone checks for the level 25 boss, the Grinmaw Dreadnought. */
public final class DreadnoughtTest {
	private static final int WIDTH = 540;
	private static final int HEIGHT = 720;
	private static final GameSettings SETTINGS = new GameSettings(5, 4, 6, 1100);
	private static int checks;

	private static Object get(final Object target, final String name) throws Exception {
		Field field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(target);
	}

	private static Object call(final Object target, final String name, final Object... args)
			throws Exception {
		for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass())
			for (Method method : c.getDeclaredMethods())
				if (method.getName().equals(name) && method.getParameterCount() == args.length) {
					method.setAccessible(true);
					return method.invoke(target, args);
				}
		throw new NoSuchMethodException(name);
	}

	private static Field constant(final String name) throws Exception {
		Field field = Dreadnought.class.getDeclaredField(name);
		field.setAccessible(true);
		return field;
	}

	private static void check(final boolean condition, final String message) {
		checks++;
		if (!condition)
			throw new AssertionError(message);
	}

	/** Ends a running step timer right away. */
	private static void finish(final Object boss, final String cooldown) throws Exception {
		((Cooldown) get(boss, cooldown)).setDuration(0);
		Thread.sleep(3);
	}

	/** Checks a hit with the after-hit grace time cleared, so checks don't affect each other. */
	private static boolean hits(final Dreadnought boss, final Entity ship) throws Exception {
		Field at = Dreadnought.class.getDeclaredField("playerHitAt");
		at.setAccessible(true);
		at.setLong(boss, 0L);
		return boss.hitsPlayer(ship);
	}

	private static String laser(final Object boss) throws Exception {
		return get(boss, "laser").toString();
	}

	private static Dreadnought boss() {
		Dreadnought boss = new Dreadnought(WIDTH / 2, WIDTH);
		boss.moveBoss(WIDTH, HEIGHT, SETTINGS);
		return boss;
	}

	/** A ship-sized box with its centre at (x, y). */
	private static Entity shipAt(final int x, final int y) {
		return new Entity(x - 13, y - 8, 26, 16, Color.GREEN);
	}

	private static int lensX(final Object boss) throws Exception {
		return (Integer) call(boss, "lensX");
	}

	private static int lensY(final Object boss) throws Exception {
		return (Integer) call(boss, "lensY");
	}

	@org.junit.jupiter.api.Test
	void runExistingChecks() throws Exception {
		// 1. Level 25 is a two-phase boss level at the end of the campaign.
		check(Core.getNumLevels() == 25, "the campaign ends on level 25");
		BossIntro card = BossIntro.forLevel(25);
		check(card != null && card.getPhases() == 2, "level 25 has a two-phase boss card");
		Dreadnought boss = boss();
		check(boss.getHp() == Dreadnought.MAX_HP && boss.getMaxHp() == Dreadnought.MAX_HP,
				"the boss starts at full health");
		check(boss.getPositionX() >= 0 && boss.getPositionX() + boss.getWidth() <= WIDTH,
				"the boss's hull starts on screen");

		// 2. The laser warns first; the warning itself does no harm.
		boss.update();
		check(laser(boss).equals("IDLE"), "no laser before its timer");
		call(boss, "startLaser");
		Entity under = shipAt(lensX(boss), HEIGHT - 40);
		Entity aside = shipAt(lensX(boss) + 60, HEIGHT - 40);
		check(laser(boss).equals("WARNING"), "a laser starts with a warning");
		check(!hits(boss, under), "the warning line does not hurt");
		int x = boss.getPositionX();
		boss.moveBoss(WIDTH, HEIGHT, SETTINGS);
		check(boss.getPositionX() == x, "the boss holds still while aiming");
		Set<Bullet> bullets = new HashSet<Bullet>();
		check(!boss.shoot(bullets, SETTINGS) && bullets.isEmpty(),
				"no pylon shots while the laser is out");

		// 3. The beam hits straight down and misses a ship that stepped aside.
		finish(boss, "laserStepCooldown");
		boss.shoot(bullets, SETTINGS);
		check(laser(boss).equals("FIRING"), "the warning turns into the beam");
		check(hits(boss, under), "the beam hits a ship below the lens");
		check(!boss.hitsPlayer(under), "no second hit right after one: the ship gets a grace time");
		check(!hits(boss, aside), "the beam misses a ship 60 px to the side");
		check(!hits(boss, shipAt(lensX(boss), lensY(boss) - 30)),
				"nothing above the lens is hit");
		finish(boss, "laserStepCooldown");
		boss.shoot(bullets, SETTINGS);
		check(laser(boss).equals("IDLE"), "the beam ends on its timer");
		check(!hits(boss, under), "no hit after the beam ends");

		// 4. The wait between lasers is 2 to 3 seconds, 1.5 to 2.3 in phase 2.
		check(constant("LASER_INTERVAL").getInt(null) - constant("LASER_VARIANCE").getInt(null) == 2000
				&& constant("LASER_INTERVAL").getInt(null) + constant("LASER_VARIANCE").getInt(null) == 3000,
				"lasers come every 2 to 3 seconds");
		check(constant("LASER_INTERVAL_PHASE_TWO").getInt(null)
				+ constant("LASER_VARIANCE_PHASE_TWO").getInt(null) < 2000 + 500,
				"phase 2 lasers come faster");

		// 5. Missiles are slower than bullets, home in, then stop steering.
		Dreadnought shooter = boss();
		shooter.setTarget(WIDTH - 20, HEIGHT - 40);
		call(shooter, "launchMissile");
		List<?> missiles = (List<?>) get(shooter, "missiles");
		check(missiles.size() == 1, "a missile is launched");
		check(constant("MISSILE_SPEED").getDouble(null) < 5,
				"missiles are slower than enemy bullets (5 px per frame)");
		for (int i = 0; i < 20; i++)
			call(shooter, "moveMissiles");
		Object missile = missiles.get(0);
		check((Double) get(missile, "speedX") > 0, "the missile steers toward a ship on its right");
		Field y = missile.getClass().getDeclaredField("y");
		y.setAccessible(true);
		y.setDouble(missile, HEIGHT - 70);
		double locked = (Double) get(missile, "speedX");
		shooter.setTarget(20, HEIGHT - 40);
		call(shooter, "moveMissiles");
		check((Double) get(missile, "speedX") == locked,
				"the missile stops steering near the player, so it can be dodged");
		call(shooter, "launchMissile");
		call(shooter, "launchMissile");
		check(missiles.size() == 2, "at most 2 missiles fly at once in phase 1");
		double mx = (Double) get(missile, "x");
		double my = (Double) get(missile, "y");
		check(hits(shooter, shipAt((int) mx, (int) my)), "a missile hits the ship it touches");
		check(missiles.size() == 1, "a missile that hits is used up");
		for (int i = 0; i < 400; i++)
			call(shooter, "moveMissiles");
		check(missiles.isEmpty(), "missiles that leave the screen are removed");

		// 6. Half health starts the overload; the boss cannot be hurt during it.
		Dreadnought tough = boss();
		int score = 0;
		while (tough.getHp() > Dreadnought.PHASE_TWO_HP)
			score += tough.manageCollisionsBoss(null);
		check(score > 0, "hits score points");
		check((Boolean) get(tough, "transitioning"), "half health starts the overload");
		check(tough.isFreezeImmune(), "freeze does not stop the overload");
		check(tough.manageCollisionsBoss(null) == 0 && tough.getHp() == Dreadnought.PHASE_TWO_HP,
				"no damage during the overload");
		finish(tough, "transitionCooldown");
		tough.update();
		check(tough.isPhaseTwo(), "phase 2 starts after the overload");

		// 7. Phase 2 fires a fan of three beams.
		call(tough, "startLaser");
		finish(tough, "laserStepCooldown");
		tough.shoot(bullets, SETTINGS);
		int lx = lensX(tough);
		int ly = lensY(tough);
		int below = 300;
		check(hits(tough, shipAt(lx, ly + below)), "the middle beam still hits");
		check(hits(tough, shipAt((int) (lx + 0.4 * below), ly + below)), "the right beam hits");
		check(hits(tough, shipAt((int) (lx - 0.4 * below), ly + below)), "the left beam hits");
		check(!hits(tough, shipAt((int) (lx + 0.2 * below), ly + below)),
				"there is a gap between beams");
		call(tough, "launchMissile");
		call(tough, "launchMissile");
		call(tough, "launchMissile");
		call(tough, "launchMissile");
		check(((List<?>) get(tough, "missiles")).size() == 3, "phase 2 allows 3 missiles");

		// 8. Pylon shots: one per volley in phase 1, two in phase 2.
		Dreadnought gunner = boss();
		Set<Bullet> volley = new HashSet<Bullet>();
		check(!gunner.shoot(volley, SETTINGS), "the first shot waits for its timer");
		finish(gunner, "shootCooldown");
		check(gunner.shoot(volley, SETTINGS) && volley.size() == 1, "phase 1 fires one pylon shot");
		Set<Bullet> twin = new HashSet<Bullet>();
		finish(tough, "laserStepCooldown");
		tough.shoot(twin, SETTINGS); // ends the beam
		finish(tough, "shootCooldown");
		check(tough.shoot(twin, SETTINGS) && twin.size() == 2, "phase 2 fires from both pylons");

		// 9. The last hit destroys it and pays the kill bonus.
		while (tough.getHp() > 1)
			tough.manageCollisionsBoss(null);
		check(tough.manageCollisionsBoss(null) > 300 && tough.isDestroyed(),
				"the last hit destroys the boss with a bonus");
		check(!hits(tough, shipAt(lx, ly + below)), "a destroyed boss hurts no one");

		// 10. Pausing keeps the timers still.
		Dreadnought paused = boss();
		call(paused, "startLaser");
		((Cooldown) get(paused, "laserStepCooldown")).setDuration(50);
		((Cooldown) get(paused, "laserStepCooldown")).reset();
		paused.resumeAfterPause(10000);
		Thread.sleep(80);
		paused.shoot(bullets, SETTINGS);
		check(laser(paused).equals("WARNING"), "a pause does not use up the warning time");

		// 11. The art: phase 2 recolours the reactor.
		Method frame = Class.forName("entity.DreadnoughtArt").getDeclaredMethod("frame",
				int.class, boolean.class);
		frame.setAccessible(true);
		BufferedImage calm = (BufferedImage) frame.invoke(null, 0, false);
		BufferedImage hot = (BufferedImage) frame.invoke(null, 0, true);
		check(calm.getWidth() == 160 && calm.getHeight() == 80, "frames are 160 x 80 art pixels");
		check(calm.getRGB(80, 52) != hot.getRGB(80, 52), "the phase 2 core has a new colour");
		check((calm.getRGB(0, 0) >>> 24) == 0, "the frame background is transparent");

		System.out.println("DreadnoughtTest: " + checks + " checks passed");
	}
}
