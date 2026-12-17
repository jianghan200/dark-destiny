package com.darkdensity.core;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JFrame;

import com.darkdensity.gui.MainMenuPanel;
import com.darkdensity.setting.Config;
import com.darkdensity.sound.MusicPlayer;
import com.darkdensity.util.ImageLoader;

/**
 * Owns the application window and the top-level screens.
 *
 * <p>The game uses a fixed-size window whose content area is exactly
 * {@link Config#PANEL_WIDTH} by {@link Config#PANEL_HEIGHT}. Menus are ordinary
 * Swing components; gameplay renders into a buffer strategy created when
 * gameplay starts.</p>
 *
 * <p>Must be created on the Swing event dispatch thread.</p>
 *
 * @author Team A1 - Hei Yin Wong
 */
public final class GameCore {

	/** Kept for code that needs the shared window; never null after construction. */
	public static JFrame frame;

	/** Background music for the menus. */
	public static MusicPlayer mu;

	public GameCore() {
		frame = createWindow();
		showMainMenu();
		frame.setVisible(true);
		frame.requestFocus();
	}

	private static JFrame createWindow() {
		JFrame newFrame = new JFrame(Config.PANEL_TITLE);
		newFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		newFrame.setResizable(Config.PANEL_RESIZABLE);
		newFrame.setBackground(Color.WHITE);
		newFrame.setForeground(Color.WHITE);
		newFrame.setFocusable(true);
		newFrame.setLayout(null);
		newFrame.getContentPane().setPreferredSize(
				new Dimension(Config.PANEL_WIDTH, Config.PANEL_HEIGHT));
		newFrame.pack();
		newFrame.setLocationRelativeTo(null);
		installCursor(newFrame);
		newFrame.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				if (mu != null) {
					mu.setMusicStop();
				}
			}
		});
		return newFrame;
	}

	private static void installCursor(JFrame newFrame) {
		Image cursorImage = ImageLoader.loadImage(Config.CURSOR_PATH);
		if (cursorImage == null) {
			return;
		}
		try {
			newFrame.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(
					cursorImage, new Point(11, 2), "cursor"));
		} catch (IllegalArgumentException e) {
			// Some platforms reject custom cursors; the default cursor is fine.
			newFrame.setCursor(Cursor.getDefaultCursor());
		}
	}

	/**
	 * Replaces the window content with the main menu and starts the menu music.
	 * Safe to call when returning from a finished or abandoned game.
	 */
	public static void showMainMenu() {
		if (frame == null) {
			return;
		}
		if (mu != null) {
			mu.setMusicStop();
		}
		MainMenuPanel mainMenu = new MainMenuPanel(frame);
		frame.setContentPane(mainMenu);
		frame.revalidate();
		frame.repaint();
		mu = new MusicPlayer(Config.BACKGROUND_MUSIC_PATH, true);
		mu.start();
		if (frame.isVisible()) {
			frame.requestFocusInWindow();
		}
	}
}
