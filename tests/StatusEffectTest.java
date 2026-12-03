import entity.StatusEffect;

/** Standalone checks for SCRUM-60: freeze slows a boss, never stops it. */
public final class StatusEffectTest {
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	@org.junit.jupiter.api.Test
	void runExistingChecks() {
		StatusEffect status = new StatusEffect();

		// Not frozen: the boss acts every frame.
		for (int i = 0; i < 10; i++)
			check(status.canAct(false), "unfrozen boss must act every frame");

		// Frozen: the boss acts on exactly half the frames, never zero.
		int acted = 0;
		for (int i = 0; i < 60; i++)
			if (status.canAct(true)) acted++;
		check(acted == 30, "frozen boss should act 30 of 60 frames, got " + acted);

		// Freeze ends: back to full speed on the very next frame.
		check(status.canAct(false), "boss must act on the first frame after freeze");

		System.out.println("StatusEffectTest: " + checks + " checks passed");
	}
}