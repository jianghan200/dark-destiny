package com.darkdensity.net.core;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;

import javax.swing.SwingUtilities;

import com.darkdensity.core.CommandPool;
import com.darkdensity.core.GameWorld;
import com.darkdensity.core.NetworkManager;
import com.darkdensity.setting.Config;

/**
 * Receives length-prefixed objects from one peer. The server relays client
 * commands to the other clients; clients deliver commands into their local
 * queue and handle the server's GameBegin sentinel.
 */
public class GameServerCommandReceiver implements Runnable {

	private final Socket socket;
	private final NetworkManager networkManager;
	private final CommandPool commandPool;
	private final GameWorld gameWorld;

	public GameServerCommandReceiver(GameWorld gameWorld,
			NetworkManager networkManager, Socket socket) {
		this.socket = socket;
		this.networkManager = networkManager;
		this.commandPool = gameWorld.getCommandPool();
		this.gameWorld = gameWorld;
	}

	@Override
	public void run() {
		try {
			DataInputStream in = new DataInputStream(socket.getInputStream());
			while (!socket.isClosed()) {
				int messageLength = in.readInt();
				if (messageLength < 0 || messageLength > 64 * 1024 * 1024) {
					break;
				}
				byte[] message = new byte[messageLength];
				in.readFully(message);
				Object payload = NetUtil.deserialize(message);

				if (payload instanceof GameBegin) {
					SwingUtilities.invokeLater(() -> gameWorld.beginGame());
				} else if (payload instanceof Packet) {
					Packet packet = (Packet) payload;
					commandPool.addNetworkCommand(packet);
					GameServer server = networkManager.getGameServer();
					if (server != null) {
						server.sendNetworkCommand(packet);
					}
				}
			}
		} catch (EOFException | SocketException e) {
			handleConnectionLost();
		} catch (IOException e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		} catch (Throwable e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		}
	}

	/** If the host disappears mid-game, clients return to the main menu. */
	private void handleConnectionLost() {
		if (networkManager.getGameServer() != null) {
			return;
		}
		if (networkManager.getState() == 0 || !Config.IS_NETWORK_MODE) {
			return;
		}
		SwingUtilities.invokeLater(() -> {
			if (!gameWorld.isEnded()) {
				gameWorld.exitGameWorld();
			}
		});
	}
}
