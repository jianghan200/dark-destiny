package com.darkdensity.tile;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import com.darkdensity.core.GameWorld;
import com.darkdensity.core.GridMapManager;
import com.darkdensity.path.PathFinder;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant;
import com.darkdensity.setting.Constant.Direction;
import com.darkdensity.setting.Constant.PlayerRole;
import com.darkdensity.setting.Constant.SpriteState;
import com.darkdensity.sound.Sound;

/**
 * Base class for movable units. Paths are computed synchronously with a grid
 * A* over the road cells and consumed one waypoint at a time during the game
 * update on the Swing event dispatch thread.
 */
public abstract class Sprite extends Tile {

	protected SpriteState state;
	protected Direction direction;
	protected HashMap<SpriteState, Animation> animations;
	protected Animation currentAnimation;
	protected int x, y;
	protected int vx, vy;
	protected int dx, dy;
	protected int attack, speed;
	protected Tile targetTile;
	protected Sound sound;
	protected String sound_die_path;
	protected String sound_attack_path;
	protected String sound_wlak_path;

	protected int STEP_VELOCITY;
	protected boolean stop = true;
	protected long timerCounter = 0;
	private static final long TARGET_CHASE_INTERVAL = 400;
	private long targetChaseTimer = 0;

	private List<Point> path = Collections.emptyList();
	private int pathIndex;
	private Point nextPoint;

	public Sprite() throws IOException {
		super();
		this.x = 0;
		this.y = 0;
		this.dx = 0;
		this.dy = 0;
		this.direction = Direction.SOUTH;
		this.setLocation(x, y);
		this.animations = new HashMap<SpriteState, Animation>();
	}

	protected void initAnimation(String filePath, Boolean friend) {
		String highlight = "_highlight_" + ((friend) ? "green" : "red")
				+ ".png";
		if (Config.IS_COLOR_BLIND_MODE) {
			highlight = "_highlight_" + ((friend) ? "sky" : "orange")
					+ ".png";
		}
		animations.put(SpriteState.MOVE, new Animation(
				filePath + "walking.png", filePath + "walking" + highlight, 8,
				8));
		animations.put(SpriteState.DEAD, new Animation(filePath + "dead.png",
				filePath + "dead" + highlight, 8, 1));
		setState(SpriteState.MOVE);
		this.tileWidth = this.getImage().getWidth();
		this.tileHeight = this.getImage().getHeight();
		this.setSize(tileWidth, tileHeight);
	}

	public Point getNextPoint() {
		return nextPoint;
	}

	public void stop() {
		this.stop = true;
		vx = 0;
		vy = 0;
		path = Collections.emptyList();
		pathIndex = 0;
		nextPoint = null;
		dx = x;
		dy = y;
		if (currentAnimation != null) {
			currentAnimation.stop();
		}
	}

	public Animation getAnimation() {
		return currentAnimation;
	}

	@Override
	public int getX() {
		return x;
	}

	@Override
	public int getY() {
		return y;
	}

	@Override
	public void setX(int x) {
		this.x = x;
		this.dx = x;
		this.setLocation(x, y);
		nextPoint = new Point(x, y);
	}

	@Override
	public void setY(int y) {
		this.y = y;
		this.dy = y;
		this.setLocation(x, y);
		nextPoint = new Point(x, y);
	}

	public int getVx() {
		return vx;
	}

	public int getVy() {
		return vy;
	}

	public void setVx(int vx) {
		this.vx = vx;
	}

	public void setVy(int vy) {
		this.vy = vy;
	}

	@Override
	public float getDefence() {
		return 0;
	}

	public int getDestinationY() {
		return dy;
	}

	public int getDestinationX() {
		return dx;
	}

	public Direction getDirection() {
		return direction;
	}

	public void setDirection(Direction direction) {
		this.direction = direction;
	}

