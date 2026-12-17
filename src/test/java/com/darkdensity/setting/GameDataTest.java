package com.darkdensity.setting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;

import org.junit.jupiter.api.Test;

import com.darkdensity.maprender.GridMap;

/**
 * Verifies that the shipped map data can be parsed with the current JSON library.
 */
class GameDataTest {

    @Test
    void roadGridLoads() throws Exception {
        GridMap gridMap = new GridMap();

        assertTrue(GridMap.isCompleted());
        assertFalse(GridMap.getMap().isEmpty());
        Point randomPoint = gridMap.getRandomPoint();
        assertNotNull(randomPoint);
        assertNotNull(GridMap.getGrid(randomPoint.x, randomPoint.y));
    }

    @Test
    void barricadeBlocksAndRoadGraphLoad() throws Exception {
        Constant.initBarricadeConfig();
        assertEquals(2, Constant.LB_BLOCKINGAREA.size());
        assertEquals(2, Constant.SB_BLOCKINGAREA.size());
        assertFalse(Constant.LB_BLOCKINGAREA
                .get(com.darkdensity.setting.Constant.BarricadeDirection.LEFT).isEmpty());

        Constant.initAStarNode();
        assertFalse(Constant.ASTAR_NODES.isEmpty());
        assertTrue(Constant.ASTAR_NODES.values().stream()
                .allMatch(neighbours -> !neighbours.isEmpty()));
    }
}
