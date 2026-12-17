package com.darkdensity.maprender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GridMapDeterminismTest {

    private GridMap gridMap;

    @BeforeEach
    void load() throws Exception {
        gridMap = new GridMap();
    }

    @Test
    void seededRandomPointsAreRepeatable() {
        Random first = new Random(12345L);
        Random second = new Random(12345L);
        for (int i = 0; i < 25; i++) {
            Point a = gridMap.getRandomPoint(first);
            Point b = gridMap.getRandomPoint(second);
            assertEquals(a, b);
            assertTrue(GridMap.isReachable(a.x, a.y));
        }
    }

    @Test
    void closestPointStaysOnReachableMainRoad() {
        Point closest = gridMap.getClosestPoint(4059, 1497);
        int tileX = closest.x / 16;
        int tileY = closest.y / 16;
        assertTrue(GridMap.isReachable(tileX, tileY));
        assertTrue(GridMap.isWalkable(tileX, tileY));
    }
}
