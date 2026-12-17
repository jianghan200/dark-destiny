package com.darkdensity.net.lobby;

import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.Difficulty;

/** Lobby request that announces a difficulty change. */
public class ChangeDifficultyRequest extends GameRequest {

	private final Difficulty difficulty;

	public ChangeDifficultyRequest(Difficulty difficulty) {
		super(Config.PLAYER_NAME);
		this.difficulty = difficulty;
	}

	public Difficulty getDifficulty() {
		return difficulty;
	}
}
