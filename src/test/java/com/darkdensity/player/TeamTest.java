package com.darkdensity.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.darkdensity.setting.Constant.PlayerRole;

class TeamTest {

    @Test
    void resourcesCanBeAddedAndSpent() {
        Team team = new Team(10, 20, 30, PlayerRole.SURVIVOR);
        team.addFood(5);
        team.minusFood(3);
        team.addWood(7);
        team.addIron(4);
        team.minusIron(2);

        assertEquals(12, team.getFood());
        assertEquals(27, team.getWood());
        assertEquals(32, team.getIron());
        assertEquals(PlayerRole.SURVIVOR, team.getPlayerRole());
    }
}
