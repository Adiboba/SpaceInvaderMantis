package screen;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import cardsystem.CardAPI;
import cardsystem.CardUI;

/** Requires the player to choose one offered card after a reward level is cleared. */
public final class CardRewardScreen extends Screen {
    private static final long INPUT_INTERVAL = 150L;

    private final CardAPI api;
    private final CardAPI.RewardOffer offer;
    private final CardUI cardUI;
    private int selectedChoice;
    private long nextInputAt;
    private boolean mouseWasDown;
    private boolean confirmKeyWasDown;
    private String notice = "";

    public CardRewardScreen(final int width, final int height, final int fps,
            final CardAPI api, final CardAPI.RewardOffer offer) {
        super(width, height, fps);
        if (api == null || offer == null || offer.size() == 0)
            throw new IllegalArgumentException("A Card API and non-empty reward offer are required");
        this.api = api;
        this.offer = offer;
        this.cardUI = new CardUI();
        this.cardUI.loadAssets();
    }

    @Override
    public void initialize() {
        selectedChoice = 0;
        nextInputAt = 0L;
        mouseWasDown = inputManager.isLeftMousePressed();
        confirmKeyWasDown = inputManager.isKeyDown(KeyEvent.VK_ENTER)
                || inputManager.isKeyDown(KeyEvent.VK_SPACE);
        notice = "";
    }

    @Override
    protected void update() {
        if (!api.isRunning() || api.getPendingReward() == null) {
            isRunning = false;
            return;
        }

        int hoveredChoice = cardUI.findHoveredChoice(inputManager.getMouseX(),
                inputManager.getMouseY(), offer.size(), 0, 0, width, height);
        draw(hoveredChoice >= 0 ? hoveredChoice : selectedChoice);

        boolean mouseDown = inputManager.isLeftMousePressed();
        if (mouseDown && !mouseWasDown && hoveredChoice >= 0) {
            selectChoice(hoveredChoice);
        }
        mouseWasDown = mouseDown;

        boolean confirmDown = inputManager.isKeyDown(KeyEvent.VK_ENTER)
                || inputManager.isKeyDown(KeyEvent.VK_SPACE);
        if (confirmDown && !confirmKeyWasDown) {
            selectChoice(selectedChoice);
        }
        confirmKeyWasDown = confirmDown;

        long now = System.currentTimeMillis();
        if (now < nextInputAt)
            return;
        if (inputManager.isKeyDown(KeyEvent.VK_LEFT)
                || inputManager.isKeyDown(KeyEvent.VK_A)) {
            selectedChoice = (selectedChoice + offer.size() - 1) % offer.size();
            nextInputAt = now + INPUT_INTERVAL;
        } else if (inputManager.isKeyDown(KeyEvent.VK_RIGHT)
                || inputManager.isKeyDown(KeyEvent.VK_D)) {
            selectedChoice = (selectedChoice + 1) % offer.size();
            nextInputAt = now + INPUT_INTERVAL;
        }
    }

    private void selectChoice(int choiceIndex) {
        if (api.chooseReward(choiceIndex)) {
            notice = "CARD ADDED TO YOUR COLLECTION";
            isRunning = false;
        } else {
            notice = "COULD NOT SELECT THIS CARD - TRY AGAIN";
        }
    }

    private void draw(int highlightedChoice) {
        drawManager.initDrawing(this);
        Graphics2D graphics = drawManager.getBackBufferGraphics2D();
        cardUI.drawRewardScreen(graphics, offer, 0, 0, width, height,
                highlightedChoice);
        graphics.setColor(new Color(130, 220, 160));
        graphics.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
        centerText(graphics, "LEFT / RIGHT TO SELECT  -  ENTER TO CONFIRM",
                width / 2, height - 42);
        graphics.setColor(new Color(164, 174, 190));
        graphics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        centerText(graphics, notice, width / 2, height - 65);
        drawManager.completeDrawing(this);
    }

    private static void centerText(Graphics2D graphics, String text,
            int centerX, int baseline) {
        graphics.drawString(text, centerX
                - graphics.getFontMetrics().stringWidth(text) / 2, baseline);
    }
}
