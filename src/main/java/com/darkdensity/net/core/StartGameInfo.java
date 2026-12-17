package com.darkdensity.net.core;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;

import com.darkdensity.setting.Constant.Difficulty;
import com.darkdensity.setting.Constant.GameMode;
import com.darkdensity.setting.Constant.PlayerRole;

/**
 * Complete setup broadcast by the host before a network game starts. It lets
 * every client build the same deterministic initial world and choose the
 * correct local player role.
 */
public class StartGameInfo implements Serializable {

	private static final long serialVersionUID = 1L;

	private final GameMode gameMode;
	private final int gameTimeMinutes;
	private final long seed;
	private final boolean fullReveal;
	private final boolean cheatAllowed;
	private final Difficulty difficulty;
	private final ArrayList<String> players;
	private final HashMap<String, PlayerRole> roles;
	private final boolean aiSurvivor;
	private final boolean aiZombie;

	public StartGameInfo(GameMode gameMode, int gameTimeMinutes, long seed,
			boolean fullReveal, boolean cheatAllowed, Difficulty difficulty,
			ArrayList<String> players, HashMap<String, PlayerRole> roles,
			boolean aiSurvivor, boolean aiZombie) {
		this.gameMode = gameMode;
		this.gameTimeMinutes = gameTimeMinutes;
		this.seed = seed;
		this.fullReveal = fullReveal;
		this.cheatAllowed = cheatAllowed;
		this.difficulty = difficulty;
		this.players = new ArrayList<String>(players);
		this.roles = new HashMap<String, PlayerRole>(roles);
		this.aiSurvivor = aiSurvivor;
		this.aiZombie = aiZombie;
	}

	public GameMode getGameMode() {
		return gameMode;
	}

	public int getGameTimeMinutes() {
		return gameTimeMinutes;
	}

	public long getSeed() {
		return seed;
	}

	public boolean isFullReveal() {
		return fullReveal;
	}

	public boolean isCheatAllowed() {
		return cheatAllowed;
	}

	public Difficulty getDifficulty() {
		return difficulty;
	}

	public ArrayList<String> getPlayers() {
		return new ArrayList<String>(players);
	}

	public HashMap<String, PlayerRole> getRoles() {
		return new HashMap<String, PlayerRole>(roles);
	}

	public boolean isAiSurvivor() {
		return aiSurvivor;
	}

	public boolean isAiZombie() {
		return aiZombie;
	}
}
