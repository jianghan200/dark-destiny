package com.darkdensity.util;

import java.io.File;
import java.net.URI;
import java.net.URL;

/**
 * Resolves resource paths such as {@code res/json/road.json}.
 *
 * <p>Resources are kept in the repository's {@code res/} directory instead of
 * being copied into the jar. The working directory is tried first; when the
 * jar is started elsewhere (for example by double-clicking
 * {@code target/darkdestiny.jar}), the directory containing the jar or class
 * files and its parents are searched for a matching {@code res/} directory.
 * This keeps the jar small while making it launchable from any directory as
 * long as the repository or distribution still contains {@code res/}.</p>
 */
public final class ResourcePaths {

	private static final String RESOURCE_DIR = "res";
	private static volatile File codeSourceBase;
	private static volatile boolean codeSourceResolved;

	private ResourcePaths() {
	}

	/** Returns a file for the path, using the resolved resource location. */
	public static File resolveFile(String path) {
		return path == null ? null : new File(resolve(path));
	}

	/**
	 * Returns the path to use for opening a resource. Absolute paths and paths
	 * already present relative to the working directory are returned unchanged
	 * so normal command-line and IDE workflows behave as before.
	 */
	public static String resolve(String path) {
		if (path == null) {
			return null;
		}
		File requested = new File(path);
		if (requested.isAbsolute() || requested.exists()) {
			return path;
		}
		File base = getCodeSourceBase();
		if (base != null) {
			File candidate = new File(base, path);
			if (candidate.exists()) {
				return candidate.getPath();
			}
		}
		return path;
	}

	/**
	 * Checks that the main menu texture can be found. Used at startup to show
	 * a useful error instead of a mostly blank window.
	 */
	public static boolean resourcesAvailable() {
		return resolveFile("res/images/panel/topmenu.png").isFile();
	}

	private static File getCodeSourceBase() {
		if (!codeSourceResolved) {
			synchronized (ResourcePaths.class) {
				if (!codeSourceResolved) {
					codeSourceBase = findCodeSourceBase();
					codeSourceResolved = true;
				}
			}
		}
		return codeSourceBase;
	}

	private static File findCodeSourceBase() {
		try {
			URL location = ResourcePaths.class.getProtectionDomain()
					.getCodeSource().getLocation();
			if (location == null) {
				return null;
			}
			URI uri = location.toURI();
			if (!"file".equalsIgnoreCase(uri.getScheme())) {
				return null;
			}
			File start = new File(uri);
			File dir = start.isFile() ? start.getParentFile() : start;
			for (int depth = 0; depth < 5 && dir != null; depth++) {
				if (new File(dir, RESOURCE_DIR).isDirectory()) {
					return dir;
				}
				dir = dir.getParentFile();
			}
		} catch (Exception e) {
			// Fall back to the working-directory path.
		}
		return null;
	}
}
