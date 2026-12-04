package gear;

import static gear.GearAPI.Rarity.COMMON;
import static gear.GearAPI.Rarity.EPIC;
import static gear.GearAPI.Rarity.LEGENDARY;
import static gear.GearAPI.Rarity.RARE;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Properties;
import java.util.Random;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import engine.DiamondManager;
import entity.Ship.ShipType;
import gear.GearAPI.Banner;
import gear.GearAPI.EquipFailure;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSet;
import gear.GearAPI.GearSlot;
import gear.GearAPI.PullFailure;
import gear.GearAPI.PullResult;
import gear.GearAPI.Pulled;
import gear.GearAPI.Rarity;
import gear.GearAPI.SellFailure;

/**
 * The one entry point to the gear and gacha system. Screens and tests talk only to this class and GearAPI.
 * Owned gear is permanent (kept across runs), so there is one shared instance, like DiamondManager.
 *
 * Built so far: the gear catalog (SCRUM-80), pulls, rates and pity (SCRUM-85),
 * saving owned gear and pity (SCRUM-82), equipping gear per ship (SCRUM-83) and selling (SCRUM-87).
 * Later stories add set bonuses (SCRUM-84).
 * Gear has no stats or abilities yet: those wait until the team agrees them.
 */
public final class GearSystem {
    /** Rarities from rarest to most common, the order rates are checked in. */
    private static final Rarity[] ROLL_ORDER = { LEGENDARY, EPIC, RARE, COMMON };
    /** Rarities that can be auto-sold. Epic and Legendary can be set pieces, so they never are. */
    public static final Set<Rarity> AUTO_SELLABLE = Collections.unmodifiableSet(EnumSet.of(COMMON, RARE));

    private static GearSystem instance;

    private final GachaBalance balance;
    private final IntPredicate spendDiamonds;
    /** Where diamonds from selling go. */
    private IntConsumer addDiamonds;
    private final Random random;
    private final GearInventory inventory = new GearInventory();
    /** Where gear is saved. null means never save (tests that don't need a file). */
    private File saveFile;

    private GearSystem(GachaBalance balance, IntPredicate spendDiamonds, IntConsumer addDiamonds, Random random) {
        this.balance = balance;
        this.spendDiamonds = spendDiamonds;
        this.addDiamonds = addDiamonds;
        this.random = random;
    }

    /** The shared system. The first call loads the player's saved gear. */
    public static GearSystem getInstance() {
        if (instance == null) {
            GearSystem system = new GearSystem(GachaBalance.load(),
                amount -> DiamondManager.getInstance().trySpend(amount),
                amount -> DiamondManager.getInstance().addDiamonds(amount), new Random());
            system.saveFile = GearSave.defaultFile();
            system.load();
            instance = system;
        }
        return instance;
    }

    /**
     * Tests only, reached by reflection: a separate system with its own numbers, its own diamonds and a
     * fixed random seed, so results repeat. Nothing here touches the real game's diamonds or saves.
     */
    static GearSystem forTest(Properties balance, IntPredicate spendDiamonds, long seed) {
        return new GearSystem(GachaBalance.from(balance), spendDiamonds, amount -> { }, new Random(seed));
    }

    /** Tests only, reached by reflection: where diamonds from selling go, instead of nowhere. */
    GearSystem withRefund(IntConsumer refund) {
        this.addDiamonds = refund;
        return this;
    }

    /** Tests only, reached by reflection: save to and load from this file instead of none. */
    GearSystem withSaveFile(File file) {
        this.saveFile = file;
        return this;
    }

