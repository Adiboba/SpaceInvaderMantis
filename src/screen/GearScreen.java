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
import entity.Ship.ShipType;
import gear.GearAPI.EquipFailure;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSet;
import gear.GearAPI.GearSlot;
import gear.GearAPI.Rarity;
import gear.GearAPI.SellFailure;
import gear.GearSystem;
import shop.ShapeSkin;
import shop.ShopCatalog;

/**
 * Gear page, opened from Customize (SCRUM-83): each ship's three slots around the ship, and a 4 x 4 grid of
 * every gear for the chosen slot. Owned gear can be equipped; one copy fits one ship at a time.
 * Spare copies can be sold for diamonds (SCRUM-87).
 * Gear has no stats yet, so there is no stats panel until the team agrees them (SCRUM-81).
 */
public class GearScreen extends Screen {

    /** Where the cursor is. */
    private enum Zone { SHIP, SLOTS, GRID }

    private static final int MARGIN = 32;
    private static final int SHIP_NAME_Y = 124;
    private static final int BAY_Y = 136;
    private static final int SLOT = 56;
    private static final int SET_Y = 300;
    private static final int GRID_LABEL_Y = 328;
    private static final int GRID_Y = 340;
    private static final int TILE = 50;
    private static final int TILE_GAP = 8;
    private static final int COLUMNS = 4;
    private static final int DETAIL_X = 272;
    private static final int BUTTON_Y = 530;
    private static final int BUTTON_H = 30;
    private static final int MESSAGE_MS = 1800;
    /** Time to press sell a second time on an Epic or Legendary. */
    private static final int CONFIRM_MS = 2500;
    private static final Color SLOT_ON = new Color(255, 159, 67);
    private static final Color SELL = new Color(255, 200, 0);
    private static final Color WARNING = new Color(255, 120, 120);
    /** Slot order for left and right: wing on the left, engine on top, thrusters on the right. */
    private static final GearSlot[] SLOT_ORDER = { GearSlot.WING, GearSlot.ENGINE, GearSlot.THRUSTERS };

    private static final int[] KEYS = { KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN,
        KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_SPACE, KeyEvent.VK_ENTER,
        KeyEvent.VK_ESCAPE, KeyEvent.VK_X };

    private final GearSystem gear = GearSystem.getInstance();
    private final ShipType[] ships = ShipType.values();
    private int shipIndex;
    private Zone zone = Zone.SLOTS;
    private GearSlot slot = GearSlot.WING;
    private int gridIndex;
    private String message = "";
    private Color messageColor = Color.GREEN;
    private long messageUntil;
    /** Gear waiting for a second sell press, and until when. */
    private GearInfo sellArmed;
    private long sellArmedUntil;
    private boolean[] keysWereDown;
    private boolean mouseWasDown;

    public GearScreen(final int width, final int height, final int fps) {
        super(width, height, fps);
        this.returnCode = 7;
        this.shipIndex = Core.getSelectedShipType().ordinal();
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
            // Keys and clicks still held from Customize must not act here.
            this.keysWereDown = new boolean[KEYS.length];
            for (int i = 0; i < KEYS.length; i++)
                this.keysWereDown[i] = this.inputManager.isKeyDown(KEYS[i]);
            this.mouseWasDown = this.inputManager.isMousePressed();
        }
        if (this.inputDelay.checkFinished()) {
            handleKeys();
            handleMouse();
        }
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

        switch (this.zone) {
            case SHIP:
                if (left || right) changeShip(left ? -1 : 1);
                else if (down || ok) moveZone(Zone.SLOTS);
                else if (back) leave();
                break;
            case SLOTS:
                if (left || right) changeSlot(left ? -1 : 1);
                else if (up) moveZone(Zone.SHIP);
                else if (down || ok) moveZone(Zone.GRID);
                else if (back) leave();
                break;
            default:
                if (left && this.gridIndex % COLUMNS > 0) moveGrid(-1);
                else if (right && this.gridIndex % COLUMNS < COLUMNS - 1) moveGrid(1);
                else if (up) {
                    if (this.gridIndex < COLUMNS) moveZone(Zone.SLOTS);
                    else moveGrid(-COLUMNS);
                } else if (down && this.gridIndex + COLUMNS < grid().size()) moveGrid(COLUMNS);
                else if (ok) toggleEquip();
                else if (pressed(KeyEvent.VK_X)) sellSelected();
                else if (back) moveZone(Zone.SLOTS);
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
        if (shipArrow(-1).contains(x, y)) changeShip(-1);
        else if (shipArrow(1).contains(x, y)) changeShip(1);
        for (GearSlot s : GearSlot.values())
            if (slotArea(s).contains(x, y)) {
                this.slot = s;
                this.gridIndex = 0;
                this.zone = Zone.GRID;
                return;
            }
        List<GearInfo> grid = grid();
        for (int i = 0; i < grid.size(); i++)
            if (tileArea(i).contains(x, y)) {
                if (this.zone == Zone.GRID && this.gridIndex == i) toggleEquip();
                this.zone = Zone.GRID;
                this.gridIndex = i;
                return;
            }
        if (this.zone == Zone.GRID && equipButton().contains(x, y)) toggleEquip();
        else if (this.zone == Zone.GRID && sellButton().contains(x, y)) sellSelected();
    }

