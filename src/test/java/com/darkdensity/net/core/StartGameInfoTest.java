package com.darkdensity.net.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.darkdensity.setting.Constant.Difficulty;
import com.darkdensity.setting.Constant.GameMode;
import com.darkdensity.setting.Constant.PlayerRole;

class StartGameInfoTest {

    @Test
    void startConfigSurvivesSerialization() throws Exception {
        ArrayList<String> players = new ArrayList<>(
                List.of("Host", "Client"));
        HashMap<String, PlayerRole> roles = new HashMap<>();
        roles.put("Host", PlayerRole.SURVIVOR);
        roles.put("Client", PlayerRole.ZOMBIE);
        StartGameInfo info = new StartGameInfo(GameMode.VERSUS, 7, 99L, true,
                false, Difficulty.HARD, players, roles, false, false);

        Object restored = NetUtil.deserialize(NetUtil.serialize(info));
        assertTrue(restored instanceof StartGameInfo);
        StartGameInfo copy = (StartGameInfo) restored;
        assertEquals(GameMode.VERSUS, copy.getGameMode());
        assertEquals(7, copy.getGameTimeMinutes());
        assertEquals(99L, copy.getSeed());
        assertTrue(copy.isFullReveal());
        assertEquals(Difficulty.HARD, copy.getDifficulty());
        assertEquals(players, copy.getPlayers());
        assertEquals(roles, copy.getRoles());
    }

    @Test
    void nameAssignmentAndGameBeginAreSerializable() throws Exception {
        PlayerNameAssignment assignment = (PlayerNameAssignment) NetUtil
                .deserialize(NetUtil.serialize(new PlayerNameAssignment("Bowie (2)")));
        assertNotNull(assignment);
        assertEquals("Bowie (2)", assignment.getName());
        assertNotNull(NetUtil.deserialize(NetUtil.serialize(new GameBegin())));
    }
}
