package cardsystem.tests;

import org.junit.jupiter.api.Test;

import cardsystem.CardAPI;
import cardsystem.CardCatalog;
import cardsystem.CardEffectEngine;
import cardsystem.CardSystem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** End-to-end tests for advanced mechanics exposed by the standalone Card System API. */
public final class CardAdvancedMechanicsTest {
    private static final class AlwaysProcRandom extends Random {
        private static final long serialVersionUID = 1L;
        @Override public double nextDouble() { return 0.0; }
    }

    private static final class NeverProcRandom extends Random {
        private static final long serialVersionUID = 1L;
        @Override public double nextDouble() { return 0.9999; }
    }

    private static CardSystem newRunningSystem() {
        return newRunningSystem(new AlwaysProcRandom());
    }

    private static CardSystem newRunningSystem(Random random) {
        CardSystem system = new CardSystem(random);
        system.initialize();
        Map<String, Double> stats = new LinkedHashMap<String, Double>();
        stats.put("movementSpeed", Double.valueOf(2.0));
        stats.put("firingRate", Double.valueOf(1.0));
        stats.put("bulletDamage", Double.valueOf(1.0));
        system.startRun(new CardAPI.ShipProfile("standard", "Standard", stats));
        return system;
    }

    @Test
    public void advancedCardMechanicsAreConsistent() {
        testRicochetTargetSelection();
        testTripleSpaceShotPattern();
        testLaserBeamLifecycleAndCollision();
        testLifestealHealthClamping();
        testNecromancyAllyLifecycle();
        CardTestSupport.print("CardAdvancedMechanicsTest");
    }

    private static void testRicochetTargetSelection() {
        // This random source would always fail the old 10% roll. Ricochet must
        // now activate without consulting random numbers.
        CardSystem system = newRunningSystem(new NeverProcRandom());
        CardAPI api = system.api();
        api.grantCard(CardCatalog.RICOCHET_ROUNDS);
        CardTestSupport.close(api.getActiveEffects().getRicochetChance(), 1.0,
                "one equipped copy guarantees first-bounce activation");
        CardTestSupport.check(api.getActiveEffects().getRicochetMaxBounces() == 1,
                "one copy guarantees one bounce");
        api.grantCard(CardCatalog.RICOCHET_ROUNDS);
        CardTestSupport.check(api.getActiveEffects().getRicochetMaxBounces() == 2,
                "two copies allow two bounces");
        CardAPI.RicochetTracker tracker = api.createRicochetTracker();
        CardTestSupport.check(tracker != null,
                "equipped Ricochet always creates a tracker even when random would fail");
        CardTestSupport.check(tracker.rememberInitialHit("first"), "tracker remembers original collision");

        List<CardAPI.CombatTarget> targets = Arrays.asList(
                new CardAPI.CombatTarget("first", 1.0, 0.0, 4.0, true, true),
                new CardAPI.CombatTarget("dead", 2.0, 0.0, 4.0, false, true),
                new CardAPI.CombatTarget("ally", 3.0, 0.0, 4.0, true, false),
                new CardAPI.CombatTarget("diagonal-near", 4.0, 3.0, 4.0, true, true),
                new CardAPI.CombatTarget("straight-far", 8.0, 0.0, 4.0, true, true));
        CardAPI.CombatTarget firstBounce = tracker.selectNextTarget(0.0, 0.0, targets, 20.0);
        CardTestSupport.check(firstBounce != null && "diagonal-near".equals(firstBounce.getId()),
                "Ricochet selects nearest valid diagonal hostile target");
        CardTestSupport.check(tracker.getRemainingBounces() == 1,
                "selecting a target consumes exactly one bounce");
        CardAPI.CombatTarget secondBounce = tracker.selectNextTarget(4.0, 3.0, targets, 20.0);
        CardTestSupport.check(secondBounce != null && "straight-far".equals(secondBounce.getId()),
                "next bounce excludes already-hit, dead and friendly targets");
        CardTestSupport.check(tracker.selectNextTarget(8.0, 0.0, targets, 20.0) == null,
                "Ricochet stops after configured maximum bounces");
        CardTestSupport.check(tracker.getHitTargets().size() == 3,
                "tracker records original target and both bounce targets");

        // Five owned/equipped copies retain their separate stack entries. The
        // effect grants four total bounces: the fifth copy is above the cap.
        api.grantCard(CardCatalog.RICOCHET_ROUNDS);
        api.grantCard(CardCatalog.RICOCHET_ROUNDS);
        api.grantCard(CardCatalog.RICOCHET_ROUNDS);
        CardTestSupport.check(api.getActiveEffects().getRicochetMaxBounces() == 4,
                "four or more copies cap at four bounces");
        CardAPI.RicochetTracker capped = api.createRicochetTracker();
        CardTestSupport.check(capped != null && capped.rememberInitialHit("cap-first"),
                "five-copy tracker remembers its first target");
        CardTestSupport.check(capped.recordBounce("cap-second"), "first additional bounce is allowed");
        CardTestSupport.check(capped.recordBounce("cap-third"), "second additional bounce is allowed");
        CardTestSupport.check(capped.recordBounce("cap-fourth"), "third additional bounce is allowed");
        CardTestSupport.check(capped.recordBounce("cap-fifth"), "fourth additional bounce is allowed");
        CardTestSupport.check(!capped.recordBounce("cap-sixth"), "fifth bounce is blocked by the four-bounce cap");
        system.endRun();

        CardSystem inactive = newRunningSystem();
        inactive.api().grantCard(CardCatalog.RICOCHET_ROUNDS);
        int slot = inactive.api().getLoadoutSlots().indexOf(CardCatalog.RICOCHET_ROUNDS);
        inactive.api().unequip(slot);
        CardTestSupport.check(inactive.api().createRicochetTracker() == null,
                "unequipped Ricochet cannot create projectile tracker");
        inactive.endRun();
    }