    private void moveZone(final Zone next) {
        this.zone = next;
        MenuSounds.playMove();
    }

    private void changeShip(final int step) {
        this.shipIndex = Math.floorMod(this.shipIndex + step, this.ships.length);
        this.zone = Zone.SHIP;
        MenuSounds.playMove();
    }

    private void changeSlot(final int step) {
        int i = 0;
        while (SLOT_ORDER[i] != this.slot) i++;
        this.slot = SLOT_ORDER[Math.floorMod(i + step, SLOT_ORDER.length)];
        this.gridIndex = 0;
        MenuSounds.playMove();
    }

    private void moveGrid(final int step) {
        this.gridIndex += step;
        MenuSounds.playMove();
    }

    /** Equips the chosen gear on this ship, or takes it off if it is already there. */
    private void toggleEquip() {
        GearInfo g = selected();
        ShipType ship = ship();
        if (g == this.gear.getEquipped(ship, g.slot)) {
            this.gear.unequip(ship, g.slot);
            showMessage("Removed from " + ShopCatalog.shipName(ship), Color.GRAY);
            return;
        }
        if (!PurchaseManager.getInstance().isShipUnlocked(ship)) {
            showMessage("Unlock this ship in the Shop first", WARNING);
            return;
        }
        EquipFailure failure = this.gear.equip(ship, g);
        if (failure == EquipFailure.NOT_OWNED)
            showMessage("You don't own this yet. Pull it in Gacha", WARNING);
        else if (failure == EquipFailure.ALL_COPIES_IN_USE)
            showMessage("Every copy is in use, on " + shipNames(this.gear.getShipsUsing(g)), WARNING);
        else
            showMessage("Equipped on " + ShopCatalog.shipName(ship), Color.GREEN);
    }

    /** Sells one copy of the chosen gear that is not on any ship. Epic and Legendary need a second press. */
    private void sellSelected() {
        GearInfo g = selected();
        boolean precious = g.rarity.compareTo(Rarity.EPIC) >= 0;
        boolean armed = g == this.sellArmed && System.currentTimeMillis() < this.sellArmedUntil;
        if (precious && !armed && this.gear.getFreeCount(g) > 0) {
            this.sellArmed = g;
            this.sellArmedUntil = System.currentTimeMillis() + CONFIRM_MS;
            showMessage("Sell this " + GearArt.rarityName(g.rarity) + "? Press sell again", SELL);
            return;
        }
        this.sellArmed = null;
        SellFailure failure = this.gear.sell(g);
        if (failure == SellFailure.NOT_OWNED)
            showMessage("Nothing to sell", WARNING);
        else if (failure == SellFailure.ALL_COPIES_IN_USE)
            showMessage("Copies on a ship can't be sold", WARNING);
        else
            showMessage("Sold 1 for " + this.gear.getSellPrice(g.rarity) + " diamonds", SELL);
    }

    private void leave() {
        ShipSelectScreen.openAtGearNextTime();
        this.returnCode = 7;
        this.isRunning = false;
    }

    private void showMessage(final String text, final Color color) {
        this.message = text;
        this.messageColor = color;
        this.messageUntil = System.currentTimeMillis() + MESSAGE_MS;
    }

    private ShipType ship() {
        return this.ships[this.shipIndex];
    }

    private List<GearInfo> grid() {
        return this.gear.getGearInSlot(this.slot);
    }

    private GearInfo selected() {
        List<GearInfo> grid = grid();
        this.gridIndex = Math.max(0, Math.min(this.gridIndex, grid.size() - 1));
        return grid.get(this.gridIndex);
    }

    private static String shipNames(final List<ShipType> ships) {
        List<String> names = new ArrayList<>();
        for (ShipType s : ships) names.add(ShopCatalog.shipName(s));
        return String.join(", ", names);
    }

    // --- Layout ---

    /** Ship name as shown, with LOCKED for ships not bought yet. */
    private String shipLabel() {
        boolean unlocked = PurchaseManager.getInstance().isShipUnlocked(ship());
        return ShopCatalog.shipName(ship()).toUpperCase() + (unlocked ? "" : " (LOCKED)");
    }

