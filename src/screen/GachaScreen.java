package screen;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import engine.Core;
import engine.DiamondManager;
import engine.DrawManager.SpriteType;
import engine.PurchaseManager;
import engine.soundEngine.MenuSounds;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import entity.Ship.ShipType;
import gear.GearAPI.Banner;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSlot;
import gear.GearAPI.PullFailure;
import gear.GearAPI.PullResult;
import gear.GearAPI.Pulled;
import gear.GearAPI.Rarity;
import gear.GearSystem;
import shop.ShapeSkin;

/**
 * Gacha screen (SCRUM-86): pick a banner, pull once or ten times, watch the meteor fall, see what came out.
 * The rates page lists every gear's odds. All numbers come from GearSystem; this screen only draws and reads input.
 */
public class GachaScreen extends Screen {

    /** What the screen is showing. */
    private enum View { BANNER, RATES, CUTSCENE, OBTAINED }

    private static final int MARGIN = 32;
    private static final int TAB_Y = 112;
    private static final int TAB_H = 30;
    private static final int BOX_Y = 152;
    private static final int BOX_H = 176;
    private static final int PIECE = 64;
    private static final int PIECE_GAP = 40;
    private static final int DESC_Y = 340;
    private static final int DESC_H = 72;
    private static final int RATES_Y = 424;
    private static final int RATES_H = 30;
    private static final int RATES_W = 120;
    private static final int PITY_Y = 484;
    private static final int PULL_Y = 498;
    private static final int PULL_H = 66;
    private static final int[] PULL_COUNTS = { 1, 10 };
    /** Number of cells in each banner row: tabs, featured pieces, rates and auto-sell, pull buttons. */
    private static final int[] ROW_LENGTH = { 2, 3, 3, 2 };
    /** Rarities with an auto-sell toggle, in the order of their buttons (SCRUM-87). */
    private static final Rarity[] AUTO_SELL = { Rarity.COMMON, Rarity.RARE };
    private static final int CHIP_W = 92;
    private static final int ROW_TABS = 0;
    private static final int ROW_PIECES = 1;
    private static final int ROW_RATES = 2;
    private static final int ROW_PULLS = 3;

    /** Cutscene timing in milliseconds: the meteor falls, the screen flashes, the rarity shows, then results. */
    private static final int CUT_FALL_MS = 1600;
    private static final int CUT_REVEAL_MS = 1750;
    private static final int CUT_END_MS = 2500;
    /** A Legendary cutscene runs longer, so its fanfare finishes, and can't be skipped. */
    private static final int CUT_END_LEGENDARY_MS = 3800;
    private static final int MESSAGE_MS = 1800;
    private static final Color WARNING = new Color(255, 120, 120);

    private static final int[] KEYS = { KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN,
        KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_SPACE, KeyEvent.VK_ENTER,
        KeyEvent.VK_ESCAPE, KeyEvent.VK_Q };

    private final GearSystem gear = GearSystem.getInstance();
    private final Starfield starfield;

    private View view = View.BANNER;
    private Banner banner = Banner.A;
    private int row = ROW_PULLS;
    private int col;
    private int piece;
    private int ratesScroll;
    private List<Pulled> results = new ArrayList<>();
    private int resultIndex;
    private Rarity best = Rarity.COMMON;
    private long cutStart;
    /** Music paused for the pull, resumed when the player goes back to the banner. */
    private Sound pausedBgm;
    /** Whether this pull's reveal sound has played. */
    private boolean revealPlayed;
    private String message = "";
    private Color messageColor = WARNING;
    private long messageUntil;
    private boolean[] keysWereDown;
    private boolean mouseWasDown;

    public GachaScreen(final int width, final int height, final int fps) {
        super(width, height, fps);
        this.returnCode = 1;
        this.starfield = new Starfield(width, height);
        Core.getAchievementManager().recordGearCollection(this.gear.getOwnedGearIds());
    }

    @Override
    public final int run() {
        super.run();
        return this.returnCode;
    }

