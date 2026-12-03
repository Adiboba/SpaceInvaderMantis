package cardsystem.tests;

import org.junit.jupiter.api.Test;

import cardsystem.CardAPI;
import cardsystem.CardCatalog;
import cardsystem.CardSystem;
import java.util.Arrays;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public final class CardEffectTest {
    private static final class AlwaysProcRandom extends Random {
        private static final long serialVersionUID = 1L;
        @Override public double nextDouble() { return 0.0; }
    }

    @Test
    public void cardEffectsStackAndApplyCorrectly() {
        CardSystem system = new CardSystem(new AlwaysProcRandom());
        system.initialize();
        Map<String, Double> stats = new LinkedHashMap<String, Double>();
        stats.put("movementSpeed", 2.0);
        stats.put("firingRate", 1.5);
        stats.put("bulletDamage", 4.0);
        system.startRun(new CardAPI.ShipProfile("standard", "Standard", stats));
        CardAPI api = system.api();

        api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT);
        api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT);
        api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT);
        CardTestSupport.close(api.getActiveEffects().getFireRateMultiplier(), 1.36,
                "three equipped Rapid Fire stacks add 36 percent");
        CardTestSupport.close(api.getEffectiveAttributes().get("card.fireRateMultiplier").doubleValue(), 1.36,
                "CardManager publishes the combined firing-rate attribute");
        CardTestSupport.close(api.getEffectiveAttributes().get("firingRate").doubleValue(), 1.5,
                "unmodified ship base attributes remain available in the unified view");
        int rapidSlot = api.getLoadoutSlots().indexOf(CardCatalog.RAPID_FIRE_CIRCUIT);
        CardTestSupport.check(api.unequip(rapidSlot), "one Rapid Fire copy can be unequipped");
        CardTestSupport.close(api.getActiveEffects().getFireRateMultiplier(), 1.24,
                "two remaining equipped Rapid Fire copies retain two stacks of effects");
        CardTestSupport.check(api.getCard(CardCatalog.RAPID_FIRE_CIRCUIT).getEquippedStacks() == 2,
                "unequipping one copy updates equipped copy count");
        CardTestSupport.check(api.equip(CardCatalog.RAPID_FIRE_CIRCUIT, rapidSlot),
                "an unequipped Rapid Fire copy can be re-equipped in its freed slot");
        CardTestSupport.close(api.getActiveEffects().getFireRateMultiplier(), 1.36,
                "re-equipping the third copy restores its additional effect");

        api.grantCard(CardCatalog.HEAVY_ROUNDS);
        CardTestSupport.close(api.getActiveEffects().getProjectileSizeMultiplier(), 1.30,
                "Heavy Rounds applies projectile size modifier");
        api.grantCard(CardCatalog.VELOCITY_ROUNDS);
        CardTestSupport.close(api.getActiveEffects().getProjectileSpeedMultiplier(), 1.07,
                "Velocity Rounds applies projectile speed modifier");
        api.grantCard(CardCatalog.SHIELD_CAPACITOR);
        api.grantCard(CardCatalog.CRYO_AMPLIFIER);
        api.grantCard(CardCatalog.SCORE_MATRIX);
        CardTestSupport.close(api.getActiveEffects().getShieldDurationMultiplier(), 1.10,
                "Shield Capacitor modifies shield duration");
        CardTestSupport.close(api.getActiveEffects().getFreezeDurationMultiplier(), 1.10,
                "Cryo Amplifier modifies freeze duration");
        CardTestSupport.close(api.getActiveEffects().getScoreMultiplier(), 1.05,
                "Score Matrix modifies score");

        // Free three previously verified cards so the two Ricochet copies
        // and the following Laser card can each occupy a real loadout slot.
        String[] freeForRicochet = { CardCatalog.HEAVY_ROUNDS,
                CardCatalog.VELOCITY_ROUNDS, CardCatalog.SCORE_MATRIX };
        for (String id : freeForRicochet) {
            int slot = api.getLoadoutSlots().indexOf(id);
            if (slot >= 0) api.unequip(slot);
        }

        api.grantCard(CardCatalog.RICOCHET_ROUNDS);
        api.grantCard(CardCatalog.RICOCHET_ROUNDS);
        CardTestSupport.close(api.getActiveEffects().getRicochetChance(), 1.0,
                "any equipped Ricochet copy guarantees activation");
        CardTestSupport.check(api.getActiveEffects().getRicochetMaxBounces() == 2,
                "two Ricochet stacks allow two bounces");
        CardAPI.RicochetTracker tracker = api.createRicochetTracker();
        CardTestSupport.check(tracker != null, "equipped Ricochet always creates a projectile tracker");
        CardTestSupport.check(tracker.rememberInitialHit("enemy-a"), "original collision target is remembered");
        CardTestSupport.check(!tracker.recordBounce("enemy-a"), "a projectile cannot bounce back to its first target");
        CardTestSupport.check(tracker.recordBounce("enemy-b"), "first unique bounce target is accepted");
        CardTestSupport.check(tracker.recordBounce("enemy-c"), "second unique bounce target is accepted");
        CardTestSupport.check(!tracker.recordBounce("enemy-c"), "ricochet stops at its bounce limit");

        api.grantCard(CardCatalog.LASER_CONVERSION);
        CardAPI.LaserCharge laser = api.createLaserCharge();
        CardTestSupport.check(laser.isEnabled(), "equipped Laser Conversion enables charge controller");
        CardTestSupport.check(laser.getChargeMillis() == 3000L, "base laser charge is three seconds");
        laser.press(100L);
        CardTestSupport.check(!laser.release(3099L), "laser cannot release before three seconds");
        laser.press(4000L);
        CardTestSupport.check(laser.release(7000L), "laser releases after a full charge");
        CardTestSupport.check(!laser.release(8000L), "one charge controller fires only once");
        api.unequip(api.getLoadoutSlots().indexOf(CardCatalog.LASER_CONVERSION));
        CardAPI.LaserCharge disabledLaser = api.createLaserCharge();
        CardTestSupport.check(!disabledLaser.isEnabled(), "laser controller is disabled when card is unequipped");

        // Free earlier test slots so the remaining special-card effects can be equipped.
        String[] freeForSpecials = { CardCatalog.HEAVY_ROUNDS, CardCatalog.VELOCITY_ROUNDS,
                CardCatalog.SHIELD_CAPACITOR, CardCatalog.CRYO_AMPLIFIER,
                CardCatalog.SCORE_MATRIX, CardCatalog.RICOCHET_ROUNDS };
        for (String id : freeForSpecials) {
            int slot = api.getLoadoutSlots().indexOf(id);
            if (slot >= 0) api.unequip(slot);
        }

        api.grantCard(CardCatalog.LIFESTEAL);
        CardTestSupport.check(api.getActiveEffects().getLifestealChance() == 0.05,
                "Lifesteal starts at five percent per stack");
        CardTestSupport.check(api.rollLifestealOnEnemyDefeated() == 1,
                "successful Lifesteal proc restores one health unit");

        api.grantCard(CardCatalog.TRIPLE_SPACE_SHOT);
        api.grantCard(CardCatalog.TRIPLE_SPACE_SHOT);
        CardTestSupport.check(api.getActiveEffects().getSpreadProjectiles() == 4,
                "second Triple Space Shot stack adds one projectile");

        api.grantCard(CardCatalog.NECROMANCY);
        CardAPI.AllyEvent ally = api.rollNecromancyOnEnemyDefeated("weaver");
        CardTestSupport.check(ally != null, "successful Necromancy proc returns ally event");
        CardTestSupport.check(ally.getEnemyTypeId().equals("weaver"), "ally event preserves enemy archetype id");
        CardTestSupport.check(ally.getDurationMillis() == 8000L, "temporary ally duration is eight seconds");

        // The upcoming Luck, Griffin and Doom checks need three free slots.
        // Their preceding effect checks are complete, so unequip those copies.
        for (String id : new String[] { CardCatalog.LIFESTEAL,
                CardCatalog.TRIPLE_SPACE_SHOT, CardCatalog.NECROMANCY }) {
            List<String> slots = api.getLoadoutSlots();
            for (int i = slots.size() - 1; i >= 0; i--) {
                if (id.equals(slots.get(i))) api.unequip(i);
            }
        }

        api.grantCard(CardCatalog.LUCK_BLESSINGS);
        api.grantCard(CardCatalog.LUCK_BLESSINGS);
        CardTestSupport.check(api.getLuckLevel() == 2, "only equipped Luck stacks count toward Luck level");

        api.grantCard(CardCatalog.GRIFFIN_BLESSING);
        CardTestSupport.check(api.getActiveEffects().hasGriffinBlessing(), "equipped Griffin Blessing is active");
        Map<String, Double> effective = api.getEffectiveBaseStats();
        CardTestSupport.close(effective.get("movementSpeed").doubleValue(), 4.0,
                "Griffin adds two to movement base stat");
        CardTestSupport.close(effective.get("firingRate").doubleValue(), 3.5,
                "Griffin adds two to firing-rate base stat");
        CardTestSupport.close(effective.get("bulletDamage").doubleValue(), 6.0,
                "Griffin adds two to bullet-damage base stat");
        CardTestSupport.close(api.getEffectiveAttributes().get("card.griffinBlessing").doubleValue(), 1.0,
                "unified attributes report active Griffin Blessing");
        api.unequip(api.getLoadoutSlots().indexOf(CardCatalog.GRIFFIN_BLESSING));
        CardTestSupport.check(!api.getActiveEffects().hasGriffinBlessing(),
                "unequipped Griffin Blessing is inactive");
        CardTestSupport.close(api.getEffectiveBaseStats().get("movementSpeed").doubleValue(), 2.0,
                "unequipping Griffin restores original base stat view");
        CardTestSupport.close(api.getEffectiveAttributes().get("card.griffinBlessing").doubleValue(), 0.0,
                "unified attributes clear Griffin state after unequipping");

        // Doom needs a free slot and is deliberately activated only while equipped.
        api.grantCard(CardCatalog.DOOM);
        CardAPI.DoomResult backwards = api.activateDoom(12, Arrays.asList(5, 10));
        CardTestSupport.check(!backwards.isActivated(), "Doom does not jump backward to a previous boss");
        CardTestSupport.check(api.getCard(CardCatalog.DOOM).isEquipped(), "failed Doom activation does not consume card");
        CardAPI.DoomResult forward = api.activateDoom(12,
                cardsystem.CardIntegration.getCampaignBossLevels());
        CardTestSupport.check(forward.isActivated(), "Doom activates when a future boss exists");
        CardTestSupport.check(forward.getDestinationLevel() == 15,
                "Doom chooses level 15 from the current campaign boss list");
        CardTestSupport.check(api.getCard(CardCatalog.DOOM).getStacks() == 0,
                "Doom is consumed after successful activation");
        system.endRun();
        CardTestSupport.print("CardEffectTest");
    }
}
