package com.darkdensity.core;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import com.darkdensity.gui.MultiPlayerSettingPanel;
import com.darkdensity.net.chat.VoiceChatClient;
import com.darkdensity.net.chat.VoiceChatManager;
import com.darkdensity.net.chat.VoiceChatServer;
import com.darkdensity.net.core.GameClientIO;
import com.darkdensity.net.core.GameServer;
import com.darkdensity.net.core.NetConstant;
import com.darkdensity.net.core.NetUtil;
import com.darkdensity.net.lobby.GameLobby;
import com.darkdensity.net.lobby.GameLobbyServer;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.GameMode;
import com.darkdensity.setting.Constant.PlayerRole;

/**
 * Owns the host or client side of multiplayer: lobby membership and roles,
 * the game socket, and cleanup when leaving a lobby or game.
 */
public class NetworkManager {
	private ServerSocket serverSocket;
	private Socket clientSocket;
	private final ArrayList<String> playerList = new ArrayList<String>();
	private final LinkedHashMap<String, PlayerRole> playerRoles = new LinkedHashMap<String, PlayerRole>();
	private volatile int state;
	private MultiPlayerSettingPanel multiPlayerSettingPanel;
	private JFrame jFrame;
	private GameServer gameServer;
	private GameWorld gameWorld;
	private String serverAddress;
	private VoiceChatManager voiceChatManager;
	private GameLobby gameLobby;
	private final GameMode gameMode;

	public NetworkManager() throws IOException {
		this(GameMode.VERSUS);
	}

	/** Starts hosting a lobby for the requested mode. */
	public NetworkManager(GameMode mode) throws IOException {
		this.gameMode = mode;
		this.jFrame = GameCore.frame;
		this.state = 1;
		this.serverSocket = new ServerSocket(NetConstant.GAME_WORLD_PORT);
		try {
			this.serverAddress = InetAddress.getLocalHost().getHostAddress();
		} catch (IOException e) {
			this.serverAddress = "127.0.0.1";
		}

		this.multiPlayerSettingPanel = new MultiPlayerSettingPanel(
				GameCore.frame, this);
		GameCore.frame.setContentPane(multiPlayerSettingPanel);

		addPlayer(Config.PLAYER_NAME);

		gameServer = new GameServer(this);
		Thread serverThread = new Thread(gameServer, "game-server");
		serverThread.setDaemon(true);
		serverThread.start();

		try {
			voiceChatManager = new VoiceChatServer();
			multiPlayerSettingPanel.setVCM(voiceChatManager);
		} catch (Throwable t) {
			if (Config.DEBUGMODE) {
				t.printStackTrace();
			}
		}

		gameLobby = new GameLobbyServer(this);
	}

	public NetworkManager(String ipaddress) throws Throwable {
		this(ipaddress, GameMode.VERSUS);
	}

	/** Connects to a hosted lobby. */
	public NetworkManager(String ipaddress, GameMode mode) throws Throwable {
		this.gameMode = mode;
		this.state = 1;
		this.jFrame = GameCore.frame;
		this.serverAddress = ipaddress;
		this.clientSocket = new Socket();
		this.clientSocket.connect(
				new InetSocketAddress(ipaddress, NetConstant.GAME_WORLD_PORT),
				NetConstant.TIMEOUT);
		try {
			voiceChatManager = new VoiceChatClient(ipaddress);
		} catch (Throwable t) {
			if (Config.DEBUGMODE) {
				t.printStackTrace();
			}
		}
		GameClientIO gameClientIO = new GameClientIO(this, clientSocket);
		gameClientIO.handleConnection();
	}

	public ServerSocket getServerSocket() {
		return serverSocket;
	}

	public boolean isHost() {
		return serverSocket != null;
	}

	public GameMode getGameMode() {
		return gameMode;
	}

	/** Adds a player, choosing a unique suffix if the name is taken. */
	public synchronized String addPlayer(String requestedName) {
		String base = requestedName == null || requestedName.trim().isEmpty()
				? "Player" : requestedName.trim();
		String name = base;
		int suffix = 2;
		while (playerList.contains(name)) {
			name = base + " (" + suffix + ")";
			suffix++;
		}
		playerList.add(name);
		playerRoles.put(name, PlayerRole.SURVIVOR);
		if (multiPlayerSettingPanel != null) {
			SwingUtilities.invokeLater(
					() -> multiPlayerSettingPanel.updatePlayerList());
		}
		return name;
	}