    // Catalog (SCRUM-80)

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
     * Pulls count gear (1 or 10) from banner and adds them to the player's gear.
     * Diamonds are spent first; if the player can't afford it, nothing changes.
     * A pulled copy whose rarity is auto-sold is sold straight away if the player already owns one.
     */
    public PullResult pull(Banner banner, int count) {
        if (banner == null) throw new IllegalArgumentException("banner is required");
        int cost = balance.cost(count);
        if (cost < 0) return PullResult.failed(PullFailure.INVALID_COUNT);
        if (!spendDiamonds.test(cost)) return PullResult.failed(PullFailure.NOT_ENOUGH_DIAMONDS);

        List<Pulled> pulled = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            GearInfo gear = roll(banner);
            int had = inventory.count(gear.id);
            int soldFor = 0;
            if (had > 0 && inventory.autoSells(gear.rarity)) {
                soldFor = balance.sellPrice(gear.rarity);
                addDiamonds.accept(soldFor);
            } else {
                inventory.add(gear.id);
            }
            pulled.add(new Pulled(gear, had == 0, soldFor));
        }
        save();
        return PullResult.ok(pulled);
    }

    /** Diamonds that a pull of count (1 or 10) costs. */
    public int getPullCost(int count) {
        int cost = balance.cost(count);
        if (cost < 0) throw new IllegalArgumentException("A pull is 1 or 10, not " + count);
        return cost;
    }

    /** Pulls made on banner since its last Legendary, from 0 to getPityLimit() - 1. */
    public int getPity(Banner banner) { return inventory.pity(banner); }

    /** The pull number by which a Legendary is guaranteed on each banner. */
    public int getPityLimit() { return balance.pityLimit(); }

    /** Chance from 0 to 1 that one pull gives this rarity, before pity. */
    public double getRate(Rarity rarity) { return balance.rate(rarity); }

    /**
     * Chance from 0 to 1 that one pull on banner gives exactly this gear, before pity.
     * Gear that can't come from this banner (the other set's pieces) is 0.
     */
    public double getChance(Banner banner, GearInfo gear) {
        GearSet featured = banner.featuredSet();
        double rate = balance.rate(gear.rarity);
        if (gear.rarity == LEGENDARY)
            return gear.set == featured ? rate / GearCatalog.pool(LEGENDARY, featured).size() : 0;
        if (gear.rarity == EPIC) {
            double share = balance.featuredEpicShare();
            if (gear.set == featured) return rate * share / GearCatalog.pool(EPIC, featured).size();
            if (gear.set == null) return rate * (1 - share) / GearCatalog.pool(EPIC, null).size();
            return 0;
        }
        return gear.set == null ? rate / GearCatalog.pool(gear.rarity, null).size() : 0;
    }

    // Owned gear

    /** How many copies of this gear the player owns, 0 if none. */
    public int getOwnedCount(GearInfo gear) { return inventory.count(gear.id); }

    /**
     * Stable IDs of distinct gear pieces currently owned. Duplicate copies are
     * represented once, which is what collection achievements need.
     */
    public Set<String> getOwnedGearIds() {
        Set<String> ownedIds = new HashSet<>();
        for (GearInfo gear : GearCatalog.all())
            if (inventory.count(gear.id) > 0) ownedIds.add(gear.id);
        return Collections.unmodifiableSet(ownedIds);
    }

    /** Copies owned that are not on any ship. */
    public int getFreeCount(GearInfo gear) { return inventory.count(gear.id) - inventory.used(gear.id); }

    // Equipping (SCRUM-83). Each ship has its own three slots; one copy fits one ship at a time.

    /** The gear in this ship's slot, or null when the slot is empty. */
    public GearInfo getEquipped(ShipType ship, GearSlot slot) {
        String id = inventory.equipped(ship, slot);
        return id == null ? null : GearCatalog.byId(id);
    }

    /**
     * Puts gear in its slot on ship, replacing whatever was there.
     * @return null when it worked, otherwise why not (nothing changes then)
     */
    public EquipFailure equip(ShipType ship, GearInfo gear) {
        if (gear.id.equals(inventory.equipped(ship, gear.slot))) return null;
        if (inventory.count(gear.id) == 0) return EquipFailure.NOT_OWNED;
        if (getFreeCount(gear) <= 0) return EquipFailure.ALL_COPIES_IN_USE;
        inventory.setEquipped(ship, gear.slot, gear.id);
        save();
        return null;
    }

    /** Empties this ship's slot. The copy goes back to being free. */
    public void unequip(ShipType ship, GearSlot slot) {
        if (inventory.equipped(ship, slot) == null) return;
        inventory.setEquipped(ship, slot, null);
        save();
    }

    /** Ships that have this gear on them, in ship order. */
    public List<ShipType> getShipsUsing(GearInfo gear) {
        List<ShipType> ships = new ArrayList<>();
        for (ShipType ship : ShipType.values())
            for (GearSlot slot : GearSlot.values())
                if (gear.id.equals(inventory.equipped(ship, slot))) ships.add(ship);
        return ships;
    }

    /** How many pieces of set are on ship: 0 to 3. Legendary and Epic copies both count. */
    public int getSetCount(ShipType ship, GearSet set) {
        int n = 0;
        for (GearSlot slot : GearSlot.values()) {
            GearInfo g = getEquipped(ship, slot);
            if (g != null && g.set == set) n++;
        }
        return n;
    }

    /** Pieces of one set a ship needs on it for that set's bonus (SCRUM-84). */
    public static final int SET_BONUS_PIECES = 3;

    /**
     * The set whose bonus is on for this ship: the one with all its pieces equipped (SCRUM-84).
     * A ship has 3 slots, so at most one set can be complete.
     *
     * @return the complete set, or null when no set is complete.
     */
    public GearSet getActiveSet(ShipType ship) {
        for (GearSet set : GearSet.values())
            if (getSetCount(ship, set) >= SET_BONUS_PIECES) return set;
        return null;
    }

    // Selling (SCRUM-87)

    /** Diamonds paid for selling one copy of this rarity. */
    public int getSellPrice(Rarity rarity) { return balance.sellPrice(rarity); }

    /**
     * Sells one copy that is not on any ship, for getSellPrice diamonds.
     * @return null when it worked, otherwise why not (nothing changes then)
     */
    public SellFailure sell(GearInfo gear) {
        if (inventory.count(gear.id) == 0) return SellFailure.NOT_OWNED;
        if (getFreeCount(gear) <= 0) return SellFailure.ALL_COPIES_IN_USE;
        inventory.remove(gear.id);
        addDiamonds.accept(balance.sellPrice(gear.rarity));
        save();
        return null;
    }

    /** Whether pulled copies of this rarity are sold straight away when one is already owned. */
    public boolean isAutoSell(Rarity rarity) { return inventory.autoSells(rarity); }

    /** Turns auto-sell on or off for Common or Rare. */
    public void setAutoSell(Rarity rarity, boolean on) {
        if (!AUTO_SELLABLE.contains(rarity))
            throw new IllegalArgumentException(rarity + " can't be auto-sold: it may be a set piece");
        inventory.setAutoSell(rarity, on);
        save();
    }

    /**
     * Reads owned gear, pity and equipped gear from the save file, replacing what is in memory.
     * A missing or broken file means nothing owned and pity at 0, never a crash.
     */
    public void load() {
        if (saveFile == null) inventory.clear();
        else GearSave.load(saveFile, inventory, balance.pityLimit());
    }

    /** Writes owned gear, pity and equipped gear to the save file. Pulls and equipping already save on their own. */
    public void save() {
        if (saveFile != null) GearSave.save(saveFile, inventory);
    }

    /** One pull: pity first, then the rates, then a random gear of that rarity from this banner. */
    private GearInfo roll(Banner banner) {
        int pulls = inventory.pity(banner) + 1;
        Rarity rarity = pulls >= balance.pityLimit() ? LEGENDARY : rollRarity();
        inventory.setPity(banner, rarity == LEGENDARY ? 0 : pulls);
        List<GearInfo> pool = poolFor(banner, rarity);
        if (pool.isEmpty())
            throw new IllegalStateException("No " + rarity + " gear can come from banner " + banner);
        return pool.get(random.nextInt(pool.size()));
    }

    private Rarity rollRarity() {
        double roll = random.nextDouble();
        double total = 0;
        for (Rarity rarity : ROLL_ORDER) {
            total += balance.rate(rarity);
            if (roll < total) return rarity;
        }
        return COMMON;
    }

    /** Legendaries are always the banner's set; Epics are its set or gear outside both sets. */
    private List<GearInfo> poolFor(Banner banner, Rarity rarity) {
        GearSet featured = banner.featuredSet();
        if (rarity == LEGENDARY) return GearCatalog.pool(LEGENDARY, featured);
        if (rarity == EPIC)
            return random.nextDouble() < balance.featuredEpicShare()
                ? GearCatalog.pool(EPIC, featured) : GearCatalog.pool(EPIC, null);
        return GearCatalog.pool(rarity, null);
    }
}
