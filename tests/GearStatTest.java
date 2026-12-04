import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import entity.Bullet;
import entity.Ship;
import gear.GearAPI.GearInfo;
import gear.GearAPI.GearStat;
import gear.GearAPI.Rarity;
import gear.GearSystem;

/** Checks the gear stat table agreed in SCRUM-81. */
public final class GearStatTest {

    private static GearInfo gear(String id) {
        GearInfo g = GearSystem.getInstance().getGear(id);
        assertTrue(g != null, "gear exists: " + id);
        return g;
    }

    @Test
    @DisplayName("Each name boosts its agreed stat at every rarity")
    void nameDecidesStat() {
        String[][] table = {
            { "wing_1", "BULLET_SIZE" }, { "wing_2", "MOVE_SPEED" },
            { "wing_3", "FIRE_RATE" }, { "wing_4", "BULLET_SPEED" },
            { "engine_1", "FIRE_RATE" }, { "engine_2", "BULLET_SPEED" },
            { "engine_3", "BULLET_SIZE" }, { "engine_4", "MOVE_SPEED" },
            { "thrusters_1", "MOVE_SPEED" }, { "thrusters_2", "FIRE_RATE" },
            { "thrusters_3", "BULLET_SPEED" }, { "thrusters_4", "BULLET_SIZE" } };
        for (String[] row : table)
            for (String rarity : new String[] { "common", "rare", "epic" })
                assertEquals(GearStat.valueOf(row[1]),
                        gear(row[0] + "_" + rarity).stat, row[0] + "_" + rarity);
    }

    @Test
    @DisplayName("Set pieces boost their slot's stat")
    void setPiecesUseSlotStat() {
        for (String set : new String[] { "set_a", "set_b" })
            for (String rarity : new String[] { "epic", "legendary" }) {
                assertEquals(GearStat.BULLET_SIZE, gear(set + "_wing_" + rarity).stat);
                assertEquals(GearStat.FIRE_RATE, gear(set + "_engine_" + rarity).stat);
                assertEquals(GearStat.MOVE_SPEED, gear(set + "_thrusters_" + rarity).stat);
            }
    }

    @Test
    @DisplayName("Bonus grows with rarity, and every gear has one")
    void bonusPerRarity() {
        assertEquals(0.10, gear("wing_1_common").statBonus, 1e-9);
        assertEquals(0.20, gear("wing_1_rare").statBonus, 1e-9);
        assertEquals(0.30, gear("wing_1_epic").statBonus, 1e-9);
        assertEquals(0.40, gear("set_a_wing_legendary").statBonus, 1e-9);
        assertEquals(0.05, gear("engine_1_common").statBonus, 1e-9);
        assertEquals(0.15, gear("thrusters_1_epic").statBonus, 1e-9);
        assertEquals(0.20, gear("set_b_thrusters_legendary").statBonus, 1e-9);
        for (GearInfo g : GearSystem.getInstance().getAllGear())
            assertTrue(g.statBonus > 0, "every gear gives a bonus: " + g.id);
    }

    @Test
    @DisplayName("Boundary: a +5% speed bonus still moves the ship further")
    void decimalSpeedAddsUp() {
        Ship plain = new Ship(100, 600, Ship.ShipType.STANDARD);
        Ship geared = new Ship(100, 600, Ship.ShipType.STANDARD);
        geared.setGearBonuses(0.05, 0, 0, 0);
        for (int i = 0; i < 20; i++) {
            plain.moveRight();
            geared.moveRight();
        }
        assertEquals(140, plain.getPositionX(), "speed 2 for 20 frames");
        assertEquals(142, geared.getPositionX(), "speed 2.1 for 20 frames");
    }

    @Test
    @DisplayName("Boundary: a +5% speed bonus counts for up/down moves too")
    void decimalSpeedVertical() {
        Ship geared = new Ship(100, 600, Ship.ShipType.STANDARD);
        geared.setGearBonuses(0.05, 0, 0, 0);
        int moved = 0;
        for (int i = 0; i < 20; i++)
            moved += geared.nextVerticalStep();
        assertEquals(42, moved, "speed 2.1 for 20 frames");
    }

    @Test
    @DisplayName("Each bullet-speed rarity adds one pixel a frame")
    void bulletSpeedSteps() {
        int[] expected = { -7, -8, -9 };
        Rarity[] rarities = { Rarity.COMMON, Rarity.RARE, Rarity.EPIC };
        for (int i = 0; i < rarities.length; i++) {
            Ship ship = new Ship(200, 600, Ship.ShipType.STANDARD);
            ship.setGearBonuses(0, 0, 0,
                    gear("wing_4_" + rarities[i].name().toLowerCase()).statBonus);
            Set<Bullet> bullets = new HashSet<>();
            assertTrue(ship.shoot(bullets), "ship can shoot");
            for (Bullet b : bullets)
                assertEquals(expected[i], b.getSpeed(), rarities[i].name());
        }
    }
}