	@Override
	public void update(long elapsedTime) throws IOException {
		if (isDestroyed()) {
			return;
		}
		if (targetTile != null) {
			if (targetTile.isDestroyed()) {
				targetTile = null;
				stop();
				return;
			}
			if (targetTile instanceof Survivor
					&& ((Survivor) targetTile).isConcealed()) {
				targetTile = null;
				stop();
				return;
			}
			if (targetTile instanceof Building
					&& ((Building) targetTile).isSafeHouse()) {
				if (this instanceof Survivor
						&& ((Survivor) this).isConcealed()) {
					stop();
					return;
				}
				if (isTouched(targetTile)) {
					stop();
					return;
				}
			}
			if (isTouched(targetTile)) {
				stop();
				timerCounter += elapsedTime;
				if (timerCounter > Config.UPDATE_PROGRESS_ELAPSEDTIME) {
					timerCounter = 0;
					// Only the authoritative server generates damage and
					// scavenging progress; clients receive the result as
					// broadcast UpdateProgressCommands.
					if (Config.IS_SERVER) {
						tileManager.updateTileProgress(targetTile.getUUID(),
								(role == PlayerRole.SURVIVOR) ? this.attack
										: -this.attack);
					}
				}
				return;
			}
			// A moving target leaves the original destination behind. Have the
			// authoritative server periodically issue a fresh move order so
			// every peer follows the same chase instead of stopping where the
			// target used to be.
			if (Config.IS_SERVER && targetTile instanceof Sprite) {
				targetChaseTimer += elapsedTime;
				if (targetChaseTimer >= TARGET_CHASE_INTERVAL) {
					targetChaseTimer = 0;
					int targetX = targetTile.getX()
							+ targetTile.getTileWidth() / 2;
					int targetY = targetTile.getY()
							+ targetTile.getTileHeight() / 2;
					if (Math.abs(targetX - dx) > Constant.TILE_WIDTH / 2
							|| Math.abs(targetY - dy) > Constant.TILE_WIDTH
									/ 2) {
						tileManager.moveSpriteByAi(this, targetX, targetY,
								targetTile.getUUID());
					}
				}
			}
		}
		if (stop || pathIndex >= path.size()) {
			if (!stop) {
				stop();
			}
			return;
		}
		moveAlongPath();
	}

	private void moveAlongPath() {
		nextPoint = path.get(pathIndex);
		int stepX = nextPoint.x - x;
		int stepY = nextPoint.y - y;
		if (stepX == 0 && stepY == 0) {
			advanceWaypoint();
			return;
		}
		updateDirection(stepX, stepY);
		this.setDirection(direction);
		currentAnimation.setDirection(direction);

		int speed = STEP_VELOCITY > 0 ? STEP_VELOCITY : 1;
		double distance = Math.sqrt((double) stepX * stepX
				+ (double) stepY * stepY);
		int moveX;
		int moveY;
		if (distance <= speed) {
			moveX = stepX;
			moveY = stepY;
		} else {
			moveX = (int) Math.round(stepX * speed / distance);
			moveY = (int) Math.round(stepY * speed / distance);
			if (moveX == 0 && stepX != 0) {
				moveX = Integer.signum(stepX);
			}
			if (moveY == 0 && stepY != 0) {
				moveY = Integer.signum(stepY);
			}
		}

		Point previous = new Point(x, y);
		x += moveX;
		y += moveY;
		if (x == nextPoint.x && y == nextPoint.y) {
			pathIndex++;
		}
		GridMapManager.gridMap.updateGrid(this, previous);
		currentAnimation.setRunning(true);
		currentAnimation.update(System.currentTimeMillis());
		if (pathIndex >= path.size()) {
			stop();
		}
	}

	private void advanceWaypoint() {
		pathIndex++;
		if (pathIndex >= path.size()) {
			stop();
		}
	}

