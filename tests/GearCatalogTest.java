import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import gear.GearAPI.Banner;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSet;
import gear.GearAPI.GearSlot;
import gear.GearAPI.Rarity;
import gear.GearSystem;

/**
 * Checks the gear catalog matches the agreed pool (SCRUM-80).
 * When the team changes the pool on purpose, update the numbers here in the same PR.
 */
public final class GearCatalogTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    @Test
    public void gearCatalogMatchesApprovedPool() {
        GearSystem gs = GearSystem.getInstance();
        check(gs == GearSystem.getInstance(), "there is one shared GearSystem");

        List<GearInfo> all = gs.getAllGear();
        check(all.size() == 48, "48 gears in the pool, found " + all.size());

        Set<String> ids = new HashSet<>();
        Map<Rarity, Integer> perRarity = new EnumMap<>(Rarity.class);
        for (GearInfo g : all) {
            check(ids.add(g.id), "no two gears share an id: " + g.id);
            check(g.id.matches("[a-z0-9_]+"), "ids use only a-z, 0-9 and _: " + g.id);
            check(!g.name.isBlank(), "every gear has a name: " + g.id);
            check(gs.getGear(g.id) == g, "a gear can be found by its id: " + g.id);
            if (g.rarity == Rarity.LEGENDARY) check(g.isSetPiece(), "every Legendary is a set piece: " + g.id);
            if (g.rarity == Rarity.RARE || g.rarity == Rarity.COMMON)
                check(!g.isSetPiece(), "set pieces are only Epic or Legendary: " + g.id);
            perRarity.merge(g.rarity, 1, Integer::sum);
        }
        check(perRarity.getOrDefault(Rarity.LEGENDARY, 0) == 6, "6 Legendary gears");
        check(perRarity.getOrDefault(Rarity.EPIC, 0) == 18, "18 Epic gears");
        check(perRarity.getOrDefault(Rarity.RARE, 0) == 12, "12 Rare gears");
        check(perRarity.getOrDefault(Rarity.COMMON, 0) == 12, "12 Common gears");

        for (GearSlot slot : GearSlot.values()) {
            List<GearInfo> inSlot = gs.getGearInSlot(slot);
            check(inSlot.size() == 16, "16 gears fit the " + slot + " slot, found " + inSlot.size());
            for (GearInfo g : inSlot) check(g.slot == slot, g.id + " is listed under " + slot);
        }

        for (GearSet set : GearSet.values()) {
            String name = gs.getSetName(set);
            check(name != null && !name.isBlank(), "set " + set + " has a name");
            for (GearSlot slot : GearSlot.values()) {
                for (Rarity rarity : new Rarity[] { Rarity.EPIC, Rarity.LEGENDARY }) {
                    long n = all.stream().filter(g -> g.set == set && g.slot == slot && g.rarity == rarity).count();
                    check(n == 1, "set " + set + " has one " + rarity + " " + slot + ", found " + n);
                }
            }
        }

        for (Banner banner : Banner.values()) check(banner.featuredSet() != null, "banner " + banner + " features a set");
        check(Banner.A.featuredSet() != Banner.B.featuredSet(), "the two banners feature different sets");
        check(Rarity.LEGENDARY.compareTo(Rarity.COMMON) > 0, "rarities are ordered from common to rarest");
        check(gs.getGear("no_such_gear") == null, "an unknown id (from an old save) gives null, not a crash");

        System.out.println("GearCatalogTest: " + checks + " checks passed");
    }
}
