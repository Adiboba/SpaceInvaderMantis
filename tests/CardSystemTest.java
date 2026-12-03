package cardsystem.tests;

import org.junit.jupiter.api.Test;

import cardsystem.CardAPI;
import cardsystem.CardCatalog;
import cardsystem.CardSystem;
import cardsystem.CardIntegration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Random;

public final class CardSystemTest {
    @Test
    public void cardSystemLifecycleAndIntegrationWork() {
        CardSystem system = new CardSystem(new Random(11));
        CardTestSupport.check(!system.isInitialized(), "new instance is not initialized");
        CardTestSupport.check(!system.isRunning(), "new instance is not running");
        CardTestSupport.check(!system.isReady(), "new instance is not ready");
        system.initialize();
        CardTestSupport.check(system.isInitialized(), "initialize marks system initialized");
        CardTestSupport.check(system.isReady(), "initialized system is ready");
        CardTestSupport.check(!system.isRunning(), "initialize does not start a run");
        CardTestSupport.check(system.api().getLibrary().size() == 14, "catalog contains fourteen cards");

        // Compatibility snapshot for the current five ShipType configurations.
        CardAPI.ShipProfile standard = CardIntegration.createShipProfile("standard", "Standard", 2, 1000.0 / 750.0, 1);
        CardAPI.ShipProfile fastMove = CardIntegration.createShipProfile("fast_move", "Fast Move", 4, 1000.0 / 750.0, 1);
        CardAPI.ShipProfile twoWay = CardIntegration.createShipProfile("two_way", "Two Way", 1, 1.0, 2);
        CardAPI.ShipProfile fastAttack = CardIntegration.createShipProfile("fast_attack", "Fast Attack", 2, 1000.0 / 375.0, 1);
        CardAPI.ShipProfile bigBullet = CardIntegration.createShipProfile("big_bullet", "Big Bullet", 2, 1.0, 1);
        CardTestSupport.check(standard.getBaseStats().size() == 3, "ship profile exposes the three current base combat stats");
        CardTestSupport.close(fastMove.getBaseStats().get("movementSpeed"), 4.0, "Fast Move base speed matches current ShipType");
        CardTestSupport.close(twoWay.getBaseStats().get("bulletsPerShot"), 2.0, "Two Way base projectile count matches current ShipType");
        CardTestSupport.close(fastAttack.getBaseStats().get("firingRate"), 1000.0 / 375.0, "Fast Attack base firing rate matches current ShipType");
        CardTestSupport.close(bigBullet.getBaseStats().get("firingRate"), 1.0, "Big Bullet base firing rate matches current ShipType");
        List<Integer> bossLevels = CardIntegration.getCampaignBossLevels();
        CardTestSupport.check(bossLevels.size() == 5 && bossLevels.get(0).intValue() == 5
                && bossLevels.get(1).intValue() == 10 && bossLevels.get(2).intValue() == 15
                && bossLevels.get(3).intValue() == 20 && bossLevels.get(4).intValue() == 25, "campaign boss-level snapshot matches LevelTable");
        CardTestSupport.check(bossLevels == CardIntegration.getCampaignBossLevels(), "campaign boss levels are exposed as a stable immutable list");

        Map<String, Double> stats = new LinkedHashMap<String, Double>();
        stats.put("movementSpeed", 2.0);
        stats.put("firingRate", 1.33);
        system.startRun(new CardAPI.ShipProfile("standard", "Standard", stats));
        CardTestSupport.check(system.isRunning(), "startRun activates card system");
        CardTestSupport.check(system.api().getStatus().getState() == CardAPI.SystemStatus.State.RUNNING,
                "diagnostic status reports RUNNING");
        CardTestSupport.check(system.api().getLoadoutCapacity() == 8, "loadout capacity is eight");
        CardTestSupport.check(system.api().grantCard(CardCatalog.RAPID_FIRE_CIRCUIT)
                == CardAPI.GrantResult.NEW_EQUIPPED, "first card is auto-equipped");
        CardTestSupport.check(system.api().getCard(CardCatalog.RAPID_FIRE_CIRCUIT).isEquipped(),
                "new card is marked equipped");
        system.endRun();
        CardTestSupport.check(!system.isRunning(), "endRun stops card system");
        CardTestSupport.check(system.api().getCollection().isEmpty(), "endRun clears collection");
        CardTestSupport.check(system.api().getEquippedCount() == 0, "endRun clears loadout");
        CardTestSupport.check(system.api().getStatus().getState() == CardAPI.SystemStatus.State.INITIALIZED_IDLE,
                "status distinguishes initialized idle state");
        system.startRun(CardAPI.ShipProfile.empty("fast", "Fast Ship"));
        CardTestSupport.check(system.isRunning(), "system can start a later run");
        system.endRun();
        CardTestSupport.print("CardSystemTest");
    }
}