    /** The < or > beside the ship name; they move out as the name gets longer. */
    private Rectangle shipArrow(final int side) {
        int half = this.drawManager.getRegularStringWidth(shipLabel()) / 2;
        return new Rectangle(side < 0 ? this.width / 2 - half - 40 : this.width / 2 + half + 10, SHIP_NAME_Y - 22, 30, 30);
    }

    private Rectangle slotArea(final GearSlot s) {
        int cx = this.width / 2 - SLOT / 2;
        switch (s) {
            case ENGINE: return new Rectangle(cx, BAY_Y + 4, SLOT, SLOT);
            case WING: return new Rectangle(cx - 130, BAY_Y + 62, SLOT, SLOT);
            default: return new Rectangle(cx + 130, BAY_Y + 62, SLOT, SLOT);
        }
    }

    private Rectangle tileArea(final int i) {
        return new Rectangle(MARGIN + (i % COLUMNS) * (TILE + TILE_GAP), GRID_Y + (i / COLUMNS) * (TILE + TILE_GAP),
            TILE, TILE);
    }

    private Rectangle equipButton() {
        return new Rectangle(DETAIL_X, BUTTON_Y, 110, BUTTON_H);
    }

    private Rectangle sellButton() {
        return new Rectangle(DETAIL_X + 122, BUTTON_Y, 114, BUTTON_H);
    }

    // --- Drawing ---

    private void draw() {
        this.drawManager.initDrawing(this);
        this.drawManager.drawScreenTitle(this, "Gear");
        drawBalance();
        drawShipPicker();
        drawBay();
        drawSets();
        drawGrid();
        drawDetail();
        if (System.currentTimeMillis() < this.messageUntil)
            this.drawManager.drawCenteredSmallString(this, this.message, this.height - 96, this.messageColor);
        this.drawManager.drawKeyHints(this, this.zone == Zone.SHIP ? "left/right ship | down slots | esc back"
            : this.zone == Zone.SLOTS ? "left/right slot | space open | up ship | esc back"
            : "arrows pick | space equip | x sell | esc slots");
        this.drawManager.completeDrawing(this);
    }

    private void drawBalance() {
        String diamonds = Integer.toString(DiamondManager.getInstance().getDiamonds());
        int textWidth = this.drawManager.getRegularStringWidth(diamonds);
        int right = this.width - MARGIN;
        this.drawManager.drawCurrencyIcon(right - textWidth - 18, 40, true, 12);
        this.drawManager.drawRegularString(diamonds, right - textWidth, 40, Color.WHITE);
    }

    private void drawShipPicker() {
        boolean unlocked = PurchaseManager.getInstance().isShipUnlocked(ship());
        String name = shipLabel();
        Color c = this.zone == Zone.SHIP ? Color.GREEN : unlocked ? Color.WHITE : Color.GRAY;
        this.drawManager.drawRegularString(name, this.width / 2 - this.drawManager.getRegularStringWidth(name) / 2,
            SHIP_NAME_Y, c);
        this.drawManager.drawRegularString("<", shipArrow(-1).x + 8, SHIP_NAME_Y, c);
        this.drawManager.drawRegularString(">", shipArrow(1).x + 8, SHIP_NAME_Y, c);
    }

    private void drawBay() {
        PurchaseManager loadout = PurchaseManager.getInstance();
        ShapeSkin shape = loadout.getSelectedShape(ship());
        SpriteType sprite = shape == null ? ship().getIdleSprite() : shape.getSprite();
        int[] size = this.drawManager.getSpriteSize(sprite);
        int pixel = 5;
        Color shipColor = loadout.isShipUnlocked(ship())
            ? loadout.getSelectedSkin().colorAt(System.currentTimeMillis()) : Color.DARK_GRAY;
        this.drawManager.drawSpriteScaled(sprite, this.width / 2 - size[0] * pixel / 2, BAY_Y + 76, pixel, shipColor);

        for (GearSlot s : GearSlot.values()) {
            Rectangle a = slotArea(s);
            boolean chosen = s == this.slot;
            GearInfo on = this.gear.getEquipped(ship(), s);
            if (on != null) GearArt.drawTile(this.drawManager, on, a.x + 3, a.y + 3, a.width - 6, true, false);
            else this.drawManager.drawRegularString("+", a.x + a.width / 2 - 5, a.y + a.height / 2 + 6, GearArt.DIM);
            this.drawManager.drawBox(a.x, a.y, a.width, a.height, chosen ? SLOT_ON : GearArt.BORDER);
            if (this.zone == Zone.SLOTS && chosen)
                this.drawManager.drawBox(a.x - 3, a.y - 3, a.width + 6, a.height + 6, Color.WHITE);
            String label = s.name();
            this.drawManager.drawSizedString(label, a.x + a.width / 2 - this.drawManager.getSizedStringWidth(label, 8f) / 2,
                a.y + a.height + 14, chosen ? SLOT_ON : Color.GRAY, 8f);
        }
    }