    @Override
    protected final void update() {
        super.update();
        if (this.keysWereDown == null) {
            // Keys and clicks still held from the menu must not act here.
            this.keysWereDown = new boolean[KEYS.length];
            for (int i = 0; i < KEYS.length; i++)
                this.keysWereDown[i] = this.inputManager.isKeyDown(KEYS[i]);
            this.mouseWasDown = this.inputManager.isMousePressed();
        }
        this.starfield.update();
        if (this.inputDelay.checkFinished()) {
            handleKeys();
            handleMouse();
        }
        if (this.view == View.CUTSCENE && !this.revealPlayed && elapsed() >= CUT_FALL_MS)
            playReveal();
        if (this.view == View.CUTSCENE && elapsed() >= cutEnd())
            this.view = View.OBTAINED;
        draw();
    }

    // --- Input ---

    private boolean pressed(final int key) {
        for (int i = 0; i < KEYS.length; i++)
            if (KEYS[i] == key)
                return this.inputManager.isKeyDown(key) && !this.keysWereDown[i];
        return false;
    }

    private void handleKeys() {
        boolean left = pressed(KeyEvent.VK_LEFT) || pressed(KeyEvent.VK_A);
        boolean right = pressed(KeyEvent.VK_RIGHT) || pressed(KeyEvent.VK_D);
        boolean up = pressed(KeyEvent.VK_UP) || pressed(KeyEvent.VK_W);
        boolean down = pressed(KeyEvent.VK_DOWN) || pressed(KeyEvent.VK_S);
        boolean ok = pressed(KeyEvent.VK_SPACE) || pressed(KeyEvent.VK_ENTER);
        boolean back = pressed(KeyEvent.VK_ESCAPE);
        boolean quit = pressed(KeyEvent.VK_Q);

        switch (this.view) {
            case BANNER:
                if (back) leave();
                else if (up || down) moveRow(up ? -1 : 1);
                else if (left || right) moveCol(left ? -1 : 1);
                else if (ok) activate();
                break;
            case RATES:
                if (up || down) this.ratesScroll += up ? -3 : 3;
                else if (ok || back) this.view = View.BANNER;
                break;
            case CUTSCENE:
                if ((ok || back) && canSkip()) skipCutscene();
                break;
            default:
                if (left || right) moveResult(left ? -1 : 1);
                else if (up || down) moveResult(up ? -5 : 5);
                else if (ok || back || quit) backToBanner();
                break;
        }
        for (int i = 0; i < KEYS.length; i++)
            this.keysWereDown[i] = this.inputManager.isKeyDown(KEYS[i]);
    }

    private void handleMouse() {
        boolean down = this.inputManager.isMousePressed();
        boolean clicked = down && !this.mouseWasDown;
        this.mouseWasDown = down;
        if (!clicked)
            return;
        int x = this.inputManager.getMouseX();
        int y = this.inputManager.getMouseY();
        switch (this.view) {
            case BANNER:
                for (Banner b : Banner.values())
                    if (tabArea(b).contains(x, y)) select(ROW_TABS, b.ordinal());
                for (int i = 0; i < 3; i++)
                    if (pieceArea(i).contains(x, y)) select(ROW_PIECES, i);
                if (ratesArea().contains(x, y)) {
                    select(ROW_RATES, 0);
                    activate();
                }
                for (int i = 0; i < AUTO_SELL.length; i++)
                    if (autoSellArea(i).contains(x, y)) {
                        select(ROW_RATES, i + 1);
                        activate();
                    }
                for (int i = 0; i < PULL_COUNTS.length; i++)
                    if (pullArea(i).contains(x, y)) {
                        select(ROW_PULLS, i);
                        activate();
                    }
                break;
            case RATES:
                this.view = View.BANNER;
                break;
            case CUTSCENE:
                if (canSkip()) skipCutscene();
                break;
            default:
                for (int i = 0; i < this.results.size(); i++)
                    if (resultArea(i).contains(x, y)) {
                        this.resultIndex = i;
                        return;
                    }
                backToBanner();
                break;
        }
    }

    private void moveRow(final int step) {
        int next = Math.max(0, Math.min(ROW_LENGTH.length - 1, this.row + step));
        if (next == this.row)
            return;
        this.row = next;
        this.col = next == ROW_TABS ? this.banner.ordinal() : next == ROW_PIECES ? this.piece
            : Math.min(this.col, ROW_LENGTH[next] - 1);
        MenuSounds.playMove();
    }