    private static void testTripleSpaceShotPattern() {
        CardSystem system = newRunningSystem();
        CardAPI api = system.api();
        CardAPI.ProjectilePattern normal = api.createProjectilePattern(10.0, 10.0, 10.0, 0.0);
        CardTestSupport.check(normal.getProjectileCount() == 1,
                "without Triple Space Shot one projectile direction is returned");
        api.grantCard(CardCatalog.TRIPLE_SPACE_SHOT);
        CardAPI.ProjectilePattern three = api.createProjectilePattern(10.0, 10.0, 10.0, 0.0);
        CardTestSupport.check(three.getProjectileCount() == 3,
                "one Triple Space Shot stack returns three projectile directions");
        CardTestSupport.close(three.getDirections().get(1).getDirectionX(), 0.0,
                "middle spread projectile follows the vertical aim direction");
        CardTestSupport.close(three.getDirections().get(1).getDirectionY(), -1.0,
                "middle spread projectile preserves the vertical aim direction");
        CardTestSupport.check(three.getDirections().get(0).getAngleDegrees() < 0.0
                        && three.getDirections().get(2).getAngleDegrees() > 0.0,
                "spread pattern is symmetric around aim direction");
        api.grantCard(CardCatalog.TRIPLE_SPACE_SHOT);
        api.grantCard(CardCatalog.TRIPLE_SPACE_SHOT);
        CardAPI.ProjectilePattern five = api.createProjectilePattern(0.0, 0.0, 0.0, -100.0);
        CardTestSupport.check(five.getProjectileCount() == 5,
                "three Triple Space Shot stacks return five projectile directions");
        for (CardAPI.ProjectileDirection direction : five.getDirections()) {
            double magnitude = Math.sqrt(direction.getDirectionX() * direction.getDirectionX()
                    + direction.getDirectionY() * direction.getDirectionY());
            CardTestSupport.close(magnitude, 1.0, "all projectile directions are normalized");
        }
        boolean invalidAimRejected = false;
        try { api.createProjectilePattern(1.0, 1.0, 1.0, 1.0); }
        catch (IllegalArgumentException expected) { invalidAimRejected = true; }
        CardTestSupport.check(invalidAimRejected, "zero-length aim vectors are rejected");
        system.endRun();
    }

