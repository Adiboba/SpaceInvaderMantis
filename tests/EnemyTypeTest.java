import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import engine.DrawManager.SpriteType;
import engine.GameSettings;
import entity.Bullet;
import entity.BulletPool;
import entity.EnemyShip;
import entity.EnemyShipFormation;

/** Standalone checks for SCRUM-28: Weaver and Lancer enemies. */
public final class EnemyTypeTest {
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	@org.junit.jupiter.api.Test
	void runExistingChecks() throws Exception {
		// 1. A Weaver bullet zigzags, stays near its column and still falls.
		Bullet zig = new Bullet(100, 0, 4);
		zig.setZigzag(12, 2);
		int minX = 100;
		int maxX = 100;
		for (int frame = 0; frame < 120; frame++) {
			zig.update();
			minX = Math.min(minX, zig.getPositionX());
			maxX = Math.max(maxX, zig.getPositionX());
		}
		check(maxX > 100 && minX < 100, "zigzag bullet must move left and right");
		check(maxX - minX <= 24, "zigzag swing too wide: " + (maxX - minX));
		check(zig.getPositionY() == 480, "zigzag bullet must fall at its normal speed");

		// 2. A recycled bullet comes back straight, not zigzagging.
		Set<Bullet> used = new HashSet<Bullet>();
		used.add(zig);
		BulletPool.recycle(used);
		Bullet reused = BulletPool.getBullet(50, 0, 4);
		check(reused == zig, "pool should hand back the recycled bullet");
		check(reused.getSpeedX() == 0, "recycled bullet must not keep zigzagging");
		int startX = reused.getPositionX();
		for (int frame = 0; frame < 30; frame++)
			reused.update();
		check(reused.getPositionX() == startX, "recycled bullet must fall straight");

		// 3. Weaver and Lancer are their own types with their own points.
		EnemyShip weaver = new EnemyShip(0, 0, SpriteType.EnemyShipD1);
		check(weaver.isWeaver() && !weaver.isLancer(), "D1 must be a Weaver");
		check(weaver.getPointValue() == 30, "Weaver is worth 30 points");
		EnemyShip lancer = new EnemyShip(0, 0, SpriteType.EnemyShipE1);
		check(lancer.isLancer() && !lancer.isWeaver(), "E1 must be a Lancer");
		check(lancer.getPointValue() == 40, "Lancer is worth 40 points");

		// 4. A Lancer glows red, waits for the warning, then fires once.
		lancer.startCharge();
		check(lancer.isCharging(), "Lancer must be charging after startCharge");
		check(Color.RED.equals(lancer.getColor()), "charging Lancer must glow red");
		check(!lancer.finishCharge(), "Lancer must not fire before the warning ends");
		Thread.sleep(EnemyShip.LANCER_CHARGE_MILLIS + 100);
		check(lancer.finishCharge(), "Lancer must fire when the warning ends");
		check(!lancer.isCharging(), "Lancer stops charging after firing");
		check(Color.WHITE.equals(lancer.getColor()), "Lancer turns white again");
		check(!lancer.finishCharge(), "Lancer fires only once per charge");

		// 5. Levels can only ask for as many specials as the bottom row holds.
		GameSettings settings = new GameSettings(5, 2, 60, 2000)
				.withSpecialEnemies(2, 1);
		check(settings.getWeaverCount() == 2 && settings.getLancerCount() == 1,
				"settings must keep the special enemy counts");
		boolean rejected = false;
		try {
			new GameSettings(5, 2, 60, 2000).withSpecialEnemies(4, 2);
		} catch (IllegalArgumentException e) {
			rejected = true;
		}
		check(rejected, "more specials than bottom-row columns must be rejected");

		// 6. A pause does not eat the Lancer's warning (review fix).
		EnemyShip pausedLancer = new EnemyShip(0, 0, SpriteType.EnemyShipE1);
		pausedLancer.startCharge();
		pausedLancer.delayCharge(5000);
		Thread.sleep(EnemyShip.LANCER_CHARGE_MILLIS + 100);
		check(!pausedLancer.finishCharge(), "a paused charge must not fire early");
		check(pausedLancer.isCharging(), "Lancer still glows after the pause");

		// 7. Specials never steal an elite's spot: the elite count stays exact.
		GameSettings mixed = new GameSettings(6, 3, 10, 1000, 4)
				.withSpecialEnemies(2, 1);
		boolean exact = true;
		for (int attempt = 0; attempt < 50; attempt++) {
			int elites = 0;
			int specials = 0;
			for (EnemyShip enemy : new EnemyShipFormation(mixed)) {
				if (enemy.getHealth() == 2)
					elites++;
				if (enemy.isWeaver() || enemy.isLancer())
					specials++;
			}
			exact &= elites == 4 && specials == 3;
		}
		check(exact, "every formation keeps 4 elites and 3 specials");

		System.out.println("EnemyTypeTest: " + checks + " checks passed");
	}
}
