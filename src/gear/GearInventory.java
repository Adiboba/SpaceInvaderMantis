package gear;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import gear.GearAPI.Banner;

/**
 * What the player owns: copies of each gear and each banner's pity count.
 * Kept by gear id, never by name. Only GearSystem changes it.
 */
final class GearInventory {
    private final Map<String, Integer> owned = new LinkedHashMap<>();
    private final Map<Banner, Integer> pity = new EnumMap<>(Banner.class);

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

    /** Forgets everything, as when the save file is missing. */
    void clear() {
        owned.clear();
        pity.clear();
    }
}