    private static void testLaserBeamLifecycleAndCollision() {
        CardSystem system = newRunningSystem();
        CardAPI api = system.api();
        api.grantCard(CardCatalog.LASER_CONVERSION);
        CardAPI.LaserCharge charge = api.createLaserCharge();
        CardTestSupport.check(charge.isEnabled(), "equipped Laser Conversion enables charging");
        charge.press(1000L);
        CardTestSupport.close(charge.getChargeProgress(2500L), 0.5, "laser charge progress is reported");
        CardTestSupport.check(charge.releaseBeam(3999L, 0.0, 0.0, 1.0, 0.0,
                500.0, 20.0, 1.5) == null, "early release cancels laser without firing");

        charge.press(5000L);
        CardAPI.LaserBeam beam = charge.releaseBeam(8000L, 0.0, 0.0, 100.0, 0.0,
                500.0, 20.0, 1.5);
        CardTestSupport.check(beam != null, "charged release creates a laser beam geometry");
        CardTestSupport.close(beam.getEndX(), 500.0, "laser beam reaches configured range");
        CardTestSupport.close(beam.getDamageMultiplier(), 1.5, "laser beam carries configured damage multiplier");

        List<CardAPI.CombatTarget> targets = new ArrayList<CardAPI.CombatTarget>();
        targets.add(new CardAPI.CombatTarget("near", 100.0, 5.0, 2.0, true, true));
        targets.add(new CardAPI.CombatTarget("far", 300.0, -2.0, 3.0, true, true));
        targets.add(new CardAPI.CombatTarget("outside-width", 200.0, 30.0, 2.0, true, true));
        targets.add(new CardAPI.CombatTarget("dead", 50.0, 0.0, 5.0, false, true));
        targets.add(new CardAPI.CombatTarget("friendly", 75.0, 0.0, 5.0, true, false));
        List<String> hitIds = beam.findHitTargets(targets);
        CardTestSupport.check(hitIds.size() == 2, "laser collision query returns all intersected hostiles");
        CardTestSupport.check("near".equals(hitIds.get(0)) && "far".equals(hitIds.get(1)),
                "laser piercing targets are ordered from nearest to farthest");

        charge.press(9000L);
        CardTestSupport.check(charge.release(12000L), "laser controller can charge and fire again");
        charge.press(13000L);
        CardTestSupport.check(!charge.release(15999L), "second charge still requires full charge duration");
        CardAPI.LaserCharge defaultCharge = api.createLaserCharge();
        defaultCharge.press(17000L);
        CardAPI.LaserBeam defaultBeam = defaultCharge.releaseBeam(20000L, 0.0, 0.0, 1.0, 0.0);
        CardTestSupport.check(defaultBeam != null, "laser can create a beam with module defaults");
        CardTestSupport.close(defaultBeam.getWidth(), CardEffectEngine.LASER_BASE_WIDTH,
                "default laser beam width is supplied by the module");
        for (int i = 1; i < 5; i++) api.grantCard(CardCatalog.LASER_CONVERSION);
        CardAPI.LaserCharge stackedCharge = api.createLaserCharge();
        CardTestSupport.check(stackedCharge.getChargeMillis() == 2000L,
                "five Laser Conversion stacks reduce charge time to two seconds");
        stackedCharge.press(22000L);
        CardTestSupport.check(!stackedCharge.isCharged(23999L) && stackedCharge.isCharged(24000L),
                "stacked laser charge completes at the calculated threshold");
        system.endRun();
    }

    private static void testLifestealHealthClamping() {
        CardSystem system = newRunningSystem();
        CardAPI api = system.api();
        api.grantCard(CardCatalog.LIFESTEAL);
        CardAPI.LifestealResult oneMissing = api.rollLifestealOnEnemyDefeated(4, 5);
        CardTestSupport.check(oneMissing.isTriggered(), "equipped Lifesteal can trigger on enemy defeat");
        CardTestSupport.check(oneMissing.getRestoredHealth() == 1 && oneMissing.getResultingHealth() == 5,
                "Lifesteal restores one health without exceeding maximum health");
        CardAPI.LifestealResult fullHealth = api.rollLifestealOnEnemyDefeated(5, 5);
        CardTestSupport.check(!fullHealth.isTriggered() && fullHealth.getRestoredHealth() == 0,
                "Lifesteal does not waste a proc while player is at full health");
        CardAPI.LifestealResult clamped = api.rollLifestealOnEnemyDefeated(-2, 5);
        CardTestSupport.check(clamped.getResultingHealth() == 1,
                "invalid negative current health is safely clamped before healing");
        int slot = api.getLoadoutSlots().indexOf(CardCatalog.LIFESTEAL);
        api.unequip(slot);
        CardAPI.LifestealResult inactive = api.rollLifestealOnEnemyDefeated(1, 5);
        CardTestSupport.check(!inactive.isTriggered() && inactive.getRestoredHealth() == 0,
                "unequipped Lifesteal does not restore health");
        system.endRun();
    }

