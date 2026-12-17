package com.darkdensity.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import com.darkdensity.core.NetworkManager;
import com.darkdensity.net.lobby.ChangeCheatRequest;
import com.darkdensity.net.lobby.ChangeDifficultyRequest;
import com.darkdensity.net.lobby.ChangeGameTimeRequest;
import com.darkdensity.net.lobby.ChangeRevealRequest;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.Difficulty;
import com.darkdensity.setting.NLS;

/**
 * Shared settings panel for single player and multiplayer lobbies. In a
 * multiplayer lobby only the host can edit the settings; clients merely see
 * the values broadcast by the host.
 */
public class SettingPanel extends JPanel implements DocumentListener,
		ItemListener {

	private static final int MIN_GAME_MINUTES = 1;
	private static final int MAX_GAME_MINUTES = 120;

	private final NLS nls;
	private final NetworkManager networkManager;
	private final boolean editable;

	private JTextField gameTimetxt;
	private JLabel gameTimelbl;
	private JLabel gameTimeValuelbl;
	private boolean gameTimeValid = true;

	private JCheckBox dark_box;
	private JCheckBox cheat_box;

	private JRadioButtonMenuItem difficulty_easy;
	private JRadioButtonMenuItem difficulty_normal;
	private JRadioButtonMenuItem difficulty_hard;
	private JRadioButtonMenuItem difficulty_impossible;

	public SettingPanel() {
		this(null);
	}

	public SettingPanel(NetworkManager networkManager) {
		this.nls = NLS.getInstance();
		boolean network = networkManager != null;
		this.editable = !network || networkManager.getServerSocket() != null;
		this.networkManager = network && this.editable ? networkManager
				: null;

		setLayout(null);
		setSize(270, 600);
		setOpaque(false);

		gameTimelbl = AbstractPanel.getStyledLable(nls.winningTime_lbl);
		gameTimelbl.setLocation(10, 0);
		this.add(gameTimelbl);

		if (editable) {
			gameTimetxt = new JTextField();
			gameTimetxt.setLocation(
					gameTimelbl.getLocation().x + gameTimelbl.getWidth() + 20,
					gameTimelbl.getLocation().y);
			gameTimetxt.setSize(new Dimension(gameTimelbl.getWidth(), 30));
			gameTimetxt.setText(
					String.valueOf(Config.GAME_WINNING_TIME / 60000));
			gameTimetxt.getDocument().addDocumentListener(this);
			AbstractPanel.setUnder(gameTimetxt, gameTimelbl, 5);
			this.add(gameTimetxt);
		} else {
			gameTimeValuelbl = new JLabel(
					String.valueOf(Config.GAME_WINNING_TIME / 60000));
			gameTimeValuelbl.setLocation(
					gameTimelbl.getLocation().x + gameTimelbl.getWidth() + 30,
					gameTimelbl.getLocation().y + 5);
			gameTimeValuelbl.setSize(120, 20);
			gameTimeValuelbl.setForeground(Color.WHITE);
			gameTimeValuelbl.setIgnoreRepaint(true);
			this.add(gameTimeValuelbl);
		}

		JLabel dark_lable = AbstractPanel.getStyledLable(nls.reveallbl);
		this.add(dark_lable);
		dark_box = AbstractPanel.getStyledCheckBox(nls.revealfull,
				Config.IS_FULL_REVEAL);
		dark_box.setToolTipText(nls.revealTip);
		this.add(dark_box);
		AbstractPanel.setUnder(dark_lable, gameTimelbl, 40);
		AbstractPanel.setUnder(dark_box, dark_lable, 5);
		dark_box.addItemListener(this);

		JLabel cheat_lable = AbstractPanel.getStyledLable(nls.cheatlbl);
		this.add(cheat_lable);
		cheat_box = AbstractPanel.getStyledCheckBox(nls.onlbl,
				Config.IS_CHEAT_ALLOWED);
		this.add(cheat_box);
		AbstractPanel.setUnder(cheat_lable, dark_box, 20);
		AbstractPanel.setUnder(cheat_box, cheat_lable, 5);
		cheat_box.addItemListener(this);

		JLabel difficulty_lable = AbstractPanel
				.getStyledLable(nls.difficultylbl);
		this.add(difficulty_lable);
		ButtonGroup difficultyGroup = new ButtonGroup();
		difficulty_easy = AbstractPanel
				.getStyledRadioButton(nls.difficulty_easylbl);
		difficulty_normal = AbstractPanel
				.getStyledRadioButton(nls.difficulty_normallbl);
		difficulty_hard = AbstractPanel
				.getStyledRadioButton(nls.difficulty_hard);
		difficulty_impossible = AbstractPanel
				.getStyledRadioButton(nls.difficlty_impossible);
		difficultyGroup.add(difficulty_easy);
		difficultyGroup.add(difficulty_normal);
		difficultyGroup.add(difficulty_hard);
		difficultyGroup.add(difficulty_impossible);
		this.add(difficulty_easy);
		this.add(difficulty_normal);
		this.add(difficulty_hard);
		this.add(difficulty_impossible);
		AbstractPanel.setUnder(difficulty_lable, cheat_box, 20);
		AbstractPanel.setUnder(difficulty_easy, difficulty_lable, 5);
		AbstractPanel.setLeft(difficulty_normal, difficulty_easy, 10);
		AbstractPanel.setUnder(difficulty_hard, difficulty_easy, 5);
		AbstractPanel.setLeft(difficulty_impossible, difficulty_hard, 10);

		ActionListener difficultyListener = e -> {
			JRadioButtonMenuItem source = (JRadioButtonMenuItem) e.getSource();
			Difficulty selected = Difficulty.NORMAL;
			if (source == difficulty_easy) {
				selected = Difficulty.EASY;
			} else if (source == difficulty_hard) {
				selected = Difficulty.HARD;
			} else if (source == difficulty_impossible) {
				selected = Difficulty.IMPOSSIBLE;
			}
			applyDifficulty(selected, true);
		};
		difficulty_easy.addActionListener(difficultyListener);
		difficulty_normal.addActionListener(difficultyListener);
		difficulty_hard.addActionListener(difficultyListener);
		difficulty_impossible.addActionListener(difficultyListener);
		updateDifficultySelection(Config.DIFFICULTY);

		dark_box.setEnabled(editable);
		cheat_box.setEnabled(editable);
		difficulty_easy.setEnabled(editable);
		difficulty_normal.setEnabled(editable);
		difficulty_hard.setEnabled(editable);
		difficulty_impossible.setEnabled(editable);
	}

	private void applyDifficulty(Difficulty selected, boolean notifyHost) {
		Config.DIFFICULTY = selected;
		updateDifficultySelection(selected);
		if (notifyHost && networkManager != null) {
			networkManager.getGameLobby()
					.sendRequest(new ChangeDifficultyRequest(selected));
		}
	}

	private void updateDifficultySelection(Difficulty selected) {
		switch (selected) {
		case EASY:
			difficulty_easy.setSelected(true);
			break;
		case HARD:
			difficulty_hard.setSelected(true);
			break;
		case IMPOSSIBLE:
			difficulty_impossible.setSelected(true);
			break;
		case NORMAL:
		default:
			difficulty_normal.setSelected(true);
			break;
		}
	}

	/** Current game length in milliseconds. */
	public int getGameTime() {
		return getGameTimeMinutes() * 60000;
	}

	public int getGameTimeMinutes() {
		if (gameTimetxt != null) {
			try {
				int minutes = Integer.parseInt(gameTimetxt.getText().trim());
				if (isValidMinutes(minutes)) {
					return minutes;
				}
			} catch (NumberFormatException e) {
				// fall through to the last accepted configuration
			}
		}
		return (int) (Config.GAME_WINNING_TIME / 60000);
	}

	public boolean isGameTimeValid() {
		return gameTimeValid;
	}

	private static boolean isValidMinutes(int minutes) {
		return minutes >= MIN_GAME_MINUTES && minutes <= MAX_GAME_MINUTES;
	}

	private void setGameTimeValid(boolean valid) {
		gameTimeValid = valid;
		if (gameTimetxt != null) {
			gameTimetxt.setForeground(valid ? Color.BLACK : Color.RED);
		}
		if (networkManager != null && getParent() instanceof MultiPlayerSettingPanel) {
			MultiPlayerSettingPanel parent = (MultiPlayerSettingPanel) getParent();
			if (valid) {
				parent.noError();
			} else {
				parent.showError();
			}
		}
	}

	@Override
	public void changedUpdate(DocumentEvent e) {
		inputValidate(e);
	}

	@Override
	public void insertUpdate(DocumentEvent e) {
		inputValidate(e);
	}

	@Override
	public void removeUpdate(DocumentEvent e) {
		inputValidate(e);
	}

	private void inputValidate(DocumentEvent e) {
		String text = gameTimetxt.getText().trim();
		try {
			int minutes = Integer.parseInt(text);
			if (!isValidMinutes(minutes)) {
				setGameTimeValid(false);
				return;
			}
			setGameTimeValid(true);
			Config.GAME_WINNING_TIME = minutes * 60000L;
			if (networkManager != null) {
				networkManager.getGameLobby()
						.sendRequest(new ChangeGameTimeRequest(minutes));
			}
		} catch (NumberFormatException ex) {
			setGameTimeValid(false);
		}
	}

	@Override
	public void itemStateChanged(ItemEvent e) {
		Object source = e.getItemSelectable();
		if (source == dark_box) {
			Config.IS_FULL_REVEAL = dark_box.isSelected();
			if (networkManager != null) {
				networkManager.getGameLobby().sendRequest(
						new ChangeRevealRequest(Config.IS_FULL_REVEAL));
			}
		} else if (source == cheat_box) {
			Config.IS_CHEAT_ALLOWED = cheat_box.isSelected();
			if (networkManager != null) {
				networkManager.getGameLobby().sendRequest(
						new ChangeCheatRequest(Config.IS_CHEAT_ALLOWED));
			}
		}
	}

	/** Applies a game length broadcast by the host (minutes). */
	public void setGameTimeText(String minutes) {
		if (gameTimeValuelbl != null) {
			gameTimeValuelbl.setText(minutes);
		}
		try {
			Config.GAME_WINNING_TIME = Long.parseLong(minutes) * 60000L;
		} catch (NumberFormatException e) {
			// ignore malformed announcement
		}
	}

	public void setCheatState() {
		if (cheat_box.isSelected() != Config.IS_CHEAT_ALLOWED) {
			cheat_box.setSelected(Config.IS_CHEAT_ALLOWED);
		}
	}

	public void setRevealState() {
		if (dark_box.isSelected() != Config.IS_FULL_REVEAL) {
			dark_box.setSelected(Config.IS_FULL_REVEAL);
		}
	}

	public void setDifficultyState() {
		updateDifficultySelection(Config.DIFFICULTY);
	}
}
