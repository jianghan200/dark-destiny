package com.darkdensity.tile;

import java.io.IOException;
import java.util.List;

import com.darkdensity.path.PathFinder;

import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.PlayerRole;
import com.darkdensity.sound.Sound;

public abstract class Zombie extends Sprite {

	long currentTime = 0;
	long updateUnitTime = 1000;

	public Zombie() throws IOException {
		super();
		this.role = PlayerRole.ZOMBIE;
		this.reveal = 700;
		this.sound = new Sound(Config.VOICE_ZOMBIE_SELECTED);
		this.sound_die_path = Config.VOICE_DIE;
	}

	// @Override
	// public void progressUpdate(int n) {
	// // TODO Auto-generated method stub
	//
	// }
	//
	//
	// // public Zombie(GameWorld gameWorld, int x, int y) throws IOException {
	// // super(gameWorld, x, y);
	// // initAnimation(Config.SPRITE_PATH + "zombie1/");
	// // // currentAnimation.play();
	// // STEP_VELOCITY = 1;
	// // }
	//
	//
	// @Override
	// public void update(long elapsedTime) throws IOException {
	// super.update(elapsedTime);
	// //if(Player.getPlayer()==Player.Player_Human){
	// if(GameWorld.getGameMode() == Config.GAME_MODE_SOLO){
	// currentTime += elapsedTime;
	// if(currentTime > updateUnitTime){
	// //System.out.println("renew");
	// currentTime -= updateUnitTime;
	// int rx,ry;
	// Random r = new Random();
	// rx = r.nextInt(2)==1?-16*5:+16*5;
	// ry = r.nextInt(2)==1?-16*5:+16*5;
	// int newX = x+rx;
	// int newY = y+ry;
	// //System.out.println("random x y" + rx + ry);
	// ArrayList<Tile> nearSpritesList =
	// GridMapManager.gridMap.getGrids(GridMapManager.pxToTileX(x),
	// GridMapManager.pxToTileY(y));
	// //if(!nearSpritesList.isEmpty())
	// //System.out.println("near sprites list not empty");
	// Sprite nearestSprite =
	// TileManager.getNearestSurroundingHuman(this,nearSpritesList);
	// setDestination(newX, newY);
	// if(nearestSprite != null){
	// //System.out.println("human near zombie!");
	// setDestination(nearestSprite.getX(),nearestSprite.getY());
	// setTargetTile(nearestSprite);
	// }else{
	// setDestination(newX, newY);
	// }
	// }
	// //System.out.println("zombie destination("+dx + " , " + dy+")");
	// super.toNextPoint();
	// }
	// else{ // player is zombie side
	// super.update(elapsedTime);
	// }
	// }

	@Override
	public void update(long elapsedTime) throws IOException {
		super.update(elapsedTime);
		if (!Config.IS_SERVER || !Config.AI_ZOMBIE) {
			return;
		}
		currentTime += elapsedTime;
		if (currentTime > updateUnitTime) {
			currentTime -= updateUnitTime;
			retarget();
		}
	}

	private void retarget() {
		long aggro = (long) Config.ZOMBIE_AGGRO_RANGE
				* Config.ZOMBIE_AGGRO_RANGE;
		long leash = (long) Config.ZOMBIE_LEASH_RANGE
				* Config.ZOMBIE_LEASH_RANGE;
		Survivor nearest = null;
		long best = Long.MAX_VALUE;
		for (Survivor survivor : tileManager.getAliveSurvivors()) {
			if (survivor.isConcealed()) {
				continue;
			}
			long dx = (long) survivor.getX() - getX();
			long dy = (long) survivor.getY() - getY();
			long distance = dx * dx + dy * dy;
			long range = survivor == targetTile ? leash : aggro;
			if (distance <= range && distance < best) {
				best = distance;
				nearest = survivor;
			}
		}
		if (nearest == null) {
			if (targetTile != null) {
				setTargetTile(null);
				stop();
			}
			return;
		}
		int targetX = nearest.getX() + nearest.getTileWidth() / 2;
		int targetY = nearest.getY() + nearest.getTileHeight() / 2;
		if (PathFinder.findPath(getX(), getY(), targetX, targetY)
				.isEmpty()) {
			// Barricades cut the road network; chew through the nearest
			// one instead of freezing forever.
			Barricade barrier = findNearestBarricade();
			if (barrier != null) {
				setTargetTile(barrier);
				tileManager.moveSpriteByAi(this,
						barrier.getX() + barrier.getTileWidth() / 2,
						barrier.getY() + barrier.getTileHeight() / 2,
						barrier.getUUID());
				return;
			}
		}
		setTargetTile(nearest);
		if (isTouched(nearest)) {
			tileManager.moveSpriteByAi(this, getX(), getY(),
					nearest.getUUID());
		} else {
			tileManager.moveSpriteByAi(this, targetX, targetY,
					nearest.getUUID());
		}
	}

	// // @Override
	// // public void mouseClicked(MouseEvent e) {
	// // // super.mouseClicked(e);
	// // System.out.print("Mouse clicked detected in Zombie");
	// //
	// // if(Player.getPlayer() == Player.Player_Zombie)
	// // tileManager.getGameWorld().getFocusManager().focus(this);
	// //
	// // // the requirement for winning is all the human is dead
	// // if (e.getButton() == 3) {
	// // LinkedList<Tile> sprites = tileManager.getGameWorld()
	// // .getFocusManager().getfocusingSprites();
	// // if (!sprites.isEmpty()) {
	// // this.die();
	// // //System.out.print("Kill zombie");
	// // }
	// // e.consume();
	// // }
	// // }
	// // @Override
	// // public void setDestination(int x,int y){
	// // if(GridMapManager.gridMap.getGrid(GridMapManager.pxToTileX(x),
	// GridMapManager.pxToTileY(y))==null)
	// // return;
	// // nextTilePoint = new
	// Point(GridMapManager.pxToTileX(x),GridMapManager.pxToTileX(y));
	// // // System.out.println("next tile"+nextTilePoint);
	// //
	// // }
	// @Override
	// public void setDestination(int dx,int dy) throws IOException{
	// if(Config.PLAYER_ROLE == PlayerRole.ZOMBIE){
	// int dtileX = GridMapManager.pxToTileX(dx);
	// int dtileY = GridMapManager.pxToTileY(dy);
	// if(GridMapManager.gridMap.getGrid(dtileX, dtileY)==null){
	// return;
	// }
	// if(!GridMapManager.gridMap.blockInBetween(new Point(dtileX,dtileY), new
	// Point(x/16,y/16), 2))
	// nextPoint = new Point(dx,dy);
	// else{
	// super.setDestination(dx, dy);
	// }
	// //System.out.println("next tile"+nextTilePoint);
	// }
	// else{
	// super.setDestination(dx, dy);
	// }
	//
	// }
	private Barricade findNearestBarricade() {
		Barricade nearest = null;
		long best = Long.MAX_VALUE;
		for (Barricade barricade : tileManager.getBarricades()) {
			if (barricade.isDestroyed()) {
				continue;
			}
			long dx = (long) barricade.getX() - getX();
			long dy = (long) barricade.getY() - getY();
			long distance = dx * dx + dy * dy;
			if (distance < best) {
				best = distance;
				nearest = barricade;
			}
		}
		return nearest;
	}

}
