package com.darkdensity.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;

import com.darkdensity.core.GameCore;
import com.darkdensity.core.GameWorld;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.GameMode;
import com.darkdensity.setting.Constant.PlayerRole;

/**
 * Configuration screen for a single computer game (player against the
 * computer or computer vs computer controlled team). The player chooses a
 * side and the computer always plays the other one.
 *
 * @author Team A1
 */
public class SoloPanel extends AbstractPanel {

	private final JButton startGameBtn;
	private final JButton backBtn;
	private final JButton playerTeamButton;
	private final JButton computerTeamButton;
	private final ArrayList<JLabel> playerLabelList = new ArrayList<JLabel>();
	private final SettingPanel settingPanel;
	private PlayerRole playerRole;

	public SoloPanel(JFrame parent) {
		super(parent);
		setLayout(null);

		playerRole = Config.PLAYER_ROLE == PlayerRole.ZOMBIE
				? PlayerRole.ZOMBIE : PlayerRole.SURVIVOR;
		Config.PLAYER_ROLE = playerRole;

		JLabel playerListlbl = new JLabel(nls.playernamelbl);
		playerListlbl.setLocation(30, 100);
		playerListlbl.setSize(200, 20);
		initLabel(playerListlbl);

		JLabel playerLabel = new JLabel(Config.PLAYER_NAME);
		initLabel(playerLabel);
		playerLabel.setLocation(30, 120);
		playerLabel.setSize(200, 20);
		playerLabelList.add(playerLabel);

		playerTeamButton = new JButton();
		initButton(playerTeamButton);
		playerTeamButton.setLocation(200, 120);
		playerTeamButton.setSize(150, 20);

		JLabel computerLabel = new JLabel(nls.computerlbl);
		initLabel(computerLabel);
		computerLabel.setLocation(30, 140);
		computerLabel.setSize(200, 20);
		playerLabelList.add(computerLabel);

		computerTeamButton = new JButton();
		initButton(computerTeamButton);
		computerTeamButton.setLocation(200, 140);
		computerTeamButton.setSize(150, 20);
		computerTeamButton.setVisible(true);
		updateTeamButtons();

		backBtn = getStyledButton(nls.backBtn);
		initButton(backBtn);
		backBtn.setLocation(20, 20);

		startGameBtn = getStyledButton(nls.startBtn);
		initButton(startGameBtn);
		startGameBtn.setLocation(Config.PANEL_WIDTH - startGameBtn.getWidth() - 20,
				20);

		settingPanel = new SettingPanel();
		this.add(settingPanel);
		settingPanel.setLocation(this.getWidth() - settingPanel.getWidth(), 100);
	}

	private void updateTeamButtons() {
		boolean survivor = playerRole == PlayerRole.SURVIVOR;
		playerTeamButton.setText(survivor ? nls.teambtn_human : nls.teambtn_zombie);
		computerTeamButton.setText(survivor ? nls.teambtn_zombie : nls.teambtn_human);
	}

	private void togglePlayerRole() {
		playerRole = playerRole == PlayerRole.SURVIVOR ? PlayerRole.ZOMBIE
				: PlayerRole.SURVIVOR;
		Config.PLAYER_ROLE = playerRole;
		updateTeamButtons();
	}

	private void initLabel(JLabel jLabel) {
		jLabel.setIgnoreRepaint(true);
		jLabel.setForeground(Color.WHITE);
		this.add(jLabel);
	}

	protected void initButton(JButton button) {
		super.initButton(button, listener);
		this.add(button);
	}

	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
	}

	@Override
	public void update(long elapsedTime) {
	}

	@Override
	public void reset() {
	}

	ActionListener listener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			JButton jb = (JButton) e.getSource();
			JFrame jFrame = (JFrame) SoloPanel.this.getRootPane().getParent();
			if (jb.equals(startGameBtn)) {
				if (!settingPanel.isGameTimeValid()) {
					return;
				}
				Config.PLAYER_ROLE = playerRole;
				try {
					jFrame.setContentPane(new GameWorld(jFrame, GameMode.SOLO));
				} catch (Throwable e1) {
					e1.printStackTrace();
				}
			} else if (jb.equals(backBtn)) {
				GameCore.showMainMenu();
			} else if (jb.equals(playerTeamButton)
					|| jb.equals(computerTeamButton)) {
				togglePlayerRole();
			}
		}
	};
}
