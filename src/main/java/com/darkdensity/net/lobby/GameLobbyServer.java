package com.darkdensity.net.lobby;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

import com.darkdensity.core.NetworkManager;
import com.darkdensity.net.core.NetConstant;
import com.darkdensity.net.core.NetUtil;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.PlayerRole;
/** 
* @author Team A1 - Hei Yin Wong
*/
public class GameLobbyServer extends GameLobby {
	private ServerSocket serverSocket;
	private ArrayList<Socket> clients;
	private Thread gameLoobyThread;

	public GameLobbyServer(NetworkManager networkManager) throws IOException {
		super(networkManager);
		this.serverSocket = new ServerSocket(NetConstant.LOBBY_PORT);
		this.clients = new ArrayList<Socket>();
		gameLoobyThread = new Thread(gameLobbyRunnable);
		gameLoobyThread.start();
	}

	@Override
	public synchronized void sendRequest(GameRequest request) {
		byte[] message;
		ArrayList<Socket> snapshot;
		synchronized (clients) {
			snapshot = new ArrayList<Socket>(clients);
		}
		for (Socket sc : snapshot) {
			try {
				DataOutputStream dataOutputStream = new DataOutputStream(
						sc.getOutputStream());
				message = NetUtil.serialize(request);
				dataOutputStream.writeInt(message.length);
				dataOutputStream.flush();
				dataOutputStream.write(message);
				dataOutputStream.flush();

			} catch (IOException e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}

		}
	}

	/** Gives newly joined clients the host's settings and every team role. */
	private void broadcastCurrentState() {
		sendRequest(new ChangeGameTimeRequest(
				(int) Math.max(1, Config.GAME_WINNING_TIME / 60000)));
		sendRequest(new ChangeRevealRequest(Config.IS_FULL_REVEAL));
		sendRequest(new ChangeCheatRequest(Config.IS_CHEAT_ALLOWED));
		sendRequest(new ChangeDifficultyRequest(Config.DIFFICULTY));
		for (String player : networkManager.getPlayerList()) {
			PlayerRole role = networkManager.getPlayerRole(player);
			sendRequest(new SwapTeamRequest(player, role));
		}
	}

	private Runnable gameLobbyRunnable = new Runnable() {
		DataInputStream dataInputStream;

		@Override
		public void run() {
			try {
				while (networkManager.getState() == 1) {
					Socket socket = serverSocket.accept();
					synchronized (clients) {
						clients.add(socket);
					}
					GameLobbyRequestReceiver gameLobbyRequestReceiver = new GameLobbyRequestReceiver(
							networkManager, socket);
					Thread receiverThread = new Thread(gameLobbyRequestReceiver,
							"lobby-client-receiver");
					receiverThread.setDaemon(true);
					receiverThread.start();
					broadcastCurrentState();
				}

			} catch (IOException e) {
				if (Config.DEBUGMODE && networkManager.getState() == 1) {
					e.printStackTrace();
				}
			}
		}
	};

	public void stop() {
		try {
			this.serverSocket.close();
		} catch (IOException e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		}
		synchronized (clients) {
			for (Socket socket : clients) {
				try {
					socket.close();
				} catch (IOException e) {
					// ignore
				}
			}
			clients.clear();
		}
	}
}