    private void moveCol(final int step) {
        int next = Math.max(0, Math.min(ROW_LENGTH[this.row] - 1, this.col + step));
        if (next == this.col)
            return;
        select(this.row, next);
        MenuSounds.playMove();
    }

    private void select(final int newRow, final int newCol) {
        this.row = newRow;
        this.col = newCol;
        if (newRow == ROW_TABS) this.banner = Banner.values()[newCol];
        if (newRow == ROW_PIECES) this.piece = newCol;
    }

    private void moveResult(final int step) {
        int next = Math.max(0, Math.min(this.results.size() - 1, this.resultIndex + step));
        if (next != this.resultIndex) {
            this.resultIndex = next;
            MenuSounds.playMove();
        }
    }

    private void activate() {
        if (this.row == ROW_RATES && this.col == 0) {
            this.ratesScroll = 0;
            this.view = View.RATES;
        } else if (this.row == ROW_RATES) {
            Rarity rarity = AUTO_SELL[this.col - 1];
            boolean on = !this.gear.isAutoSell(rarity);
            this.gear.setAutoSell(rarity, on);
            showMessage(on ? "Spare " + GearArt.rarityName(rarity) + " copies now sell for "
                + this.gear.getSellPrice(rarity) : "Auto-sell " + GearArt.rarityName(rarity) + " off",
                on ? Color.GREEN : Color.GRAY);
        } else if (this.row == ROW_PULLS) {
            pull(PULL_COUNTS[this.col]);
        }
    }

    private void pull(final int count) {
        PullResult result = this.gear.pull(this.banner, count);
        if (!result.succeeded()) {
            showMessage(result.failure == PullFailure.NOT_ENOUGH_DIAMONDS
                ? "You need " + this.gear.getPullCost(count) + " diamonds" : "That pull isn't possible", WARNING);
            return;
        }
        this.results = result.items;
        List<engine.Achievement> newlyUnlocked = Core.getAchievementManager()
            .recordGearCollection(this.gear.getOwnedGearIds());
        if (!newlyUnlocked.isEmpty()) {
            String message = "Achievement unlocked: " + newlyUnlocked.get(0).getName();
            if (newlyUnlocked.size() > 1) message += " +" + (newlyUnlocked.size() - 1);
            showMessage(message, Color.GREEN);
            this.messageUntil = System.currentTimeMillis() + CUT_END_LEGENDARY_MS + MESSAGE_MS;
        }
        this.resultIndex = 0;
        this.best = Rarity.COMMON;
        for (Pulled p : this.results)
            if (p.gear.rarity.compareTo(this.best) > 0) this.best = p.gear.rarity;
        this.cutStart = System.currentTimeMillis();
        this.view = View.CUTSCENE;
        // Pause the music for the pull and play the charge-up (SCRUM-103).
        SoundManager sound = SoundManager.getInstance();
        if (this.pausedBgm == null)
            this.pausedBgm = sound.getCurrentBgm();
        sound.stopBgm();
        sound.playSfx(Sound.GACHA_PULL);
        this.revealPlayed = false;
        this.logger.info("Gacha: " + count + " pull(s) on banner " + this.banner + ", best " + this.best);
    }

    /** Ends the cutscene early (not for Legendary) and still plays the reveal sound. */
    private void skipCutscene() {
        if (!this.revealPlayed)
            playReveal();
        this.view = View.OBTAINED;
    }

    /** @return Whether the current cutscene may be skipped: a Legendary pull plays in full. */
    private boolean canSkip() {
        return this.best != Rarity.LEGENDARY;
    }

    /** @return When the current cutscene ends, in ms after it started. */
    private int cutEnd() {
        return this.best == Rarity.LEGENDARY ? CUT_END_LEGENDARY_MS : CUT_END_MS;
    }

    /** Plays the reveal sound for the best rarity of this pull. */
    private void playReveal() {
        this.revealPlayed = true;
        Sound reveal = this.best == Rarity.LEGENDARY ? Sound.GACHA_REVEAL_LEGENDARY
            : this.best == Rarity.EPIC ? Sound.GACHA_REVEAL_EPIC : Sound.GACHA_REVEAL;
        SoundManager.getInstance().playSfx(reveal);
    }

