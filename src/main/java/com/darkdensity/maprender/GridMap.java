package com.darkdensity.maprender;

import java.awt.Point;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import com.darkdensity.core.GridMapManager;
import com.darkdensity.setting.Config;
import com.darkdensity.util.ResourcePaths;
import com.darkdensity.setting.Constant;
import com.darkdensity.tile.Barricade;
import com.darkdensity.tile.Sprite;
import com.darkdensity.tile.Tile;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * 
* @ClassName: GridMap
* @Description: GridMap is the matrix of the grid, 
* it contains the information of the map
* @author Team A1
* @date 19 Mar 2014 15:52:07
 */

public class GridMap {
	private static HashMap<Point, Grid> map;

	private static boolean completed = false;
	private static int maxTileX = 0;
	private static int maxTileY = 0;
	private static Set<Point> reachable = new HashSet<Point>();

	/**
	 * 
	* <p>Title: </p>
	* <p>Description: </p> Construct a new grid map from json file 
	* @throws FileNotFoundException
	* @throws IOException
	 */
	public GridMap() throws FileNotFoundException, IOException {
		map = new HashMap<Point, Grid>();
		maxTileX = 0;
		maxTileY = 0;
		readMapJSON("road.json");
		computeReachable();
		completed = true;
	}

	/**
	 * 
	* @Title: getGrid 
	* @Description: get the grid 
	* @param @param tileX
	* @param @param tileY
	* @param @return
	* @return Grid    
	* @throws
	 */
	public static Grid getGrid(int tileX, int tileY) {
		if (map == null) {
			return null;
		}
		return map.get(new Point(tileX, tileY));
	}

	/** Whether the cell is a road cell that is not currently blocked. */
	public static boolean isWalkable(int tileX, int tileY) {
		Grid grid = getGrid(tileX, tileY);
		return grid != null && !grid.isBlocked();
	}

	public static int getMaxTileX() {
		return maxTileX;
	}

	public static int getMaxTileY() {
		return maxTileY;
	}

	/**
	 * 
	* @Title: getGrids 
	* @Description: get grids form tile x to tile y
	* @param @param tileX  start x of tile
	* @param @param tileY  end x of tile
	* @param @return
	* @return ArrayList<Tile>    
	* @throws
	 */
	public ArrayList<Tile> getGrids(int tileX, int tileY) {
		ArrayList<Tile> surroundingList = new ArrayList<Tile>();
		for (int x = tileX - 50; x <= tileX + 50; x++) {
			for (int y = tileY - 50; y <= tileY + 50; y++) {
				Grid suroundGrid = getGrid(x, y);
				if (suroundGrid != null) {
					surroundingList.addAll(suroundGrid);
				}
			}
		}
		return surroundingList;

	}

	/**
	 * 
	* @Title: getRandomPoint 
	* @Description: Get random point on the map
	* @param @return
	* @return Point    
	* @throws
	 */
	public Point getRandomPoint() {
		return getRandomPoint(new Random());
	}

	/**
	 * Picks a deterministic random road cell using the supplied random
	 * generator. The candidate list is sorted so that every peer choosing from
	 * the same seed selects the same cell.
	 */
	public Point getRandomPoint(Random random) {
		Collection<Point> candidates = reachable.isEmpty() ? map.keySet()
				: reachable;
		ArrayList<Point> points = new ArrayList<Point>(candidates);
		Collections.sort(points, (a, b) -> a.x != b.x
				? Integer.compare(a.x, b.x) : Integer.compare(a.y, b.y));
		return points.get(random.nextInt(points.size()));
	}

	/**
	 * Finds all road cells connected to the survivor starting area. Units and
	 * random spawns must stay in this component or they would be unable to
	 * meet. The graph treats orthogonal neighbors as connected, matching the
	 * movement rules where diagonal steps require both adjacent cells.
	 */
	private static void computeReachable() {
		reachable = new HashSet<Point>();
		if (map == null || map.isEmpty()) {
			return;
		}
		Point seed = map.containsKey(new Point(218, 101)) ? new Point(218, 101)
				: map.keySet().iterator().next();
		ArrayDeque<Point> queue = new ArrayDeque<Point>();
		reachable.add(seed);
		queue.add(seed);
		int[][] directions = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
		while (!queue.isEmpty()) {
			Point current = queue.poll();
			for (int[] direction : directions) {
				Point next = new Point(current.x + direction[0],
						current.y + direction[1]);
				if (map.containsKey(next) && reachable.add(next)) {
					queue.add(next);
				}
			}
		}
	}

