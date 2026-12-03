import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.IntPredicate;
import gear.GearAPI.Banner;
import gear.GearAPI.GearInfo;
import gear.GearAPI.PullFailure;
import gear.GearAPI.PullResult;
import gear.GearAPI.Pulled;
import gear.GearAPI.Rarity;
import gear.GearSystem;

/**
 * Pulls, rates and pity (SCRUM-85). Uses a test GearSystem with its own diamonds and a fixed seed,
 * so it never touches the real save files and always gives the same results.
 */
public final class GachaTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    /** Diamonds for the test wallet. */
    private static int diamonds;

    private static GearSystem system(Properties balance, long seed) throws Exception {
        Method m = GearSystem.class.getDeclaredMethod("forTest", Properties.class, IntPredicate.class, long.class);
        m.setAccessible(true);
        IntPredicate spend = amount -> {
            if (diamonds < amount) return false;
            diamonds -= amount;
            return true;
        };
        return (GearSystem) m.invoke(null, balance, spend, seed);
    }

    @org.junit.jupiter.api.Test
    void runExistingChecks() throws Exception {
        costsAndFailures();
        ratesOverManyPulls();
        pityAlwaysLands();
        bannersOnlyGiveTheirOwnSet();
        chancesAddUpToOne();
        badBalanceFallsBack();
        System.out.println("GachaTest: " + checks + " checks passed");
    }

    private static void costsAndFailures() throws Exception {
        GearSystem gs = system(new Properties(), 1);
        check(gs.getPullCost(1) == 50 && gs.getPullCost(10) == 500, "one pull 50, ten pulls 500");
        check(gs.getPityLimit() == 50, "Legendary guaranteed by pull 50");

        diamonds = 49;
        PullResult poor = gs.pull(Banner.A, 1);
        check(!poor.succeeded() && poor.failure == PullFailure.NOT_ENOUGH_DIAMONDS, "49 diamonds can't pull");
        check(diamonds == 49 && poor.items.isEmpty() && gs.getPity(Banner.A) == 0, "a failed pull changes nothing");

        PullResult odd = gs.pull(Banner.A, 3);
        check(odd.failure == PullFailure.INVALID_COUNT && diamonds == 49, "3 pulls isn't allowed and costs nothing");

        diamonds = 500;
        PullResult ten = gs.pull(Banner.A, 10);
        check(ten.succeeded() && ten.items.size() == 10 && diamonds == 0, "ten pulls cost 500 and give 10 gear");
        int owned = 0;
        for (GearInfo g : gs.getAllGear()) owned += gs.getOwnedCount(g);
        check(owned == 10, "the 10 pulled gear are owned, found " + owned);

        boolean sawNew = false;
        Set<String> seen = new HashSet<>();
        for (Pulled p : ten.items) {
            boolean first = seen.add(p.gear.id);
            check(p.isNew == first, "isNew is true only for the first copy of " + p.gear.id);
            sawNew |= p.isNew;
        }
        check(sawNew, "a fresh account gets new gear");
    }

    private static void ratesOverManyPulls() throws Exception {
        Properties noPity = new Properties();
        noPity.setProperty("pity.limit", "1000000");
        GearSystem gs = system(noPity, 42);
        diamonds = Integer.MAX_VALUE;
        Map<Rarity, Integer> got = new EnumMap<>(Rarity.class);
        int pulls = 20000;
        for (int i = 0; i < pulls / 10; i++)
            for (Pulled p : gs.pull(Banner.B, 10).items) got.merge(p.gear.rarity, 1, Integer::sum);
        double[][] expected = { { 50, 1.5 }, { 35, 1.5 }, { 13, 1.0 }, { 2, 0.5 } };
        Rarity[] order = { Rarity.COMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY };
        for (int i = 0; i < order.length; i++) {
            double percent = 100.0 * got.getOrDefault(order[i], 0) / pulls;
            check(Math.abs(percent - expected[i][0]) <= expected[i][1],
                order[i] + " lands near " + expected[i][0] + "% over " + pulls + " pulls, got " + percent);
        }
    }

    private static void pityAlwaysLands() throws Exception {
        Properties neverLegendary = new Properties();
        neverLegendary.setProperty("rate.legendary", "0");
        neverLegendary.setProperty("rate.common", "52");
        GearSystem gs = system(neverLegendary, 7);
        diamonds = Integer.MAX_VALUE;
        for (int round = 0; round < 3; round++) {
            for (int i = 1; i < 50; i++) {
                Pulled p = gs.pull(Banner.A, 1).items.get(0);
                check(p.gear.rarity != Rarity.LEGENDARY, "no Legendary before pull 50 when the rate is 0");
                check(gs.getPity(Banner.A) == i, "pity counts pulls since the last Legendary");
            }
            Pulled fiftieth = gs.pull(Banner.A, 1).items.get(0);
            check(fiftieth.gear.rarity == Rarity.LEGENDARY, "pull 50 is always a Legendary");
            check(gs.getPity(Banner.A) == 0, "pity starts again after a Legendary");
        }
        check(gs.getPity(Banner.B) == 0, "each banner counts its own pity");
    }

    private static void bannersOnlyGiveTheirOwnSet() throws Exception {
        GearSystem gs = system(new Properties(), 99);
        diamonds = Integer.MAX_VALUE;
        for (Banner banner : Banner.values()) {
            int legendaries = 0, epicsFromSet = 0, epics = 0;
            for (int i = 0; i < 400; i++) {
                for (Pulled p : gs.pull(banner, 10).items) {
                    if (p.gear.set != null)
                        check(p.gear.set == banner.featuredSet(), "banner " + banner + " never gives the other set: " + p.gear.id);
                    if (p.gear.rarity == Rarity.LEGENDARY) legendaries++;
                    if (p.gear.rarity == Rarity.EPIC) {
                        epics++;
                        if (p.gear.set != null) epicsFromSet++;
                    }
                }
            }
            check(legendaries > 0, "banner " + banner + " gives Legendaries");
            double share = 100.0 * epicsFromSet / epics;
            check(Math.abs(share - 50) <= 6, "about half of banner " + banner + "'s Epics are set pieces, got " + share + "%");
        }
    }

    private static void chancesAddUpToOne() throws Exception {
        GearSystem gs = system(new Properties(), 3);
        for (Banner banner : Banner.values()) {
            double total = 0;
            List<GearInfo> all = gs.getAllGear();
            for (GearInfo g : all) {
                double chance = gs.getChance(banner, g);
                if (g.set != null && g.set != banner.featuredSet())
                    check(chance == 0, g.id + " can't come from banner " + banner);
                total += chance;
            }
            check(Math.abs(total - 1) < 1e-9, "every gear's chance on banner " + banner + " adds up to 100%, got " + total);
        }
    }

    private static void badBalanceFallsBack() throws Exception {
        Properties bad = new Properties();
        bad.setProperty("cost.single", "-5");
        bad.setProperty("rate.legendary", "90");
        bad.setProperty("pity.limit", "lots");
        GearSystem gs = system(bad, 5);
        check(gs.getPullCost(1) == 50, "a negative cost falls back to 50");
        check(gs.getPityLimit() == 50, "an unreadable pity limit falls back to 50");
        check(Math.abs(gs.getRate(Rarity.LEGENDARY) - 0.02) < 1e-9, "rates that don't add up to 100 fall back to the defaults");
    }
}