    /** Leaves the results and resumes the music paused for the pull. */
    private void backToBanner() {
        this.view = View.BANNER;
        resumeBgm();
    }

    private void resumeBgm() {
        if (this.pausedBgm != null) {
            SoundManager.getInstance().playBgm(this.pausedBgm);
            this.pausedBgm = null;
        }
    }

    private void leave() {
        resumeBgm();
        TitleScreen.selectNextTime(MenuItem.GACHA);
        this.returnCode = 1;
        this.isRunning = false;
    }

    private void showMessage(final String text, final Color color) {
        this.message = text;
        this.messageColor = color;
        this.messageUntil = System.currentTimeMillis() + MESSAGE_MS;
    }

    private long elapsed() {
        return System.currentTimeMillis() - this.cutStart;
    }

    // --- Layout ---

    private Rectangle tabArea(final Banner b) {
        int w = (this.width - MARGIN * 2 - 12) / 2;
        return new Rectangle(MARGIN + b.ordinal() * (w + 12), TAB_Y, w, TAB_H);
    }

    private Rectangle pieceArea(final int i) {
        int total = PIECE * 3 + PIECE_GAP * 2;
        return new Rectangle((this.width - total) / 2 + i * (PIECE + PIECE_GAP), BOX_Y + 72, PIECE, PIECE);
    }

    private Rectangle ratesArea() {
        return new Rectangle(MARGIN, RATES_Y, RATES_W, RATES_H);
    }

    private Rectangle autoSellArea(final int i) {
        int right = this.width - MARGIN - (AUTO_SELL.length - i) * CHIP_W - (AUTO_SELL.length - 1 - i) * 8;
        return new Rectangle(right, RATES_Y, CHIP_W, RATES_H);
    }

    private Rectangle pullArea(final int i) {
        int w = (this.width - MARGIN * 2 - 12) / 2;
        return new Rectangle(MARGIN + i * (w + 12), PULL_Y, w, PULL_H);
    }

    private Rectangle resultArea(final int i) {
        if (this.results.size() == 1)
            return new Rectangle((this.width - 120) / 2, 150, 120, 120);
        int size = 72;
        int gap = 16;
        int x0 = (this.width - (size * 5 + gap * 4)) / 2;
        return new Rectangle(x0 + (i % 5) * (size + gap), 140 + (i / 5) * (size + 40), size, size);
    }

    /** The Legendary piece of the banner's set for each slot, shown on the banner. */
    private GearInfo featuredPiece(final int index) {
        GearSlot slot = GearSlot.values()[index];
        for (GearInfo g : this.gear.getGearInSlot(slot))
            if (g.rarity == Rarity.LEGENDARY && g.set == this.banner.featuredSet())
                return g;
        throw new IllegalStateException("Set " + this.banner.featuredSet() + " has no Legendary " + slot);
    }

    // --- Drawing ---

    private void draw() {
        this.drawManager.initDrawing(this);
        this.drawManager.drawStarfield(this, this.starfield);
        switch (this.view) {
            case BANNER:
                drawBanner();
                break;
            case RATES:
                drawRates();
                break;
            case CUTSCENE:
                drawCutscene();
                break;
            default:
                drawObtained();
                break;
        }
        if (System.currentTimeMillis() < this.messageUntil)
            this.drawManager.drawCenteredSmallString(this, this.message, this.height - 96, this.messageColor);
        this.drawManager.completeDrawing(this);
    }

    private void drawBalance() {
        String diamonds = Integer.toString(DiamondManager.getInstance().getDiamonds());
        int textWidth = this.drawManager.getRegularStringWidth(diamonds);
        int right = this.width - MARGIN;
        this.drawManager.drawCurrencyIcon(right - textWidth - 18, 40, true, 12);
        this.drawManager.drawRegularString(diamonds, right - textWidth, 40, Color.WHITE);
    }

    private void drawCentered(final String text, final int centerX, final int baseline, final Color color) {
        this.drawManager.drawSmallString(text, centerX - this.drawManager.getSmallStringWidth(text) / 2, baseline,
            color);
    }

