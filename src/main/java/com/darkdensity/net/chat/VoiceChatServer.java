package com.darkdensity.net.chat;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

import com.darkdensity.net.core.NetConstant;
import com.darkdensity.setting.Config;

/** Host-side voice relay. Clients send audio chunks; the host fans them out. */
public class VoiceChatServer extends VoiceChatManager {

	private final ServerSocket serverSocket;
	private final ArrayList<Socket> clients = new ArrayList<Socket>();
	private final ArrayList<VoiceMessageReceiver> receivers = new ArrayList<VoiceMessageReceiver>();
	private final Object writeLock = new Object();

	public VoiceChatServer() {
		super();
		ServerSocket created = null;
		try {
			created = new ServerSocket(NetConstant.VOICE_MESSAGE_PORT);
		} catch (IOException e) {
			if (Config.DEBUGMODE) {
				System.err.println("Voice chat server unavailable: "
						+ e.getMessage());
			}
		}
		this.serverSocket = created;
		if (serverSocket != null) {
			Thread acceptThread = new Thread(() -> {
				try {
					while (!serverSocket.isClosed()) {
						Socket socket = serverSocket.accept();
						socket.setTcpNoDelay(true);
						synchronized (clients) {
							clients.add(socket);
						}
						VoiceMessageReceiver receiver = new VoiceMessageReceiver(
								VoiceChatServer.this, socket, true);
						synchronized (receivers) {
							receivers.add(receiver);
						}
						Thread thread = new Thread(receiver,
								"voice-server-receiver");
						thread.setDaemon(true);
						thread.start();
					}
				} catch (IOException e) {
					// Server socket closed.
				}
			}, "voice-server-accept");
			acceptThread.setDaemon(true);
			acceptThread.start();
		}
	}

	@Override
	public void sendVoiceMessage() {
		byte[] message = getCapturedAudio();
		if (message.length > 0) {
			sendVoiceMessage(message);
		}
	}

	public void sendVoiceMessage(byte[] message) {
		if (message == null || message.length == 0) {
			return;
		}
		synchronized (writeLock) {
			for (Socket socket : new ArrayList<Socket>(clients)) {
				try {
					DataOutputStream out = new DataOutputStream(
							socket.getOutputStream());
					out.writeInt(message.length);
					out.write(message);
					out.flush();
				} catch (IOException e) {
					if (Config.DEBUGMODE) {
						e.printStackTrace();
					}
				}
			}
		}
	}

	@Override
	public void stopReceiveMessage() {
		if (serverSocket != null) {
			try {
				serverSocket.close();
			} catch (IOException e) {
				// ignore
			}
		}
		synchronized (receivers) {
			for (VoiceMessageReceiver receiver : receivers) {
				receiver.stopReceiveMessage();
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
