package com.darkdensity.net.chat;

import java.io.IOException;
import java.net.*;

import java.util.*;

import com.darkdensity.command.Command;
import com.darkdensity.core.CommandPool;
import com.darkdensity.core.GameWorld;
import com.darkdensity.factory.CommandFactory;
import com.darkdensity.setting.Cheat;
import com.darkdensity.setting.Config;

/**
 * 
* @ClassName: ChatManager
* @Description: Chat manager manage all the fucntions related to chat
* @author Team A1 - Hei Yin Wong
* @date Mar 28, 2014 3:27:21 AM
 */
public class ChatManager {

	private MulticastSocket mcastSocket;
	private int ttl;
	private Cheat cheat;
	private CommandPool commandPool;
	private CommandFactory commandFactory;
	private InetAddress broadcastAddress = null;

	public ChatManager() {
		//Create a UDP multicast object
		cheat = new Cheat();

		try {

			System.setProperty("java.net.preferIPv4Stack", "true");

			//因为该MulticastSocket对象需要接收，所以有指定端口
			mcastSocket = new MulticastSocket(Config.CHAT_PORT);
			mcastSocket.setReuseAddress(true);
			ttl = mcastSocket.getTimeToLive();

			Enumeration e = NetworkInterface.getNetworkInterfaces();
			while (e.hasMoreElements()) {
				NetworkInterface n = (NetworkInterface) e.nextElement();
				Enumeration ee = n.getInetAddresses();
				while (ee.hasMoreElements()) {
					InetAddress i = (InetAddress) ee.nextElement();
					if (i.isSiteLocalAddress() && !i.isAnyLocalAddress() && !i.isLinkLocalAddress()
							&& !i.isLoopbackAddress() && !i.isMulticastAddress()) {
						mcastSocket.setNetworkInterface(NetworkInterface.getByName(n.getName()));
					}
				}
			}

			broadcastAddress = InetAddress.getByName(Config.CHAT_GROUP);
			//将该socket加入指定的多点广播地址
			mcastSocket.joinGroup(broadcastAddress);
			commandFactory = new CommandFactory();


		} catch (IOException e) {
			// TODO Auto-generated catch block
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		}
	}

	public String receiveMessage() throws IOException {
		if (mcastSocket == null || mcastSocket.isClosed()) {
			return null;
		}
		byte buf[] = new byte[1024];
		DatagramPacket datapack = new DatagramPacket(buf, buf.length);
		mcastSocket.receive(datapack);
		return new String(datapack.getData(), 0, datapack.getLength());
	}

	public void sendMessage(String message) throws Exception {
		if (mcastSocket == null || mcastSocket.isClosed()) {
			return;
		}
		message = Config.PLAYER_NAME + ": " + message;
		byte[] buf = message.getBytes();
		DatagramPacket pack = new DatagramPacket(buf, buf.length,
				InetAddress.getByName(Config.CHAT_GROUP), Config.CHAT_PORT);
		mcastSocket.send(pack);
	}

	public boolean isAvailable() {
		return mcastSocket != null && !mcastSocket.isClosed();
	}

	public void closeSocket() {
		if (this.mcastSocket != null) {
			this.mcastSocket.close();
		}
	}

	public void setCommandPool(GameWorld gameworld) {
		//Command is required for handling cheat
		// TODO Auto-generated method stub
		this.commandPool = gameworld.getCommandPool();
		this.commandFactory.setCommandPool(gameworld.getCommandPool());
		this.commandFactory.setGameWorld(gameworld);

	}
}
