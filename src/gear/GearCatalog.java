package gear;

import static gear.GearAPI.GearSlot.ENGINE;
import static gear.GearAPI.GearSlot.THRUSTERS;
import static gear.GearAPI.GearSlot.WING;
import static gear.GearAPI.Rarity.COMMON;
import static gear.GearAPI.Rarity.EPIC;
import static gear.GearAPI.Rarity.LEGENDARY;
import static gear.GearAPI.Rarity.RARE;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearSet;
import gear.GearAPI.GearSlot;
import gear.GearAPI.Rarity;

/**
 * Every gear in the game, in one place (SCRUM-80).
 *
 * To add a gear, add one line to GEARS below. Nothing else needs to change.
 * The id is what save files store: pick it once and never change it. The name can change at any time.
 * All set and gear names are placeholders until the team decides the sets.
 */
final class GearCatalog {
    private static final GearSet SET_A = GearSet.A;
    private static final GearSet SET_B = GearSet.B;
    private static final GearSet NO_SET = null;

    /** Display names of the two sets. Placeholders: working ideas, not decided. */
    private static final Map<GearSet, String> SET_NAMES = new EnumMap<>(GearSet.class);

    static {
        SET_NAMES.put(SET_A, "The Honored One");
        SET_NAMES.put(SET_B, "Seventh Ring Devil");
    }

    private static final List<GearInfo> GEARS = List.of(
        // Set A. Legendary and Epic copies both count toward the set.
        gear("set_a_wing_legendary", "THO Lapse Wing", WING, LEGENDARY, SET_A),
        gear("set_a_engine_legendary", "THO Reversal Engine", ENGINE, LEGENDARY, SET_A),
        gear("set_a_thrusters_legendary", "THO Hollow Thrusters", THRUSTERS, LEGENDARY, SET_A),
        gear("set_a_wing_epic", "THO Lapse Wing", WING, EPIC, SET_A),
        gear("set_a_engine_epic", "THO Reversal Engine", ENGINE, EPIC, SET_A),
        gear("set_a_thrusters_epic", "THO Hollow Thrusters", THRUSTERS, EPIC, SET_A),

        // Set B.
        gear("set_b_wing_legendary", "SRD Cleaver Wing", WING, LEGENDARY, SET_B),
        gear("set_b_engine_legendary", "SRD Dismantler Engine", ENGINE, LEGENDARY, SET_B),
        gear("set_b_thrusters_legendary", "SRD Malevolent Thrusters", THRUSTERS, LEGENDARY, SET_B),
        gear("set_b_wing_epic", "SRD Cleaver Wing", WING, EPIC, SET_B),
        gear("set_b_engine_epic", "SRD Dismantler Engine", ENGINE, EPIC, SET_B),
        gear("set_b_thrusters_epic", "SRD Malevolent Thrusters", THRUSTERS, EPIC, SET_B),

        // Epic, outside both sets.
        gear("wing_1_epic", "Oh Algo Wing", WING, EPIC, NO_SET),
        gear("wing_2_epic", "Third Ring Darkness Wing", WING, EPIC, NO_SET),
        gear("wing_3_epic", "Abandoned Experiment Wing", WING, EPIC, NO_SET),
        gear("wing_4_epic", "Flame Ring Wing", WING, EPIC, NO_SET),
        gear("engine_1_epic", "First Ring Witches Engine", ENGINE, EPIC, NO_SET),
        gear("engine_2_epic", "Fourth Ring Famine Engine", ENGINE, EPIC, NO_SET),
        gear("engine_3_epic", "Sixth Ring Peace Engine", ENGINE, EPIC, NO_SET),
        gear("engine_4_epic", "Strau Moska Engine", ENGINE, EPIC, NO_SET),
        gear("thrusters_1_epic", "Second Ring Myth Thrusters", THRUSTERS, EPIC, NO_SET),
        gear("thrusters_2_epic", "Fifth Ring Warring Thrusters", THRUSTERS, EPIC, NO_SET),
        gear("thrusters_3_epic", "White Round Thrusters", THRUSTERS, EPIC, NO_SET),
        gear("thrusters_4_epic", "Death Heater Thrusters", THRUSTERS, EPIC, NO_SET),

        // Rare.
        gear("wing_1_rare", "Oh Algo Wing", WING, RARE, NO_SET),
        gear("wing_2_rare", "Third Ring Darkness Wing", WING, RARE, NO_SET),
        gear("wing_3_rare", "Abandoned Experiment Wing", WING, RARE, NO_SET),
        gear("wing_4_rare", "Flame Ring Wing", WING, RARE, NO_SET),
        gear("engine_1_rare", "First Ring Witches Engine", ENGINE, RARE, NO_SET),
        gear("engine_2_rare", "Fourth Ring Famine Engine", ENGINE, RARE, NO_SET),
        gear("engine_3_rare", "Sixth Ring Peace Engine", ENGINE, RARE, NO_SET),
        gear("engine_4_rare", "Strau Moska Engine", ENGINE, RARE, NO_SET),
        gear("thrusters_1_rare", "Second Ring Myth Thrusters", THRUSTERS, RARE, NO_SET),
        gear("thrusters_2_rare", "Fifth Ring Warring Thrusters", THRUSTERS, RARE, NO_SET),
        gear("thrusters_3_rare", "White Round Thrusters", THRUSTERS, RARE, NO_SET),
        gear("thrusters_4_rare", "Death Heater Thrusters", THRUSTERS, RARE, NO_SET),

        // Common.
        gear("wing_1_common", "Oh Algo Wing", WING, COMMON, NO_SET),
        gear("wing_2_common", "Third Ring Darkness Wing", WING, COMMON, NO_SET),
        gear("wing_3_common", "Abandoned Experiment Wing", WING, COMMON, NO_SET),
        gear("wing_4_common", "Flame Ring Wing", WING, COMMON, NO_SET),
        gear("engine_1_common", "First Ring Witches Engine", ENGINE, COMMON, NO_SET),
        gear("engine_2_common", "Fourth Ring Famine Engine", ENGINE, COMMON, NO_SET),
        gear("engine_3_common", "Sixth Ring Peace Engine", ENGINE, COMMON, NO_SET),
        gear("engine_4_common", "Strau Moska Engine", ENGINE, COMMON, NO_SET),
        gear("thrusters_1_common", "Second Ring Myth Thrusters", THRUSTERS, COMMON, NO_SET),
        gear("thrusters_2_common", "Fifth Ring Warring Thrusters", THRUSTERS, COMMON, NO_SET),
        gear("thrusters_3_common", "White Round Thrusters", THRUSTERS, COMMON, NO_SET),
        gear("thrusters_4_common", "Death Heater Thrusters", THRUSTERS, COMMON, NO_SET)
    );