    private void drawBanner() {
        this.drawManager.drawScreenTitle(this, MenuItem.GACHA.getTitle());
        drawBalance();
        Color setColor = GearArt.set(this.banner.featuredSet());

        for (Banner b : Banner.values()) {
            Rectangle t = tabArea(b);
            boolean on = b == this.banner;
            Color c = GearArt.set(b.featuredSet());
            if (on)
                this.drawManager.fillBox(t.x, t.y, t.width, t.height, new Color(c.getRed(), c.getGreen(), c.getBlue(), 45));
            this.drawManager.drawBox(t.x, t.y, t.width, t.height, on ? c : GearArt.BORDER);
            if (this.row == ROW_TABS && this.col == b.ordinal())
                this.drawManager.drawBox(t.x - 3, t.y - 3, t.width + 6, t.height + 6, Color.WHITE);
            drawCentered(b.name() + " . " + this.gear.getSetName(b.featuredSet()), t.x + t.width / 2, t.y + 20,
                on ? Color.WHITE : Color.GRAY);
        }

        int boxW = this.width - MARGIN * 2;
        this.drawManager.drawBox(MARGIN, BOX_Y, boxW, BOX_H, setColor);
        drawCentered("FEATURED SET", this.width / 2, BOX_Y + 26, Color.GRAY);
        String setName = this.gear.getSetName(this.banner.featuredSet());
        this.drawManager.drawSizedString(setName, (this.width - this.drawManager.getSizedStringWidth(setName, 16f)) / 2,
            BOX_Y + 54, Color.WHITE, 16f);
        for (int i = 0; i < 3; i++) {
            Rectangle p = pieceArea(i);
            GearArt.drawTile(this.drawManager, featuredPiece(i), p.x, p.y, PIECE, true,
                this.row == ROW_PIECES && this.col == i);
            String slot = GearSlot.values()[i].name();
            this.drawManager.drawSizedString(slot, p.x + PIECE / 2 - this.drawManager.getSizedStringWidth(slot, 8f) / 2,
                p.y + PIECE + 18, i == this.piece ? GearArt.LEGENDARY : Color.GRAY, 8f);
        }

        GearInfo shown = featuredPiece(this.piece);
        this.drawManager.fillBox(MARGIN, DESC_Y, boxW, DESC_H, GearArt.PANEL);
        this.drawManager.drawBox(MARGIN, DESC_Y, boxW, DESC_H, GearArt.BORDER);
        this.drawManager.drawRegularString(shown.name, MARGIN + 12, DESC_Y + 24, GearArt.LEGENDARY);
        this.drawManager.drawSmallString(GearArt.describe(shown), MARGIN + 12, DESC_Y + 44, Color.WHITE);
        this.drawManager.drawSmallString("Epic copies count too. Bonuses not decided", MARGIN + 12, DESC_Y + 62,
            Color.GRAY);

        Rectangle r = ratesArea();
        this.drawManager.drawBox(r.x, r.y, r.width, r.height,
            this.row == ROW_RATES && this.col == 0 ? Color.WHITE : GearArt.BORDER);
        drawCentered("% RATES", r.x + r.width / 2, r.y + 20, Color.WHITE);
        Rectangle first = autoSellArea(0);
        String autoLabel = "AUTO-SELL";
        this.drawManager.drawSizedString(autoLabel, first.x - 10 - this.drawManager.getSizedStringWidth(autoLabel, 8f),
            first.y + 19, Color.GRAY, 8f);
        for (int i = 0; i < AUTO_SELL.length; i++) {
            Rectangle a = autoSellArea(i);
            boolean on = this.gear.isAutoSell(AUTO_SELL[i]);
            if (on)
                this.drawManager.fillBox(a.x, a.y, a.width, a.height, new Color(0, 255, 0, 40));
            this.drawManager.drawBox(a.x, a.y, a.width, a.height,
                this.row == ROW_RATES && this.col == i + 1 ? Color.WHITE : on ? Color.GREEN : GearArt.BORDER);
            drawCentered(AUTO_SELL[i].name(), a.x + a.width / 2, a.y + 20, on ? Color.GREEN : Color.GRAY);
        }

        int left = this.gear.getPityLimit() - this.gear.getPity(this.banner);
        drawCentered("Legendary guaranteed in " + left + (left == 1 ? " pull" : " pulls"), this.width / 2, PITY_Y,
            GearArt.LEGENDARY);

        int diamonds = DiamondManager.getInstance().getDiamonds();
        for (int i = 0; i < PULL_COUNTS.length; i++) {
            Rectangle p = pullArea(i);
            int cost = this.gear.getPullCost(PULL_COUNTS[i]);
            Color c = diamonds >= cost ? Color.GREEN : Color.GRAY;
            if (diamonds >= cost)
                this.drawManager.fillBox(p.x, p.y, p.width, p.height, new Color(0, 255, 0, 30));
            this.drawManager.drawBox(p.x, p.y, p.width, p.height,
                this.row == ROW_PULLS && this.col == i ? Color.WHITE : c);
            String label = "x" + PULL_COUNTS[i];
            this.drawManager.drawSizedString(label, p.x + p.width / 2 - this.drawManager.getSizedStringWidth(label, 18f) / 2,
                p.y + 30, c, 18f);
            String price = Integer.toString(cost);
            int priceW = this.drawManager.getSmallStringWidth(price) + 16;
            int px = p.x + p.width / 2 - priceW / 2;
            this.drawManager.drawCurrencyIcon(px, p.y + 54, true, 10);
            this.drawManager.drawSmallString(price, px + 16, p.y + 54, Color.WHITE);
        }
        this.drawManager.drawKeyHints(this, "left/right switch | up/down move | space choose | esc back");
    }

