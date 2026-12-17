package com.darkdensity.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import com.darkdensity.core.GameCore;
import com.darkdensity.core.NetworkManager;
import com.darkdensity.net.chat.ChatPanel;
import com.darkdensity.net.chat.VoiceChatManager;
import com.darkdensity.net.lobby.SwapTeamRequest;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.GameMode;
import com.darkdensity.setting.Constant.PlayerRole;

/**
 * Multiplayer lobby: roster, team selection, host-only settings, chat and
 * voice controls. The host starts the game; clients wait for the host.
 */
public class MultiPlayerSettingPanel extends AbstractPanel {

	private static final int MAX_ROW = 8;
	private static final int ROW_TOP = 125;
	private static final int ROW_HEIGHT = 34;

	private JButton startGameBtn;
	private JButton backBtn;
	private final NetworkManager networkManager;
	private final ArrayList<JLabel> playerLabelList = new ArrayList<JLabel>();
	private final ArrayList<JButton> teamButtonList = new ArrayList<JButton>();
	private final ChatPanel chatPanel;
	private final JLabel serverIPLbl;
	private final JButton sendVoiceMessageBtn;
	private final SettingPanel settingPanel;
	private VoiceChatManager voiceManager;

	public MultiPlayerSettingPanel(JFrame parent, NetworkManager networkManager) {
		super(parent);
		this.networkManager = networkManager;
		setLayout(null);

		serverIPLbl = new JLabel();
		serverIPLbl.setLocation(30, 50);
		serverIPLbl.setSize(300, 20);
		serverIPLbl.setText(nls.serverIpLbl + networkManager.getServerAddress());
		initLabel(serverIPLbl);

		JLabel playerListlbl = new JLabel(nls.playerLbl);
		playerListlbl.setLocation(30, 100);
		playerListlbl.setSize(100, 20);
		initLabel(playerListlbl);

		for (int i = 0; i < MAX_ROW; i++) {
			int rowY = ROW_TOP + ROW_HEIGHT * i;
			JLabel playerLabel = new JLabel(nls.waitingConnectLbl);
			initLabel(playerLabel);
			playerLabel.setLocation(30, rowY + 4);
			playerLabel.setSize(170, 20);
			playerLabelList.add(playerLabel);

			JButton teamButton = getStyledButton("");
			teamButton.setLocation(200, rowY);
			initButton(teamButton);
			teamButton.setVisible(false);
			teamButtonList.add(teamButton);
		}

		backBtn = new JButton(nls.backBtn);
		initButton(backBtn);
		backBtn.setSize(100, 20);
		backBtn.setLocation(20, 15);

		if (networkManager.getServerSocket() != null) {
			startGameBtn = new JButton(nls.startBtn);
			initButton(startGameBtn);
			startGameBtn.setSize(120, 24);
			startGameBtn.setLocation(
					Config.PANEL_WIDTH - startGameBtn.getWidth() - 20, 15);
		} else {
			JLabel waiting = new JLabel(nls.waitingHostStartLbl);
			waiting.setLocation(Config.PANEL_WIDTH - 260, 18);
			waiting.setSize(240, 20);
			initLabel(waiting);
		}

		chatPanel = new ChatPanel(true);
		chatPanel.setLocation(10, getHeight() - chatPanel.getHeight());
		add(chatPanel);
		chatPanel.startReceiveMessage();

		sendVoiceMessageBtn = new JButton(nls.voiceTalkBtn);
		initButton(sendVoiceMessageBtn);
		sendVoiceMessageBtn.setSize(120, 24);
		sendVoiceMessageBtn.setLocation(
				chatPanel.getX() + chatPanel.getWidth() + 20,
				Config.PANEL_HEIGHT - 80);
		sendVoiceMessageBtn.setEnabled(false);

		settingPanel = new SettingPanel(networkManager);
		add(settingPanel);
		settingPanel.setLocation(getWidth() - settingPanel.getWidth(), 100);

		updatePlayerList();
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

	public void setVCM(VoiceChatManager vcm) {
		this.voiceManager = vcm;
		if (vcm == null || sendVoiceMessageBtn == null) {
			return;
		}
		sendVoiceMessageBtn.setEnabled(true);
		sendVoiceMessageBtn.addMouseListener(new VoiceButtonHandler(vcm));
	}

	/** Updates roster labels and team buttons from the network manager. */
	public void updatePlayerList() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::updatePlayerList);
			return;
		}
		ArrayList<String> playerList = networkManager.getPlayerList();
		for (int i = 0; i < MAX_ROW; i++) {
			JButton teamButton = teamButtonList.get(i);
			if (i < playerList.size()) {
				String name = playerList.get(i);
				playerLabelList.get(i).setText(name);
				PlayerRole role = networkManager.getPlayerRole(name);
				teamButton.setText(role == PlayerRole.SURVIVOR
						? nls.teambtn_human : nls.teambtn_zombie);
				boolean ownRow = name.equals(Config.PLAYER_NAME);
				boolean canSwitch = networkManager.getGameMode() == GameMode.VERSUS;
				teamButton.setVisible(canSwitch);
				teamButton.setEnabled(canSwitch && ownRow);
				if (ownRow) {
					Config.PLAYER_ROLE = networkManager.getGameMode() == GameMode.COOP
							? PlayerRole.SURVIVOR : role;
				}
			} else {
				playerLabelList.get(i).setText(nls.waitingConnectLbl);
				teamButton.setVisible(false);
				teamButton.setEnabled(false);
			}
		}
	}

	public void swapTeam(SwapTeamRequest request) {
		networkManager.setPlayerRole(request.getPlayerName(),
				request.getTeam());
		updatePlayerList();
	}

	public void showError() {
		if (startGameBtn != null) {
			startGameBtn.setEnabled(false);
		}
	}

	public void noError() {
		if (startGameBtn != null) {
			startGameBtn.setEnabled(true);
		}
	}

	public SettingPanel getSettingPanel() {
		return settingPanel;
	}

	public void stopChatPanel() {
		chatPanel.stopReceiveMessage();
	}

	public void focusChat() {
		chatPanel.setVisible(true);
		chatPanel.focusTf();
	}

	ActionListener listener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			JButton jb = (JButton) e.getSource();
			if (jb == startGameBtn) {
				if (!settingPanel.isGameTimeValid()) {
					return;
				}
				networkManager.startGame(GameCore.frame,
						settingPanel.getGameTime());
				chatPanel.stopReceiveMessage();
			} else if (jb == backBtn) {
				networkManager.close();
				GameCore.showMainMenu();
			} else {
				for (int i = 0; i < teamButtonList.size(); i++) {
					if (teamButtonList.get(i) == jb) {
						String playerName = playerLabelList.get(i).getText();
						if (!playerName.equals(Config.PLAYER_NAME)
								|| networkManager.getGameMode() != GameMode.VERSUS) {
							return;
						}
						PlayerRole newRole = networkManager
								.getPlayerRole(playerName) == PlayerRole.SURVIVOR
										? PlayerRole.ZOMBIE
										: PlayerRole.SURVIVOR;
						networkManager.setPlayerRole(playerName, newRole);
						Config.PLAYER_ROLE = newRole;
						networkManager.getGameLobby()
								.sendRequest(new SwapTeamRequest(playerName,
										newRole));
						updatePlayerList();
						return;
					}
				}
			}
		}
	};

	private static class VoiceButtonHandler implements MouseListener {
		private final VoiceChatManager vcm;

		VoiceButtonHandler(VoiceChatManager vcm) {
			this.vcm = vcm;
		}

		@Override
		public void mouseClicked(MouseEvent e) {
		}

		@Override
		public void mouseEntered(MouseEvent e) {
		}

		@Override
		public void mouseExited(MouseEvent e) {
		}

		@Override
		public void mousePressed(MouseEvent e) {
			vcm.captureAudio();
		}

		@Override
		public void mouseReleased(MouseEvent e) {
			vcm.stopCapture();
			vcm.sendVoiceMessage();
		}
	}
}
