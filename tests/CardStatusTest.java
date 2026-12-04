package cardsystem.tests;

import org.junit.jupiter.api.Test;

import cardsystem.CardAPI;
import cardsystem.CardCatalog;
import cardsystem.CardSystem;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;

public final class CardStatusTest {
    @Test
    public void cardSystemReportsValidStatusAndRenders() {
        CardSystem system = new CardSystem(new Random(5));
        CardTestSupport.check(system.api().getStatus().getState()
                == CardAPI.SystemStatus.State.NOT_INITIALIZED, "initial state is NOT_INITIALIZED");
        system.initialize();
        CardTestSupport.check(system.api().getStatus().getState()
                == CardAPI.SystemStatus.State.INITIALIZED_IDLE, "initialized idle state is reported");
        system.startRun(CardAPI.ShipProfile.empty("test-ship", "Test Ship"));
        CardAPI api = system.api();
        api.grantCard(CardCatalog.RAPID_FIRE_CIRCUIT);
        CardAPI.SystemStatus status = system.api().getStatus();
        CardTestSupport.check(status.isInitialized(), "running state remains initialized");
        CardTestSupport.check(status.isRunning(), "running state reports active run");
        CardTestSupport.check(status.isReady(), "running system reports ready");
        CardTestSupport.check(status.getEquippedCount() == 1, "status reports equipped card count");
        CardTestSupport.check(status.getOwnedTypes() == 1, "status reports unique owned card types");
        CardTestSupport.check(status.getTotalCopies() == 1, "status reports total owned copies");
        CardTestSupport.check("test-ship".equals(status.getShipId()), "status reports active ship profile");

        BufferedImage canvas = new BufferedImage(540, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        CardAPI.RewardOffer offer = system.onLevelCompleted(2);
        CardTestSupport.check(offer != null && offer.size() == 3, "reward offer can be rendered");
        cardsystem.CardUI ui = new cardsystem.CardUI();
        ui.loadAssets();
        int artworkLoaded = 0;
        for (CardAPI.CardInfo card : api.getLibrary()) {
            if (ui.hasArtwork(card.getId())) artworkLoaded++;
        }
        CardTestSupport.check(artworkLoaded == 14, "temporary PNG artwork is present for all 14 cards");
        CardTestSupport.check(ui.getCachedArtworkCount() == 14, "all card artwork is cached after first lookup");
        java.util.List<java.awt.Rectangle> bounds = ui.drawRewardScreen(graphics, offer,
                0, 0, 540, 720, 0);
        CardTestSupport.check(bounds.size() == 3, "reward UI creates three card hitboxes");
        java.awt.Rectangle first = bounds.get(0);
        CardTestSupport.check(ui.findHoveredChoice(first.x + first.width / 2,
                first.y + first.height / 2, offer.size(), 0, 0, 540, 720) == 0,
                "mouse hit-testing identifies hovered reward card");
        CardAPI.CardInfo info = offer.getChoices().get(0);
        ui.drawTooltip(graphics, info, 20, 500, 220, 190);
        ui.drawLoadout(graphics, system.api().getLoadoutSlots(), system.api(), 10, 80, 520, 54);
        CardTestSupport.check(ui.drawCollection(graphics, system.api().getCollection(),
                10, 150, 520, 220, 4, 0).size() == 1,
                "collection renderer returns a hitbox for each collected card");
        graphics.dispose();
        CardTestSupport.check(canvas.getRGB(270, 20) != 0, "UI renderer draws into the supplied canvas");

        system.endRun();
        status = system.api().getStatus();
        CardTestSupport.check(!status.isRunning(), "endRun is reflected in diagnostics");
        CardTestSupport.check(status.getState() == CardAPI.SystemStatus.State.INITIALIZED_IDLE,
                "status returns to initialized idle after endRun");
        CardTestSupport.check(system.api().getActiveEffects().getFireRateMultiplier() == 1.0,
                "inactive run has neutral modifiers");
        CardTestSupport.print("CardStatusTest");
    }
}