	public synchronized ArrayList<String> getPlayerList() {
		return new ArrayList<String>(playerList);
	}

	public synchronized HashMap<String, PlayerRole> getPlayerRolesSnapshot() {
		return new HashMap<String, PlayerRole>(playerRoles);
	}

	public synchronized PlayerRole getPlayerRole(String playerName) {
		PlayerRole role = playerRoles.get(playerName);
		return role == null ? PlayerRole.SURVIVOR : role;
	}

	/** Updates the role map. Co-op always forces every human onto survivors. */
	public synchronized void setPlayerRole(String playerName, PlayerRole role) {
		if (role == null) {
			return;
		}
		if (gameMode == GameMode.COOP) {
			role = PlayerRole.SURVIVOR;
		}
		if (playerRoles.containsKey(playerName)) {
			playerRoles.put(playerName, role);
			if (multiPlayerSettingPanel != null) {
				SwingUtilities.invokeLater(
						() -> multiPlayerSettingPanel.updatePlayerList());
			}
		}
	}

	public int getState() {
		return state;
	}

	public void setState(int state) {
		this.state = state;
	}

	public synchronized void setPlayerList(ArrayList<String> list) {
		playerList.clear();
		for (String name : list) {
			playerList.add(name);
			if (!playerRoles.containsKey(name)) {
				playerRoles.put(name, PlayerRole.SURVIVOR);
			}
		}
	}

	public void startGame(JFrame parent, int gameTime) {
		this.gameServer.startGame(parent, gameTime);
	}

	public GameWorld getGameWorld() {
		return gameWorld;
	}

	public void setGameWorld(GameWorld gameWorld) {
		this.gameWorld = gameWorld;
	}

	public GameServer getGameServer() {
		return gameServer;
	}

	/** Client-to-host command send. */
	public synchronized void sendNetworkCommand(Object packet) {
		if (clientSocket == null || clientSocket.isClosed()) {
			return;
		}
		try {
			DataOutputStream dataOutputStream = new DataOutputStream(
					clientSocket.getOutputStream());
			byte[] gameCommandAry = NetUtil.serialize(packet);
			dataOutputStream.writeInt(gameCommandAry.length);
			dataOutputStream.flush();
			dataOutputStream.write(gameCommandAry);
			dataOutputStream.flush();
		} catch (Exception e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		}
	}

	public JFrame getFrame() {
		return jFrame;
	}

	public String getServerAddress() {
		return serverAddress;
	}

	public VoiceChatManager getVoiceChatManager() {
		return this.voiceChatManager;
	}

	public MultiPlayerSettingPanel getMultiPlayerSettingPanel() {
		return multiPlayerSettingPanel;
	}

	public GameLobby getGameLobby() {
		return gameLobby;
	}

	public void setGameLobby(GameLobby gameLobby) {
		this.gameLobby = gameLobby;
	}

	public void setMultiPlayerSettingPanel(
			MultiPlayerSettingPanel multiPlayerSettingPanel) {
		this.multiPlayerSettingPanel = multiPlayerSettingPanel;
	}

	/** Closes lobby/game connections. Safe to call more than once. */
	public void close() {
		state = 0;
		if (gameLobby != null) {
			gameLobby.stop();
		}
		if (gameServer != null) {
			gameServer.shutdown();
		}
		if (serverSocket != null) {
			try {
				serverSocket.close();
			} catch (IOException e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}
		}
		if (clientSocket != null) {
			try {
				clientSocket.close();
			} catch (IOException e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}
		}
		if (voiceChatManager != null) {
			voiceChatManager.stopReceiveMessage();
		}
		if (multiPlayerSettingPanel != null) {
			multiPlayerSettingPanel.stopChatPanel();
		}
	}

	/** Snapshot of the player role map for StartGameInfo. */
	public Map<String, PlayerRole> getPlayerRoles() {
		return getPlayerRolesSnapshot();
	}
}
