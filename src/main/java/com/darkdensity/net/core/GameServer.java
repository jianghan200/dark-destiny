package com.darkdensity.net.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import com.darkdensity.core.GameWorld;
import com.darkdensity.core.NetworkManager;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.Difficulty;
import com.darkdensity.setting.Constant.GameMode;
import com.darkdensity.setting.Constant.PlayerRole;

/**
 * Host-side networking. Accepts lobby clients, announces roster changes, sends
 * the start configuration and broadcasts game commands to every client.
 */
public class GameServer implements Runnable {

	private static final int MAX_NAME_LENGTH = 64;

	private final NetworkManager networkManager;
	private final ServerSocket serverSocket;
	private final ArrayList<Socket> clients = new ArrayList<Socket>();
	private final Object writeLock = new Object();
	private volatile int status = 1;

	public GameServer(NetworkManager networkManager) {
		this.networkManager = networkManager;
		this.serverSocket = networkManager.getServerSocket();
	}

	@Override
	public void run() {
		while (status == 1) {
			Socket cs = null;
			try {
				cs = serverSocket.accept();
				DataInputStream in = new DataInputStream(cs.getInputStream());
				int length = in.readInt();
				if (length <= 0 || length > MAX_NAME_LENGTH * 4) {
					cs.close();
					continue;
				}
				byte[] bytes = new byte[length];
				in.readFully(bytes);
				String requested = new String(bytes, "UTF-8").trim();
				String assigned = networkManager.addPlayer(requested);
				if (!assigned.equals(requested)) {
					send(cs, new PlayerNameAssignment(assigned));
				}
				synchronized (clients) {
					clients.add(cs);
				}
				notifyPlayerChange();
			} catch (SocketException e) {
				// Server socket was closed (lobby ended or host left).
				if (Config.DEBUGMODE && status == 1) {
					e.printStackTrace();
				}
				break;
			} catch (EOFException e) {
				closeQuietly(cs);
			} catch (Exception e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
				closeQuietly(cs);
			}
		}
	}

	private void send(Socket socket, Object payload) throws IOException {
		byte[] bytes = NetUtil.serialize(payload);
		synchronized (writeLock) {
			DataOutputStream out = new DataOutputStream(socket.getOutputStream());
			out.writeInt(bytes.length);
			out.flush();
			out.write(bytes);
			out.flush();
		}
	}

	private ArrayList<Socket> clientSnapshot() {
		synchronized (clients) {
			return new ArrayList<Socket>(clients);
		}
	}

	private void notifyPlayerChange() {
		for (Socket socket : clientSnapshot()) {
			try {
				send(socket, networkManager.getPlayerList());
			} catch (Exception e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}
		}
	}

	public void startGame(final JFrame parent, final int gameTime) {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> startGame(parent, gameTime));
			return;
		}
		status = 0;
		stopAccepting();
		networkManager.setState(0);

		if (networkManager.getGameLobby() != null) {
			networkManager.getGameLobby().stop();
		}
		if (networkManager.getMultiPlayerSettingPanel() != null) {
			networkManager.getMultiPlayerSettingPanel().stopChatPanel();
		}

		StartGameInfo info = buildStartInfo(gameTime);
		Config.IS_NETWORK_MODE = true;
		Config.IS_SERVER = true;
		Config.PLAYER_ROLE = info.getRoles().getOrDefault(Config.PLAYER_NAME,
				PlayerRole.SURVIVOR);
		Config.GAME_SEED = info.getSeed();
		Config.AI_SURVIVOR = info.isAiSurvivor();
		Config.AI_ZOMBIE = info.isAiZombie();
		Config.GAME_WINNING_TIME = info.getGameTimeMinutes() * 60000L;
		Config.IS_FULL_REVEAL = info.isFullReveal();
		Config.IS_CHEAT_ALLOWED = info.isCheatAllowed();
		Config.DIFFICULTY = info.getDifficulty();

		// Tell clients to build the world and wait for GameBegin.
		for (Socket socket : clientSnapshot()) {
			try {
				send(socket, info);
			} catch (Exception e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}
		}

		try {
			final GameWorld gameWorld = new GameWorld(parent,
					info.getGameMode());
			gameWorld.setNetworkManager(networkManager);
			networkManager.setGameWorld(gameWorld);
			parent.setContentPane(gameWorld);
			parent.revalidate();
			parent.repaint();
			for (Socket socket : clientSnapshot()) {
				Thread receiver = new Thread(new GameServerCommandReceiver(
						gameWorld, networkManager, socket),
						"game-receiver-server");
				receiver.setDaemon(true);
				receiver.start();
			}
			gameWorld.startGame();
		} catch (Throwable t) {
			t.printStackTrace();
		}
	}

	private StartGameInfo buildStartInfo(int ignoredGameTime) {
		ArrayList<String> players = networkManager.getPlayerList();
		HashMap<String, PlayerRole> roles = networkManager
				.getPlayerRolesSnapshot();
		roles.keySet().retainAll(players);
		for (String player : players) {
			roles.putIfAbsent(player, PlayerRole.SURVIVOR);
			if (networkManager.getGameMode() == GameMode.COOP) {
				roles.put(player, PlayerRole.SURVIVOR);
			}
		}
		boolean humansSurvivor = roles.containsValue(PlayerRole.SURVIVOR);
		boolean humansZombie = roles.containsValue(PlayerRole.ZOMBIE);
		boolean aiSurvivor = !humansSurvivor;
		boolean aiZombie = !humansZombie;
		int minutes = (int) Math.max(1, Config.GAME_WINNING_TIME / 60000);
		int clampedMinutes = Math.min(120, minutes);
		Difficulty difficulty = Config.DIFFICULTY;
		return new StartGameInfo(networkManager.getGameMode(), clampedMinutes,
				new Random().nextLong(), Config.IS_FULL_REVEAL,
				Config.IS_CHEAT_ALLOWED, difficulty, players, roles,
				aiSurvivor, aiZombie);
	}

	/** Broadcast to all clients; safe to call from the EDT or receiver threads. */
	public void sendNetworkCommand(Object packet) {
		for (Socket socket : clientSnapshot()) {
			try {
				send(socket, packet);
			} catch (Exception e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}
		}
	}

	public void sendGameBegin() {
		sendNetworkCommand(new GameBegin());
	}

	/** Closes the listening socket while keeping existing client sockets. */
	public void stopAccepting() {
		status = 0;
		if (serverSocket != null && !serverSocket.isClosed()) {
			closeQuietly(serverSocket);
		}
	}

	public void shutdown() {
		stopAccepting();
		for (Socket socket : clientSnapshot()) {
			closeQuietly(socket);
		}
		synchronized (clients) {
			clients.clear();
		}
	}

	private static void closeQuietly(java.io.Closeable closeable) {
		if (closeable == null) {
			return;
		}
		try {
			closeable.close();
		} catch (IOException e) {
			// ignore
		}
	}

	public NetworkManager getNetworkManager() {
		return networkManager;
	}
}
