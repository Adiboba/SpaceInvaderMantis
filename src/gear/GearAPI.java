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

        GearInfo(String id, String name, GearSlot slot, Rarity rarity, GearSet set) {
            this.id = id;
            this.name = name;
            this.slot = slot;
            this.rarity = rarity;
            this.set = set;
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
