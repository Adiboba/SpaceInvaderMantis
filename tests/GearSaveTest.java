import org.junit.jupiter.api.Test;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Properties;
import java.util.function.IntPredicate;
import gear.GearAPI.Banner;
import gear.GearAPI.GearInfo;
import gear.GearSystem;

/**
 * Saving and loading gear (SCRUM-82). Every check uses its own file in a temporary folder,
 * so the real save next to the game is never touched.
 */
public final class GearSaveTest {
    private static int checks;
    private static File folder;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static GearSystem system(File saveFile, long seed) throws Exception {
        Method create = GearSystem.class.getDeclaredMethod("forTest", Properties.class, IntPredicate.class, long.class);
        create.setAccessible(true);
        IntPredicate unlimitedDiamonds = amount -> true;
        GearSystem gs = (GearSystem) create.invoke(null, new Properties(), unlimitedDiamonds, seed);
        Method withFile = GearSystem.class.getDeclaredMethod("withSaveFile", File.class);
        withFile.setAccessible(true);
        withFile.invoke(gs, saveFile);
        gs.load();
        return gs;
    }

    private static void write(File file, String... lines) throws Exception {
        Files.write(file.toPath(), List.of(lines), StandardCharsets.UTF_8);
    }

    @Test
    public void gearSaveAndLoadRecoveryWork() throws Exception {
        folder = Files.createTempDirectory("gear-save-test").toFile();
        try {
            missingFileStartsEmpty();
            pullsAreSavedAndLoaded();
            brokenLinesAreSkipped();
            garbageFileStartsEmptyWithoutCrashing();
        } finally {
            for (File f : folder.listFiles()) f.delete();
            folder.delete();
        }
        System.out.println("GearSaveTest: " + checks + " checks passed");
    }

    private static void missingFileStartsEmpty() throws Exception {
        File file = new File(folder, "missing");
        GearSystem gs = system(file, 1);
        int owned = 0;
        for (GearInfo g : gs.getAllGear()) owned += gs.getOwnedCount(g);
        check(owned == 0, "no save file means nothing owned");
        check(gs.getPity(Banner.A) == 0 && gs.getPity(Banner.B) == 0, "no save file means pity at 0");
        check(!file.exists(), "loading alone doesn't create a file");
    }

    private static void pullsAreSavedAndLoaded() throws Exception {
        File file = new File(folder, "round-trip");
        GearSystem first = system(file, 2);
        first.pull(Banner.A, 10);
        first.pull(Banner.B, 1);
        check(file.exists(), "a pull saves straight away");
        check(!new File(file.getPath() + ".tmp").exists(), "the temporary file is gone after saving");

        GearSystem second = system(file, 3);
        for (GearInfo g : first.getAllGear())
            check(second.getOwnedCount(g) == first.getOwnedCount(g), "copies of " + g.id + " survive a restart");
        check(second.getPity(Banner.A) == first.getPity(Banner.A), "banner A's pity survives a restart");
        check(second.getPity(Banner.B) == first.getPity(Banner.B), "banner B's pity survives a restart");

        List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        boolean byId = lines.stream().filter(l -> l.startsWith("own.")).allMatch(l -> l.matches("own\\.[a-z0-9_]+=\\d+"));
        check(byId, "gear is saved by id, never by name: " + lines);
    }

    private static void brokenLinesAreSkipped() throws Exception {
        File file = new File(folder, "broken-lines");
        write(file,
            "# a comment",
            "own.wing_1_common=3",
            "own.no_such_gear=5",
            "own.wing_2_common=lots",
            "own.wing_3_common=-1",
            "pity.A=999",
            "pity.Z=4",
            "equip.FAST_MOVE.WING=wing_1_common",
            "this line has no equals sign",
            "");
        GearSystem gs = system(file, 4);
        check(gs.getOwnedCount(gs.getGear("wing_1_common")) == 3, "good lines still load next to bad ones");
        check(gs.getOwnedCount(gs.getGear("wing_2_common")) == 0, "a count that isn't a number is skipped");
        check(gs.getOwnedCount(gs.getGear("wing_3_common")) == 0, "a negative count is skipped");
        check(gs.getPity(Banner.A) == gs.getPityLimit() - 1, "pity above the limit is capped so the next pull is guaranteed");
        check(gs.getPity(Banner.B) == 0, "an unknown banner is skipped");
    }

    private static void garbageFileStartsEmptyWithoutCrashing() throws Exception {
        File file = new File(folder, "garbage");
        Files.write(file.toPath(), new byte[] { 0, 1, 2, (byte) 0xFF, '=', '=', 10, 'x' });
        GearSystem gs = system(file, 5);
        int owned = 0;
        for (GearInfo g : gs.getAllGear()) owned += gs.getOwnedCount(g);
        check(owned == 0, "a garbage file loads as nothing owned, without crashing");
        gs.pull(Banner.A, 1);
        GearSystem again = system(file, 6);
        owned = 0;
        for (GearInfo g : again.getAllGear()) owned += again.getOwnedCount(g);
        check(owned == 1, "after a pull the garbage file is replaced by a good save");
    }
}
