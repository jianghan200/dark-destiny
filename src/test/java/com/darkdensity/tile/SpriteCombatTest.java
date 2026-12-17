package com.darkdensity.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import com.darkdensity.setting.Constant.PlayerRole;

class SpriteCombatTest {

    /** Minimal sprite that does not load images or touch a tile manager. */
    private static class TestSprite extends Sprite {
        private int destroyCalls;

        TestSprite(PlayerRole role) throws IOException {
            super();
            this.role = role;
            this.maxHealth = 100;
            this.health = 100;
        }

        @Override
        public void destroyTile() {
            destroyCalls++;
        }

        int destroyCalls() {
            return destroyCalls;
        }
    }

    @Test
    void survivorAttackDamagesZombieTarget() throws Exception {
        TestSprite zombie = new TestSprite(PlayerRole.ZOMBIE);
        zombie.progressUpdate(40);
        assertEquals(60, zombie.getHealth());
    }

    @Test
    void zombieAttackDamagesSurvivorTarget() throws Exception {
        TestSprite survivor = new TestSprite(PlayerRole.SURVIVOR);
        survivor.progressUpdate(-70);
        assertEquals(30, survivor.getHealth());
    }

    @Test
    void lethalDamageMarksDestroyedOnce() throws Exception {
        TestSprite survivor = new TestSprite(PlayerRole.SURVIVOR);
        survivor.progressUpdate(-150);
        assertEquals(0, survivor.getHealth());
        assertTrue(survivor.isDestroyed());
        assertEquals(1, survivor.destroyCalls());

        survivor.progressUpdate(-150);
        assertEquals(0, survivor.getHealth());
        assertEquals(1, survivor.destroyCalls());
        assertFalse(survivor.getHealth() > 0);
    }

    @Test
    void defenseReducesIncomingDamage() throws Exception {
        TestSprite survivor = new TestSprite(PlayerRole.SURVIVOR);
        survivor.defense = 50;
        survivor.progressUpdate(-70);
        assertEquals(65, survivor.getHealth());
    }

    @Test
    void defenseReductionIsCappedAtEightyPercent() throws Exception {
        TestSprite survivor = new TestSprite(PlayerRole.SURVIVOR);
        survivor.defense = 500;
        survivor.progressUpdate(-100);
        assertEquals(80, survivor.getHealth());
    }

    @Test
    void healingCannotExceedMaximum() throws Exception {
        TestSprite zombie = new TestSprite(PlayerRole.ZOMBIE);
        zombie.progressUpdate(-500);
        assertEquals(100, zombie.getHealth());
    }
}
