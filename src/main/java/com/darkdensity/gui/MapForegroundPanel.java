package com.darkdensity.gui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;

import javax.swing.JFrame;
import javax.swing.JPanel;

import com.darkdensity.core.GameWorld;
import com.darkdensity.core.TileManager;
import com.darkdensity.setting.Config;
import com.darkdensity.util.ImageLoader;


/**
 * @ClassName: MapForeGroundPanel
 * @Description: Shows the map foreground to player
 * @author Team A1 - Han Jiang
 * @date 24 Mar 2014 23:01:48
 */
public class MapForegroundPanel extends JPanel {
	private JFrame frame;
	private Image mapForeground;
	private TileManager tileManager;

	public MapForegroundPanel(JFrame frame) {
		this.frame = frame;
		setLayout(null);
		setOpaque(false);
		setSize(Config.PANEL_WIDTH, Config.PANEL_HEIGHT);
		mapForeground = ImageLoader.loadImage(Config.MAP_FOREGROUND_PATH);
	}

	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2d = (Graphics2D) g;
		g2d.drawImage(mapForeground, 0 - GameWorld.iRenderX,
				0 - GameWorld.iRenderY, this);
		ShelterMarkers.paint(g2d, tileManager, getWidth(), getHeight());
	}

	public void setTileManager(TileManager tileManager) {
		this.tileManager = tileManager;
	}
}
