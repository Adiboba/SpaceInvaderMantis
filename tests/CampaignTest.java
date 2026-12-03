import engine.BlockField;
import engine.Core;
import engine.GameSettings;
import engine.KeyBindings;
import engine.PlayerZone;

/** Standalone checks for SCRUM-92: the campaign (25 levels with the level 25 boss). */
public final class CampaignTest {
	private static int checks;

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) throw new AssertionError(message);
	}

	@org.junit.jupiter.api.Test
	void runExistingChecks() {
		// 1. The campaign has 25 levels (all level settings are valid,
		// otherwise loading Core would already have thrown).
		check(Core.getNumLevels() == 25, "campaign must have 25 levels");

		// 2. Up/down movement is off by default and opt-in per level.
		check(!new GameSettings(5, 2, 60, 2000).isVerticalMovement(),
				"vertical movement must be off by default");
		check(new GameSettings(5, 2, 60, 2000).withVerticalMovement()
				.isVerticalMovement(), "a level can turn vertical movement on");

		// 3. The zone keeps the ship between its normal row and the top.
		PlayerZone zone = new PlayerZone(678);
		check(zone.getBottom() == 678, "zone bottom is the ship's normal row");
		check(zone.getTop() == 678 - PlayerZone.ZONE_HEIGHT, "zone top is ZONE_HEIGHT above");
		check(zone.move(678, 3, true, false) == 675, "up moves the ship up");
		check(zone.move(678, 3, false, true) == 678, "the ship cannot go below its row");
		check(zone.move(zone.getTop() + 1, 3, true, false) == zone.getTop(),
				"the ship stops at the top of the zone");
		check(zone.move(600, 3, false, false) == 600, "no key, no movement");
		check(zone.move(600, 3, true, true) == 600, "up and down together cancel out");

		// 4. The zone stays below the lowest row of blocks.
		check(zone.getTop() > 720 - 200 + 24, "zone must stay below the blocks");

		// 5. Up and down have their own default keys.
		check(KeyBindings.Action.MOVE_UP.getDefaultKey() != KeyBindings.Action.MOVE_DOWN.getDefaultKey(),
				"up and down need different keys");

		// 6. Every level has a block layout within the cap.
		for (int level = 1; level <= Core.getNumLevels(); level++)
			check(new BlockField(level, 540, 720).getBlocks().size() <= BlockField.MAX_BLOCKS,
					"level " + level + " is over the block cap");
		check(!new BlockField(11, 540, 720).getBlocks().isEmpty(), "level 11 has blocks");

		System.out.println("CampaignTest: " + checks + " checks passed");
	}
}