	/** Whether the cell is part of the main connected road network. */
	public static boolean isReachable(int tileX, int tileY) {
		return reachable.contains(new Point(tileX, tileY));
	}

	private static Point findClosestReachableTile(int tileX, int tileY) {
		Point best = null;
		long bestDistance = Long.MAX_VALUE;
		for (Point point : reachable) {
			long dx = point.x - tileX;
			long dy = point.y - tileY;
			long distance = dx * dx + dy * dy;
			if (distance < bestDistance
					|| (distance == bestDistance && best != null
							&& (point.x < best.x || (point.x == best.x
									&& point.y < best.y)))) {
				bestDistance = distance;
				best = point;
			}
		}
		return best;
	}
	/**
	 * 
	* @Title: getRandomGrid 
	* @Description:Get random grid at the grid map
	* @param @return
	* @return Grid    
	* @throws
	 */
	public Grid getRandomGrid() {
		Random random = new Random();
		Object[] gridArrGrids = map.values().toArray();
		int randInt = random.nextInt(gridArrGrids.length);
		return (Grid) gridArrGrids[randInt];

	}
	/**
	 * 
	* @Title: add 
	* @Description: add a tile to the grid map
	* @param @param tile
	* @return void    
	* @throws
	 */
	static public synchronized void add(Tile tile) {
		if (tile instanceof Barricade) {
			ArrayList<Point> blockingArea = ((Barricade) tile)
					.getBlockingArea();
			for (Point point : blockingArea) {
				Point tilePoint = GridMapManager.pxToTile(point.x, point.y);
				Grid grid = map.get(tilePoint);
				grid.add(tile);
				grid.block();
			}
		} else {
			Point tilePoint = GridMapManager.pxToTile(tile.getX(), tile.getY());
			map.get(tilePoint).add(tile);
		}
	}
	
	/**
	 * 
	* @Title: remove 
	* @Description: remove the tile form the grid map
	* @param @param tile
	* @return void    
	* @throws
	 */
	static public synchronized void remove(Tile tile) {
		if (tile instanceof Barricade) {
			ArrayList<Point> blockingArea = ((Barricade) tile)
					.getBlockingArea();
			for (Point point : blockingArea) {
				Point tilePoint = GridMapManager.pxToTile(point.x, point.y);
				Grid grid = map.get(tilePoint);
				if (grid != null) {
					grid.remove(tile);
					grid.release();
				}
			}
		} else {
			Point tilePoint = GridMapManager.pxToTile(tile.getX(), tile.getY());
			Grid grid = map.get(tilePoint);
			if (grid != null) {
				grid.remove(tile);
			}
		}
	}


	/**
	 * 
	* @Title: updateGrid 
	* @Description: update the sprite form previous position point 
	* to current position point 
	* @param @param s
	* @param @param prevPosPoint
	* @return void    
	* @throws
	 */
	public void updateGrid(Sprite s, Point prevPosPoint) {
		Grid prevGrid = getGrid(GridMapManager.pxToTileX(prevPosPoint.x),
				GridMapManager.pxToTileY(prevPosPoint.y));
		Grid curGrid = getGrid(GridMapManager.pxToTileX(s.getX()),
				GridMapManager.pxToTileY(s.getY()));
		if (prevGrid == curGrid)
			return;
		if (prevGrid != null && curGrid != null) {
			prevGrid.remove(s);
			curGrid.add(s);
		}
	}
	
