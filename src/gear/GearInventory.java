package gear;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import entity.Ship.ShipType;
import gear.GearAPI.Banner;
import gear.GearAPI.GearSlot;

/**
 * What the player owns: copies of each gear, each banner's pity count and the gear on each ship.
 * Kept by gear id, never by name. Only GearSystem changes it.
 */
final class GearInventory {
    private final Map<String, Integer> owned = new LinkedHashMap<>();
    private final Map<Banner, Integer> pity = new EnumMap<>(Banner.class);
    private final Map<ShipType, Map<GearSlot, String>> equipped = new EnumMap<>(ShipType.class);

    /** Copies of this gear the player owns, 0 if none. */
    int count(String gearId) { return owned.getOrDefault(gearId, 0); }

    /** Adds one copy. */
    void add(String gearId) { owned.merge(gearId, 1, Integer::sum); }

    /** Sets the copies owned, as read from a save file. 0 or less removes the gear. */
    void setCount(String gearId, int count) {
        if (count > 0) owned.put(gearId, count);
        else owned.remove(gearId);
    }

    /** Every owned gear id with its count. Read-only. */
    Map<String, Integer> owned() { return Collections.unmodifiableMap(owned); }

    /** Pulls made on banner since its last Legendary. */
    int pity(Banner banner) { return pity.getOrDefault(banner, 0); }

    void setPity(Banner banner, int pulls) { pity.put(banner, pulls); }

    /** Id of the gear in this ship's slot, or null when the slot is empty. */
    String equipped(ShipType ship, GearSlot slot) {
        Map<GearSlot, String> slots = equipped.get(ship);
        return slots == null ? null : slots.get(slot);
    }

    /** Puts gearId in this ship's slot; null empties the slot. */
    void setEquipped(ShipType ship, GearSlot slot, String gearId) {
        Map<GearSlot, String> slots = equipped.computeIfAbsent(ship, s -> new EnumMap<>(GearSlot.class));
        if (gearId == null) slots.remove(slot);
        else slots.put(slot, gearId);
    }

    /** How many slots, across all ships, hold this gear. */
    int used(String gearId) {
        int n = 0;
        for (Map<GearSlot, String> slots : equipped.values())
            for (String id : slots.values())
                if (id.equals(gearId)) n++;
        return n;
    }

    /** Forgets everything, as when the save file is missing. */
    void clear() {
        owned.clear();
        pity.clear();
        equipped.clear();
    }
}
