package cardsystem.tests;

import cardsystem.CardAPI;
import cardsystem.CardCatalog;
import cardsystem.CardSystem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public final class CardSystemTest {
    public static void main(String[] args) {
        CardSystem system = new CardSystem(new Random(11));
        CardTestSupport.check(!system.isInitialized(), "new instance is not initialized");
        CardTestSupport.check(!system.isRunning(), "new instance is not running");
        CardTestSupport.check(!system.isReady(), "new instance is not ready");
        system.initialize();
        CardTestSupport.check(system.isInitialized(), "initialize marks system initialized");
        CardTestSupport.check(system.isReady(), "initialized system is ready");
        CardTestSupport.check(!system.isRunning(), "initialize does not start a run");
        CardTestSupport.check(system.api().getLibrary().size() == 14, "catalog contains fourteen cards");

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
