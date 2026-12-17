package com.darkdensity.net.lobby;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;

import com.darkdensity.core.NetworkManager;
import com.darkdensity.gui.MultiPlayerSettingPanel;
import com.darkdensity.net.core.GameServer;
import com.darkdensity.net.core.NetUtil;
import com.darkdensity.setting.Config;

/**
 * Lobby messages are serialized GameRequest objects. On the host, requests
 * received from clients are applied locally and relayed to all other clients.
 */
public class GameLobbyRequestReceiver implements Runnable {

	private final NetworkManager networkManager;
	private final Socket socket;
	private final MultiPlayerSettingPanel multiPlayerSettingPanel;

	public GameLobbyRequestReceiver(NetworkManager networkManager, Socket socket) {
		this.networkManager = networkManager;
		this.socket = socket;
		this.multiPlayerSettingPanel = networkManager
				.getMultiPlayerSettingPanel();
	}

	@Override
	public void run() {
		try {
			DataInputStream in = new DataInputStream(socket.getInputStream());
			while (networkManager.getState() == 1 && !socket.isClosed()) {
				int messageLength = in.readInt();
				if (messageLength < 0 || messageLength > 1024 * 1024) {
					break;
				}
				byte[] message = new byte[messageLength];
				in.readFully(message);
				Object raw = NetUtil.deserialize(message);
				if (!(raw instanceof GameRequest)) {
					continue;
				}
				GameRequest request = (GameRequest) raw;

				GameServer gServer = networkManager.getGameServer();
				if (gServer != null) {
					applyRequest(request);
					networkManager.getGameLobby().sendRequest(request);
				} else {
					applyRequest(request);
				}
			}
		} catch (EOFException | SocketException e) {
			// Lobby closed.
		} catch (IOException e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		} catch (Throwable t) {
			if (Config.DEBUGMODE) {
				t.printStackTrace();
			}
		}
	}

	private void applyRequest(GameRequest request) {
		if (request instanceof SwapTeamRequest) {
			SwapTeamRequest swap = (SwapTeamRequest) request;
			networkManager.setPlayerRole(swap.getPlayerName(), swap.getTeam());
			if (multiPlayerSettingPanel != null) {
				multiPlayerSettingPanel.swapTeam(swap);
			}
		} else if (request instanceof ChangeGameTimeRequest) {
			int gameTime = ((ChangeGameTimeRequest) request).getGameTime();
			Config.GAME_WINNING_TIME = gameTime * 60000L;
			if (multiPlayerSettingPanel != null) {
				multiPlayerSettingPanel.getSettingPanel()
						.setGameTimeText(String.valueOf(gameTime));
			}
		} else if (request instanceof ChangeRevealRequest) {
			Config.IS_FULL_REVEAL = ((ChangeRevealRequest) request)
					.isFullReveal();
			if (multiPlayerSettingPanel != null) {
				multiPlayerSettingPanel.getSettingPanel().setRevealState();
			}
		} else if (request instanceof ChangeCheatRequest) {
			Config.IS_CHEAT_ALLOWED = ((ChangeCheatRequest) request).isCheat();
			if (multiPlayerSettingPanel != null) {
				multiPlayerSettingPanel.getSettingPanel().setCheatState();
			}
		} else if (request instanceof ChangeDifficultyRequest) {
			Config.DIFFICULTY = ((ChangeDifficultyRequest) request)
					.getDifficulty();
			if (multiPlayerSettingPanel != null) {
				multiPlayerSettingPanel.getSettingPanel().setDifficultyState();
			}
		}
	}
}
