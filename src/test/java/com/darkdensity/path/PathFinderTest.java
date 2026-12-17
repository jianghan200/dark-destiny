package com.darkdensity.path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.darkdensity.maprender.GridMap;

class PathFinderTest {

    @BeforeEach
    void loadGridMap() throws Exception {
        new GridMap();
    }

    @Test
    void findsRouteBetweenRoadCells() {
        List<Point> path = PathFinder.findPath(218 * 16 + 8, 101 * 16 + 8,
                240 * 16 + 8, 96 * 16 + 8);
        assertFalse(path.isEmpty());
        Point last = path.get(path.size() - 1);
        assertTrue(Math.abs(last.x - (240 * 16 + 8)) <= 16);
        assertTrue(Math.abs(last.y - (96 * 16 + 8)) <= 16);
        for (Point waypoint : path) {
            int tx = Math.floorDiv(waypoint.x, 16);
            int ty = Math.floorDiv(waypoint.y, 16);
            assertTrue(GridMap.isWalkable(tx, ty),
                    "waypoint outside road: " + waypoint);
        }
    }

    @Test
    void routesAroundBlockedCell() {
        List<Point> baseline = PathFinder.findPath(218 * 16 + 8, 101 * 16 + 8,
                240 * 16 + 8, 96 * 16 + 8);
        assertTrue(baseline.size() > 2);
        Point blocked = baseline.get(baseline.size() / 2);
        Point blockedTile = new Point(Math.floorDiv(blocked.x, 16),
                Math.floorDiv(blocked.y, 16));
        GridMap.getGrid(blockedTile.x, blockedTile.y).block();
        try {
            List<Point> detour = PathFinder.findPath(218 * 16 + 8,
                    101 * 16 + 8, 240 * 16 + 8, 96 * 16 + 8);
            assertFalse(detour.isEmpty());
            for (Point waypoint : detour) {
                int tx = Math.floorDiv(waypoint.x, 16);
                int ty = Math.floorDiv(waypoint.y, 16);
                assertFalse(tx == blockedTile.x && ty == blockedTile.y);
                assertTrue(GridMap.isWalkable(tx, ty));
            }
        } finally {
            GridMap.getGrid(blockedTile.x, blockedTile.y).release();
        }
    }

    @Test
    void snapsOffRoadDestinationToNearestRoadCell() {
        List<Point> path = PathFinder.findPath(218 * 16 + 8, 101 * 16 + 8,
                4059, 1497);
        assertFalse(path.isEmpty());
        Point last = path.get(path.size() - 1);
        int tx = Math.floorDiv(last.x, 16);
        int ty = Math.floorDiv(last.y, 16);
        assertTrue(GridMap.isWalkable(tx, ty));
        assertNotNull(GridMap.getGrid(tx, ty));
    }
}
