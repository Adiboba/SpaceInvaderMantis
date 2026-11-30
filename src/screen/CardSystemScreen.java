package screen;

import cardsystem.CardAPI;
import cardsystem.CardUI;
import engine.Core;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Host screen for Card System rewards and run-only loadout management.
 * Gameplay calculations remain inside the cardsystem package.
 */
public final class CardSystemScreen extends Screen {
    private static final int PAGE_SIZE = 6;
    private static final int COLUMNS = 3;
    private static final Color BACKGROUND = new Color(11, 15, 29);
    private static final Color TEXT = new Color(226, 232, 240);
    private static final Color MUTED = new Color(164, 174, 190);
    private static final Color ACCENT = new Color(93, 210, 154);

    private final CardAPI api;
    private final CardAPI.RewardOffer rewardOffer;
    private final CardUI cardUI;
    private final boolean rewardMode;
    private boolean mouseWasDown;
    private boolean leftWasDown;
    private boolean rightWasDown;
    private boolean confirmWasDown;
    private boolean escapeWasDown;
    private boolean rewardInputsReleased;
    private int selectedChoice;
    private int hoveredChoice = -1;
    private int page;
    private String selectedCardId;
    private String message = "Select a card, then select a loadout slot.";
    private long messageUntil;
    private List<Rectangle> collectionBounds = Collections.emptyList();
    private List<Rectangle> loadoutBounds = Collections.emptyList();
    private Rectangle previousPageBounds;
    private Rectangle nextPageBounds;
    private Rectangle backBounds;

    /** Creates the mandatory reward-choice screen. */
    public CardSystemScreen(int width, int height, int fps, CardAPI api,
            CardAPI.RewardOffer rewardOffer) {
        super(width, height, fps);
        if (api == null || rewardOffer == null || rewardOffer.size() == 0) {
            throw new IllegalArgumentException("A Card API and reward offer are required");
        }
        this.api = api;
        this.rewardOffer = rewardOffer;
        this.rewardMode = true;
        this.rewardInputsReleased = false;
        this.cardUI = new CardUI();
        this.cardUI.loadAssets(new File("src/cardsystem"));
        this.mouseWasDown = inputManager.isMousePressed();
    }

    /** Creates the card collection/loadout screen opened from intermission. */
    public CardSystemScreen(int width, int height, int fps, CardAPI api) {
        super(width, height, fps);
        if (api == null) throw new IllegalArgumentException("Card API is required");
        this.api = api;
        this.rewardOffer = null;
        this.rewardMode = false;
        this.cardUI = new CardUI();
        this.cardUI.loadAssets(new File("src/cardsystem"));
        this.mouseWasDown = inputManager.isMousePressed();
    }

    @Override
    protected void update() {
        super.update();
        if (inputDelay.checkFinished()) {
            if (rewardMode) handleRewardInput();
            else handleManagementInput();
        }
        draw();
    }

    private void handleRewardInput() {
        boolean left = inputManager.isKeyDown(KeyEvent.VK_LEFT);
        boolean right = inputManager.isKeyDown(KeyEvent.VK_RIGHT);
        boolean confirm = inputManager.isKeyDown(KeyEvent.VK_ENTER)
                || inputManager.isKeyDown(KeyEvent.VK_SPACE);
        boolean mouseDown = inputManager.isMousePressed();
        if (!rewardInputsReleased) {
            if (!left && !right && !confirm && !inputManager.isKeyDown(KeyEvent.VK_ESCAPE)
                    && !mouseDown) rewardInputsReleased = true;
            leftWasDown = left;
            rightWasDown = right;
            confirmWasDown = confirm;
            mouseWasDown = mouseDown;
            return;
        }
        if (left && !leftWasDown) selectedChoice = Math.max(0, selectedChoice - 1);
        if (right && !rightWasDown) selectedChoice = Math.min(rewardOffer.size() - 1, selectedChoice + 1);
        if (confirm && !confirmWasDown) selectReward(selectedChoice);
        leftWasDown = left;
        rightWasDown = right;
        confirmWasDown = confirm;

        boolean down = inputManager.isMousePressed();
        boolean clicked = down && !mouseWasDown;
        mouseWasDown = down;
        if (clicked) {
            int choice = cardUI.findHoveredChoice(inputManager.getMouseX(), inputManager.getMouseY(),
                    rewardOffer.size(), 0, 0, width, height);
            if (choice >= 0) selectReward(choice);
        }
    }

