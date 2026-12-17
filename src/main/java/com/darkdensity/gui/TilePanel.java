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
import com.darkdensity.tile.Tile;

/**
 * Draws all tiles in the visible viewport and routes mouse input to the
 * {@link FocusManager}. Tiles are model objects, not child components, so
 * hit-testing is done explicitly against the current camera position.
 *
 * @author Team A1
 */
public class TilePanel extends JPanel {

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
	private Tile findTileAt(int worldX, int worldY) {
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
		ArrayList<Tile> clickedTiles = new ArrayList<Tile>();
		Tile topmost = findTileAt(world.x, world.y);
		if (topmost != null) {
			clickedTiles.add(topmost);
		}
		if (SwingUtilities.isLeftMouseButton(e)) {
			focusManager.focus(clickedTiles);
			e.consume();
		} else if (SwingUtilities.isRightMouseButton(e)) {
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
