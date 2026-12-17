package com.darkdensity.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.darkdensity.core.FocusManager;
import com.darkdensity.core.GameWorld;
import com.darkdensity.core.TileManager;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.PlayerRole;
import com.darkdensity.tile.Sprite;
import com.darkdensity.tile.Tile;

/**
 * Draws all tiles in the visible viewport and routes mouse input to the
 * {@link FocusManager}. Tiles are model objects, not child components, so
 * hit-testing is done explicitly against the current camera position.
 *
 * @author Team A1
 */
public class TilePanel extends JPanel {

	private static final int ENEMY_CLICK_MARGIN = 8;

	private final TileManager tileManager;
	private final GameWorld gameWorld;
	private FocusManager focusManager;
	private Tile hoveredTile;

	public TilePanel(TileManager tileManager) {
		this.gameWorld = tileManager.getGameWorld();
		this.tileManager = tileManager;
		setSize(Config.PANEL_WIDTH, Config.PANEL_HEIGHT);
		setLayout(null);
		setFocusable(true);
		setVisible(true);
		setOpaque(false);
		setLocation(0, 0);
		MouseAdapter mouseHandler = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (gameWorld.isRunning()) {
					handleMouseClicked(e);
				}
			}

			@Override
			public void mouseEntered(MouseEvent e) {
				if (gameWorld.isRunning()) {
					gameWorld.dispatchEvent(e);
				}
			}

			@Override
			public void mouseExited(MouseEvent e) {
				setHoveredTile(null);
				if (gameWorld.isRunning()) {
					gameWorld.dispatchEvent(e);
				}
			}

			@Override
			public void mousePressed(MouseEvent e) {
				if (gameWorld.isRunning()) {
					gameWorld.dispatchEvent(e);
				}
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				if (gameWorld.isRunning()) {
					gameWorld.dispatchEvent(e);
				}
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				if (gameWorld.isRunning()) {
					gameWorld.dispatchEvent(e);
				}
			}