    private void selectReward(int choice) {
        if (api.chooseReward(choice)) {
            message = "Card added to your run.";
            this.isRunning = false;
        } else {
            message = "That card cannot be selected.";
            messageUntil = System.currentTimeMillis() + 1800L;
        }
    }

    private void handleManagementInput() {
        boolean escape = inputManager.isKeyDown(KeyEvent.VK_ESCAPE);
        boolean left = inputManager.isKeyDown(KeyEvent.VK_LEFT);
        boolean right = inputManager.isKeyDown(KeyEvent.VK_RIGHT);
        if (escape && !escapeWasDown) {
            isRunning = false;
        } else if (left && !leftWasDown) {
            page = Math.max(0, page - 1);
            selectedCardId = null;
        } else if (right && !rightWasDown) {
            page = Math.min(maxPage(), page + 1);
            selectedCardId = null;
        }
        escapeWasDown = escape;
        leftWasDown = left;
        rightWasDown = right;

        boolean down = inputManager.isMousePressed();
        boolean clicked = down && !mouseWasDown;
        mouseWasDown = down;
        if (!clicked) return;

        int mouseX = inputManager.getMouseX();
        int mouseY = inputManager.getMouseY();
        if (backBounds != null && backBounds.contains(mouseX, mouseY)) {
            isRunning = false;
            return;
        }
        if (previousPageBounds != null && previousPageBounds.contains(mouseX, mouseY)) {
            page = Math.max(0, page - 1);
            selectedCardId = null;
            return;
        }
        if (nextPageBounds != null && nextPageBounds.contains(mouseX, mouseY)) {
            page = Math.min(maxPage(), page + 1);
            selectedCardId = null;
            return;
        }

        for (int i = 0; i < loadoutBounds.size(); i++) {
            if (loadoutBounds.get(i).contains(mouseX, mouseY)) {
                applySelectionToSlot(i);
                return;
            }
        }
        for (int i = 0; i < collectionBounds.size(); i++) {
            if (collectionBounds.get(i).contains(mouseX, mouseY)) {
                List<CardAPI.CardInfo> visible = visibleCollection();
                if (i < visible.size()) {
                    selectedCardId = visible.get(i).getId();
                    showMessage("Selected " + visible.get(i).getName() + ". Click a slot to equip or move it.");
                }
                return;
            }
        }
    }

    private void applySelectionToSlot(int slot) {
        List<String> slots = api.getLoadoutSlots();
        String targetId = slots.get(slot);
        if (selectedCardId == null) {
            if (api.unequip(slot)) showMessage("Card removed from loadout.");
            else showMessage("This slot is empty.");
            return;
        }

        int selectedSlot = slots.indexOf(selectedCardId);
        boolean changed;
        if (selectedSlot >= 0) {
            changed = api.move(selectedCardId, slot);
        } else {
            if (targetId != null) api.unequip(slot);
            changed = api.equip(selectedCardId, slot);
        }
        if (changed) {
            showMessage("Loadout updated.");
            selectedCardId = null;
        } else {
            showMessage("Unable to equip that card.");
        }
    }

    private void showMessage(String text) {
        message = text;
        messageUntil = System.currentTimeMillis() + 2200L;
    }

    private int maxPage() {
        int count = api.getCollection().size();
        return Math.max(0, (count - 1) / PAGE_SIZE);
    }

    private List<CardAPI.CardInfo> visibleCollection() {
        List<CardAPI.CardInfo> all = api.getCollection();
        int start = Math.min(page * PAGE_SIZE, all.size());
        int end = Math.min(start + PAGE_SIZE, all.size());
        return Collections.unmodifiableList(new ArrayList<CardAPI.CardInfo>(all.subList(start, end)));
    }

    private void draw() {
        drawManager.initDrawing(this);
        Graphics2D g = drawManager.getBackBufferGraphics2D();
        if (rewardMode) drawReward(g);
        else drawManagement(g);
        drawManager.completeDrawing(this);
    }

