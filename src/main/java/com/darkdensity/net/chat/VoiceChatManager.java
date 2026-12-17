package com.darkdensity.net.chat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;

import com.darkdensity.setting.Config;

/**
 * Push-to-talk audio capture and playback. Audio failures are reported in
 * debug mode and otherwise ignored so a headset problem never terminates the
 * game process.
 */
public abstract class VoiceChatManager {

	private final AudioFormat audioFormat;
	private volatile boolean isCapture;
	private volatile ByteArrayOutputStream out;
	private volatile TargetDataLine captureLine;
	private volatile Thread captureThread;

	public VoiceChatManager() {
		audioFormat = getFormat();
	}

	private AudioFormat getFormat() {
		return new AudioFormat(8000, 8, 1, true, true);
	}

	public synchronized void captureAudio() {
		if (isCapture) {
			return;
		}
		try {
			DataLine.Info info = new DataLine.Info(TargetDataLine.class,
					audioFormat);
			final TargetDataLine line = (TargetDataLine) AudioSystem
					.getLine(info);
			line.open(audioFormat);
			line.start();
			captureLine = line;
			out = new ByteArrayOutputStream();
			isCapture = true;
			Thread runner = new Thread(() -> {
				byte[] buffer = new byte[(int) audioFormat.getSampleRate()
						* audioFormat.getFrameSize()];
				try {
					while (isCapture) {
						int count = line.read(buffer, 0, buffer.length);
						if (count > 0 && out != null) {
							out.write(buffer, 0, count);
						}
					}
				} finally {
					line.stop();
					line.close();
				}
			}, "voice-capture");
			runner.setDaemon(true);
			captureThread = runner;
			runner.start();
		} catch (LineUnavailableException | IllegalArgumentException e) {
			if (Config.DEBUGMODE) {
				System.err.println("Microphone unavailable: " + e.getMessage());
			}
		}
	}

	public synchronized void stopCapture() {
		isCapture = false;
		TargetDataLine line = captureLine;
		if (line != null) {
			line.stop();
			captureLine = null;
		}
		Thread thread = captureThread;
		if (thread != null && thread != Thread.currentThread()) {
			try {
				thread.join(300);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			captureThread = null;
		}
	}

	public void playAudio(byte[] audio) {
		if (audio == null || audio.length == 0) {
			return;
		}
		try {
			InputStream input = new ByteArrayInputStream(audio);
			final AudioFormat format = getFormat();
			final AudioInputStream ais = new AudioInputStream(input, format,
					audio.length / format.getFrameSize());
			DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
			final SourceDataLine line = (SourceDataLine) AudioSystem
					.getLine(info);
			line.open(format);
			line.start();
			Thread runner = new Thread(() -> {
				byte[] buffer = new byte[(int) format.getSampleRate()
						* format.getFrameSize()];
				try {
					int count;
					while ((count = ais.read(buffer, 0, buffer.length)) != -1) {
						if (count > 0) {
							line.write(buffer, 0, count);
						}
					}
				} catch (IOException e) {
					if (Config.DEBUGMODE) {
						e.printStackTrace();
					}
				} finally {
					line.drain();
					line.stop();
					line.close();
				}
			}, "voice-playback");
			runner.setDaemon(true);
			runner.start();
		} catch (LineUnavailableException | IllegalArgumentException e) {
			if (Config.DEBUGMODE) {
				System.err.println("Audio output unavailable: " + e.getMessage());
			}
		}
	}

	public byte[] getCapturedAudio() {
		ByteArrayOutputStream current = out;
		return current == null ? new byte[0] : current.toByteArray();
	}

	public abstract void sendVoiceMessage();

	public abstract void stopReceiveMessage();
}
