package com.darkdensity.main;

import javax.swing.SwingUtilities;

import com.darkdensity.core.GameCore;
import com.darkdensity.setting.Config;

/**
 * Entry point for Dark Destiny.
 */
public final class Main {

	private Main() {
	}

	public static void main(String[] args) {
		// Set before AWT initialises so macOS uses the game name in its menu bar.
		System.setProperty("apple.awt.application.name", Config.PANEL_TITLE);
		SwingUtilities.invokeLater(GameCore::new);
	}
}