	/**
	 * 
	* @Title: readMapJSON 
	* @Description: read the json file and initialize the grid map
	* @param @param mapPath
	* @param @throws FileNotFoundException
	* @param @throws IOException
	* @return void    
	* @throws
	 */
	public void readMapJSON(String mapPath) throws FileNotFoundException, IOException {
		try (FileReader reader = new FileReader(ResourcePaths.resolveFile(Config.JSON_PATH + mapPath))) {
			JsonObject jsonObject = JsonParser.parseReader(reader).getAsJsonObject();
			JsonArray roads = jsonObject.getAsJsonArray("road");
			for (JsonElement element : roads) {
				JsonObject point = element.getAsJsonObject();
				int x = point.get("x").getAsInt();
				int y = point.get("y").getAsInt();
				map.put(new Point(x, y), new Grid());
				maxTileX = Math.max(maxTileX, x);
				maxTileY = Math.max(maxTileY, y);
			}
		}
	}

	/**
	 * 
	* @Title: isCompleted 
	* @Description: tell whether the grid map has finished loading
	* @param @return
	* @return boolean    
	* @throws
	 */
	public static boolean isCompleted() {
		return completed;
	}

	/**
	 * 
	* @Title: getMap 
	* @Description: get the grip map
	* @param @return
	* @return HashMap<Point,Grid>    
	* @throws
	 */
	public static HashMap<Point, Grid> getMap() {
		return map;
	}
	
	/**
	 * 
	* @Title: getClosestPoint 
	* @Description: get the closest point
	* @param @param x
	* @param @param y
	* @param @return
	* @return Point    
	* @throws
	 */
	public Point getClosestPoint(int x, int y) {
		Point origin = GridMapManager.pxToTile(x, y);
		Point best = null;
		if (!reachable.isEmpty()) {
			if (reachable.contains(origin)) {
				best = origin;
			} else {
				best = findClosestReachableTile(origin.x, origin.y);
			}
		}
		if (best == null) {
			best = findNearestWalkableTile(origin.x, origin.y);
		}
		if (best == null) {
			return null;
		}
		return new Point(best.x * Constant.TILE_WIDTH,
				best.y * Constant.TILE_HEIGHT);
	}

	/**
	 * Finds the nearest road cell to a tile position, preferring cells that are
	 * not blocked. Searches nearby rings first and falls back to scanning the
	 * whole map so callers never loop forever when the requested tile is not a
	 * road tile.
	 */
	public static Point findNearestWalkableTile(int tileX, int tileY) {
		if (isWalkable(tileX, tileY)) {
			return new Point(tileX, tileY);
		}
		int maxRadius = Math.max(getMaxTileX(), getMaxTileY()) + 1;
		for (int radius = 1; radius <= maxRadius; radius++) {
			Point best = null;
			long bestDistance = Long.MAX_VALUE;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dy = -radius; dy <= radius; dy++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) {
						continue;
					}
					int nx = tileX + dx;
					int ny = tileY + dy;
					if (isWalkable(nx, ny)) {
						long distance = (long) dx * dx + (long) dy * dy;
						if (distance < bestDistance) {
							bestDistance = distance;
							best = new Point(nx, ny);
						}
					}
				}
			}
			if (best != null) {
				return best;
			}
		}
		return null;
	}

	/**
	 * 
	* @Title: blockInBetween 
	* @Description: see whether it is walkable between two ponit
	* @param @param bPoint  beigin point
	* @param @param ePoint	end point
	* @param @param size	
	* @param @return
	* @return boolean    
	* @throws
	 */
	public boolean blockInBetween(Point bPoint, Point ePoint, int size) {

		if (size == 1 || size == 0)
			return false;
		if (size == 2) {
			int middlePointX = (bPoint.x / 16 + ePoint.x / 16) / 2;
			int middlePointY = (bPoint.y / 16 + ePoint.y / 16) / 2;
			
			return (getGrid(middlePointX, middlePointY) == null || getGrid(middlePointX, middlePointY).isBlocked());

		}
		double Vx = (double)(ePoint.x - bPoint.x) / size;
		double Vy = (double)(ePoint.y - bPoint.y) / size;

		for (int i = 0; i < size - 1; i++) {
			int tmpgridX = (int) (bPoint.x + Vx*i)/16;
			int tmpgridY = (int) (bPoint.y + Vy*i)/16;
			if (getGrid(tmpgridX, tmpgridY) == null
					|| getGrid(tmpgridX, tmpgridY).isBlocked())
				return true;
		}
		return false;
	}
	
	/** Northern road entry used as the zombie spawn point. */
	public Point getZombieBasePoint() {
		return new Point(248, 1);
	}
	
}
