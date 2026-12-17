package com.darkdensity.main;

import java.awt.GraphicsEnvironment;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import com.darkdensity.core.GameCore;
import com.darkdensity.setting.Config;
import com.darkdensity.util.ResourcePaths;

/**
 * Entry point for Dark Destiny.
 */
public final class Main {

	private Main() {
	}

	public static void main(String[] args) {
		// Set before AWT initialises so macOS uses the game name in its menu bar.
		System.setProperty("apple.awt.application.name", Config.PANEL_TITLE);
		if (!ResourcePaths.resourcesAvailable()) {
			String message = "找不到游戏资源目录 res/。请在仓库根目录运行，"
					+ "或把 res/ 放在 jar 所在目录或其上级目录。\n"
					+ "Cannot find the res/ resource directory. Run from the repository root, "
					+ "or keep res/ next to the jar or in one of its parent directories.";
			System.err.println(message);
			if (!GraphicsEnvironment.isHeadless()) {
				SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
						null, message, Config.PANEL_TITLE,
						JOptionPane.ERROR_MESSAGE));
			}
			return;
		}
		SwingUtilities.invokeLater(GameCore::new);
	}
}
