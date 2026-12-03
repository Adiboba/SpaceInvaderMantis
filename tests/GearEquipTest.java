import org.junit.jupiter.api.Test;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Properties;
import java.util.function.IntPredicate;
import entity.Ship.ShipType;
import gear.GearAPI.EquipFailure;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSet;
import gear.GearAPI.GearSlot;
import gear.GearSystem;

/**
 * Equipping gear per ship (SCRUM-83): each ship has its own slots, one copy fits one ship at a time,
 * and equipped gear survives a restart. Uses its own save file in a temporary folder.
 */
public final class GearEquipTest {
    private static int checks;
    private static File folder;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static GearSystem system(File saveFile) throws Exception {
        Method create = GearSystem.class.getDeclaredMethod("forTest", Properties.class, IntPredicate.class, long.class);
        create.setAccessible(true);
        IntPredicate unlimitedDiamonds = amount -> true;
        GearSystem gs = (GearSystem) create.invoke(null, new Properties(), unlimitedDiamonds, 1L);
        Method withFile = GearSystem.class.getDeclaredMethod("withSaveFile", File.class);
        withFile.setAccessible(true);
        withFile.invoke(gs, saveFile);
        gs.load();
        return gs;
    }

    private static File save(String name, String... lines) throws Exception {
        File file = new File(folder, name);
        Files.write(file.toPath(), List.of(lines), StandardCharsets.UTF_8);
        return file;
    }

    @Test
    public void gearEquippingAndPersistenceWork() throws Exception {
        folder = Files.createTempDirectory("gear-equip-test").toFile();
        try {
            equipRules();
            savedAcrossRestart();
            badEquipLinesAreFixed();
        } finally {
            for (File f : folder.listFiles()) f.delete();
            folder.delete();
        }
        System.out.println("GearEquipTest: " + checks + " checks passed");
    }

    private static void equipRules() throws Exception {
        File file = save("rules",
            "own.wing_1_common=1", "own.wing_2_rare=2",
            "own.set_a_wing_legendary=1", "own.set_a_engine_epic=1", "own.set_a_thrusters_epic=1");
        GearSystem gs = system(file);
        GearInfo oneCopy = gs.getGear("wing_1_common");
        GearInfo twoCopies = gs.getGear("wing_2_rare");

        check(gs.equip(ShipType.STANDARD, gs.getGear("wing_3_common")) == EquipFailure.NOT_OWNED,
            "gear you don't own can't be equipped");
        check(gs.getEquipped(ShipType.STANDARD, GearSlot.WING) == null, "a failed equip changes nothing");

        check(gs.equip(ShipType.STANDARD, oneCopy) == null, "an owned gear can be equipped");
        check(gs.getEquipped(ShipType.STANDARD, GearSlot.WING) == oneCopy, "it sits in its own slot");
        check(gs.getFreeCount(oneCopy) == 0, "the only copy is no longer free");
        check(gs.equip(ShipType.FAST_MOVE, oneCopy) == EquipFailure.ALL_COPIES_IN_USE,
            "one copy can't be on two ships");
        check(gs.equip(ShipType.STANDARD, oneCopy) == null, "equipping what is already there is fine");

        check(gs.equip(ShipType.STANDARD, twoCopies) == null, "a new wing replaces the old one");
        check(gs.getFreeCount(oneCopy) == 1, "the replaced wing is free again");
        check(gs.equip(ShipType.FAST_MOVE, twoCopies) == null, "two copies can be on two ships");
        check(gs.equip(ShipType.TWO_WAY, twoCopies) == EquipFailure.ALL_COPIES_IN_USE, "but not on a third");
        check(gs.getShipsUsing(twoCopies).equals(List.of(ShipType.STANDARD, ShipType.FAST_MOVE)),
            "we can tell which ships use a gear");

        gs.unequip(ShipType.STANDARD, GearSlot.WING);
        check(gs.getEquipped(ShipType.STANDARD, GearSlot.WING) == null, "unequip empties the slot");
        check(gs.getFreeCount(twoCopies) == 1, "unequip frees the copy");

        for (String id : new String[] { "set_a_wing_legendary", "set_a_engine_epic", "set_a_thrusters_epic" })
            check(gs.equip(ShipType.TWO_WAY, gs.getGear(id)) == null, "set piece " + id + " equips");
        check(gs.getSetCount(ShipType.TWO_WAY, GearSet.A) == 3, "Legendary and Epic pieces both count toward the set");
        check(gs.getSetCount(ShipType.TWO_WAY, GearSet.B) == 0, "the other set counts 0");
        check(gs.getSetCount(ShipType.STANDARD, GearSet.A) == 0, "sets are counted per ship");
    }

    private static void savedAcrossRestart() throws Exception {
        File file = save("restart", "own.engine_1_epic=1", "own.thrusters_4_common=1");
        GearSystem first = system(file);
        first.equip(ShipType.BIG_BULLET, first.getGear("engine_1_epic"));
        first.equip(ShipType.FAST_ATTACK, first.getGear("thrusters_4_common"));

        GearSystem second = system(file);
        check(second.getEquipped(ShipType.BIG_BULLET, GearSlot.ENGINE) == second.getGear("engine_1_epic"),
            "equipped gear survives a restart");
        check(second.getEquipped(ShipType.FAST_ATTACK, GearSlot.THRUSTERS) == second.getGear("thrusters_4_common"),
            "every ship keeps its own gear");
        check(second.getEquipped(ShipType.STANDARD, GearSlot.ENGINE) == null, "other slots stay empty");
    }

    private static void badEquipLinesAreFixed() throws Exception {
        File file = save("bad",
            "own.wing_1_common=1",
            "own.engine_2_rare=1",
            "equip.STANDARD.WING=wing_1_common",
            "equip.FAST_MOVE.WING=wing_1_common",
            "equip.TWO_WAY.WING=engine_2_rare",
            "equip.NO_SUCH_SHIP.WING=wing_1_common",
            "equip.STANDARD.ENGINE=no_such_gear");
        GearSystem gs = system(file);
        check(gs.getEquipped(ShipType.STANDARD, GearSlot.WING) == gs.getGear("wing_1_common"),
            "the first ship keeps a gear the save equips twice");
        check(gs.getEquipped(ShipType.FAST_MOVE, GearSlot.WING) == null,
            "a second ship can't keep a copy the player doesn't own");
        check(gs.getEquipped(ShipType.TWO_WAY, GearSlot.WING) == null, "an engine in a wing slot is skipped");
        check(gs.getEquipped(ShipType.STANDARD, GearSlot.ENGINE) == null, "removed gear leaves the slot empty");
        check(gs.getFreeCount(gs.getGear("engine_2_rare")) == 1, "the skipped engine is still owned and free");
    }
}
