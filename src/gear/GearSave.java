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
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import gear.GearAPI.Banner;

/**
 * Reads and writes the gear save file (SCRUM-82). It sits next to the coins, diamonds and player profile files.
 *
 * Format, one "key=value" per line, in any order:
 *   own.set_a_wing_legendary=2     copies owned, by gear id (never by name)
 *   pity.A=13                       pulls on banner A since its last Legendary
 * Lines this version doesn't know are skipped, so later stories can add their own keys
 * (for example equip.FAST_MOVE.WING=... for SCRUM-83) without breaking older saves.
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
            return true; // a key from a later version
        } catch (IllegalArgumentException e) { // also catches NumberFormatException
            return false;
        }
    }
}
