
package screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.List;

import cardsystem.CardAPI;
import cardsystem.CardUI;
import engine.Core;

/** Card collection and eight-slot loadout management opened from gameplay pause. */
public final class CardSystemScreen extends Screen {
    private static final int COLUMNS = 4;
    private static final long INPUT_INTERVAL = 150L;

    private final CardAPI api;
    private final CardUI cardUI;
    private int selectedIndex;
    private long nextInputAt;
    private boolean waitForSpaceRelease = true;
    private String notice = "";

    public CardSystemScreen(final int width, final int height, final int fps,
                            final CardAPI api) {
        super(width, height, fps);
        this.api = api;
        this.cardUI = new CardUI();
        this.cardUI.loadAssets();
    }

    @Override
    public void initialize() {
        selectedIndex = 0;
        nextInputAt = 0L;
        waitForSpaceRelease = true;
        notice = "";
    }

    @Override
    protected void update() {
        if (!api.isRunning()) {
            isRunning = false;
            return;
        }

        draw();

        if (waitForSpaceRelease) {
            if (!inputManager.isKeyDown(KeyEvent.VK_SPACE))
                waitForSpaceRelease = false;
            return;
        }

        if (inputManager.isKeyDown(KeyEvent.VK_ESCAPE)) {
            isRunning = false;
            return;
        }

        long now = System.currentTimeMillis();
        if (now < nextInputAt)
            return;

        List<CardAPI.CardInfo> cards = api.getCollection();

        if (inputManager.isKeyDown(KeyEvent.VK_LEFT)
                || inputManager.isKeyDown(KeyEvent.VK_A)) {
            moveSelection(cards, -1);
            nextInputAt = now + INPUT_INTERVAL;
        } else if (inputManager.isKeyDown(KeyEvent.VK_RIGHT)
                || inputManager.isKeyDown(KeyEvent.VK_D)) {
            moveSelection(cards, 1);
            nextInputAt = now + INPUT_INTERVAL;
        } else if (inputManager.isKeyDown(KeyEvent.VK_UP)
                || inputManager.isKeyDown(KeyEvent.VK_W)) {
            moveSelection(cards, -COLUMNS);
            nextInputAt = now + INPUT_INTERVAL;
        } else if (inputManager.isKeyDown(KeyEvent.VK_DOWN)
                || inputManager.isKeyDown(KeyEvent.VK_S)) {
            moveSelection(cards, COLUMNS);
            nextInputAt = now + INPUT_INTERVAL;
        } else if (inputManager.isKeyDown(KeyEvent.VK_ENTER)) {
            equipOneCopy(cards);
            nextInputAt = now + INPUT_INTERVAL;
        } else if (inputManager.isKeyDown(KeyEvent.VK_BACK_SPACE)) {
            unequipOneCopy(cards);
            nextInputAt = now + INPUT_INTERVAL;
        }
    }

    private void moveSelection(List<CardAPI.CardInfo> cards, int amount) {
        if (cards.isEmpty()) {
            selectedIndex = 0;
            return;
        }

        selectedIndex = (selectedIndex + amount) % cards.size();

        if (selectedIndex < 0)
            selectedIndex += cards.size();
    }