    private void drawReward(Graphics2D g) {
        int mouseX = inputManager.getMouseX();
        int mouseY = inputManager.getMouseY();
        hoveredChoice = cardUI.findHoveredChoice(mouseX, mouseY, rewardOffer.size(), 0, 0, width, height);
        int highlight = hoveredChoice >= 0 ? hoveredChoice : selectedChoice;
        cardUI.drawRewardScreen(g, rewardOffer, 0, 0, width, height, highlight);
        g.setColor(MUTED);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        center(g, "ARROWS + ENTER ALSO WORK", width / 2, height - 48);
    }

    private void drawManagement(Graphics2D g) {
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, width, height);
        g.setColor(TEXT);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 21));
        center(g, "CARD INVENTORY", width / 2, 38);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        CardAPI.ShipProfile profile = api.getShipProfile();
        center(g, (profile == null ? "CURRENT SHIP" : profile.getName().toUpperCase())
                + "  |  LOADOUT " + api.getEquippedCount() + "/" + api.getLoadoutCapacity(), width / 2, 62);

        g.setColor(ACCENT);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
        g.drawString("EQUIPPED CARDS", 18, 91);
        loadoutBounds = cardUI.drawLoadout(g, api.getLoadoutSlots(), api, 18, 101, width - 36, 48);

        g.setColor(ACCENT);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
        g.drawString("COLLECTION  " + api.getCollectionCount() + " TYPES / "
                + api.getTotalCardCopies() + " COPIES", 18, 184);
        List<CardAPI.CardInfo> visible = visibleCollection();
        int hovered = findHoveredCollection(mouseX(), mouseY());
        collectionBounds = cardUI.drawCollection(g, visible, 18, 194, width - 36, 430, COLUMNS, hovered);

        drawButton(g, previousPageBounds = new Rectangle(165, 641, 78, 28), "< PREV", page > 0);
        drawButton(g, nextPageBounds = new Rectangle(297, 641, 78, 28), "NEXT >", page < maxPage());
        backBounds = new Rectangle(width - 98, 641, 80, 28);
        drawButton(g, backBounds, "BACK", true);

        if (selectedCardId != null) {
            CardAPI.CardInfo selected = api.getCard(selectedCardId);
            if (selected != null) {
                g.setColor(new Color(12, 16, 28, 230));
                g.fillRect(18, 630, 124, 45);
                g.setColor(ACCENT);
                g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
                g.drawString("SELECTED", 24, 644);
                g.drawString(selected.getName(), 24, 659);
            }
        }

        int hoverIndex = findHoveredCollection(mouseX(), mouseY());
        if (hoverIndex >= 0 && hoverIndex < visible.size()) {
            int tx = mouseX() + 12;
            int ty = mouseY() + 10;
            if (tx + 210 > width) tx = mouseX() - 222;
            if (ty + 150 > height - 35) ty = mouseY() - 160;
            tx = Math.max(5, tx);
            ty = Math.max(5, ty);
            cardUI.drawTooltip(g, visible.get(hoverIndex), tx, ty, 210, 150);
        }
        if (System.currentTimeMillis() < messageUntil) {
            g.setColor(TEXT);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
            center(g, message, width / 2, height - 10);
        } else {
            g.setColor(MUTED);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
            center(g, "CLICK A CARD, THEN A SLOT  |  CLICK AN EMPTY SELECTION SLOT TO REMOVE  |  ESC BACK",
                    width / 2, height - 10);
        }
    }

    private int findHoveredCollection(int x, int y) {
        for (int i = 0; i < collectionBounds.size(); i++)
            if (collectionBounds.get(i).contains(x, y)) return i;
        return -1;
    }

    private int mouseX() { return inputManager.getMouseX(); }
    private int mouseY() { return inputManager.getMouseY(); }

    private static void drawButton(Graphics2D g, Rectangle bounds, String label, boolean enabled) {
        g.setColor(enabled ? new Color(34, 43, 60) : new Color(22, 27, 38));
        g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        g.setColor(enabled ? new Color(95, 115, 143) : new Color(55, 62, 75));
        g.drawRect(bounds.x, bounds.y, bounds.width, bounds.height);
        g.setColor(enabled ? TEXT : MUTED.darker());
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 9));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label, bounds.x + (bounds.width - fm.stringWidth(label)) / 2,
                bounds.y + (bounds.height + fm.getAscent()) / 2 - 2);
    }

    private static void center(Graphics2D g, String text, int x, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x - fm.stringWidth(text) / 2, y);
    }
}