    private static void testNecromancyAllyLifecycle() {
        CardSystem system = newRunningSystem();
        CardAPI api = system.api();
        CardAPI.EnemyBlueprint blueprint = new CardAPI.EnemyBlueprint("lancer", 0.0, 0.0,
                30, 7, 20.0, 1000L, 20.0, 150.0);
        CardTestSupport.check(api.trySummonTemporaryAlly(blueprint, 1000L) == null,
                "Necromancy cannot summon when its card is not equipped");
        api.grantCard(CardCatalog.NECROMANCY);
        CardAPI.TemporaryAlly ally = api.trySummonTemporaryAlly(blueprint, 1000L);
        CardTestSupport.check(ally != null, "successful Necromancy proc creates a run-managed ally");
        CardTestSupport.check("lancer".equals(ally.getEnemyTypeId()), "ally preserves defeated enemy archetype");
        CardTestSupport.check(ally.getDurationMillis() == 8000L && ally.getExpiresAtMillis() == 9000L,
                "ally receives the configured eight-second lifetime");

        List<CardAPI.CombatTarget> inRange = Arrays.asList(
                new CardAPI.CombatTarget("hostile-near", 15.0, 0.0, 2.0, true, true),
                new CardAPI.CombatTarget("friendly", 1.0, 0.0, 2.0, true, false));
        List<CardAPI.AllyAction> actions = api.updateTemporaryAllies(1000L, 0.0, 0.0, inRange);
        CardTestSupport.check(actions.size() == 1
                        && actions.get(0).getType() == CardAPI.AllyAction.Type.ATTACK,
                "ally attacks the nearest hostile inside its attack range");
        CardTestSupport.check(actions.get(0).getDamage() == 7
                        && "hostile-near".equals(actions.get(0).getTargetId()),
                "ally attack action carries cloned enemy damage and target ID");
        actions = api.updateTemporaryAllies(1500L, 0.0, 0.0, inRange);
        CardTestSupport.check(actions.get(0).getType() == CardAPI.AllyAction.Type.IDLE,
                "ally respects its attack cooldown");
        actions = api.updateTemporaryAllies(2000L, 0.0, 0.0, inRange);
        CardTestSupport.check(actions.get(0).getType() == CardAPI.AllyAction.Type.ATTACK,
                "ally attacks again when its cooldown completes");

        List<CardAPI.CombatTarget> distant = Arrays.asList(
                new CardAPI.CombatTarget("distant-hostile", 100.0, 0.0, 2.0, true, true));
        actions = api.updateTemporaryAllies(2100L, 0.0, 0.0, distant);
        CardTestSupport.check(actions.get(0).getType() == CardAPI.AllyAction.Type.MOVE_TO_TARGET,
                "ally pursues a hostile within its aggro range");
        CardTestSupport.check(actions.get(0).getX() > 0.0,
                "ally controller calculates movement toward its target");
        actions = api.updateTemporaryAllies(2200L, 500.0, 0.0,
                java.util.Collections.<CardAPI.CombatTarget>emptyList());
        CardTestSupport.check(actions.get(0).getType() == CardAPI.AllyAction.Type.FOLLOW_PLAYER,
                "ally follows the player when no hostile is available");

        CardTestSupport.check(api.getActiveAllies().size() == 1,
                "active ally is exposed through immutable run status snapshots");
        actions = api.updateTemporaryAllies(9000L, 500.0, 0.0,
                java.util.Collections.<CardAPI.CombatTarget>emptyList());
        CardTestSupport.check(actions.get(0).getType() == CardAPI.AllyAction.Type.EXPIRED,
                "ally expires after eight seconds");
        CardTestSupport.check(api.getActiveAllies().isEmpty(), "expired ally is removed from active run state");

        CardAPI.TemporaryAlly first = api.trySummonTemporaryAlly(blueprint, 10000L);
        CardAPI.TemporaryAlly second = api.trySummonTemporaryAlly(blueprint, 10000L);
        CardAPI.TemporaryAlly third = api.trySummonTemporaryAlly(blueprint, 10000L);
        CardTestSupport.check(first != null && second != null && third != null,
                "up to three temporary allies can be active");
        CardTestSupport.check(api.trySummonTemporaryAlly(blueprint, 10000L) == null,
                "active ally cap prevents unlimited summons");
        CardTestSupport.check(first.takeDamage(30) && !first.isActive(),
                "temporary ally can be defeated before its timer expires");
        system.endRun();
        CardTestSupport.check(api.getActiveAllies().isEmpty(), "ending the run clears all temporary allies");
    }
}
