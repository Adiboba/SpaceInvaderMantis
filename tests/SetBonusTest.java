import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Properties;
import java.util.function.IntPredicate;
import engine.DashBonus;
import engine.DashBonus.Direction;
import engine.SlashChant;
import entity.Ship.ShipType;
import gear.GearAPI.GearSet;
import gear.GearSystem;

/**
 * Set bonuses (SCRUM-84): which set is on, the Set A dash, and the Set B chant
 * and slash. Times are passed in, so nothing waits. Uses its own save file.
 */
public final class SetBonusTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    @org.junit.jupiter.api.Test
    void runExistingChecks() throws Exception {
        activeSet();
        dash();
        chant();
        slash();
        System.out.println("SetBonusTest: " + checks + " checks passed");
    }

    private static void activeSet() throws Exception {
        File folder = Files.createTempDirectory("set-bonus-test").toFile();
        File file = new File(folder, "save");
        Files.write(file.toPath(), List.of(
            "own.set_a_wing_legendary=1", "own.set_a_engine_epic=1", "own.set_a_thrusters_epic=1",
            "own.set_b_wing_epic=1", "own.set_b_engine_epic=1"), StandardCharsets.UTF_8);
        try {
            Method create = GearSystem.class.getDeclaredMethod("forTest", Properties.class, IntPredicate.class, long.class);
            create.setAccessible(true);
            IntPredicate unlimitedDiamonds = amount -> true;
            GearSystem gs = (GearSystem) create.invoke(null, new Properties(), unlimitedDiamonds, 1L);
            Method withFile = GearSystem.class.getDeclaredMethod("withSaveFile", File.class);
            withFile.setAccessible(true);
            withFile.invoke(gs, file);
            gs.load();

            check(gs.getActiveSet(ShipType.STANDARD) == null, "no gear, no bonus");
            gs.equip(ShipType.STANDARD, gs.getGear("set_a_wing_legendary"));
            gs.equip(ShipType.STANDARD, gs.getGear("set_a_engine_epic"));
            check(gs.getActiveSet(ShipType.STANDARD) == null, "2 pieces are not enough");
            gs.equip(ShipType.STANDARD, gs.getGear("set_a_thrusters_epic"));
            check(gs.getActiveSet(ShipType.STANDARD) == GearSet.A, "3 pieces turn Set A on, Legendary and Epic mixed");
            check(gs.getActiveSet(ShipType.FAST_MOVE) == null, "the bonus belongs to the ship with the set");

            gs.equip(ShipType.FAST_MOVE, gs.getGear("set_b_wing_epic"));
            gs.equip(ShipType.FAST_MOVE, gs.getGear("set_b_engine_epic"));
            check(gs.getActiveSet(ShipType.FAST_MOVE) == null, "2 Set B pieces are not enough");
            gs.unequip(ShipType.STANDARD, gear.GearAPI.GearSlot.ENGINE);
            check(gs.getActiveSet(ShipType.STANDARD) == null, "taking a piece off turns the bonus off");
        } finally {
            for (File f : folder.listFiles()) f.delete();
            folder.delete();
        }
    }

    private static void dash() {
        DashBonus d = new DashBonus();
        long t = 10_000;
        check(d.update(t, false, false, false, false) == null, "nothing held, no dash");
        check(d.update(t + 10, true, false, false, false) == null, "one tap is not a dash");
        check(d.update(t + 60, false, false, false, false) == null, "letting go is not a dash");
        check(d.update(t + 120, true, false, false, false) == Direction.LEFT, "two quick taps dash left");
        check(d.update(t + 130, true, false, false, false) == null, "holding the key doesn't dash again");
        check(!d.isReady(t + 500), "then it cools down");
        check(d.readiness(t + 120 + DashBonus.COOLDOWN_MS / 2) > 0.45
            && d.readiness(t + 120 + DashBonus.COOLDOWN_MS / 2) < 0.55, "readiness shows half way at half the cooldown");

        long later = t + 120 + DashBonus.COOLDOWN_MS + 100;
        d.update(later, false, false, false, false);
        d.update(later + 10, false, true, false, false);
        d.update(later + 20, false, false, false, false);
        check(d.update(later + 400, false, true, false, false) == null, "taps too far apart are not a double-tap");
        d.update(later + 410, false, false, false, false);
        check(d.update(later + 500, false, true, false, false) == Direction.RIGHT, "a quick second tap after that dashes right");

        DashBonus cool = new DashBonus();
        cool.update(1000, true, false, false, false);
        cool.update(1050, false, false, false, false);
        check(cool.update(1100, true, false, false, false) == Direction.LEFT, "first dash");
        cool.update(1150, false, false, false, false);
        cool.update(1200, false, false, true, false);
        cool.update(1250, false, false, false, false);
        check(cool.update(1300, false, false, true, false) == null, "a double-tap during the cooldown does nothing");
        long ready = 1100 + DashBonus.COOLDOWN_MS;
        cool.update(ready, false, false, false, false);
        cool.update(ready + 10, false, false, false, true);
        cool.update(ready + 20, false, false, false, false);
        check(cool.update(ready + 30, false, false, false, true) == Direction.DOWN, "up and down dash too, once cooled down");
    }

    private static void chant() {
        SlashChant c = new SlashChant();
        long t = 50_000;
        long h = SlashChant.HOLD_MS;
        check(SlashChant.CHANT_MS == 6000, "the chant takes 6 s");
        check(!c.update(t, true, true), "the first moment of a hold still shoots, so a tap fires");
        check(!c.update(t + h - 1, true, true), "still shooting just before the hold time");
        c.update(t, true, false);
        check(!c.update(t + 50, true, true) && !c.isChanting(), "a short tap never starts the chant");
        c.update(t + 100, true, false);

        long s = t + 1000;
        c.update(s, true, true);
        check(c.update(s + h, true, true), "holding SPACE still for the hold time starts the chant");
        long cs = s + h;
        check(c.getLine(cs) == 0 && SlashChant.LINES[0].equals("SCALE OF THE DRAGONS"), "line 1 first");
        check(c.getLine(cs + 1999) == 0, "line 1 stays for 2 s");
        check(c.getLine(cs + 2000) == 1 && SlashChant.LINES[1].equals("RECOIL"), "line 2 after 2 s");
        check(c.getLine(cs + 4000) == 2 && SlashChant.LINES[2].equals("TWIN METEORS"), "line 3 after 4 s");
        check(c.update(cs + 5999, true, true), "still chanting");
        check(!c.tryRelease(cs + 5999, 100, 600), "no slash before 6 s");
        check(c.tryRelease(cs + 6000, 100, 600), "the slash comes out 6 s into the chant");
        check(!c.isChanting() && c.isSlashActive(), "the chant is over, the slash flies");
        check(!c.update(cs + 6100, true, true), "no new chant while cooling down, so SPACE shoots normally");

        SlashChant moved = new SlashChant();
        moved.update(t, true, true);
        moved.update(t + h, true, true);
        moved.update(t + 4000, true, true);
        check(!moved.update(t + 4100, false, true) && !moved.isChanting(), "moving stops the chant");
        moved.update(t + 4200, true, true);
        check(!moved.isChanting(), "standing still again first needs the hold time again");
        moved.update(t + 4200 + h, true, true);
        check(!moved.tryRelease(t + 4200 + h + 5000, 0, 0), "and the chant starts from the beginning");
        check(moved.tryRelease(t + 4200 + h + SlashChant.CHANT_MS, 0, 0), "a full chant after that works");

        SlashChant letGo = new SlashChant();
        letGo.update(t, true, true);
        letGo.update(t + h, true, true);
        check(!letGo.update(t + 3000, true, false), "letting go of SPACE stops the chant");
        check(!letGo.tryRelease(t + h + 6000, 0, 0), "so nothing comes out");
    }

    private static void slash() {
        SlashChant c = new SlashChant();
        long t = 90_000;
        c.update(t, true, true);
        c.update(t + SlashChant.HOLD_MS, true, true);
        t += SlashChant.HOLD_MS;
        check(c.tryRelease(t + SlashChant.CHANT_MS, 270, 650), "release at x 270, y 650");
        check(c.getLeft() == 270 - 60 && c.getRight() == 270 + 60, "it covers 3 columns of 40 px around the ship");
        check(!c.touches(400, 100, 20, 16), "an enemy far up is not hit yet");
        long now = t + SlashChant.CHANT_MS + 500;
        c.moveSlash(now, 40);
        check(c.getSlashY() == 650 - SlashChant.SPEED / 2, "it flies up at its speed");
        check(c.touches(250, 300, 20, 16), "an enemy it passed in its columns is hit");
        check(c.touches(205, 300, 20, 16), "one overlapping the edge column is hit");
        check(!c.touches(400, 300, 20, 16), "one outside the columns is not");
        check(!c.touches(250, 100, 20, 16), "one above the slash is not hit yet");
        check(c.takeBossHit() && !c.takeBossHit(), "a boss is hit once per slash");
        c.moveSlash(now + 1000, 40);
        check(!c.isSlashActive(), "it disappears at the top");
        check(!c.isReady(now + 1000), "still cooling down");
        check(c.isReady(t + SlashChant.CHANT_MS + SlashChant.COOLDOWN_MS), "ready again 10 s after the slash");
    }
}
