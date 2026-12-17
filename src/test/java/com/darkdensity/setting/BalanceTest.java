package com.darkdensity.setting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.darkdensity.tile.Building;

class BalanceTest {

    @Test
    void survivorsOutgunZombies() {
        assertTrue(Config.SURVIVOR1_ATTACK > Config.ZOMBIE1_ATTACK);
        assertTrue(Config.SURVIVOR2_ATTACK > Config.ZOMBIE1_ATTACK);
    }

    @Test
    void initialZombiePressureIsSmallAndCapped() {
        assertEquals(5, Config.INITIAL_ZOMBIE_COUNT);
        assertTrue(Config.MAX_ZOMBIES <= 20);
        assertTrue(Config.ZOMBIE_AGGRO_RANGE < Config.ZOMBIE_LEASH_RANGE);
    }

    @Test
    void someBuildingsAreSafeHouses() {
        assertTrue(Building.isSafeHouseName("building_22"));
        assertFalse(Building.isSafeHouseName("building_1"));
    }
}
