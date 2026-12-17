package com.darkdensity.sound;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/**
 * Plays a {@link Sound} once, or repeatedly when constructed with
 * {@code isRepeat}. Runs on the shared sound executor.
 */
public class SoundPlayer implements Runnable {

	private final AudioFormat format;
	private final ExecutorService threadPool;
	private final byte[] samples;
	private final boolean repeat;

	public SoundPlayer(Sound sound, ExecutorService threadPool) {
		this(sound, threadPool, false);
	}

	public SoundPlayer(Sound sound, ExecutorService threadPool, boolean isRepeat) {
		this.format = sound.getFormat();
		this.samples = sound.getSamples();
		this.threadPool = threadPool;
		this.repeat = isRepeat;
	}

	public void play() {
		if (threadPool == null || threadPool.isShutdown() || !isValid()) {
			return;
		}
		threadPool.execute(this);
	}

	private boolean isValid() {
		return format != null && samples != null && samples.length > 0;
	}

	@Override
	public void run() {
		if (!isValid()) {
			return;
		}
		int bufferSize = Math.max(format.getFrameSize() * 1024,
				format.getFrameSize()
						* Math.round(format.getSampleRate() / 10));
		byte[] buffer = new byte[bufferSize];
		SourceDataLine line = null;
		try {
			DataLine.Info info = new DataLine.Info(SourceDataLine.class,
					format);
			line = (SourceDataLine) AudioSystem.getLine(info);
			line.open(format, bufferSize);
			line.start();
			do {
				try (InputStream input = new ByteArrayInputStream(samples)) {
					int read;
					while ((read = input.read(buffer, 0, buffer.length)) != -1) {
						if (Thread.currentThread().isInterrupted()) {
							return;
						}
						line.write(buffer, 0, read);
					}
				}
			} while (repeat);
		} catch (LineUnavailableException | IllegalArgumentException e) {
			if (com.darkdensity.setting.Config.DEBUGMODE) {
				System.err.println("Audio output unavailable: "
						+ e.getMessage());
			}
		} catch (IOException e) {
			if (com.darkdensity.setting.Config.DEBUGMODE) {
				e.printStackTrace();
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