			@Override
			public void mouseMoved(MouseEvent e) {
				if (!gameWorld.isRunning()) {
					return;
				}
				Point world = toWorld(e.getX(), e.getY());
				setHoveredTile(findTileAt(world.x, world.y));
				gameWorld.dispatchEvent(e);
			}
		};
		addMouseListener(mouseHandler);
		addMouseMotionListener(mouseHandler);
	}

	private Point toWorld(int panelX, int panelY) {
		return new Point(GameWorld.iRenderX + panelX,
				GameWorld.iRenderY + panelY);
	}

	/**
	 * Returns the topmost tile whose opaque pixels contain the world point.
	 * {@link TileManager#getAllTile()} is in paint order, so the last matching
	 * tile is the one visible on top.
	 */
	private Tile findOpaqueTileAt(int worldX, int worldY) {
		Tile found = null;
		for (Tile tile : tileManager.getAllTile()) {
			if (tile.isDestroyed()) {
				continue;
			}
			if (tile.contains(worldX - tile.getX(), worldY - tile.getY())) {
				found = tile;
			}
		}
		return found;
	}

	/**
	 * Unit animation frames have large transparent margins, so requiring an
	 * opaque pixel makes moving units hard to click. This searches the whole
	 * frame rectangle (plus an optional margin) and returns the unit nearest
	 * the cursor. When {@code enemiesOnly} is true, only units belonging to
	 * the opposing side are considered.
	 */
	private Tile findSpriteAt(int worldX, int worldY, int margin,
			boolean enemiesOnly) {
		Tile best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Tile tile : tileManager.getAllTile()) {
			if (tile.isDestroyed() || !(tile instanceof Sprite)) {
				continue;
			}
			PlayerRole role = tile.getRole();
			if (role == null || role == PlayerRole.NEUTRAL) {
				continue;
			}
			if (enemiesOnly && role == Config.PLAYER_ROLE) {
				continue;
			}
			int minX = tile.getX() - margin;
			int minY = tile.getY() - margin;
			int maxX = tile.getX() + tile.getTileWidth() + margin;
			int maxY = tile.getY() + tile.getTileHeight() + margin;
			if (worldX < minX || worldX > maxX || worldY < minY
					|| worldY > maxY) {
				continue;
			}
			double cx = tile.getX() + tile.getTileWidth() / 2.0;
			double cy = tile.getY() + tile.getTileHeight() / 2.0;
			double distance = (worldX - cx) * (worldX - cx)
					+ (worldY - cy) * (worldY - cy);
			if (distance < bestDistance) {
				best = tile;
				bestDistance = distance;
			}
		}
		return best;
	}

	/** Returns the safe house whose blue shelter badge is under the point. */
	private Tile findShelterBadgeAt(int worldX, int worldY) {
		Tile found = null;
		for (Tile tile : tileManager.getAllTile()) {
			if (ShelterMarkers.isSafeHouse(tile)
					&& ShelterMarkers.contains(tile, worldX, worldY)) {
				found = tile;
			}
		}
		return found;
	}

	/** Click target used for hover and selection. */
	private Tile findTileAt(int worldX, int worldY) {
		Tile found = findShelterBadgeAt(worldX, worldY);
		if (found == null) {
			found = findOpaqueTileAt(worldX, worldY);
		}
		if (found == null) {
			found = findSpriteAt(worldX, worldY, 0, false);
		}
		return found;
	}

	/**
	 * Target resolution for right clicks: attacks ask for an enemy, so prefer
	 * an enemy unit whose frame is under the cursor even when its transparent
	 * margin is clickable or another unit overlaps it. Friendly units are not
	 * attack targets; right-clicking one is treated as a move order.
	 */
	private Tile findRightClickTarget(int worldX, int worldY) {
		Tile enemy = findSpriteAt(worldX, worldY, ENEMY_CLICK_MARGIN, true);
		if (enemy != null) {
			return enemy;
		}
		Tile badge = findShelterBadgeAt(worldX, worldY);
		if (badge != null) {
			return badge;
		}
		Tile topmost = findOpaqueTileAt(worldX, worldY);
		if (topmost == null) {
			topmost = findSpriteAt(worldX, worldY, ENEMY_CLICK_MARGIN, false);
		}
		if (topmost instanceof Sprite
				&& topmost.getRole() == Config.PLAYER_ROLE) {
			return null;
		}
		return topmost;
	}

	private void setHoveredTile(Tile tile) {
		if (hoveredTile == tile) {
			return;
		}
		if (hoveredTile != null) {
			hoveredTile.exited();
		}
		hoveredTile = tile;
		if (hoveredTile != null) {
			hoveredTile.entered();
		}
	}

	private void handleMouseClicked(MouseEvent e) {
		// Mouse exit/enter can clear hover; keep the pointer state in sync.
		Point world = toWorld(e.getX(), e.getY());
		setHoveredTile(findTileAt(world.x, world.y));

		// Select the topmost tile at this point; overlapping buildings below a
		// unit must not swallow the unit selection or become a target.
		if (SwingUtilities.isLeftMouseButton(e)) {
			ArrayList<Tile> clickedTiles = new ArrayList<Tile>();
			Tile topmost = findTileAt(world.x, world.y);
			if (topmost != null) {
				clickedTiles.add(topmost);
			}
			focusManager.focus(clickedTiles);
			e.consume();
		} else if (SwingUtilities.isRightMouseButton(e)) {
			ArrayList<Tile> clickedTiles = new ArrayList<Tile>();
			Tile target = findRightClickTarget(world.x, world.y);
			if (target != null) {
				clickedTiles.add(target);
			}
			focusManager.target(new Point(world.x, world.y), clickedTiles);
		} else {
			gameWorld.dispatchEvent(e);
		}
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2d = (Graphics2D) g;
		g2d.setColor(Color.WHITE);
		for (Tile tile : tileManager.getAllTile()) {
			int screenX = tile.getX() - GameWorld.iRenderX;
			int screenY = tile.getY() - GameWorld.iRenderY;
			int width = tile.getTileWidth();
			int height = tile.getTileHeight();
			if (screenX + width < 0 || screenY + height < 0
					|| screenX > getWidth() || screenY > getHeight()) {
				continue;
			}
			g2d.drawImage(tile.getImage(), screenX, screenY, this);
			if (Config.DRAW_DEBUG) {
				g2d.drawRect(screenX, screenY, width, height);
			}
		}
		paintHealthBars(g2d);
	}

	/**
	 * Damaged units show a small health bar, giving immediate feedback when an
	 * attack order connects. Friendly bars use green (or sky in color-blind
	 * mode), hostile bars red (or orange).
	 */
	private void paintHealthBars(Graphics2D g2d) {
		for (Tile tile : tileManager.getAllTile()) {
			if (tile.isDestroyed() || !(tile instanceof Sprite)
					|| tile.getMaxHealth() <= 0
					|| tile.getHealth() >= tile.getMaxHealth()) {
				continue;
			}
			int screenX = tile.getX() - GameWorld.iRenderX;
			int screenY = tile.getY() - GameWorld.iRenderY;
			int width = tile.getTileWidth();
			if (screenX + width < 0 || screenX > getWidth()
					|| screenY < -16 || screenY > getHeight() + 16) {
				continue;
			}
			int barWidth = 44;
			int barHeight = 5;
			int barX = screenX + (width - barWidth) / 2;
			int barY = Math.max(2, screenY - 9);
			double fraction = Math.max(0.0, Math.min(1.0,
					tile.getHealth() / (double) tile.getMaxHealth()));
			boolean friendly = tile.getRole() == Config.PLAYER_ROLE;
			Color fill;
			if (Config.IS_COLOR_BLIND_MODE) {
				fill = friendly ? new Color(0, 180, 255)
						: new Color(255, 150, 0);
			} else {
				fill = friendly ? new Color(70, 220, 110)
						: new Color(235, 80, 70);
			}
			g2d.setColor(new Color(0, 0, 0, 180));
			g2d.fillRect(barX - 1, barY - 1, barWidth + 2, barHeight + 2);
			g2d.setColor(fill);
			g2d.fillRect(barX, barY,
					Math.max(1, (int) Math.round(barWidth * fraction)),
					barHeight);
		}
	}

	public void initTile(Tile t) {
		t.setTilePanel(this);
		repaint();
	}

	public void removeTile(Tile t) {
		if (hoveredTile == t) {
			hoveredTile = null;
		}
		repaint();
	}

	public void setFocusManager(FocusManager focusManager) {
		this.focusManager = focusManager;
	}
}