	private void updateDirection(int deltaX, int deltaY) {
		int absX = Math.abs(deltaX);
		int absY = Math.abs(deltaY);
		if (absX > 2 * absY) {
			direction = deltaX > 0 ? Direction.EAST : Direction.WEST;
		} else if (absY > 2 * absX) {
			direction = deltaY > 0 ? Direction.SOUTH : Direction.NORTH;
		} else if (deltaX > 0) {
			direction = deltaY > 0 ? Direction.SOUTH_EAST
					: Direction.NORTH_EAST;
		} else {
			direction = deltaY > 0 ? Direction.SOUTH_WEST
					: Direction.NORTH_WEST;
		}
	}

	/**
	 * Sets a new destination and recomputes the route immediately. The path
	 * ends at the destination when it is on a road cell, otherwise at the
	 * nearest reachable road cell.
	 */
	public void setDestination(final int dx, final int dy) throws IOException {
		if (isDestroyed()) {
			return;
		}
		this.dx = dx;
		this.dy = dy;
		if (Math.abs(x - dx) <= 1 && Math.abs(y - dy) <= 1) {
			stop();
			return;
		}
		List<Point> route = PathFinder.findPath(x, y, dx, dy);
		if (route.isEmpty()) {
			stop();
			return;
		}
		path = new ArrayList<Point>(route);
		pathIndex = 0;
		stop = false;
		nextPoint = null;
	}

	public void die() {
		setState(SpriteState.DEAD);
		this.destroyed = true;
	}

	boolean isTouched(Tile tile) {
		int sx = tile.getX();
		int sy = tile.getY();
		int ex = tile.getX() + tile.getTileWidth();
		int ey = tile.getY() + tile.getTileHeight();
		int width = this.tileWidth;
		int height = this.tileHeight;

		Rectangle rect1 = new Rectangle(sx, sy, ex - sx, ey - sy);
		Rectangle rect2 = new Rectangle(x, y, width, height);
		if (rect1.intersects(rect2)) {
			if (tile.contains(x - sx, y - sy)
					|| tile.contains(x - sx, y + height - sy)
					|| tile.contains(x + width - sx, y - sy)
					|| tile.contains(x + width - sx, y + height - sy)) {
				return true;
			}
		}
		return false;
	}

	public void setStop(Boolean stop) {
		this.stop = stop;
		if (stop) {
			vx = 0;
			vy = 0;
		}
	}

	public void setState(SpriteState state) {
		this.state = state;
		if (currentAnimation != null) {
			currentAnimation.stop();
		}
		this.currentAnimation = animations.get(state);
		this.currentAnimation.setDirection(direction);
	}

	@Override
	public BufferedImage getImage() {
		if (focusing || entered) {
			currentAnimation.focus();
		} else {
			currentAnimation.blur();
		}
		return currentAnimation.getCurrFrame();
	}

	public Tile getTargetTile() {
		return targetTile;
	}

	public void setTargetTile(Tile targetTile) {
		this.targetTile = targetTile;
		timerCounter = 0;
		targetChaseTimer = 0;
	}

	public int getSpeed() {
		return speed;
	}

	public void setSpeed(int speed) {
		this.speed = speed;
	}

	public int getAttack() {
		return attack;
	}

	public void setAttack(int attack) {
		this.attack = attack;
	}

	@Override
	public void progressUpdate(int n) {
		// A survivor attacking passes a positive value, a zombie attacking a
		// negative one. Both represent damage to the target, so orient the
		// value by the target's own role. Defense is a percentage reduction
		// capped at 80% so every hit still does at least some damage.
		int directed = (role == PlayerRole.SURVIVOR) ? n : -n;
		if (directed < 0) {
			double reduction = Math.min(0.8, Math.max(0, defense) / 100.0);
			int reduced = (int) Math.max(1,
					Math.round(-directed * (1.0 - reduction)));
			updateHealth(-reduced);
		} else {
			updateHealth(directed);
		}
	}

	@Override
	public void processDestory() {
		super.processDestory();
		this.stop();
		this.die();
	}

	public void speak() {
		GameWorld.getSoundManager().getSoundPlayer(sound).play();
	}

	public void die_sound() {
		GameWorld.getSoundManager().getSoundPlayer(sound_die_path).play();
	}
}
