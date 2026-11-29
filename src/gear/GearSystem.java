package gear;

import java.util.List;
import gear.GearAPI.Banner;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSet;
import gear.GearAPI.GearSlot;
import gear.GearAPI.PullResult;

/**
 * The one entry point to the gear and gacha system. Screens and tests talk only to this class and GearAPI.
 * Owned gear is permanent (kept across runs), so there is one shared instance, like DiamondManager.
 *
 * Built so far (SCRUM-80): the gear catalog.
 * Each method marked TODO says which ticket builds it and what it must do:
 * SCRUM-85 pulls, rates and pity; SCRUM-82 owned gear and pity saved to a file.
 * Later stories add equipping per ship (SCRUM-83), sets (SCRUM-84) and selling (SCRUM-87).
 * Gear has no stats or abilities yet: those wait until the team agrees them.
 */
public final class GearSystem {
    private static GearSystem instance;

    private GearSystem() { }

    public static GearSystem getInstance() {
        if (instance == null) instance = new GearSystem();
        return instance;
    }

    // Catalog (SCRUM-80, built)

    /** Every gear in the game. */
    public List<GearInfo> getAllGear() { return GearCatalog.all(); }

    /** The gear with this id, or null if there is none (for example an id from an old save file). */
    public GearInfo getGear(String id) { return GearCatalog.byId(id); }

    /** Every gear that fits this slot. */
    public List<GearInfo> getGearInSlot(GearSlot slot) { return GearCatalog.bySlot(slot); }

    /** Display name of a set. Placeholder names until the team decides the sets. */
    public String getSetName(GearSet set) { return GearCatalog.setName(set); }

    // Gacha (SCRUM-85)

    /**
     * TODO[SCRUM-85]: pull count gear (1 or 10) from banner.
     * - Any other count: return PullResult.failed(INVALID_COUNT).
     * - Cost: getPullCost(count). Spend with DiamondManager.getInstance().trySpend(cost).
     *   If that fails, return PullResult.failed(NOT_ENOUGH_DIAMONDS) and change nothing.
     * - Rates, cost and the pity limit come from res/gacha-balance.properties.
     *   Starting values: Legendary 2%, Epic 13%, Rare 35%, Common 50%.
     * - A Legendary is always a piece of banner.featuredSet(): GearCatalog.pool(LEGENDARY, set).
     *   An Epic is half the time a featured set piece, otherwise GearCatalog.pool(EPIC, null).
     *   Rare and Common come from GearCatalog.pool(rarity, null).
     * - Pity: a Legendary is guaranteed by pull getPityLimit() (50), counted separately per banner.
     *   The count goes back to 0 whenever a Legendary comes out on that banner.
     * - Take a java.util.Random through a package-private constructor or setter,
     *   so tests can use a fixed seed (SCRUM-88).
     * - Add each gear to the owned counts, mark it isNew if none was owned before, then save() once.
     */
    public PullResult pull(Banner banner, int count) { throw notBuilt("SCRUM-85", "pull"); }

    /** TODO[SCRUM-85]: diamonds that a pull of count (1 or 10) costs: 50 or 500 to start with. */
    public int getPullCost(int count) { throw notBuilt("SCRUM-85", "getPullCost"); }

    /** TODO[SCRUM-85]: pulls made on banner since its last Legendary, from 0 to getPityLimit() - 1. */
    public int getPity(Banner banner) { throw notBuilt("SCRUM-85", "getPity"); }

    /** TODO[SCRUM-85]: the pull number by which a Legendary is guaranteed: 50 to start with. */
    public int getPityLimit() { throw notBuilt("SCRUM-85", "getPityLimit"); }

    /**
     * TODO[SCRUM-85]: chance from 0 to 1 that one pull on banner gives exactly this gear, before pity.
     * The rates screen (SCRUM-86) shows it for every gear.
     */
    public double getChance(Banner banner, GearInfo gear) { throw notBuilt("SCRUM-85", "getChance"); }

    // Owned gear (SCRUM-82)

    /** TODO[SCRUM-82]: how many copies of this gear the player owns, 0 if none. */
    public int getOwnedCount(GearInfo gear) { throw notBuilt("SCRUM-82", "getOwnedCount"); }

    /**
     * TODO[SCRUM-82]: load owned counts and both banners' pity counts from the save file.
     * - Save by GearInfo.id, never by name, so renaming a gear keeps everyone's copies.
     * - Skip ids the catalog no longer has (getGear returns null for them).
     * - A missing or broken file means nothing owned and pity at 0, never a crash.
     * - Leave room in the file format for the gear equipped on each ship (SCRUM-83).
     */
    public void load() { throw notBuilt("SCRUM-82", "load"); }

    /** TODO[SCRUM-82]: write owned counts and both banners' pity counts to the save file. */
    public void save() { throw notBuilt("SCRUM-82", "save"); }

    private static UnsupportedOperationException notBuilt(String ticket, String method) {
        return new UnsupportedOperationException(ticket + ": GearSystem." + method + " is not built yet");
    }
}
