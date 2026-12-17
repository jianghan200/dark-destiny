package com.darkdensity.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

import com.darkdensity.sound.Sound;
import com.darkdensity.sound.SoundPlayer;

/**
 * Caches decoded sounds and plays them on a small daemon thread pool.
 */
public class SoundManager {

	private final ExecutorService threadPool;
	private final Map<String, Sound> soundCache = new ConcurrentHashMap<String, Sound>();

	public SoundManager() {
		final AtomicInteger counter = new AtomicInteger();
		ThreadFactory factory = runnable -> {
			Thread thread = new Thread(runnable,
					"sound-" + counter.incrementAndGet());
			thread.setDaemon(true);
			return thread;
		};
		threadPool = Executors.newFixedThreadPool(4, factory);
	}

	public SoundPlayer getSoundPlayer(String fileName) {
		Sound sound = soundCache.computeIfAbsent(fileName, Sound::new);
		return new SoundPlayer(sound, threadPool);
	}

	public SoundPlayer getSoundPlayer(Sound sound) {
		return new SoundPlayer(sound, threadPool);
	}

	public ExecutorService getThreadPool() {
		return threadPool;
	}
}
