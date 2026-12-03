import java.util.HashSet;
import java.util.Set;

import engine.GameSettings;
import entity.Bullet;
import entity.Warden;

/** Standalone checks for SCRUM-120: the WARDEN-5 level 5 boss. */
public final class WardenTest {
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	/** Runs the boss like the screen does, for a while. */
	private static void run(Warden boss, Set<Bullet> bullets, long millis) throws InterruptedException {
		GameSettings settings = new GameSettings(5, 4, 6, 600);
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) {
			boss.update();
			boss.moveBoss(540, 720, settings);
			boss.shoot(bullets, settings);
			Thread.sleep(16);
		}
	}

	private static void hit(Warden boss, int times) {
		for (int i = 0; i < times; i++)
			boss.manageCollisionsBoss(new Bullet(0, 0, -6));
	}

	public static void main(String[] args) throws InterruptedException {
		// 1. Health and phases.
		Warden boss = new Warden(270);
		check(boss.getMaxHp() == Warden.MAX_HP && boss.getHp() == Warden.MAX_HP, "starts at full health");
		check(!boss.isPhaseTwo(), "starts in phase 1");

		// 2. Phase 1: it charges, then fires a ring of 9 bullets, all downward.
		Set<Bullet> bullets = new HashSet<Bullet>();
		boolean charged = false;
		long end = System.currentTimeMillis() + Warden.RING_INTERVAL + Warden.RING_VARIANCE + 200;
		while (System.currentTimeMillis() < end && !charged) {
			run(boss, bullets, 50);
			charged = boss.isCharging();
		}
		check(charged, "the boss charges before a ring");
		check(bullets.isEmpty(), "nothing is fired while charging");
		int startX = boss.getPositionX();
		run(boss, bullets, Warden.CHARGE_TIME / 2);
		check(boss.getPositionX() == startX, "the boss holds still while charging");
		run(boss, bullets, Warden.CHARGE_TIME);
		check(bullets.size() == Warden.RING_BULLETS, "a ring is 9 bullets, got " + bullets.size());
		boolean down = true;
		Set<Integer> sides = new HashSet<Integer>();
		for (Bullet b : bullets) {
			down &= b.getSpeed() > 0;
			sides.add(b.getSpeedX());
		}
		check(down, "ring bullets fly down, so they are enemy bullets");
		check(sides.size() == Warden.RING_BULLETS, "each ring bullet goes its own way");

		// 3. Half HP: a short invulnerable flare, then phase 2.
		hit(boss, Warden.MAX_HP - Warden.PHASE_TWO_HP);
		check(boss.getHp() == Warden.PHASE_TWO_HP, "hits take 1 HP each");
		int hpBefore = boss.getHp();
		hit(boss, 1);
		check(boss.getHp() == hpBefore, "no damage during the phase 2 flare");
		run(boss, new HashSet<Bullet>(), Warden.TRANSITION_TIME + 100);
		check(boss.isPhaseTwo(), "phase 2 starts after the flare");

		// 4. Phase 2: a second, offset ring follows the first; the spiral adds bullets.
		bullets.clear();
		run(boss, bullets, Warden.RING_INTERVAL_PHASE_TWO + Warden.RING_VARIANCE_PHASE_TWO
				+ Warden.CHARGE_TIME + Warden.SECOND_RING_DELAY + 300);
		check(bullets.size() >= Warden.RING_BULLETS + Warden.OFFSET_RING_BULLETS,
				"phase 2 fires a double ring, got " + bullets.size());
		bullets.clear();
		run(boss, bullets, Warden.SPIRAL_INTERVAL + Warden.SPIRAL_TIME);
		check(bullets.size() > Warden.RING_BULLETS * 3, "the spiral sends a stream of bullets");

		// 5. Death.
		hit(boss, Warden.MAX_HP);
		check(boss.isDestroyed() && boss.getHp() <= 0, "the boss dies at 0 HP");
		bullets.clear();
		run(boss, bullets, 300);
		check(bullets.isEmpty(), "a dead boss fires nothing");

		System.out.println("WardenTest: " + checks + " checks passed");
	}
}
