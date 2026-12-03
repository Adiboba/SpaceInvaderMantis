import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

import engine.GameSettings;
import entity.Bullet;
import entity.EclipsePrime;
import entity.Entity;

/** Standalone checks for SCRUM-123: the ECLIPSE PRIME level 20 boss. */
public final class EclipsePrimeTest {
	private static final int SHIP_Y = 678;
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	/** Runs the boss like the screen does, for a while. */
	private static void run(EclipsePrime boss, Set<Bullet> bullets, long millis) throws InterruptedException {
		GameSettings settings = new GameSettings(5, 4, 6, 600);
		long end = System.currentTimeMillis() + millis;
		do {
			boss.update();
			boss.moveBoss(540, 720, settings);
			boss.shoot(bullets, settings);
			Thread.sleep(16);
		} while (System.currentTimeMillis() < end);
	}

	/** Runs until a condition holds or the time is up. */
	private static boolean runUntil(EclipsePrime boss, Set<Bullet> bullets, long millis,
			BooleanSupplier done) throws InterruptedException {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) {
			if (done.getAsBoolean()) return true;
			run(boss, bullets, 16);
		}
		return done.getAsBoolean();
	}

	private static void hit(EclipsePrime boss, int times) {
		for (int i = 0; i < times; i++)
			boss.manageCollisionsBoss(new Bullet(0, 0, -6));
	}

	/** A ship-sized box with its centre at x. */
	private static Entity shipAt(int centerX) {
		return new Entity(centerX - 13, SHIP_Y, 26, 16, Color.WHITE);
	}

	/** A player bullet centred on a point. */
	private static Bullet shotAt(int[] center) {
		return new Bullet(center[0] - Bullet.DEFAULT_WIDTH / 2,
				center[1] - Bullet.DEFAULT_HEIGHT / 2, -6);
	}

	private static void breakNodes(EclipsePrime boss) {
		while (boss.getNodeCenters().length > 0)
			boss.hitPart(shotAt(boss.getNodeCenters()[0]));
	}

	public static void main(String[] args) throws InterruptedException {
		Set<Bullet> bullets = new HashSet<Bullet>();
		long wait = EclipsePrime.ATTACK_INTERVAL + EclipsePrime.ATTACK_VARIANCE + 300;

		// 1. Health.
		EclipsePrime boss = new EclipsePrime(270);
		check(boss.getMaxHp() == EclipsePrime.MAX_HP && boss.getHp() == EclipsePrime.MAX_HP, "starts at full health");
		check(!boss.isReviving() && !boss.isFreezeImmune(), "first life: not reviving, freeze works");

		// 2. The first attack is a laser that starts on the player's side.
		boss.setTarget(100, SHIP_Y);
		check(runUntil(boss, bullets, wait, boss::isLaserWarning), "the boss warns before a laser");
		double[] from = boss.getBeamStartAngles();
		check(from.length == 1 && from[0] == -EclipsePrime.SWEEP_FROM, "one beam, starting on the player's (left) side");
		check(!boss.hitsPlayer(shipAt(100)), "the warning itself does no harm");
		check(runUntil(boss, bullets, EclipsePrime.LASER_WARN_TIME + 200, boss::isLasering), "the beam fires after the warning");
		int cx = boss.getCenterX(); // the boss holds still while lasering
		boolean leftHit = false;
		boolean rightHit = false;
		while (boss.isLasering()) {
			rightHit |= boss.hitsPlayer(shipAt(cx + 120));
			leftHit |= boss.hitsPlayer(shipAt(cx - 150));
			run(boss, bullets, 16);
		}
		check(leftHit, "the sweep catches a ship on its side");
		check(!rightHit, "the far side is safe");
		check(bullets.isEmpty(), "a laser fires no bullets");

		// 3. Next comes an aimed burst.
		boss.setTarget(500, SHIP_Y);
		check(runUntil(boss, bullets, wait, () -> !bullets.isEmpty()), "the boss fires a burst");
		check(bullets.size() == EclipsePrime.BURST_BULLETS, "a burst is 3 bullets, got " + bullets.size());
		int sideways = 0;
		boolean down = true;
		for (Bullet b : bullets) {
			sideways += b.getSpeedX();
			down &= b.getSpeed() > 0;
		}
		check(down, "burst bullets fly down, so they are enemy bullets");
		check(sideways > 0, "the burst is aimed at the player on the right");

		// 4. Half HP: two heal nodes appear and heal until they break.
		hit(boss, EclipsePrime.MAX_HP - EclipsePrime.MAX_HP / 2);
		check(boss.getNodeCenters().length == EclipsePrime.NODES, "2 heal nodes at half HP");
		int before = boss.getHp();
		run(boss, bullets, EclipsePrime.NODE_HEAL_INTERVAL + 150);
		check(boss.getHp() == before + EclipsePrime.NODES, "each node heals 1 HP, got " + (boss.getHp() - before));
		check(boss.hitPart(new Bullet(270, 600, -6)) == -1, "a bullet far away hits no node");
		breakNodes(boss);
		check(boss.getNodeCenters().length == 0, "nodes break after 3 hits each");
		before = boss.getHp();
		run(boss, bullets, EclipsePrime.NODE_HEAL_INTERVAL + 150);
		check(boss.getHp() == before, "no nodes, no heal");

		// 5. At 0 HP it revives: dark, no damage, then half health and enraged.
		hit(boss, boss.getHp());
		check(boss.isReviving() && !boss.isDestroyed(), "the first death starts the revive");
		check(boss.manageCollisionsBoss(new Bullet(0, 0, -6)) == 0, "no damage while reviving");
		run(boss, bullets, EclipsePrime.REVIVE_TIME + 200);
		check(!boss.isReviving() && boss.isEnraged(), "it comes back enraged");
		check(boss.getHp() == EclipsePrime.REVIVE_HP, "with half its health");
		check(boss.isFreezeImmune(), "and freeze no longer slows it");

		// 6. Enraged: the first laser is a scissor from both sides.
		long wait2 = EclipsePrime.ATTACK_INTERVAL_ENRAGED + EclipsePrime.ATTACK_VARIANCE_ENRAGED + 300;
		boss.setTarget(270, SHIP_Y);
		check(runUntil(boss, bullets, wait2, boss::isLaserWarning), "enraged lasers too");
		from = boss.getBeamStartAngles();
		check(from.length == 2 && from[0] == -EclipsePrime.SCISSOR_FROM && from[1] == EclipsePrime.SCISSOR_FROM,
				"a scissor of two beams");
		check(runUntil(boss, bullets, EclipsePrime.LASER_WARN_TIME_ENRAGED + 200, boss::isLasering), "the scissor fires");
		boolean middleHit = false;
		boolean edgeHit = false;
		while (boss.isLasering()) {
			middleHit |= boss.hitsPlayer(shipAt(boss.getCenterX()));
			edgeHit |= boss.hitsPlayer(shipAt(boss.getCenterX() - 220));
			run(boss, bullets, 16);
		}
		check(edgeHit, "the scissor catches a ship at the edge");
		check(!middleHit, "the middle is safe from the scissor");

		// 7. Enraged half HP: three nodes.
		hit(boss, EclipsePrime.REVIVE_HP - EclipsePrime.REVIVE_HP / 2);
		check(boss.getNodeCenters().length == EclipsePrime.NODES_ENRAGED, "3 heal nodes the second time");
		breakNodes(boss);

		// 8. The second death is final.
		hit(boss, boss.getHp());
		check(boss.isDestroyed() && !boss.isReviving(), "the second death is final");
		bullets.clear();
		run(boss, bullets, 300);
		check(bullets.isEmpty(), "a dead boss fires nothing");
		check(!boss.hitsPlayer(shipAt(270)), "a dead boss burns nothing");

		System.out.println("EclipsePrimeTest: " + checks + " checks passed");
	}
}