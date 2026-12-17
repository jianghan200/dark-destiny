package com.darkdensity.net.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;

import javax.swing.SwingUtilities;

import com.darkdensity.core.GameCore;
import com.darkdensity.core.GameWorld;
import com.darkdensity.core.NetworkManager;
import com.darkdensity.gui.MultiPlayerSettingPanel;
import com.darkdensity.net.lobby.GameLobbyClient;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.PlayerRole;

/**
 * Client-side connection setup. Joins the lobby over the game socket, listens
 * for roster updates and the host's start configuration, then hands the socket
 * to the in-game receiver thread.
 */
public class GameClientIO {

	private final Socket socket;
	private final NetworkManager networkManager;
	private MultiPlayerSettingPanel multiPlayerSettingPanel;

	public GameClientIO(NetworkManager networkManager, Socket socket) {
		this.socket = socket;
		this.networkManager = networkManager;
	}

	public void handleConnection() {
		try {
			connectToGameLobby();
			waitToStartGame();
		} catch (Throwable t) {
			if (Config.DEBUGMODE) {
				t.printStackTrace();
			}
		}
	}

	public void connectToGameLobby() throws Throwable {
		DataOutputStream out = new DataOutputStream(socket.getOutputStream());
		byte[] name = Config.PLAYER_NAME.getBytes("UTF-8");
		out.writeInt(name.length);
		out.write(name);
		out.flush();

		multiPlayerSettingPanel = new MultiPlayerSettingPanel(GameCore.frame,
				networkManager);
		multiPlayerSettingPanel.setVCM(networkManager.getVoiceChatManager());
		networkManager.setMultiPlayerSettingPanel(multiPlayerSettingPanel);
		GameCore.frame.setContentPane(multiPlayerSettingPanel);
		GameCore.frame.revalidate();
		GameCore.frame.repaint();

		GameLobbyClient gameLobby = new GameLobbyClient(networkManager,
				socket.getInetAddress().getHostAddress());
		networkManager.setGameLobby(gameLobby);
	}

	public void waitToStartGame() {
		Thread thread = new Thread(() -> {
			try {
				DataInputStream in = new DataInputStream(
						socket.getInputStream());
				while (networkManager.getState() == 1) {
					int length = in.readInt();
					if (length < 0 || length > 64 * 1024 * 1024) {
						throw new IOException("Invalid message length "
								+ length);
					}
					byte[] bytes = new byte[length];
					in.readFully(bytes);
					Object payload = NetUtil.deserialize(bytes);
					if (payload instanceof PlayerNameAssignment) {
						Config.PLAYER_NAME = ((PlayerNameAssignment) payload)
								.getName();
					} else if (payload instanceof ArrayList) {
						@SuppressWarnings("unchecked")
						ArrayList<String> players = (ArrayList<String>) payload;
						networkManager.setPlayerList(players);
						if (multiPlayerSettingPanel != null) {
							SwingUtilities.invokeLater(
									() -> multiPlayerSettingPanel
											.updatePlayerList());
						}
					} else if (payload instanceof StartGameInfo) {
						handleStart((StartGameInfo) payload);
						break;
					}
				}
			} catch (EOFException e) {
				handleLobbyClosed();
			} catch (Throwable t) {
				if (Config.DEBUGMODE) {
					t.printStackTrace();
				}
				handleLobbyClosed();
			}
		}, "client-lobby-listener");
		thread.setDaemon(true);
		thread.start();
	}

	private void handleLobbyClosed() {
		if (networkManager.getState() != 1) {
			return;
		}
		networkManager.close();
		SwingUtilities.invokeLater(GameCore::showMainMenu);
	}

	private void handleStart(final StartGameInfo info) throws Exception {
		networkManager.setState(2);
		if (networkManager.getGameLobby() != null) {
			networkManager.getGameLobby().stop();
		}

		Config.IS_NETWORK_MODE = true;
		Config.IS_SERVER = false;
		Config.GAME_WINNING_TIME = info.getGameTimeMinutes() * 60000L;
		Config.GAME_SEED = info.getSeed();
		Config.IS_FULL_REVEAL = info.isFullReveal();
		Config.IS_CHEAT_ALLOWED = info.isCheatAllowed();
		Config.DIFFICULTY = info.getDifficulty();
		Config.AI_SURVIVOR = info.isAiSurvivor();
		Config.AI_ZOMBIE = info.isAiZombie();
		PlayerRole role = info.getRoles().get(Config.PLAYER_NAME);
		Config.PLAYER_ROLE = role == null ? PlayerRole.SURVIVOR : role;

		SwingUtilities.invokeAndWait(() -> {
			try {
				if (multiPlayerSettingPanel != null) {
					multiPlayerSettingPanel.stopChatPanel();
				}
				final GameWorld gameWorld = new GameWorld(GameCore.frame,
						info.getGameMode());
				gameWorld.setNetworkManager(networkManager);
				networkManager.setGameWorld(gameWorld);
				GameCore.frame.setContentPane(gameWorld);
				GameCore.frame.revalidate();
				GameCore.frame.repaint();
				Thread receiver = new Thread(new GameServerCommandReceiver(
						gameWorld, networkManager, socket),
						"game-receiver-client");
				receiver.setDaemon(true);
				receiver.start();
				gameWorld.startGame();
			} catch (Throwable t) {
				t.printStackTrace();
			}
		});
	}
}
