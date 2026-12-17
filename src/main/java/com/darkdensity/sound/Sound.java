package com.darkdensity.sound;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

import com.darkdensity.setting.Config;
import com.darkdensity.util.ResourcePaths;

/**
 * Loads and holds the decoded sample bytes of a sound effect. If the file is
 * missing or cannot be decoded the sound is marked invalid instead of failing
 * the caller.
 */
public class Sound {

	private final AudioFormat format;
	private final byte[] samples;
	private final boolean valid;

	public Sound(String fileName) {
		AudioFormat loadedFormat = null;
		byte[] loadedSamples = new byte[0];
		boolean loaded = false;
		File file = ResourcePaths.resolveFile(fileName);
		if (!file.isFile()) {
			if (Config.DEBUGMODE) {
				System.err.println("Sound file not found: " + fileName);
			}
		} else {
			try (AudioInputStream stream = AudioSystem
					.getAudioInputStream(file)) {
				loadedFormat = stream.getFormat();
				loadedSamples = readAll(stream);
				loaded = loadedFormat != null && loadedSamples.length > 0;
			} catch (Exception e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}
		}
		this.format = loadedFormat;
		this.samples = loadedSamples;
		this.valid = loaded;
	}

	private static byte[] readAll(InputStream input) throws IOException {
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		byte[] buffer = new byte[8192];
		int read;
		while ((read = input.read(buffer)) != -1) {
			output.write(buffer, 0, read);
		}
		return output.toByteArray();
	}

	public byte[] getSamples() {
		return samples;
	}

	public AudioFormat getFormat() {
		return format;
	}

	public boolean isValid() {
		return valid;
	}
}
