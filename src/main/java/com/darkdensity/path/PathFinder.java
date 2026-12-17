package com.darkdensity.path;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

import com.darkdensity.maprender.GridMap;
import com.darkdensity.setting.Constant;

/**
 * Grid based A* path finding over the map's road cells.
 *
 * <p>Units are positioned in pixels. The path returned contains pixel
 * waypoints: the centers of the road cells along the route, followed by the
 * requested destination when it lies on a walkable cell. Destinations that
 * are not walkable (for example a building center) are routed to the nearest
 * walkable cell; the caller stops on contact with its target before reaching
 * that final point.</p>
 */
public final class PathFinder {

	private static final int STRAIGHT_COST = 10;
	private static final int DIAGONAL_COST = 14;
	private static final int[] DX = { 1, -1, 1, -1, 1, -1, 0, 0 };
	private static final int[] DY = { 1, 1, -1, -1, 0, 0, 1, -1 };
	private static final boolean[] DIAGONAL = { true, true, true, true, false,
			false, false, false };

	private static int width;
	private static int height;
	private static int[] gScore;
	private static int[] parent;
	private static int[] visitStamp;
	private static int[] closedStamp;
	private static int stamp;

	private PathFinder() {
	}

	/**
	 * Finds a route from the current pixel position to the target pixel
	 * position. Returns an empty list when no route exists.
	 */
	public static synchronized List<Point> findPath(int startX, int startY,
			int targetX, int targetY) {
		if (!GridMap.isCompleted() || GridMap.getMap() == null) {
			return Collections.emptyList();
		}
		ensureBuffers();
		Point startTile = toTile(startX, startY);
		Point targetTile = toTile(targetX, targetY);
		boolean startWalkable = GridMap.isWalkable(startTile.x, startTile.y);
		boolean targetWalkable = GridMap.isWalkable(targetTile.x, targetTile.y);

		Point startCell = startWalkable ? new Point(startTile)
				: GridMap.findNearestWalkableTile(startTile.x, startTile.y);
		Point goalCell = targetWalkable ? new Point(targetTile)
				: GridMap.findNearestWalkableTile(targetTile.x, targetTile.y);
		if (startCell == null || goalCell == null) {
			return Collections.emptyList();
		}

		List<Point> cells = search(startCell, goalCell);
		if (cells.isEmpty()) {
			return Collections.emptyList();
		}

		ArrayList<Point> waypoints = new ArrayList<Point>();
		if (!startWalkable) {
			addIfNotClose(waypoints, center(startCell.x, startCell.y), startX,
					startY);
		}
		int lastInterior = cells.size() - 1;
		for (int i = 1; i <= lastInterior; i++) {
			Point cell = cells.get(i);
			if (targetWalkable && i == lastInterior) {
				break;
			}
			addIfNotClose(waypoints, center(cell.x, cell.y), startX, startY);
		}
		if (targetWalkable) {
			addIfNotClose(waypoints, new Point(targetX, targetY), startX, startY);
		} else if (cells.size() == 1) {
			// The nearest walkable cell is the cell we are already in.
			addIfNotClose(waypoints, center(goalCell.x, goalCell.y), startX,
					startY);
		}
		return waypoints;
	}

	private static void addIfNotClose(List<Point> points, Point point,
			int currentX, int currentY) {
		if (points.isEmpty()) {
			if (Math.abs(point.x - currentX) > 1
					|| Math.abs(point.y - currentY) > 1) {
				points.add(point);
			}
			return;
		}
		Point last = points.get(points.size() - 1);
		if (!last.equals(point)) {
			points.add(point);
		}
	}

