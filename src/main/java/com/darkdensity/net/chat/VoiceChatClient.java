package com.darkdensity.net.chat;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

import com.darkdensity.net.core.NetConstant;
import com.darkdensity.setting.Config;

/** Client voice channel; silently unavailable when the host has no voice port. */
public class VoiceChatClient extends VoiceChatManager {

	private final Socket socket;
	private final VoiceMessageReceiver receiver;

	public VoiceChatClient(String ipAddress) {
		super();
		Socket connected = null;
		try {
			connected = new Socket();
			connected.connect(new InetSocketAddress(ipAddress,
					NetConstant.VOICE_MESSAGE_PORT), NetConstant.TIMEOUT);
			connected.setTcpNoDelay(true);
		} catch (IOException e) {
			if (Config.DEBUGMODE) {
				System.err.println("Voice chat unavailable: " + e.getMessage());
			}
			if (connected != null) {
				try {
					connected.close();
				} catch (IOException ignored) {
				}
			}
			connected = null;
		}
		this.socket = connected;
		if (this.socket != null) {
			this.receiver = new VoiceMessageReceiver(this, socket, false);
			Thread thread = new Thread(receiver, "voice-client-receiver");
			thread.setDaemon(true);
			thread.start();
		} else {
			this.receiver = null;
		}
	}

	@Override
	public void sendVoiceMessage() {
		byte[] message = getCapturedAudio();
		if (socket == null || socket.isClosed() || message.length == 0) {
			return;
		}
		try {
			DataOutputStream out = new DataOutputStream(socket.getOutputStream());
			out.writeInt(message.length);
			out.write(message);
			out.flush();
		} catch (IOException e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public void stopReceiveMessage() {
		if (receiver != null) {
			receiver.stopReceiveMessage();
		}
		if (socket != null && !socket.isClosed()) {
			try {
				socket.close();
			} catch (IOException e) {
				// ignore
			}
		}
	}
}
