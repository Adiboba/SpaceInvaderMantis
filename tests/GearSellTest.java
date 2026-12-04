import org.junit.jupiter.api.Test;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Properties;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import entity.Ship.ShipType;
import gear.GearAPI.Banner;
import gear.GearAPI.GearInfo;
import gear.GearAPI.Pulled;
import gear.GearAPI.Rarity;
import gear.GearAPI.SellFailure;
import gear.GearSystem;

/**
 * Selling spare copies and auto-sell (SCRUM-87). Uses its own save files and its own diamonds,
 * so the real game is never touched.
 */
public final class GearSellTest {
    private static int checks;
    private static File folder;
    private static int diamonds;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static GearSystem system(File saveFile, Properties balance, long seed) throws Exception {
        Method create = GearSystem.class.getDeclaredMethod("forTest", Properties.class, IntPredicate.class, long.class);
        create.setAccessible(true);
        IntPredicate spend = amount -> {
            if (diamonds < amount) return false;
            diamonds -= amount;
            return true;
        };
        GearSystem gs = (GearSystem) create.invoke(null, balance, spend, seed);
        Method withFile = GearSystem.class.getDeclaredMethod("withSaveFile", File.class);
        withFile.setAccessible(true);
        withFile.invoke(gs, saveFile);
        Method withRefund = GearSystem.class.getDeclaredMethod("withRefund", IntConsumer.class);
        withRefund.setAccessible(true);
        IntConsumer refund = amount -> diamonds += amount;
        withRefund.invoke(gs, refund);
        gs.load();
        return gs;
    }

    private static File save(String name, String... lines) throws Exception {
        File file = new File(folder, name);
        Files.write(file.toPath(), List.of(lines), StandardCharsets.UTF_8);
        return file;
    }

    @Test
    public void gearSellingAndAutoSellWork() throws Exception {
        folder = Files.createTempDirectory("gear-sell-test").toFile();
        try {
            sellRules();
            autoSellDuringPulls();
            autoSellIsSavedAndLimited();
            pricesComeFromTheBalanceFile();
        } finally {
            for (File f : folder.listFiles()) f.delete();
            folder.delete();
        }
        System.out.println("GearSellTest: " + checks + " checks passed");
    }

    private static void sellRules() throws Exception {
        File file = save("rules", "own.wing_1_common=2", "own.set_a_wing_legendary=1", "own.engine_1_rare=1");
        GearSystem gs = system(file, new Properties(), 1);
        GearInfo common = gs.getGear("wing_1_common");
        GearInfo legendary = gs.getGear("set_a_wing_legendary");
        diamonds = 0;

        check(gs.sell(gs.getGear("wing_2_common")) == SellFailure.NOT_OWNED, "gear you don't own can't be sold");
        gs.equip(ShipType.STANDARD, common);
        check(gs.sell(common) == null && diamonds == 3, "a spare Common sells for 3 diamonds");
        check(gs.getOwnedCount(common) == 1, "selling removes one copy");
        check(gs.sell(common) == SellFailure.ALL_COPIES_IN_USE && diamonds == 3,
            "the copy on a ship can't be sold, and nothing is paid");
        check(gs.sell(legendary) == null && diamonds == 13, "a Legendary sells for 10");
        check(gs.getOwnedCount(legendary) == 0, "the last copy can be sold if it's not on a ship");
        check(gs.sell(gs.getGear("engine_1_rare")) == null && diamonds == 18, "a Rare sells for 5");

        GearSystem again = system(file, new Properties(), 2);
        check(again.getOwnedCount(common) == 1 && again.getOwnedCount(legendary) == 0, "selling is saved");
    }

    private static void autoSellDuringPulls() throws Exception {
        File file = new File(folder, "auto");
        GearSystem gs = system(file, new Properties(), 3);
        gs.setAutoSell(Rarity.COMMON, true);
        diamonds = 50_000;
        int refunded = 0;
        int keptCommons = 0;
        for (int i = 0; i < 60; i++) {
            int before = diamonds;
            int soldThisPull = 0;
            for (Pulled p : gs.pull(Banner.A, 10).items) {
                soldThisPull += p.soldFor;
                if (p.soldFor > 0) {
                    check(p.gear.rarity == Rarity.COMMON, "only auto-sold rarities are sold: " + p.gear.id);
                    check(!p.isNew, "a new gear is never auto-sold");
                    check(p.soldFor == 3, "auto-sold Commons pay 3");
                    refunded += p.soldFor;
                } else if (p.gear.rarity == Rarity.COMMON) {
                    keptCommons++;
                    check(p.isNew, "a Common is only kept when it's the first copy");
                }
            }
            check(before - diamonds == 500 - soldThisPull, "a ten-pull costs 500 minus what was auto-sold, pull " + i);
        }
        check(refunded > 0, "auto-sell paid something over 600 pulls");
        for (GearInfo g : gs.getAllGear())
            if (g.rarity == Rarity.COMMON) check(gs.getOwnedCount(g) <= 1, "auto-sell keeps one copy of " + g.id);
        check(keptCommons <= 12, "at most one of each of the 12 Commons is kept");
    }

    private static void autoSellIsSavedAndLimited() throws Exception {
        File file = new File(folder, "settings");
        GearSystem gs = system(file, new Properties(), 4);
        gs.setAutoSell(Rarity.RARE, true);
        GearSystem again = system(file, new Properties(), 5);
        check(again.isAutoSell(Rarity.RARE) && !again.isAutoSell(Rarity.COMMON), "auto-sell settings are saved");
        boolean refused = false;
        try {
            again.setAutoSell(Rarity.EPIC, true);
        } catch (IllegalArgumentException e) {
            refused = true;
        }
        check(refused, "Epic can't be auto-sold, because it may be a set piece");
        check(!again.isAutoSell(Rarity.EPIC), "Epic stays off");
    }

    private static void pricesComeFromTheBalanceFile() throws Exception {
        Properties p = new Properties();
        p.setProperty("sell.common", "4");
        p.setProperty("sell.legendary", "-1");
        GearSystem gs = system(new File(folder, "prices"), p, 6);
        check(gs.getSellPrice(Rarity.COMMON) == 4, "sell prices come from gacha-balance.properties");
        check(gs.getSellPrice(Rarity.LEGENDARY) == 10, "a bad sell price falls back to the default");
    }
}
