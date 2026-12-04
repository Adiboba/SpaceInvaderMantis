package screen;

import java.awt.Color;

import engine.DrawManager;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSet;
import gear.GearAPI.GearSlot;
import gear.GearAPI.GearStat;
import gear.GearAPI.Rarity;

/**
 * Shared look of gear on the Gacha and Gear screens: rarity colours, set colours and the
 * placeholder slot icons. The icons are drawn from the small maps below until the
 * visuals team makes real sprites.
 */
final class GearArt {
    static final Color COMMON = new Color(163, 169, 179);
    static final Color RARE = new Color(74, 168, 255);
    static final Color EPIC = new Color(194, 123, 255);
    static final Color LEGENDARY = new Color(255, 203, 61);
    static final Color SET_A = new Color(111, 195, 255);
    static final Color SET_B = new Color(255, 77, 94);
    static final Color PANEL = new Color(12, 14, 23);
    static final Color BORDER = new Color(70, 70, 70);
    static final Color DIM = new Color(45, 50, 66);

    private static final String[] WING = {
        "...##...",
        "...##...",
        "..####..",
        ".######.",
        "########",
        "###..###",
        "##....##",
        "#......#" };
    private static final String[] ENGINE = {
        "..####..",
        ".#....#.",
        "#..##..#",
        "#.####.#",
        "#.####.#",
        "#..##..#",
        ".#....#.",
        "..####.." };
    private static final String[] THRUSTERS = {
        ".######.",
        ".######.",
        "..####..",
        "..####..",
        "...##...",
        "..#..#..",
        ".#.##.#.",
        "...##..." };

    private GearArt() { }

    static Color rarity(Rarity rarity) {
        switch (rarity) {
            case LEGENDARY: return LEGENDARY;
            case EPIC: return EPIC;
            case RARE: return RARE;
            default: return COMMON;
        }
    }

    static Color set(GearSet set) { return set == GearSet.A ? SET_A : SET_B; }

    /** "Legendary", "Epic" ... */
    static String rarityName(Rarity rarity) {
        String n = rarity.name();
        return n.charAt(0) + n.substring(1).toLowerCase();
    }

    /** "Wing", "Engine", "Thrusters". */
    static String slotName(GearSlot slot) {
        String n = slot.name();
        return n.charAt(0) + n.substring(1).toLowerCase();
    }

    /** One line about a gear: "Legendary Wing . Set A piece". */
    static String describe(GearInfo gear) {
        String stat = gear.statBonus <= 0.0 ? "" : " . " + statName(gear.stat)
            + " +" + Math.round(gear.statBonus * 100) + "%";
        return rarityName(gear.rarity) + " " + slotName(gear.slot) + stat
            + (gear.set == null ? "" : " . Set " + gear.set.name() + " piece");
    }

    private static String statName(GearStat stat) {
        switch (stat) {
            case BULLET_SIZE: return "Bullet Size";
            case FIRE_RATE: return "Fire Rate";
            case BULLET_SPEED: return "Bullet Speed";
            default: return "Movement Speed";
        }
    }

    /** The slot icon, 8 x 8 cells of pixel size each, with its top-left at x, y. */
    static void drawIcon(DrawManager draw, GearSlot slot, int x, int y, int pixel, Color color) {
        String[] map = slot == GearSlot.WING ? WING : slot == GearSlot.ENGINE ? ENGINE : THRUSTERS;
        for (int row = 0; row < map.length; row++)
            for (int col = 0; col < map[row].length(); col++)
                if (map[row].charAt(col) == '#')
                    draw.fillBox(x + col * pixel, y + row * pixel, pixel, pixel, color);
    }

    /**
     * A square gear tile: dark panel, rarity border, icon in the middle and, for set pieces, the set letter
     * in the corner. Gear not owned yet is drawn dark.
     */
    static void drawTile(DrawManager draw, GearInfo gear, int x, int y, int size, boolean owned, boolean selected) {
        Color color = owned ? rarity(gear.rarity) : DIM;
        draw.fillBox(x, y, size, size, PANEL);
        draw.drawBox(x, y, size, size, color);
        if (selected) draw.drawBox(x - 3, y - 3, size + 6, size + 6, Color.WHITE);
        int pixel = Math.max(2, size / 14);
        int icon = pixel * 8;
        drawIcon(draw, gear.slot, x + (size - icon) / 2, y + (size - icon) / 2, pixel, color);
        if (gear.set != null)
            draw.drawSizedString(gear.set.name(), x + 4, y + 12, owned ? set(gear.set) : DIM, 8f);
    }
}
