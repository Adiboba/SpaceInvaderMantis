package gear;

import java.util.List;

/**
 * Shared types for the attachment (gear) and gacha system.
 * Screens and tests use only these types and {@link GearSystem}. Every other class in this package is package-private.
 * Sets, names and numbers are placeholders until the team agrees them. Gear has no stats or abilities yet.
 */
public final class GearAPI {
    private GearAPI() { }

    /** Declared from most common to rarest, so compareTo() tells which of two rarities is rarer. */
    public enum Rarity { COMMON, RARE, EPIC, LEGENDARY }

    /** The three gear slots every ship has. */
    public enum GearSlot { WING, ENGINE, THRUSTERS }

    /** The stat a gear boosts (SCRUM-81). */
    public enum GearStat { BULLET_SIZE, FIRE_RATE, MOVE_SPEED, BULLET_SPEED }

    /**
     * The two featured sets. Code only ever says A or B. A set's display name lives in GearCatalog,
     * so renaming a set never touches save files or other code.
     */
    public enum GearSet { A, B }

    /** One gacha banner per set. */
    public enum Banner {
        A(GearSet.A), B(GearSet.B);

        private final GearSet featuredSet;

        Banner(GearSet featuredSet) { this.featuredSet = featuredSet; }

        /** The set whose pieces this banner features. */
        public GearSet featuredSet() { return featuredSet; }
    }

    /** Why a pull did not happen. When a pull fails, nothing is spent, pulled or saved. */
    public enum PullFailure { NOT_ENOUGH_DIAMONDS, INVALID_COUNT }

    /** Why gear could not be equipped. Nothing changes when equipping fails. */
    public enum EquipFailure { NOT_OWNED, ALL_COPIES_IN_USE }

    /** Why a copy could not be sold. Nothing changes when selling fails. */
    public enum SellFailure { NOT_OWNED, ALL_COPIES_IN_USE }

    /** One gear definition. Read-only; only GearCatalog creates these. */
    public static final class GearInfo {
        /** Stable key stored in save files. Never shown to players, never changed once released. */
        public final String id;
        /** Name shown to players. Safe to change at any time. */
        public final String name;
        public final GearSlot slot;
        public final Rarity rarity;
        /** The set this piece belongs to, or null for gear outside both sets. */
        public final GearSet set;
        /** The stat this gear boosts. */
        public final GearStat stat;
        /** Percentage bonus represented as a multiplier delta (0.10 = +10%). */
        public final double statBonus;

        GearInfo(String id, String name, GearSlot slot, Rarity rarity, GearSet set) {
            this.id = id;
            this.name = name;
            this.slot = slot;
            this.rarity = rarity;
            this.set = set;
            this.stat = statFor(id, slot, set);
            this.statBonus = bonusFor(this.stat, rarity);
        }

        /**
         * Which stat a gear boosts (table agreed in SCRUM-81). Outside the sets the
         * name decides, so the same name boosts the same stat at every rarity.
         * Set pieces, and any gear not in the table, boost their slot's stat.
         */
        static GearStat statFor(String id, GearSlot slot, GearSet set) {
            if (set == null) {
                if (has(id, "wing_1_", "engine_3_", "thrusters_4_")) return GearStat.BULLET_SIZE;
                if (has(id, "wing_2_", "engine_4_", "thrusters_1_")) return GearStat.MOVE_SPEED;
                if (has(id, "wing_3_", "engine_1_", "thrusters_2_")) return GearStat.FIRE_RATE;
                if (has(id, "wing_4_", "engine_2_", "thrusters_3_")) return GearStat.BULLET_SPEED;
            }
            switch (slot) {
                case WING: return GearStat.BULLET_SIZE;
                case ENGINE: return GearStat.FIRE_RATE;
                default: return GearStat.MOVE_SPEED;
            }
        }

        private static boolean has(String id, String... prefixes) {
            for (String p : prefixes) if (id.startsWith(p)) return true;
            return false;
        }

        /** Bullet size per rarity: +10% a step. */
        private static final double[] SIZE_BONUS = { 0.10, 0.20, 0.30, 0.40 };
        /** Bullets move whole pixels from 6 a frame, so each rarity adds one pixel. */
        private static final double[] BULLET_SPEED_BONUS = { 1 / 6.0, 2 / 6.0, 3 / 6.0, 4 / 6.0 };
        /** Fire rate and movement speed per rarity: +5% a step. */
        private static final double[] OTHER_BONUS = { 0.05, 0.10, 0.15, 0.20 };

        static double bonusFor(GearStat stat, Rarity rarity) {
            int i = rarity.ordinal();
            if (stat == GearStat.BULLET_SIZE) return SIZE_BONUS[i];
            if (stat == GearStat.BULLET_SPEED) return BULLET_SPEED_BONUS[i];
            return OTHER_BONUS[i];
        }

        public boolean isSetPiece() { return set != null; }

        @Override
        public String toString() { return id; }
    }

    /** One gear that came out of a pull. */
    public static final class Pulled {
        public final GearInfo gear;
        /** true when the player owned no copy of this gear before it was pulled. */
        public final boolean isNew;
        /** Diamonds it was auto-sold for, or 0 when it was kept. */
        public final int soldFor;

        Pulled(GearInfo gear, boolean isNew, int soldFor) {
            this.gear = gear;
            this.isNew = isNew;
            this.soldFor = soldFor;
        }
    }

    /** Result of {@link GearSystem#pull}: either a failure, or the gear in the order it was pulled. */
    public static final class PullResult {
        /** null when the pull happened. */
        public final PullFailure failure;
        /** Gear in pull order. Empty when the pull failed. */
        public final List<Pulled> items;

        private PullResult(PullFailure failure, List<Pulled> items) {
            this.failure = failure;
            this.items = List.copyOf(items);
        }

        static PullResult ok(List<Pulled> items) { return new PullResult(null, items); }

        static PullResult failed(PullFailure failure) { return new PullResult(failure, List.of()); }

        public boolean succeeded() { return failure == null; }
    }
}
