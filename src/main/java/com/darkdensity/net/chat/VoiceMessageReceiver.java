package com.darkdensity.net.chat;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;

import com.darkdensity.setting.Config;

/**
 * Reads length-prefixed audio chunks from one voice socket. On the host the
 * chunks are forwarded to the other clients; on clients they are played.
 */
public class VoiceMessageReceiver implements Runnable {

	private final DataInputStream dataInputStream;
	private volatile boolean isReceiveVoiceMessage = true;
	private final boolean isServer;
	private final VoiceChatManager cm;
	private final Socket socket;

	public VoiceMessageReceiver(VoiceChatManager cm, Socket socket,
			boolean isServer) {
		this.isServer = isServer;
		this.cm = cm;
		this.socket = socket;
		DataInputStream input = null;
		try {
			input = new DataInputStream(socket.getInputStream());
		} catch (IOException e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
			isReceiveVoiceMessage = false;
		}
		this.dataInputStream = input;
	}

	@Override
	public void run() {
		if (dataInputStream == null) {
			return;
		}
		try {
			while (isReceiveVoiceMessage && !socket.isClosed()) {
				int messageLength = dataInputStream.readInt();
				if (messageLength < 0 || messageLength > 4 * 1024 * 1024) {
					break;
				}
				byte[] message = new byte[messageLength];
				dataInputStream.readFully(message);
				if (isServer) {
					((VoiceChatServer) cm).sendVoiceMessage(message);
				} else {
					cm.playAudio(message);
				}
			}
		} catch (EOFException | SocketException e) {
			// Peer closed the voice channel.
		} catch (IOException e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		}
	}

	public void stopReceiveMessage() {
		this.isReceiveVoiceMessage = false;
	}
}
