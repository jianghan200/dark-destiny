package com.darkdensity.gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;

import com.darkdensity.core.GameWorld;
import com.darkdensity.core.TileManager;
import com.darkdensity.tile.Building;
import com.darkdensity.tile.Survivor;
import com.darkdensity.tile.Tile;

/**
 * Geometry and drawing for the blue house badges that mark safe houses.
 * Kept separate from {@link TilePanel} so hit-testing and rendering (which is
 * done above the map foreground overlay) share one definition.
 */
final class ShelterMarkers {

	static final int SIZE = 28;

	private ShelterMarkers() {
	}

	static boolean isSafeHouse(Tile tile) {
		return tile instanceof Building && !tile.isDestroyed()
				&& ((Building) tile).isSafeHouse();
	}

	static int worldX(Tile tile) {
		return tile.getX() + (tile.getTileWidth() - SIZE) / 2;
	}

	static int worldY(Tile tile) {
		return tile.getY() + (tile.getTileHeight() - SIZE) / 2;
	}

	static boolean contains(Tile tile, int worldX, int worldY) {
		int left = worldX(tile);
		int top = worldY(tile);
		return worldX >= left && worldX <= left + SIZE && worldY >= top
				&& worldY <= top + SIZE;
	}

	static void paint(Graphics2D g2d, TileManager tileManager, int viewWidth,
			int viewHeight) {
		if (tileManager == null) {
			return;
		}
		// Concealed survivors are drawn again over the foreground and fog.
		// The underlying TilePanel frame is hidden by the opaque parts of the
		// foreground overlay; players still need to see and select them.
		for (Tile tile : tileManager.getAllTile()) {
			if (!(tile instanceof Survivor)
					|| !((Survivor) tile).isConcealed()) {
				continue;
			}
			int screenX = tile.getX() - GameWorld.iRenderX;
			int screenY = tile.getY() - GameWorld.iRenderY;
			if (screenX + tile.getTileWidth() < 0 || screenY < 0
					|| screenX > viewWidth || screenY > viewHeight) {
				continue;
			}
			Composite previous = g2d.getComposite();
			g2d.setComposite(AlphaComposite.getInstance(
					AlphaComposite.SRC_OVER, 0.45f));
			g2d.drawImage(tile.getImage(), screenX, screenY, null);
			g2d.setComposite(previous);
		}
		for (Tile tile : tileManager.getAllTile()) {
			if (!isSafeHouse(tile)) {
				continue;
			}
			int badgeX = worldX(tile) - GameWorld.iRenderX;
			int badgeY = worldY(tile) - GameWorld.iRenderY;
			if (badgeX + SIZE < 0 || badgeY < 0 || badgeX > viewWidth
					|| badgeY > viewHeight) {
				continue;
			}
			g2d.setColor(new Color(0, 0, 0, 170));
			g2d.fillRoundRect(badgeX - 2, badgeY - 2, SIZE + 4, SIZE + 4,
					10, 10);
			g2d.setColor(new Color(30, 110, 210));
			g2d.fillRoundRect(badgeX, badgeY, SIZE, SIZE, 8, 8);
			g2d.setColor(Color.WHITE);
			g2d.drawRoundRect(badgeX, badgeY, SIZE - 1, SIZE - 1, 8, 8);
			int cx = badgeX + SIZE / 2;
			g2d.fillPolygon(new int[] { cx - 9, cx, cx + 9 },
					new int[] { badgeY + 12, badgeY + 4, badgeY + 12 }, 3);
			g2d.fillRect(cx - 6, badgeY + 11, 12, 10);
			g2d.setColor(new Color(30, 110, 210));
			g2d.fillRect(cx - 2, badgeY + 15, 4, 6);
		}
	}
}
