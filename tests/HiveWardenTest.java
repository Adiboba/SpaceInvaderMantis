import java.util.HashSet;
import java.util.Set;

import engine.GameSettings;
import entity.Bullet;
import entity.HiveWarden;

/** Standalone checks for SCRUM-122: the HIVE WARDEN level 15 boss. */
public final class HiveWardenTest {
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	/** Runs the boss like the screen does, for a while. */
	private static void run(HiveWarden boss, Set<Bullet> bullets, long millis) throws InterruptedException {
		GameSettings settings = new GameSettings(5, 4, 6, 600);
		long end = System.currentTimeMillis() + millis;
		do {
			boss.update();
			boss.moveBoss(540, 720, settings);
			boss.shoot(bullets, settings);
			Thread.sleep(16);
		} while (System.currentTimeMillis() < end);
	}

	/** A player bullet centred on a point. */
	private static Bullet shotAt(int[] center) {
		return new Bullet(center[0] - Bullet.DEFAULT_WIDTH / 2,
				center[1] - Bullet.DEFAULT_HEIGHT / 2, -6);
	}

	/** Shoots down the first living drone. */
	private static int killDrone(HiveWarden boss) {
		int points = 0;
		for (int i = 0; i < HiveWarden.DRONE_HP; i++)
			points += boss.hitPart(shotAt(boss.getDroneCenters()[0]));
		return points;
	}

	private static void hit(HiveWarden boss, int times) {
		for (int i = 0; i < times; i++)
			boss.manageCollisionsBoss(new Bullet(0, 0, -6));
	}

	public static void main(String[] args) throws InterruptedException {
		Set<Bullet> bullets = new HashSet<Bullet>();

		// 1. The fight opens with a shield held up by 4 drones.
		HiveWarden boss = new HiveWarden(270);
		check(boss.getHp() == HiveWarden.MAX_HP, "starts at full health");
		run(boss, bullets, HiveWarden.VOLLEY_INTERVAL / 2);
		check(boss.aliveDrones() == HiveWarden.DRONES && boss.isShielded(), "4 drones hold up the shield");
		for (int[] c : boss.getDroneCenters())
			check(c[0] > 0 && c[0] < 540 && c[1] > 80, "drones fly on screen, got " + c[0] + "," + c[1]);

		// 2. The shield blocks shots at the queen; a miss is not a drone hit.
		check(boss.manageCollisionsBoss(new Bullet(0, 0, -6)) == 0 && boss.getHp() == HiveWarden.MAX_HP,
				"the shield blocks bullets");
		check(boss.manageCollisionsBoss(null) == 0 && boss.getHp() == HiveWarden.MAX_HP,
				"the shield blocks cards and slashes too");
		check(boss.hitPart(new Bullet(5, 700, -6)) == -1, "a bullet far away hits no drone");

		// 3. Drones take 2 hits; with all down, the queen is exposed.
		int[] first = boss.getDroneCenters()[0];
		check(boss.hitPart(shotAt(first)) == HiveWarden.POINTS_DRONE_HIT, "a drone hit scores");
		check(boss.aliveDrones() == HiveWarden.DRONES, "one hit does not kill a drone");
		check(boss.hitPart(shotAt(boss.getDroneCenters()[0])) == HiveWarden.POINTS_DRONE_KILL, "a drone kill scores more");
		check(boss.aliveDrones() == HiveWarden.DRONES - 1, "the drone is down");
		while (boss.aliveDrones() > 0)
			killDrone(boss);
		check(!boss.isShielded(), "no drones, no shield");
		hit(boss, 10);
		check(boss.getHp() == HiveWarden.MAX_HP - 10, "the exposed queen takes damage");

		// 4. The queen fires zigzag volleys downward meanwhile.
		bullets.clear();
		run(boss, bullets, HiveWarden.VOLLEY_INTERVAL + 100);
		check(bullets.size() >= 3, "a volley of 3, got " + bullets.size());
		boolean down = true;
		for (Bullet b : bullets)
			down &= b.getSpeed() > 0;
		check(down, "volleys fly down, so they are enemy bullets");

		// 5. A new wave comes out after the exposed time, and heals her.
		run(boss, bullets, HiveWarden.EXPOSED_TIME - HiveWarden.VOLLEY_INTERVAL + 100);
		check(boss.aliveDrones() == HiveWarden.DRONES && boss.isShielded(), "a new wave of drones raises the shield");
		killDrone(boss);
		int before = boss.getHp();
		run(boss, bullets, HiveWarden.HEAL_TIME + 150);
		check(boss.getHp() == before + 3 * HiveWarden.HEAL_PER_DRONE,
				"3 living drones heal 6 HP, got " + (boss.getHp() - before));

		// 6. Half HP: a flare, then phase 2 with 6 drones that shoot.
		while (boss.aliveDrones() > 0)
			killDrone(boss);
		hit(boss, boss.getHp() - HiveWarden.PHASE_TWO_HP);
		check(boss.getHp() == HiveWarden.PHASE_TWO_HP, "down to half HP");
		hit(boss, 1);
		check(boss.getHp() == HiveWarden.PHASE_TWO_HP, "no damage during the phase 2 flare");
		run(boss, bullets, HiveWarden.TRANSITION_TIME + 100);
		check(boss.isPhaseTwo(), "phase 2 starts after the flare");
		check(boss.aliveDrones() == HiveWarden.DRONES_PHASE_TWO, "phase 2 brings 6 drones");
		bullets.clear();
		run(boss, bullets, HiveWarden.DRONE_SHOT_INTERVAL * 2 + 100);
		int straight = 0;
		for (Bullet b : bullets)
			if (b.getSpeedX() == 0)
				straight++;
		check(straight >= 1, "phase 2 drones shoot straight down");

		// 7. Heal never lifts her back over half HP in phase 2.
		run(boss, bullets, HiveWarden.HEAL_TIME);
		check(boss.getHp() == HiveWarden.PHASE_TWO_HP, "phase 2 heal stops at half HP");

		// 8. Death.
		while (boss.aliveDrones() > 0)
			killDrone(boss);
		hit(boss, HiveWarden.MAX_HP);
		check(boss.isDestroyed() && boss.getHp() <= 0, "the boss dies at 0 HP");
		bullets.clear();
		run(boss, bullets, 300);
		check(bullets.isEmpty(), "a dead boss fires nothing");
		check(boss.hitPart(new Bullet(270, 130, -6)) == -1, "a dead boss has no drones to hit");

		System.out.println("HiveWardenTest: " + checks + " checks passed");
	}
}