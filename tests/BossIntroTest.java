import engine.BossIntro;

/** Standalone checks for SCRUM-94: the boss intro card data. */
public final class BossIntroTest {
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	@org.junit.jupiter.api.Test
	void runExistingChecks() {
		// 1. Both current boss levels have a card.
		BossIntro mid = BossIntro.forLevel(5);
		BossIntro last = BossIntro.forLevel(10);
		check(mid != null && mid.getLevel() == 5, "level 5 boss needs a card");
		check(last != null && last.getLevel() == 10, "level 10 boss needs a card");
		check(!mid.getName().equals(last.getName()), "each boss has its own name");

		// 2. Normal levels have no card, so their countdown is unchanged.
		for (int level = 1; level <= 10; level++)
			if (level != 5 && level != 10)
				check(BossIntro.forLevel(level) == null,
						"level " + level + " has no boss, so no card");

		// 3. Every card has something to show.
		for (BossIntro card : new BossIntro[] { mid, last }) {
			check(!card.getName().isEmpty(), "card needs a name");
			check(!card.getTitle().isEmpty(), "card needs a title");
			check(card.getPhases() >= 1, "a fight has at least one phase");
		}

		System.out.println("BossIntroTest: " + checks + " checks passed");
	}
}