	private static List<Point> search(Point start, Point goal) {
		int startIdx = index(start.x, start.y);
		int goalIdx = index(goal.x, goal.y);
		nextStamp();
		PriorityQueue<Node> open = new PriorityQueue<Node>();
		touch(startIdx);
		gScore[startIdx] = 0;
		parent[startIdx] = -1;
		open.add(new Node(startIdx, 0, heuristic(start.x, start.y, goal.x,
				goal.y)));
		while (!open.isEmpty()) {
			Node current = open.poll();
			if (closedStamp[current.idx] == stamp) {
				continue;
			}
			if (current.g != gScore[current.idx]) {
				continue;
			}
			closedStamp[current.idx] = stamp;
			if (current.idx == goalIdx) {
				return reconstruct(goalIdx);
			}
			int cx = current.idx % width;
			int cy = current.idx / width;
			for (int i = 0; i < DX.length; i++) {
				int nx = cx + DX[i];
				int ny = cy + DY[i];
				if (!isWalkable(nx, ny)) {
					continue;
				}
				if (DIAGONAL[i]
						&& (!isWalkable(cx + DX[i], cy)
								|| !isWalkable(cx, cy + DY[i]))) {
					continue;
				}
				int nextIdx = index(nx, ny);
				if (closedStamp[nextIdx] == stamp) {
					continue;
				}
				int nextG = current.g
						+ (DIAGONAL[i] ? DIAGONAL_COST : STRAIGHT_COST);
				if (visitStamp[nextIdx] != stamp
						|| nextG < gScore[nextIdx]) {
					touch(nextIdx);
					gScore[nextIdx] = nextG;
					parent[nextIdx] = current.idx;
					open.add(new Node(nextIdx, nextG,
							nextG + heuristic(nx, ny, goal.x, goal.y)));
				}
			}
		}
		return Collections.emptyList();
	}

	private static List<Point> reconstruct(int goalIdx) {
		ArrayList<Point> cells = new ArrayList<Point>();
		int current = goalIdx;
		while (current != -1) {
			cells.add(new Point(current % width, current / width));
			current = parent[current];
		}
		Collections.reverse(cells);
		return cells;
	}

	private static int heuristic(int x, int y, int gx, int gy) {
		int dx = Math.abs(x - gx);
		int dy = Math.abs(y - gy);
		int diagonal = Math.min(dx, dy);
		return STRAIGHT_COST * (dx + dy)
				+ (DIAGONAL_COST - 2 * STRAIGHT_COST) * diagonal;
	}

	private static boolean isWalkable(int tileX, int tileY) {
		return tileX >= 0 && tileY >= 0 && tileX < width && tileY < height
				&& GridMap.isWalkable(tileX, tileY);
	}

	private static void ensureBuffers() {
		int requiredWidth = GridMap.getMaxTileX() + 1;
		int requiredHeight = GridMap.getMaxTileY() + 1;
		if (width == requiredWidth && height == requiredHeight
				&& gScore != null) {
			return;
		}
		width = requiredWidth;
		height = requiredHeight;
		int size = width * height;
		gScore = new int[size];
		parent = new int[size];
		visitStamp = new int[size];
		closedStamp = new int[size];
		stamp = 0;
	}

	private static void nextStamp() {
		stamp++;
		if (stamp == Integer.MAX_VALUE) {
			java.util.Arrays.fill(visitStamp, 0);
			java.util.Arrays.fill(closedStamp, 0);
			stamp = 1;
		}
	}

	private static void touch(int idx) {
		if (visitStamp[idx] != stamp) {
			visitStamp[idx] = stamp;
			gScore[idx] = Integer.MAX_VALUE;
			parent[idx] = -1;
		}
	}

	private static int index(int tileX, int tileY) {
		return tileY * width + tileX;
	}

	private static Point toTile(int x, int y) {
		return new Point(Math.floorDiv(x, Constant.TILE_WIDTH),
				Math.floorDiv(y, Constant.TILE_HEIGHT));
	}

	private static Point center(int tileX, int tileY) {
		return new Point(tileX * Constant.TILE_WIDTH
				+ Constant.TILE_WIDTH / 2, tileY * Constant.TILE_HEIGHT
				+ Constant.TILE_HEIGHT / 2);
	}

	private static final class Node implements Comparable<Node> {
		final int idx;
		final int g;
		final int f;

		Node(int idx, int g, int f) {
			this.idx = idx;
			this.g = g;
			this.f = f;
		}

		@Override
		public int compareTo(Node other) {
			return Integer.compare(f, other.f);
		}
	}
}
