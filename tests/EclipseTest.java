import java.awt.Color;
import java.util.HashSet;
import java.util.Set;

import engine.GameSettings;
import entity.Bullet;
import entity.Eclipse;
import entity.Entity;

/** Standalone checks for SCRUM-121: the ECLIPSE level 10 boss. */
public final class EclipseTest {
	private static final int SHIP_Y = 678;
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	/** Runs the boss like the screen does, for a while. */
	private static void run(Eclipse boss, Set<Bullet> bullets, long millis) throws InterruptedException {
		GameSettings settings = new GameSettings(5, 4, 6, 600);
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) {
			boss.update();
			boss.moveBoss(540, 720, settings);
			boss.shoot(bullets, settings);
			Thread.sleep(16);
		}
	}

	/** Runs until a condition holds or the time is up. */
	private static boolean runUntil(Eclipse boss, Set<Bullet> bullets, long millis,
			java.util.function.BooleanSupplier done) throws InterruptedException {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) {
			if (done.getAsBoolean()) return true;
			run(boss, bullets, 16);
		}
		return done.getAsBoolean();
	}

	private static void hit(Eclipse boss, int times) {
		for (int i = 0; i < times; i++)
			boss.manageCollisionsBoss(new Bullet(0, 0, -6));
	}

	/** A ship-sized box with its centre at x. */
	private static Entity shipAt(int centerX) {
		return new Entity(centerX - 13, SHIP_Y, 26, 16, Color.WHITE);
	}

	public static void main(String[] args) throws InterruptedException {
		long wait = Eclipse.ATTACK_INTERVAL + Eclipse.ATTACK_VARIANCE + 300;

		// 1. Health.
		Eclipse boss = new Eclipse(270);
		check(boss.getMaxHp() == Eclipse.MAX_HP && boss.getHp() == Eclipse.MAX_HP, "starts at full health");
		check(!boss.isPhaseTwo(), "starts in phase 1");

		// 2. The first attack is a slash, locked on where the player was.
		Set<Bullet> bullets = new HashSet<Bullet>();
		boss.setTarget(120, SHIP_Y);
		check(runUntil(boss, bullets, wait, boss::isSlashWarning), "the boss warns before a slash");
		check(boss.getSlashXs().length == 1 && boss.getSlashXs()[0] == 120, "one column on the player's x");
		boss.setTarget(400, SHIP_Y);
		run(boss, bullets, 100);
		check(boss.getSlashXs()[0] == 120, "the column stays put when the player moves");
		check(!boss.hitsPlayer(shipAt(120)), "the warning itself does no harm");
		check(runUntil(boss, bullets, Eclipse.SLASH_WARN_TIME + 200, boss::isSlashing), "the blade cuts after the warning");
		check(!boss.hitsPlayer(shipAt(120 + Eclipse.SLASH_WIDTH)), "a ship beside the column is safe");
		check(boss.hitsPlayer(shipAt(120)), "a ship in the column is hit");
		check(!boss.hitsPlayer(shipAt(120)), "one slash hits only once");
		check(runUntil(boss, bullets, Eclipse.SLASH_TIME + 200, () -> !boss.isSlashing()), "the cut ends");
		check(bullets.isEmpty(), "a slash fires no bullets");

		// 3. Next comes a dash to the player's x, with shards and a fan.
		boss.setTarget(420, SHIP_Y);
		check(runUntil(boss, bullets, wait, boss::isDashWarning), "the boss warns before a dash");
		int target = boss.getDashTargetX();
		int startX = boss.getCenterX();
		check(target == 420, "the dash aims at the player's x, got " + target);
		run(boss, bullets, Eclipse.DASH_WARN_TIME / 2);
		check(boss.getCenterX() == startX, "the boss holds still during the arrow");
		check(runUntil(boss, bullets, Eclipse.DASH_WARN_TIME + 2000,
				() -> !boss.isDashWarning() && !boss.isDashing()), "the dash ends");
		check(boss.getCenterX() == target, "the dash stops on the target");
		int shards = Math.abs(target - startX) / Eclipse.DASH_SHARD_GAP;
		check(bullets.size() == shards + Eclipse.FAN_BULLETS,
				"shards plus a fan of 5, expected " + (shards + Eclipse.FAN_BULLETS) + ", got " + bullets.size());
		boolean down = true;
		for (Bullet b : bullets)
			down &= b.getSpeed() > 0;
		check(down, "dash bullets fly down, so they are enemy bullets");
		run(boss, bullets, Eclipse.RECOVER_TIME / 2);
		check(boss.getCenterX() == target, "the boss rests after a dash");

		// 4. Half HP: a short invulnerable flare, then phase 2.
		hit(boss, Eclipse.MAX_HP - Eclipse.PHASE_TWO_HP);
		check(boss.getHp() == Eclipse.PHASE_TWO_HP, "hits take 1 HP each");
		hit(boss, 1);
		check(boss.getHp() == Eclipse.PHASE_TWO_HP, "no damage during the phase 2 flare");
		run(boss, bullets, Eclipse.TRANSITION_TIME + 100);
		check(boss.isPhaseTwo(), "phase 2 starts after the flare");

		// 5. Phase 2: two columns that never overlap, and a double dash.
		long wait2 = Eclipse.ATTACK_INTERVAL_PHASE_TWO + Eclipse.ATTACK_VARIANCE_PHASE_TWO + 300;
		boss.setTarget(150, SHIP_Y);
		check(runUntil(boss, bullets, wait2, boss::isSlashWarning), "phase 2 slashes too");
		int[] cols = boss.getSlashXs();
		check(cols.length == 2 && cols[0] == 150 && cols[1] == 390, "two mirrored columns, got " + java.util.Arrays.toString(cols));
		check(runUntil(boss, bullets, Eclipse.SLASH_WARN_TIME_PHASE_TWO + 200, boss::isSlashing), "the phase 2 cut comes sooner");
		check(boss.hitsPlayer(shipAt(390)), "the second column cuts as well");
		check(runUntil(boss, bullets, Eclipse.SLASH_TIME + 200, () -> !boss.isSlashing()), "the phase 2 cut ends");

		boss.setTarget(100, SHIP_Y);
		check(runUntil(boss, bullets, wait2, boss::isDashWarning), "phase 2 dashes too");
		check(runUntil(boss, bullets, 3000, () -> !boss.isDashWarning() && !boss.isDashing()), "first dash ends");
		boss.setTarget(440, SHIP_Y);
		check(runUntil(boss, bullets, Eclipse.RECOVER_TIME + 300, boss::isDashWarning), "a second dash follows");
		check(boss.getDashTargetX() == 440, "the second dash aims at the player again");
		check(runUntil(boss, bullets, 3000, () -> !boss.isDashWarning() && !boss.isDashing()), "second dash ends");

		boss.setTarget(270, SHIP_Y);
		check(runUntil(boss, bullets, Eclipse.RECOVER_TIME + wait2, boss::isSlashWarning), "phase 2 slash at the middle");
		cols = boss.getSlashXs();
		check(Math.abs(cols[1] - cols[0]) >= Eclipse.SLASH_WIDTH, "columns near the middle do not overlap");

		// 6. Death.
		hit(boss, Eclipse.MAX_HP);
		check(boss.isDestroyed() && boss.getHp() <= 0, "the boss dies at 0 HP");
		bullets.clear();
		run(boss, bullets, 300);
		check(bullets.isEmpty(), "a dead boss fires nothing");
		check(!boss.hitsPlayer(shipAt(440)), "a dead boss cuts nothing");

		System.out.println("EclipseTest: " + checks + " checks passed");
	}
}