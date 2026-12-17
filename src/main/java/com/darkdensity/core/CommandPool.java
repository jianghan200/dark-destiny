package com.darkdensity.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.darkdensity.command.Command;
import com.darkdensity.factory.CommandFactory;
import com.darkdensity.net.core.Packet;
import com.darkdensity.setting.Config;

/**
 * Thread-safe queue of commands. The Swing game loop drains it on the event
 * dispatch thread each tick. Commands created during a live multiplayer game
 * are also broadcast; commands created while the world is still loading stay
 * local so every peer can rebuild the same initial state deterministically.
 */
public class CommandPool {
	private final Queue<Command> commandPool = new ConcurrentLinkedQueue<Command>();
	private final Queue<Command> networkCommandPool = new ConcurrentLinkedQueue<Command>();

	private final GameWorld gameWorld;
	private NetworkManager networkManager;
	private volatile boolean isMultiplayer;
	private volatile boolean isServer;

	public CommandPool(GameWorld gameWorld) {
		this.gameWorld = gameWorld;
	}

	public void setNetworkManager(NetworkManager networkManager) {
		this.networkManager = networkManager;
		this.isMultiplayer = networkManager != null;
		this.isServer = networkManager != null
				&& networkManager.getServerSocket() != null;
	}

	/** Snapshot of pending commands, mainly for debugging. */
	public ArrayList<Command> getCommandPool() {
		ArrayList<Command> all = new ArrayList<Command>(commandPool);
		all.addAll(networkCommandPool);
		return all;
	}

	public void addCommand(Command command) {
		if (command == null) {
			return;
		}
		if (isMultiplayer && gameWorld.isRunning()) {
			Packet packet = ((CommandFactory) command)
					.pack(Config.PLAYER_NAME);
			try {
				if (isServer) {
					networkManager.getGameServer().sendNetworkCommand(packet);
				} else {
					networkManager.sendNetworkCommand(packet);
				}
			} catch (RuntimeException e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}
		}
		commandPool.add(command);
	}

	public void addNetworkCommand(Packet packet) {
		// A client ignores its own rebroadcast; it already queued that command.
		if (packet.getSenderName().equals(Config.PLAYER_NAME)) {
			return;
		}
		try {
			// Use a dedicated decoder: the shared factory's commandData is
			// mutated on the EDT while this runs on a network thread.
			CommandFactory decoder = new CommandFactory();
			decoder.setGameWorld(gameWorld);
			decoder.setGridMap(gameWorld.getGridMap());
			Command command = decoder.unpack(packet);
			if (command != null) {
				networkCommandPool.add(command);
			}
		} catch (Throwable t) {
			if (Config.DEBUGMODE) {
				t.printStackTrace();
			}
		}
	}

	/** Drains only locally created commands; used while loading the world. */
	public void executeInitialization() throws IOException,
			InstantiationException, IllegalAccessException,
			ClassNotFoundException {
		executeBatch(commandPool);
	}

	public void execute() throws IOException, InstantiationException,
			IllegalAccessException, ClassNotFoundException {
		executeBatch(commandPool);
		executeBatch(networkCommandPool);
	}

	private void executeBatch(Queue<Command> queue) throws IOException,
			InstantiationException, IllegalAccessException,
			ClassNotFoundException {
		ArrayList<Command> batch = new ArrayList<Command>();
		Command command;
		while ((command = queue.poll()) != null) {
			batch.add(command);
		}
		for (Command pending : batch) {
			pending.execute();
		}
	}

}