    private void equipOneCopy(List<CardAPI.CardInfo> cards) {
        CardAPI.CardInfo selected = selectedCard(cards);

        if (selected == null) {
            notice = "NO CARDS IN COLLECTION";
            return;
        }

        if (selected.getEquippedStacks() >= selected.getStacks()) {
            notice = "ALL COPIES OF THIS CARD ARE ALREADY EQUIPPED";
            return;
        }

        if (api.getEquippedCount() >= api.getLoadoutCapacity()) {
            notice = "LOADOUT IS FULL";
            return;
        }

        List<String> slots = api.getLoadoutSlots();

        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) == null && api.equip(selected.getId(), i)) {
                notice = "EQUIPPED ONE COPY OF "
                        + selected.getName().toUpperCase();
                return;
            }
        }

        notice = "COULD NOT EQUIP CARD";
    }

    private void unequipOneCopy(List<CardAPI.CardInfo> cards) {
        CardAPI.CardInfo selected = selectedCard(cards);

        if (selected == null) {
            notice = "NO CARDS IN COLLECTION";
            return;
        }

        List<String> slots = api.getLoadoutSlots();

        for (int i = slots.size() - 1; i >= 0; i--) {
            if (selected.getId().equals(slots.get(i)) && api.unequip(i)) {
                notice = "UNEQUIPPED ONE COPY OF "
                        + selected.getName().toUpperCase();
                return;
            }
        }

        notice = "NO EQUIPPED COPY TO REMOVE";
    }

    private CardAPI.CardInfo selectedCard(List<CardAPI.CardInfo> cards) {
        if (cards == null || cards.isEmpty())
            return null;

        if (selectedIndex >= cards.size())
            selectedIndex = cards.size() - 1;

        return cards.get(selectedIndex);
    }

    private void draw() {
        drawManager.initDrawing(this);
        Graphics2D graphics = drawManager.getBackBufferGraphics2D();

        graphics.setColor(new Color(226, 232, 240));
        graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        centerText(graphics, "CARD MANAGEMENT", this.width / 2, 38);

        CardAPI.SystemStatus status = api.getStatus();

        graphics.setColor(new Color(130, 220, 160));
        graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
        graphics.drawString("EQUIPPED LOADOUT  "
                + status.getEquippedCount()
                + "/" + api.getLoadoutCapacity(), 20, 70);

        cardUI.drawLoadout(graphics, api.getLoadoutSlots(), api,
                18, 80, this.width - 36, 54);

        graphics.setColor(new Color(226, 232, 240));
        graphics.drawString("COLLECTION  "
                + status.getTotalCopies() + " COPIES", 20, 157);

        List<CardAPI.CardInfo> cards = api.getCollection();

        List<Rectangle> cardBounds = cardUI.drawCollection(
                graphics, cards, 10, 164,
                this.width - 20, 470, COLUMNS, selectedIndex);

        // Display card details when hovering over a collection card.
        int mouseX = inputManager.getMouseX();
        int mouseY = inputManager.getMouseY();

        for (int i = 0; i < cardBounds.size(); i++) {
            if (cardBounds.get(i).contains(mouseX, mouseY)) {
                int tooltipWidth = Math.min(240, this.width - 20);
                int tooltipHeight = 150;

                int tooltipX = mouseX + 14;
                int tooltipY = mouseY + 14;

                if (tooltipX + tooltipWidth > this.width - 10)
                    tooltipX = mouseX - tooltipWidth - 14;

                if (tooltipY + tooltipHeight > this.height - 10)
                    tooltipY = mouseY - tooltipHeight - 14;

                tooltipX = Math.max(10,
                        Math.min(tooltipX, this.width - tooltipWidth - 10));

                tooltipY = Math.max(10,
                        Math.min(tooltipY, this.height - tooltipHeight - 10));

                cardUI.drawTooltip(graphics, cards.get(i),
                        tooltipX, tooltipY, tooltipWidth, tooltipHeight);
                break;
            }
        }

        if (cards.isEmpty()) {
            graphics.setColor(new Color(164, 174, 190));
            graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            centerText(graphics, "NO CARDS COLLECTED YET",
                    this.width / 2, 390);
        }

        graphics.setColor(new Color(130, 220, 160));
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        centerText(graphics, notice, this.width / 2, 657);

        drawManager.drawKeyHints(this,
                "arrows move   enter equip one copy   backspace unequip one copy   esc back to pause");

        drawManager.completeDrawing(this);
    }

    private static void centerText(Graphics2D graphics, String text,
                                   int centerX, int baseline) {
        graphics.drawString(text,
                centerX - graphics.getFontMetrics().stringWidth(text) / 2,
                baseline);
    }
}
