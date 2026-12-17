package com.darkdensity.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTextField;

import com.darkdensity.core.NetworkManager;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.GameMode;

/**
 * Host/join screen for both cooperative (all humans on the survivor team
 * against AI zombies) and competitive (humans may occupy either team) modes.
 */
public class VersusPanel extends AbstractPanel {

	private final JButton backBtn;
	private final JButton createServerBtn;
	private final JButton connectBtn;
	private final JFrame parentFrame;
	private final JTextField playername;
	private final JTextField iptxt;
	private final JLabel modeLbl;
	private final JLabel statusLbl;
	private final GameMode gameMode;

	public VersusPanel(JFrame parent) {
		this(parent, GameMode.VERSUS);
	}

	public VersusPanel(JFrame parent, GameMode gameMode) {
		super(parent);
		this.parentFrame = parent;
		this.gameMode = gameMode;
		setLayout(null);

		backBtn = getStyledButton(nls.backBtn);
		backBtn.setLocation(20, 20);
		initButton(backBtn);

		modeLbl = new JLabel(gameMode == GameMode.COOP ? nls.coopBtn
				: nls.vsBtn);
		modeLbl.setFont(new java.awt.Font("Tahoma", java.awt.Font.BOLD, 28));
		modeLbl.setForeground(Color.WHITE);
		modeLbl.setSize(300, 40);
		modeLbl.setLocation(getWidth() / 2 - 150, getHeight() / 2 - 170);
		modeLbl.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
		this.add(modeLbl);

		createServerBtn = getStyledButton(nls.createGamebtn);
		createServerBtn.setLocation(
				getWidth() / 2 - createServerBtn.getWidth() / 2,
				getHeight() / 2);
		createServerBtn.addActionListener(listener);
		this.add(createServerBtn);

		JLabel playernamelbl = new JLabel(nls.playernamelbl);
		playernamelbl.setSize(120, 20);
		playernamelbl.setLocation(createServerBtn.getLocation().x,
				getHeight() / 2 - createServerBtn.getHeight() - 10);
		initLabel(playernamelbl);

		playername = new JTextField(Config.PLAYER_NAME);
		playername.setSize(150, 20);
		playername.setLocation(
				playernamelbl.getLocation().x + playernamelbl.getWidth() + 5,
				playernamelbl.getLocation().y);
		this.add(playername);

		JLabel iplbl = new JLabel(nls.iplbl);
		iplbl.setSize(60, 20);
		iplbl.setLocation(createServerBtn.getLocation().x,
				getHeight() / 2 + createServerBtn.getHeight() + 20);
		initLabel(iplbl);

		iptxt = new JTextField();
		iptxt.setSize(150, 20);
		iptxt.setLocation(iplbl.getLocation().x + 60, iplbl.getLocation().y);
		this.add(iptxt);

		connectBtn = getStyledButton(nls.connectbtn);
		connectBtn.setLocation(createServerBtn.getLocation().x,
				iplbl.getLocation().y + iplbl.getHeight() + 20);
		initButton(connectBtn);

		statusLbl = new JLabel();
		statusLbl.setForeground(new Color(255, 180, 80));
		statusLbl.setSize(600, 20);
		statusLbl.setLocation(getWidth() / 2 - 300,
				getHeight() / 2 + 140);
		statusLbl.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
		this.add(statusLbl);
	}

	private void initLabel(JLabel jLabel) {
		jLabel.setForeground(Color.WHITE);
		jLabel.setIgnoreRepaint(true);
		jLabel.setVisible(true);
		this.add(jLabel);
	}

	private void initButton(JButton button) {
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

	private boolean applyPlayerName() {
		String name = playername.getText().trim();
		if (name.isEmpty()) {
			statusLbl.setText("Please enter a player name.");
			return false;
		}
		Config.PLAYER_NAME = name;
		return true;
	}

	ActionListener listener = new ActionListener() {
		public void actionPerformed(ActionEvent e) {
			JButton button = (JButton) e.getSource();
			if (button.equals(backBtn)) {
				parentFrame.setContentPane(new MainMenuPanel(parentFrame));
				parentFrame.revalidate();
				parentFrame.repaint();
				return;
			}
			if (!applyPlayerName()) {
				return;
			}
			if (button.equals(createServerBtn)) {
				try {
					new NetworkManager(gameMode);
				} catch (Throwable ex) {
					statusLbl.setText("Could not host: " + ex.getMessage());
					if (Config.DEBUGMODE) {
						ex.printStackTrace();
					}
				}
			} else if (button.equals(connectBtn)) {
				String ip = iptxt.getText().trim();
				if (ip.isEmpty()) {
					statusLbl.setText("Please enter the host IP address.");
					return;
				}
				statusLbl.setText("Connecting to " + ip + "...");
				try {
					new NetworkManager(ip, gameMode);
				} catch (Throwable ex) {
					statusLbl.setText("Could not connect: " + ex.getMessage());
					if (Config.DEBUGMODE) {
						ex.printStackTrace();
					}
				}
			}
		}
	};
}
