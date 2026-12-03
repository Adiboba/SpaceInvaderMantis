package cardsystem.tests;

import org.junit.jupiter.api.Test;

import cardsystem.CardAPI;
import cardsystem.CardCatalog;
import cardsystem.CardRewardSystem;
import cardsystem.CardSystem;
import java.util.Random;

public final class CardRewardTest {
    @Test
    public void cardRewardsFollowExpectedSchedule() {
        CardSystem system = new CardSystem(new Random(77));
        system.initialize();
        system.startRun(CardAPI.ShipProfile.empty("standard", "Standard"));
        CardAPI api = system.api();
        CardTestSupport.check(system.onLevelCompleted(1) == null, "level one has no reward");
        CardAPI.RewardOffer level2 = system.onLevelCompleted(2);
        CardTestSupport.check(level2 != null, "level two grants reward");
        CardTestSupport.check(level2.size() == 3, "reward offers exactly three choices");
        CardTestSupport.check(!level2.getChoices().get(0).getId().equals(level2.getChoices().get(1).getId()),
                "same card is not offered twice in one reward");
        CardTestSupport.check(system.onLevelCompleted(2).size() == 3, "pending reward is not rerolled");
        CardTestSupport.check(api.chooseReward(0), "player can choose first reward");
        CardTestSupport.check(api.getPendingReward() == null, "choosing clears pending reward");
        CardTestSupport.check(system.onLevelCompleted(2) == null, "same completed level cannot grant twice");
        CardTestSupport.check(system.onLevelCompleted(3) == null, "level three has no reward");
        CardAPI.RewardOffer level4 = system.onLevelCompleted(4);
        CardTestSupport.check(level4 != null && level4.size() == 3, "level four grants three choices");
        CardTestSupport.check(api.chooseReward(1), "player can choose second reward");
        CardTestSupport.check(system.onLevelCompleted(5) == null, "level five has no reward");
        CardTestSupport.check(system.onLevelCompleted(6) != null, "level six grants reward");
        CardTestSupport.check(!api.chooseReward(99), "invalid reward choice is rejected");

        CardTestSupport.check(CardRewardSystem.rollStandardRarity(0) == CardCatalog.Rarity.COMMON,
                "low percentile rolls Common");
        CardTestSupport.check(CardRewardSystem.rollStandardRarity(70) == CardCatalog.Rarity.RARE,
                "70th percentile begins Rare");
        CardTestSupport.check(CardRewardSystem.rollStandardRarity(93) == CardCatalog.Rarity.EPIC,
                "93rd percentile begins Epic");
        CardTestSupport.check(CardRewardSystem.rollStandardRarity(99) == CardCatalog.Rarity.LEGENDARY,
                "top percentile is Legendary");
        CardTestSupport.check(CardRewardSystem.COMMON_WEIGHT + CardRewardSystem.RARE_WEIGHT
                + CardRewardSystem.EPIC_WEIGHT + CardRewardSystem.LEGENDARY_WEIGHT == 100,
                "standard rarity weights total 100 percent");
        CardTestSupport.check(CardRewardSystem.EPIC_WEIGHT < CardRewardSystem.RARE_WEIGHT,
                "Epic is less common than Rare");
        CardTestSupport.check(CardRewardSystem.LEGENDARY_WEIGHT < CardRewardSystem.EPIC_WEIGHT,
                "Legendary is less common than Epic");

        CardTestSupport.check(!CardRewardSystem.isSecretEligible(CardCatalog.GRIFFIN_BLESSING, 1),
                "Griffin is unavailable below Luck 2");
        CardTestSupport.check(CardRewardSystem.isSecretEligible(CardCatalog.GRIFFIN_BLESSING, 2),
                "Griffin becomes eligible at Luck 2");
        CardTestSupport.check(!CardRewardSystem.isSecretEligible(CardCatalog.DOOM, 3),
                "Doom is unavailable below Luck 4");
        CardTestSupport.check(CardRewardSystem.isSecretEligible(CardCatalog.DOOM, 4),
                "Doom becomes eligible at Luck 4");
        CardTestSupport.check(CardRewardSystem.getSecretChance(CardCatalog.DOOM)
                < CardRewardSystem.getSecretChance(CardCatalog.GRIFFIN_BLESSING),
                "Doom has a lower secret chance than Griffin");

        CardSystem fullSystem = new CardSystem(new Random(9));
        fullSystem.initialize();
        fullSystem.startRun(CardAPI.ShipProfile.empty("standard", "Standard"));
        CardAPI fullApi = fullSystem.api();
        String[] fill = { CardCatalog.RAPID_FIRE_CIRCUIT, CardCatalog.HEAVY_ROUNDS,
                CardCatalog.VELOCITY_ROUNDS, CardCatalog.SHIELD_CAPACITOR,
                CardCatalog.CRYO_AMPLIFIER, CardCatalog.SCORE_MATRIX,
                CardCatalog.RICOCHET_ROUNDS, CardCatalog.LASER_CONVERSION };
        for (String id : fill) fullApi.grantCard(id);
        fullApi.grantCard(CardCatalog.LUCK_BLESSINGS);
        CardTestSupport.check(fullApi.getLuckLevel() == 0,
                "collected but unequipped Luck does not count toward secret eligibility");
        CardTestSupport.check(!CardRewardSystem.isSecretEligible(CardCatalog.GRIFFIN_BLESSING,
                fullApi.getLuckLevel()), "stored Luck alone cannot unlock Griffin probability");
        fullApi.unequip(7);
        fullApi.equip(CardCatalog.LUCK_BLESSINGS, 7);
        fullApi.grantCard(CardCatalog.LUCK_BLESSINGS);
        CardTestSupport.check(fullApi.getLuckLevel() == 1,
                "a stored duplicate Luck copy does not increase equipped Luck level");
        fullApi.unequip(6);
        fullApi.equip(CardCatalog.LUCK_BLESSINGS, 6);
        CardTestSupport.check(fullApi.getLuckLevel() == 2,
                "two equipped Luck copies count separately for secret eligibility");
        CardTestSupport.check(CardRewardSystem.isSecretEligible(CardCatalog.GRIFFIN_BLESSING,
                fullApi.getLuckLevel()), "equipped Luck unlocks Griffin probability");
        fullSystem.endRun();
        system.endRun();

        CardSystem lateRunSystem = new CardSystem(new Random(20));
        lateRunSystem.initialize();
        lateRunSystem.startRun(CardAPI.ShipProfile.empty("standard", "Standard"));
        CardTestSupport.check(lateRunSystem.onLevelCompleted(17) == null,
                "level seventeen has no reward");
        CardTestSupport.check(lateRunSystem.onLevelCompleted(18) != null,
                "level eighteen follows the even-level reward schedule");
        lateRunSystem.endRun();
        CardTestSupport.print("CardRewardTest");
    }
}