    private void drawRates() {
        this.drawManager.drawScreenTitle(this, MenuItem.GACHA.getTitle());
        drawBalance();
        drawCentered("RATES . BANNER " + this.banner.name() + " . " + this.gear.getSetName(this.banner.featuredSet()),
            this.width / 2, 118, Color.GRAY);

        List<String[]> lines = new ArrayList<>();
        List<Color> colors = new ArrayList<>();
        int limit = this.gear.getPityLimit();
        addLine(lines, colors, "One pull " + this.gear.getPullCost(1) + ", ten pulls " + this.gear.getPullCost(10), "",
            Color.GRAY);
        addLine(lines, colors, "Legendary guaranteed by pull " + limit, "you: " + this.gear.getPity(this.banner) + "/"
            + limit, Color.GRAY);
        addLine(lines, colors, "Odds are before the guarantee.", "", Color.GRAY);
        Rarity[] order = { Rarity.LEGENDARY, Rarity.EPIC, Rarity.RARE, Rarity.COMMON };
        for (Rarity rarity : order) {
            addLine(lines, colors, "", "", Color.GRAY);
            addLine(lines, colors, rarity.name(), percent(this.gear.getRate(rarity)), GearArt.rarity(rarity));
            for (GearInfo g : this.gear.getAllGear()) {
                double chance = this.gear.getChance(this.banner, g);
                if (g.rarity == rarity && chance > 0)
                    addLine(lines, colors, g.name, percent(chance), Color.WHITE);
            }
        }

        int top = 148;
        int lineHeight = this.drawManager.getSmallLineHeight() + 4;
        int visible = (this.height - 70 - top) / lineHeight;
        this.ratesScroll = Math.max(0, Math.min(this.ratesScroll, lines.size() - visible));
        for (int i = 0; i < visible && i + this.ratesScroll < lines.size(); i++) {
            String[] line = lines.get(i + this.ratesScroll);
            Color c = colors.get(i + this.ratesScroll);
            int y = top + i * lineHeight;
            this.drawManager.drawSmallString(line[0], MARGIN, y, c);
            this.drawManager.drawSmallString(line[1], this.width - MARGIN - this.drawManager.getSmallStringWidth(line[1]),
                y, c);
        }
        boolean more = this.ratesScroll + visible < lines.size();
        this.drawManager.drawKeyHints(this, (more ? "up/down scroll (more below)" : "up/down scroll") + " | esc back");
    }

    private static void addLine(final List<String[]> lines, final List<Color> colors, final String left,
                                final String right, final Color color) {
        lines.add(new String[] { left, right });
        colors.add(color);
    }

    private static String percent(final double fraction) {
        return String.format("%.2f%%", fraction * 100);
    }

