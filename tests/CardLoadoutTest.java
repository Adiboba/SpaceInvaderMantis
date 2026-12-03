package cardsystem.tests;

import org.junit.jupiter.api.Test;

import cardsystem.CardAPI;
import cardsystem.CardCatalog;
import cardsystem.CardSystem;
import java.util.Random;

public final class CardLoadoutTest {
    @Test
    public void cardLoadoutRulesAreEnforced() {
        CardSystem system = new CardSystem(new Random(2));
        system.initialize();
        system.startRun(CardAPI.ShipProfile.empty("standard", "Standard"));
        CardAPI api = system.api();
        CardTestSupport.check(api.getEquippedCount() == 0, "empty run starts with no equipped cards");

        CardTestSupport.check(api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT)
                == CardAPI.GrantResult.NEW_EQUIPPED, "first Rapid Fire copy auto-equips");
        CardTestSupport.check(api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT)
                == CardAPI.GrantResult.STACKED_EQUIPPED, "second Rapid Fire copy gets its own slot");
        CardTestSupport.check(api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT)
                == CardAPI.GrantResult.STACKED_EQUIPPED, "third Rapid Fire copy gets its own slot");
        CardTestSupport.check(api.getEquippedCount() == 3,
                "three equipped copies occupy three loadout slots");
        CardTestSupport.check(api.getCard(CardCatalog.RAPID_FIRE_CIRCUIT).getStacks() == 3,
                "collection retains total owned copies");
        CardTestSupport.check(api.getCard(CardCatalog.RAPID_FIRE_CIRCUIT).getEquippedStacks() == 3,
                "card info reports the equipped copy count");
        int rapidSlots = 0;
        for (String id : api.getLoadoutSlots())
            if (CardCatalog.RAPID_FIRE_CIRCUIT.equals(id)) rapidSlots++;
        CardTestSupport.check(rapidSlots == 3,
                "each equipped Rapid Fire copy is visible in a separate slot");
        CardTestSupport.check(api.getLoadoutSlots().get(0).equals(CardCatalog.RAPID_FIRE_CIRCUIT)
                        && api.getLoadoutSlots().get(1).equals(CardCatalog.RAPID_FIRE_CIRCUIT)
                        && api.getLoadoutSlots().get(2).equals(CardCatalog.RAPID_FIRE_CIRCUIT),
                "duplicate copies are represented by repeated IDs in distinct slots");

        String[] nextFive = {
            CardCatalog.HEAVY_ROUNDS, CardCatalog.VELOCITY_ROUNDS,
            CardCatalog.SHIELD_CAPACITOR, CardCatalog.CRYO_AMPLIFIER,
            CardCatalog.SCORE_MATRIX
        };
        for (String id : nextFive) {
            CardTestSupport.check(api.grantCard(id) == CardAPI.GrantResult.NEW_EQUIPPED,
                    id + " auto-equips while a slot is free");
        }
        CardTestSupport.check(api.getEquippedCount() == 8, "eight equipped copies fill all eight slots");
        CardTestSupport.check(api.grantCard(CardCatalog.LASER_CONVERSION)
                == CardAPI.GrantResult.NEW_STORED, "ninth copy stays in collection");
        CardTestSupport.check(!api.getCard(CardCatalog.LASER_CONVERSION).isEquipped(),
                "stored card has no active effect");

        CardTestSupport.check(api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT)
                == CardAPI.GrantResult.STACKED_STORED,
                "a duplicate remains unequipped when all eight slots are occupied");
        CardTestSupport.check(api.getCard(CardCatalog.RAPID_FIRE_CIRCUIT).getStacks() == 4,
                "stored duplicate remains part of the collection");
        CardTestSupport.check(api.getCard(CardCatalog.RAPID_FIRE_CIRCUIT).getEquippedStacks() == 3,
                "stored duplicate does not increase equipped stacks");
        CardTestSupport.check(api.unequip(7), "unequip frees one loadout slot");
        CardTestSupport.check(api.equip(CardCatalog.LASER_CONVERSION, 7),
                "stored card can be equipped into a free slot");
        CardTestSupport.check(api.getCard(CardCatalog.LASER_CONVERSION).isEquipped(),
                "equipped status updates");
        CardTestSupport.check(api.move(CardCatalog.LASER_CONVERSION, 0),
                "equipped card can move to another slot");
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

        // A fresh run verifies the manual equip path independently from auto-equip.
        CardSystem manualEquipSystem = new CardSystem(new Random(3));
        manualEquipSystem.initialize();
        manualEquipSystem.startRun(CardAPI.ShipProfile.empty("standard", "Standard"));
        CardAPI manualApi = manualEquipSystem.api();
        manualApi.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT);
        manualApi.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT);
        CardTestSupport.check(manualApi.unequip(1), "one duplicate can be stored by unequipping its slot");
        CardTestSupport.check(manualApi.equip(CardCatalog.RAPID_FIRE_CIRCUIT, 7),
                "stored duplicate equips into a distinct empty slot");
        CardTestSupport.check(manualApi.getCard(CardCatalog.RAPID_FIRE_CIRCUIT).getEquippedStacks() == 2,
                "manual equip restores both active stacks");
        CardTestSupport.check(manualApi.getLoadoutSlots().get(0).equals(CardCatalog.RAPID_FIRE_CIRCUIT)
                        && manualApi.getLoadoutSlots().get(7).equals(CardCatalog.RAPID_FIRE_CIRCUIT),
                "manual duplicate equip keeps both copies in separate slots");
        CardTestSupport.check(!manualApi.equip(CardCatalog.RAPID_FIRE_CIRCUIT, 6),
                "the same owned copies cannot be equipped into a third slot");
        manualEquipSystem.endRun();
        system.endRun();
        CardTestSupport.print("CardLoadoutTest");
    }
}
