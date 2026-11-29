package gear;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import entity.Ship.ShipType;
import gear.GearAPI.Banner;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSlot;
import gear.GearAPI.Rarity;

/**
 * Reads and writes the gear save file (SCRUM-82). It sits next to the coins, diamonds and player profile files.
 *
 * Format, one "key=value" per line, in any order:
 *   own.set_a_wing_legendary=2     copies owned, by gear id (never by name)
 *   pity.A=13                       pulls on banner A since its last Legendary
 *   equip.FAST_MOVE.WING=wing_1_rare   the gear in a ship's slot (SCRUM-83)
 *   autosell.COMMON=true            pulled copies of this rarity are sold if one is owned (SCRUM-87)
 * Lines this version doesn't know are skipped, so later stories can add their own keys
 * without breaking older saves.
 * Never throws: a missing or broken file just means starting empty, and a failed save is logged.
 */
final class GearSave {
    static final String FILE_NAME = "gear-save";
    private static final Logger LOGGER = Logger.getLogger(GearSave.class.getName());

    private GearSave() { }

    /** The save file next to the running game, where the other save files are. */
    static File defaultFile() {
        try {
            String codePath = GearSave.class.getProtectionDomain().getCodeSource().getLocation().getPath();
            codePath = URLDecoder.decode(codePath, "UTF-8");
            return new File(new File(codePath).getParent(), FILE_NAME);
        } catch (IOException | SecurityException e) {
            LOGGER.warning("Couldn't find the save folder, using the current folder: " + e.getMessage());
            return new File(FILE_NAME);
        }
    }

    /** Fills inventory from file. Unknown gear ids, unknown keys and bad lines are skipped. */
    static void load(File file, GearInventory inventory, int pityLimit) {
        inventory.clear();
        if (!file.exists()) {
            LOGGER.info("No gear saved yet, starting empty.");
            return;
        }
        int skipped = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!readLine(line.trim(), inventory, pityLimit)) skipped++;
            }
        } catch (IOException e) {
            LOGGER.warning("Couldn't read the gear save, starting empty: " + e.getMessage());
            inventory.clear();
            return;
        }
        if (skipped > 0) LOGGER.warning("Skipped " + skipped + " unreadable line(s) in the gear save.");
        dropExtraEquipped(inventory);
    }

    /** A save that equips more copies than are owned keeps the first ones (in ship and slot order). */
    private static void dropExtraEquipped(GearInventory inventory) {
        Map<String, Integer> placed = new HashMap<>();
        for (ShipType ship : ShipType.values())
            for (GearSlot slot : GearSlot.values()) {
                String id = inventory.equipped(ship, slot);
                if (id == null) continue;
                int n = placed.merge(id, 1, Integer::sum);
                if (n > inventory.count(id)) {
                    inventory.setEquipped(ship, slot, null);
                    LOGGER.warning("The gear save equips more " + id + " than are owned; emptied " + ship + " " + slot + ".");
                }
            }
    }

    /** Writes inventory to file, through a temporary file so a crash can't leave a half-written save. */
    static void save(File file, GearInventory inventory) {
        File temp = new File(file.getPath() + ".tmp");
        try {
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(temp), StandardCharsets.UTF_8))) {
                for (String line : lines(inventory)) {
                    writer.write(line);
                    writer.newLine();
                }
            }
            try {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.warning("Couldn't save gear: " + e.getMessage());
        }
    }

    /** The file's lines, sorted so the file is easy to read and to compare. */
    private static List<String> lines(GearInventory inventory) {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> e : inventory.owned().entrySet())
            lines.add("own." + e.getKey() + "=" + e.getValue());
        Collections.sort(lines);
        for (Banner banner : Banner.values())
            lines.add("pity." + banner.name() + "=" + inventory.pity(banner));
        for (ShipType ship : ShipType.values())
            for (GearSlot slot : GearSlot.values()) {
                String id = inventory.equipped(ship, slot);
                if (id != null) lines.add("equip." + ship.name() + "." + slot.name() + "=" + id);
            }
        for (Rarity rarity : GearSystem.AUTO_SELLABLE)
            lines.add("autosell." + rarity.name() + "=" + inventory.autoSells(rarity));
        return lines;
    }

    /** @return false when the line was skipped as unreadable. Blank lines, comments and unknown keys are fine. */
    private static boolean readLine(String line, GearInventory inventory, int pityLimit) {
        if (line.isEmpty() || line.startsWith("#")) return true;
        int eq = line.indexOf('=');
        if (eq <= 0) return false;
        String key = line.substring(0, eq).trim();
        String value = line.substring(eq + 1).trim();
        try {
            if (key.startsWith("own.")) {
                String id = key.substring(4);
                if (GearCatalog.byId(id) == null) return true; // gear removed from the game: drop it quietly
                int count = Integer.parseInt(value);
                if (count < 0) return false;
                inventory.setCount(id, count);
                return true;
            }
            if (key.startsWith("pity.")) {
                Banner banner = Banner.valueOf(key.substring(5));
                int pulls = Integer.parseInt(value);
                if (pulls < 0) return false;
                inventory.setPity(banner, Math.min(pulls, pityLimit - 1));
                return true;
            }
            if (key.startsWith("equip.")) {
                String[] parts = key.substring(6).split("\\.");
                if (parts.length != 2) return false;
                ShipType ship = ShipType.valueOf(parts[0]);
                GearSlot slot = GearSlot.valueOf(parts[1]);
                GearInfo gear = GearCatalog.byId(value);
                if (gear == null) return true; // gear removed from the game: the slot is just empty
                if (gear.slot != slot) return false;
                inventory.setEquipped(ship, slot, gear.id);
                return true;
            }
            if (key.startsWith("autosell.")) {
                Rarity rarity = Rarity.valueOf(key.substring(9));
                if (!GearSystem.AUTO_SELLABLE.contains(rarity)) return false;
                if (!value.equals("true") && !value.equals("false")) return false;
                inventory.setAutoSell(rarity, value.equals("true"));
                return true;
            }
            return true; // a key from a later version
        } catch (IllegalArgumentException e) { // also catches NumberFormatException
            return false;
        }
    }
}