    /** A meteor in the best rarity's colour falls onto the player's ship, then the screen flashes. */
    private void drawCutscene() {
        long t = elapsed();
        Color c = GearArt.rarity(this.best);

        ShipType type = Core.getSelectedShipType();
        PurchaseManager loadout = PurchaseManager.getInstance();
        ShapeSkin shape = loadout.getSelectedShape(type);
        SpriteType sprite = shape == null ? type.getIdleSprite() : shape.getSprite();
        int[] size = this.drawManager.getSpriteSize(sprite);
        int pixel = 4;
        int shipX = this.width / 2 - size[0] * pixel / 2;
        int shipY = this.height - 150;
        this.drawManager.drawSpriteScaled(sprite, shipX, shipY, pixel,
            loadout.getSelectedSkin().colorAt(System.currentTimeMillis()));

        double fall = Math.min(1, t / (double) CUT_FALL_MS);
        double eased = fall * fall;
        int startX = 50;
        int startY = 130;
        int endX = this.width / 2;
        int endY = shipY - 14;
        if (fall < 1) {
            for (int i = 10; i >= 1; i--) {
                double back = Math.max(0, eased - i * 0.035);
                int tx = (int) (startX + (endX - startX) * back);
                int ty = (int) (startY + (endY - startY) * back);
                int s = Math.max(2, 12 - i);
                int alpha = Math.max(20, 200 - i * 18);
                this.drawManager.fillBox(tx - s / 2, ty - s / 2, s, s, new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha));
            }
            int hx = (int) (startX + (endX - startX) * eased);
            int hy = (int) (startY + (endY - startY) * eased);
            this.drawManager.fillBox(hx - 9, hy - 9, 18, 18, c);
            this.drawManager.fillBox(hx - 5, hy - 5, 10, 10, Color.WHITE);
        }

        if (t >= CUT_FALL_MS) {
            double since = t - CUT_FALL_MS;
            int alpha = since < 150 ? (int) (since / 150 * 190) : (int) Math.max(50, 190 - (since - 150) / 3);
            this.drawManager.fillBox(0, 0, this.width, this.height,
                new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.min(190, alpha)));
        }
        if (t >= CUT_REVEAL_MS) {
            String name = this.best.name() + "!";
            this.drawManager.drawSizedString(name, (this.width - this.drawManager.getSizedStringWidth(name, 24f)) / 2,
                this.height / 2, Color.WHITE, 24f);
        }
        if (canSkip())
            this.drawManager.drawKeyHints(this, "space skip");
    }

    private void drawObtained() {
        this.drawManager.drawScreenTitle(this, "Obtained");
        drawBalance();
        for (int i = 0; i < this.results.size(); i++) {
            Pulled p = this.results.get(i);
            Rectangle a = resultArea(i);
            GearArt.drawTile(this.drawManager, p.gear, a.x, a.y, a.width, true, i == this.resultIndex);
            String tag = p.soldFor > 0 ? "SOLD" : p.isNew ? "NEW" : "";
            if (!tag.isEmpty())
                this.drawManager.drawSizedString(tag, a.x + a.width / 2 - this.drawManager.getSizedStringWidth(tag, 8f) / 2,
                    a.y + a.height + 16, p.soldFor > 0 ? Color.GRAY : Color.GREEN, 8f);
        }

        Pulled shown = this.results.get(this.resultIndex);
        int top = this.results.size() == 1 ? 300 : 348;
        int boxW = this.width - MARGIN * 2;
        this.drawManager.fillBox(MARGIN, top, boxW, 92, GearArt.PANEL);
        this.drawManager.drawBox(MARGIN, top, boxW, 92, GearArt.BORDER);
        this.drawManager.drawRegularString(shown.gear.name, MARGIN + 12, top + 26, GearArt.rarity(shown.gear.rarity));
        this.drawManager.drawSmallString(GearArt.describe(shown.gear), MARGIN + 12, top + 50, Color.WHITE);
        String status = shown.soldFor > 0 ? "Auto-sold for " + shown.soldFor + " diamonds."
            : shown.isNew ? "New! Your first copy." : "You now own " + this.gear.getOwnedCount(shown.gear) + ".";
        this.drawManager.drawSmallString(status, MARGIN + 12, top + 72, shown.isNew ? Color.GREEN : Color.GRAY);
        this.drawManager.drawKeyHints(this, "arrows look | space or esc back");
    }
}
