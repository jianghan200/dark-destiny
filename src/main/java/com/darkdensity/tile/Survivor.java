package com.darkdensity.tile;

import java.io.IOException;

import com.darkdensity.core.GameWorld;
import com.darkdensity.player.Team;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.PlayerRole;
import com.darkdensity.sound.Sound;

/**
 * Survivor team unit. In a solo game where the player controls the zombie
 * side, survivors are driven by a small computer controller: they defend
 * themselves, otherwise scavenge the nearest stocked building.
 */
public abstract class Survivor extends Sprite {

	private static final long AI_RETARGET_INTERVAL = 800;
	private static final int AI_DEFEND_RANGE = 600;
	private static final long SAFE_HOUSE_ARRIVAL_MARGIN = 64;

	private long aiTimer;

	public Survivor() throws IOException {
		super();
		this.role = PlayerRole.SURVIVOR;
		this.reveal = 800;
		this.sound = new Sound(Config.VOICE_HUMAN_SELECTED);
		this.sound_die_path = Config.VOICE_DIE;
	}

	/**
	 * Returns true once this survivor has reached a safe house it was ordered
	 * into. While concealed, zombies ignore it and it does not attack or
	 * scavenge. Right-clicking a new destination or target ends concealment.
	 */
	public boolean isConcealed() {
		if (isDestroyed() || !(targetTile instanceof Building)) {
			return false;
		}
		Building shelter = (Building) targetTile;
		if (!shelter.isSafeHouse()) {
			return false;
		}
		int left = shelter.getX();
		int top = shelter.getY();
		int right = left + shelter.getTileWidth();
		int bottom = top + shelter.getTileHeight();
		int centerX = x + tileWidth / 2;
		int centerY = y + tileHeight / 2;
		int dx = centerX < left ? left - centerX
				: centerX > right ? centerX - right : 0;
		int dy = centerY < top ? top - centerY
				: centerY > bottom ? centerY - bottom : 0;
		return (long) dx * dx + (long) dy * dy
				<= SAFE_HOUSE_ARRIVAL_MARGIN * SAFE_HOUSE_ARRIVAL_MARGIN;
	}

	@Override
	public void update(long elapsedTime) throws IOException {
		super.update(elapsedTime);
		if (!isAiControlled()) {
			return;
		}
		aiTimer += elapsedTime;
		if (aiTimer < AI_RETARGET_INTERVAL) {
			return;
		}
		aiTimer = 0;
		updateAi();
	}

	private boolean isAiControlled() {
		return Config.IS_SERVER && Config.AI_SURVIVOR;
	}

	private void updateAi() {
		if (targetTile != null && (targetTile.isDestroyed()
				|| (targetTile instanceof Building
						&& ((Building) targetTile).getResource() == null))) {
			targetTile = null;
		}
		Zombie nearestZombie = findNearestZombie();
		Team team = GameWorld.getTeam(PlayerRole.SURVIVOR);
		boolean hungry = team != null && team.getFood() < Config.SURVIVOR_CONSUMPTION * 4;
		Building nearestBuilding = hungry ? findNearestStockedBuilding(true)
				: findNearestStockedBuilding(false);

		Tile target = null;
		if (nearestZombie != null && (targetTile instanceof Zombie
				|| distanceSquared(nearestZombie) <= AI_DEFEND_RANGE
						* AI_DEFEND_RANGE)) {
			target = nearestZombie;
		} else if (nearestBuilding != null) {
			target = nearestBuilding;
		} else if (nearestZombie != null) {
			target = nearestZombie;
		}

		if (target != null) {
			targetTile = target;
			if (isTouched(target)) {
				tileManager.moveSpriteByAi(this, getX(), getY(),
						target.getUUID());
			} else {
				tileManager.moveSpriteByAi(this,
						target.getX() + target.getTileWidth() / 2,
						target.getY() + target.getTileHeight() / 2,
						target.getUUID());
			}
		}
	}

	private Zombie findNearestZombie() {
		Zombie nearest = null;
		long best = Long.MAX_VALUE;
		for (Zombie zombie : tileManager.getZombies()) {
			if (zombie.isDestroyed()) {
				continue;
			}
			long distance = distanceSquared(zombie);
			if (distance < best) {
				best = distance;
				nearest = zombie;
			}
		}
		return nearest;
	}

	private Building findNearestStockedBuilding(boolean requireFood) {
		Building nearest = null;
		long best = Long.MAX_VALUE;
		for (Building building : tileManager.getBuildings()) {
			if (building.getResource() == null) {
				continue;
			}
			if (requireFood && building.getResource().getFood() <= 0) {
				continue;
			}
			long distance = distanceSquared(building);
			if (distance < best) {
				best = distance;
				nearest = building;
			}
		}
		return nearest;
	}

	private long distanceSquared(Tile tile) {
		long dx = (long) tile.getX() - getX();
		long dy = (long) tile.getY() - getY();
		return dx * dx + dy * dy;
	}
}
