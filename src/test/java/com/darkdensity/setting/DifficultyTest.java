package com.darkdensity.setting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.darkdensity.setting.Constant.Difficulty;

class DifficultyTest {

    private final Difficulty previous = Config.DIFFICULTY;

    @AfterEach
    void restore() {
        Config.DIFFICULTY = previous;
    }

    @Test
    void harderLevelsSpawnFasterAndStrongerZombies() {
        Config.DIFFICULTY = Difficulty.EASY;
        long easyInterval = Config.getZombieGenerationInterval();
        double easyHealth = Config.getZombieHealthMultiplier();
        double easyAttack = Config.getZombieAttackMultiplier();

        Config.DIFFICULTY = Difficulty.NORMAL;
        assertEquals(Config.ZOMBIE_GENERATION_TIME,
                Config.getZombieGenerationInterval());
        assertEquals(1.0, Config.getZombieHealthMultiplier());
        assertEquals(1.0, Config.getZombieAttackMultiplier());

        Config.DIFFICULTY = Difficulty.HARD;
        long hardInterval = Config.getZombieGenerationInterval();
        assertTrue(hardInterval < easyInterval);
        assertTrue(Config.getZombieHealthMultiplier() > easyHealth);
        assertTrue(Config.getZombieAttackMultiplier() > easyAttack);

        Config.DIFFICULTY = Difficulty.IMPOSSIBLE;
        assertTrue(Config.getZombieGenerationInterval() < hardInterval);
        assertTrue(Config.getZombieHealthMultiplier() > 1.2);
    }
}
