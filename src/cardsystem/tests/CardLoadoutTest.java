package cardsystem.tests;

import cardsystem.CardAPI;
import cardsystem.CardCatalog;
import cardsystem.CardSystem;
import java.util.Random;

public final class CardLoadoutTest {
    public static void main(String[] args) {
        CardSystem system = new CardSystem(new Random(2));
        system.initialize();
        system.startRun(CardAPI.ShipProfile.empty("standard", "Standard"));
        CardAPI api = system.api();
        CardTestSupport.check(api.getEquippedCount() == 0, "empty run starts with no equipped cards");

        String[] firstEight = {
            CardCatalog.RAPID_FIRE_CIRCUIT, CardCatalog.HEAVY_ROUNDS,
            CardCatalog.VELOCITY_ROUNDS, CardCatalog.SHIELD_CAPACITOR,
            CardCatalog.CRYO_AMPLIFIER, CardCatalog.SCORE_MATRIX,
            CardCatalog.LUCK_BLESSINGS, CardCatalog.RICOCHET_ROUNDS
        };
        for (String id : firstEight) {
            CardAPI.GrantResult result = api.grantCard(id);
            CardTestSupport.check(result == CardAPI.GrantResult.NEW_EQUIPPED,
                    id + " auto-equips while a slot is free");
        }
        CardTestSupport.check(api.getEquippedCount() == 8, "eight cards fill all eight slots");
        CardTestSupport.check(api.grantCard(CardCatalog.LASER_CONVERSION)
                == CardAPI.GrantResult.NEW_STORED, "ninth unique card stays in collection");
        CardTestSupport.check(!api.getCard(CardCatalog.LASER_CONVERSION).isEquipped(),
                "stored ninth card has inactive effect");

        CardTestSupport.check(api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT)
                == CardAPI.GrantResult.STACKED_EQUIPPED, "duplicate stackable card increases equipped stack");
        CardTestSupport.check(api.getCard(CardCatalog.RAPID_FIRE_CIRCUIT).getStacks() == 2,
                "rapid fire has two copies represented as one stack count");
        CardTestSupport.check(api.getEquippedCount() == 8, "duplicate does not consume another slot");
        CardTestSupport.check(api.unequip(7), "unequip frees a loadout slot");
        CardTestSupport.check(api.equip(CardCatalog.LASER_CONVERSION, 7), "stored card can be equipped later");
        CardTestSupport.check(api.getCard(CardCatalog.LASER_CONVERSION).isEquipped(), "equipped status updates");
        CardTestSupport.check(api.move(CardCatalog.LASER_CONVERSION, 0), "equipped card can move to another slot");
        CardTestSupport.check(CardCatalog.LASER_CONVERSION.equals(api.getLoadoutSlots().get(0)),
                "move places card in requested slot");

        CardTestSupport.check(api.grantCard(CardCatalog.GRIFFIN_BLESSING)
                == CardAPI.GrantResult.NEW_STORED, "secret card stays stored when loadout is full");
        CardTestSupport.check(!api.getActiveEffects().hasGriffinBlessing(),
                "collected but unequipped Griffin does not activate");
        CardTestSupport.check(api.grantCard(CardCatalog.DOOM)
                == CardAPI.GrantResult.NEW_STORED, "Doom stays stored when loadout is full");
        CardTestSupport.check(!api.activateDoom(12, java.util.Arrays.asList(15)).isActivated(),
                "collected but unequipped Doom cannot activate");
        CardTestSupport.check(api.grantCard(CardCatalog.GRIFFIN_BLESSING)
                == CardAPI.GrantResult.NON_STACKABLE_DUPLICATE, "non-stackable secret cannot duplicate");
        CardTestSupport.check(api.unequip(6), "a second slot can be freed");
        CardTestSupport.check(api.equip(CardCatalog.GRIFFIN_BLESSING, 6), "secret can be equipped when slot is free");
        CardTestSupport.check(api.getCard(CardCatalog.GRIFFIN_BLESSING).isEquipped(), "secret equipped state is visible");
        system.endRun();
        CardTestSupport.print("CardLoadoutTest");
    }
}