    private void drawSets() {
        StringBuilder text = new StringBuilder();
        for (GearSet set : GearSet.values()) {
            if (text.length() > 0) text.append("    ");
            text.append("SET ").append(set.name()).append(" ").append(this.gear.getSetCount(ship(), set)).append("/3");
        }
        this.drawManager.drawCenteredSmallString(this, text.toString(), SET_Y, Color.GRAY);
    }

    private void drawGrid() {
        List<GearInfo> grid = grid();
        int owned = 0;
        for (GearInfo g : grid)
            if (this.gear.getOwnedCount(g) > 0) owned++;
        this.drawManager.drawSmallString(this.slot.name() + "S", MARGIN, GRID_LABEL_Y, SLOT_ON);
        String count = owned + "/" + grid.size() + " owned";
        this.drawManager.drawSmallString(count, MARGIN + COLUMNS * (TILE + TILE_GAP) - TILE_GAP
            - this.drawManager.getSmallStringWidth(count), GRID_LABEL_Y, Color.GRAY);

        for (int i = 0; i < grid.size(); i++) {
            GearInfo g = grid.get(i);
            Rectangle a = tileArea(i);
            int copies = this.gear.getOwnedCount(g);
            GearArt.drawTile(this.drawManager, g, a.x, a.y, TILE, copies > 0, this.zone == Zone.GRID && i == this.gridIndex);
            if (copies > 1)
                this.drawManager.drawSizedString("x" + copies, a.x + TILE - 18, a.y + TILE - 5, Color.WHITE, 8f);
            if (g == this.gear.getEquipped(ship(), g.slot))
                this.drawManager.fillBox(a.x + TILE - 9, a.y + 4, 5, 5, Color.GREEN);
        }
    }

    private void drawDetail() {
        GearInfo g = selected();
        int copies = this.gear.getOwnedCount(g);
        int panelW = this.width - MARGIN - DETAIL_X;
        int y = GRID_Y + 14;
        for (String line : wrap(g.name, panelW, true)) {
            this.drawManager.drawRegularString(line, DETAIL_X, y, copies > 0 ? GearArt.rarity(g.rarity) : Color.GRAY);
            y += 20;
        }
        y += 4;
        for (String line : wrap(GearArt.describe(g), panelW, false)) {
            this.drawManager.drawSmallString(line, DETAIL_X, y, Color.WHITE);
            y += 16;
        }
        y += 6;
        String own = copies == 0 ? "Not owned yet" : "Own " + copies + " . free " + this.gear.getFreeCount(g);
        this.drawManager.drawSmallString(own, DETAIL_X, y, Color.GRAY);
        y += 16;
        List<ShipType> using = this.gear.getShipsUsing(g);
        if (!using.isEmpty())
            for (String line : wrap("On " + shipNames(using), panelW, false)) {
                this.drawManager.drawSmallString(line, DETAIL_X, y, Color.GRAY);
                y += 16;
            }

        if (copies > 0) {
            Rectangle b = equipButton();
            boolean here = g == this.gear.getEquipped(ship(), g.slot);
            this.drawManager.drawBox(b.x, b.y, b.width, b.height, Color.GREEN);
            String label = here ? "REMOVE" : "EQUIP";
            this.drawManager.drawSmallString(label, b.x + b.width / 2 - this.drawManager.getSmallStringWidth(label) / 2,
                b.y + 20, Color.GREEN);
            Rectangle s = sellButton();
            Color c = this.gear.getFreeCount(g) > 0 ? SELL : Color.GRAY;
            this.drawManager.drawBox(s.x, s.y, s.width, s.height, c);
            String sell = "SELL +" + this.gear.getSellPrice(g.rarity);
            this.drawManager.drawSmallString(sell, s.x + s.width / 2 - this.drawManager.getSmallStringWidth(sell) / 2,
                s.y + 20, c);
        }
    }

    /** Splits text into lines that fit width, in the regular or the small font. */
    private List<String> wrap(final String text, final int width, final boolean regular) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            int w = regular ? this.drawManager.getRegularStringWidth(next) : this.drawManager.getSmallStringWidth(next);
            if (w > width && !line.isEmpty()) {
                lines.add(line);
                line = word;
            } else {
                line = next;
            }
        }
        if (!line.isEmpty()) lines.add(line);
        return lines;
    }
}