    private static final Map<String, GearInfo> BY_ID = indexAndValidate(GEARS);

    private GearCatalog() { }

    private static GearInfo gear(String id, String name, GearSlot slot, Rarity rarity, GearSet set) {
        return new GearInfo(id, name, slot, rarity, set);
    }

    /** Stops the game at startup with a clear message if a gear line is broken, instead of failing later. */
    private static Map<String, GearInfo> indexAndValidate(List<GearInfo> gears) {
        Map<String, GearInfo> byId = new LinkedHashMap<>();
        for (GearInfo g : gears) {
            if (g.id == null || !g.id.matches("[a-z0-9_]+"))
                throw new IllegalStateException("Gear id must use only a-z, 0-9 and _: " + g.id);
            if (g.name == null || g.name.isBlank())
                throw new IllegalStateException("Gear has no name: " + g.id);
            if (g.slot == null || g.rarity == null)
                throw new IllegalStateException("Gear needs a slot and a rarity: " + g.id);
            if (byId.put(g.id, g) != null)
                throw new IllegalStateException("Two gears share the id " + g.id);
        }
        for (GearSet set : GearSet.values()) {
            if (!SET_NAMES.containsKey(set))
                throw new IllegalStateException("Set " + set + " has no name");
        }
        return Collections.unmodifiableMap(byId);
    }

    /** Every gear, in the order listed above. */
    static List<GearInfo> all() { return GEARS; }

    /** The gear with this id, or null if there is none (for example an id from an old save file). */
    static GearInfo byId(String id) { return BY_ID.get(id); }

    /** Every gear that fits this slot, in the order listed above. */
    static List<GearInfo> bySlot(GearSlot slot) {
        List<GearInfo> out = new ArrayList<>();
        for (GearInfo g : GEARS) if (g.slot == slot) out.add(g);
        return Collections.unmodifiableList(out);
    }

    /** Every gear of this rarity in this set. Pass null for gear outside both sets. */
    static List<GearInfo> pool(Rarity rarity, GearSet set) {
        List<GearInfo> out = new ArrayList<>();
        for (GearInfo g : GEARS) if (g.rarity == rarity && g.set == set) out.add(g);
        return Collections.unmodifiableList(out);
    }

    static String setName(GearSet set) { return SET_NAMES.get(set); }
}
