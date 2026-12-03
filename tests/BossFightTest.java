import java.util.HashSet;
import java.util.Set;
import engine.BossIntro;
import engine.DrawManager.SpriteType;
import engine.GameSettings;
import entity.Bullet;
import entity.FinalBoss;
import entity.MidBoss;

/** Standalone checks for SCRUM-93: the stage 15 and 20 bosses. */
public final class BossFightTest {
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	@org.junit.jupiter.api.Test
	void runExistingChecks() throws Exception {
		Bullet shot = new Bullet(0, 0, -6);

		// 1. Every boss level has an intro card; Eclipse Prime has 2 phases.
		for (int level : new int[] { 5, 10, 15, 20, 25 })
			check(BossIntro.forLevel(level) != null, "level " + level + " needs a boss card");
		check(BossIntro.forLevel(20).getPhases() == 2, "the stage 20 boss has 2 phases");

		// 2. The Hive Warden has more health and fires 3 zigzag bullets.
		MidBoss hive = new MidBoss(100, 100, SpriteType.MidBoss1, MidBoss.HIVE_HP, true);
		check(hive.getMaxHp() == MidBoss.HIVE_HP, "Hive Warden uses its own health");
		GameSettings bossSettings = new GameSettings(5, 4, 6, 600);
		Set<Bullet> bullets = new HashSet<Bullet>();
		hive.shoot(bullets, bossSettings); // starts the shooting timer
		Thread.sleep(650);
		check(hive.shoot(bullets, bossSettings), "Hive Warden fires after its interval");
		check(bullets.size() == 3, "a volley has 3 bullets, got " + bullets.size());
		boolean allZigzag = true;
		for (Bullet bullet : bullets)
			allZigzag &= bullet.getSpeedX() != 0 && bullet.getSpeed() > 0;
		check(allZigzag, "every volley bullet zigzags downward");
		for (int i = 1; i < MidBoss.HIVE_HP; i++)
			hive.manageCollisionsBoss(shot);
		check(!hive.isDestroyed(), "Hive Warden survives " + (MidBoss.HIVE_HP - 1) + " hits");
		hive.manageCollisionsBoss(shot);
		check(hive.isDestroyed(), "Hive Warden dies on its last hit");

		// 3. The stage 5 boss is unchanged.
		check(new MidBoss(0, 0, SpriteType.MidBoss1).getMaxHp() == 2, "stage 5 boss still has 2 HP");

		// 4. The stage 10 boss dies normally and never revives.
		FinalBoss normal = new FinalBoss(100, 100, SpriteType.FinalBoss1);
		for (int i = 0; i < normal.getMaxHp(); i++)
			normal.manageCollisionsBoss(shot);
		check(normal.isDestroyed() && !normal.isReviving(), "stage 10 boss dies without reviving");

		// 5. Eclipse Prime revives once, after a dark pause, at half health.
		FinalBoss prime = new FinalBoss(100, 100, SpriteType.FinalBoss1, FinalBoss.REVIVE_BOSS_HP, true);
		for (int i = 0; i < FinalBoss.REVIVE_BOSS_HP; i++)
			prime.manageCollisionsBoss(shot);
		check(!prime.isDestroyed(), "first death is not the end");
		check(prime.isReviving() && prime.getHp() == 0, "boss enters the dark revive pause");
		check(prime.manageCollisionsBoss(shot) == 0, "boss cannot be hit while reviving");
		check(!prime.shoot(bullets, bossSettings), "boss does not shoot while reviving");
		check(!prime.isFreezeImmune(), "not freeze immune before phase 2");
		prime.update();
		check(prime.isReviving(), "revive lasts its full time");
		Thread.sleep(FinalBoss.REVIVE_TIME + 100);
		prime.update();
		check(!prime.isReviving(), "revive ends after REVIVE_TIME");
		check(prime.getHp() == FinalBoss.REVIVE_BOSS_HP / 2, "phase 2 starts at half health");
		check(prime.isFreezeImmune(), "phase 2 is immune to freeze");
		for (int i = 0; i < FinalBoss.REVIVE_BOSS_HP / 2; i++)
			prime.manageCollisionsBoss(shot);
		check(prime.isDestroyed() && !prime.isReviving(), "second death is final");

		System.out.println("BossFightTest: " + checks + " checks passed");
	}
}
