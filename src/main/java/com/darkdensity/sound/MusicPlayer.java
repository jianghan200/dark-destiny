package com.darkdensity.sound;

import java.io.File;
import java.io.IOException;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;

import com.darkdensity.setting.Config;
import com.darkdensity.util.ResourcePaths;

/**
 * Streams a WAV file to the audio output. Each instance owns its playback
 * state, supports stop/pause, optional looping, and exits quietly when no
 * audio device is available.
 */
public class MusicPlayer extends Thread {

	public static final int PAUSED = 1;
	public static final int STOPPED = 2;
	public static final int PLAYING = 3;

	private final String filename;
	private final boolean loop;
	private volatile int status = PLAYING;

	private static final int BUFFER_SIZE = 65536;

	public MusicPlayer(String wavfile) {
		this(wavfile, false);
	}

	public MusicPlayer(String wavfile, boolean loop) {
		super("music-" + new File(wavfile).getName());
		setDaemon(true);
		this.filename = wavfile;
		this.loop = loop;
	}

	public void setMusicStop() {
		status = STOPPED;
	}

	public void setMusicPause() {
		status = PAUSED;
	}

	public void setMusicPlay() {
		status = PLAYING;
	}

	public int getStatus() {
		return status;
	}

	@Override
	public void run() {
		File soundFile = ResourcePaths.resolveFile(filename);
		if (!soundFile.isFile()) {
			System.err.println("Music file not found: " + filename);
			return;
		}
		SourceDataLine line = null;
		try {
			AudioFormat format;
			try (AudioInputStream probe = AudioSystem
					.getAudioInputStream(soundFile)) {
				format = probe.getFormat();
			}
			DataLine.Info info = new DataLine.Info(SourceDataLine.class,
					format);
			line = (SourceDataLine) AudioSystem.getLine(info);
			line.open(format, BUFFER_SIZE);
			line.start();
			byte[] buffer = new byte[BUFFER_SIZE];
			while (status != STOPPED) {
				try (AudioInputStream input = AudioSystem
						.getAudioInputStream(soundFile)) {
					int read;
					while (status != STOPPED) {
						if (status == PAUSED) {
							Thread.sleep(20);
							continue;
						}
						read = input.read(buffer, 0, buffer.length);
						if (read == -1) {
							break;
						}
						while (status == PAUSED) {
							Thread.sleep(20);
						}
						if (status == STOPPED) {
							break;
						}
						line.write(buffer, 0, read);
					}
				}
				if (!loop) {
					break;
				}
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (Exception e) {
			if (Config.DEBUGMODE) {
				System.err.println("Music playback unavailable: "
						+ e.getMessage());
			}
		} finally {
			if (line != null) {
				line.drain();
				line.stop();
				line.close();
			}
		}
	}
}
