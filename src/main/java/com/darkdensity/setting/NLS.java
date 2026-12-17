package com.darkdensity.setting;

/**
 * 
 * @ClassName: NLS
 * @Description: English language file for the game
 * @author Team A1
 * @date 19 Mar 2014 16:21:12
 */
public class NLS {
	public static NLS nls;
	
	public String soloBtn = "Solo";
	public String coopBtn = "Coop";
	public String vsBtn = "Versus";
	public String startBtn = "Start";
	public String optionBtn = "Option";
	public String backBtn = "Back";
	public String exitBtn = "Exit";
	public String chatlbl = "Chat";
	public String saveBtn = "Save";
	public String victoryLbl = "Victory!";
	public String defeatLbl = "Defeat";
	public String returnToMenuBtn = "Return to Menu";
	public String waitingForHostLbl = "Waiting for host...";
	public String waitingHostStartLbl = "Waiting for host to start...";
	public String waitingConnectLbl = "Waiting for connect";
	public String playerLbl = "Player";
	public String serverIpLbl = "Server IP: ";
	public String voiceTalkBtn = "Hold to Talk";
	public String sendBtn = "Send";
	public String playerNameEmptyMsg = "Please enter a player name.";
	public String hostIpEmptyMsg = "Please enter the host IP address.";
	public String connectingPrefix = "Connecting to ";
	public String hostFailedPrefix = "Could not host: ";
	public String connectFailedPrefix = "Could not connect: ";

	// Setting page
	public String teambtn_human = "Human";
	public String teambtn_zombie = "Zombie";
	public String winningTime_lbl = "Game Time: (Min)";
	public String reveallbl = "Vision";
	public String revealfull = "Full Map";
	public String revealTip = "Show the entire map with no fog of war or day/night darkness. Free in every mode.";
	public String controlsHint = "Left-click to select. Right-click to move, attack a zombie, or scavenge a building. Select a building to see its supplies.";
	public String controlsHintZombie = "Left-click to select. Right-click to move, attack survivors, or attack a building to spawn more zombies.";
	public String shelterHint = "Blue house markers are safe houses: right-click one with survivors to hide them.";
	public String safeHouseInfo = "Safe house<br>Hidden from zombies";
	public String cheatlbl = "Cheat";
	public String onlbl = "On";
	public String difficultylbl = "Difficulty Setting";
	public String  difficulty_easylbl = "Easy";
	public String difficulty_normallbl = "Normal";
	public String difficulty_hard = "Hard";
	public String difficlty_impossible = "Impossible";
	
	//multiplayer
	public String createGamebtn = "Create Game";
	public String iplbl = "IP:";
	public String connectbtn ="Connect";
	public String playernamelbl = "Player name:";
	public String computerlbl = "Computer";
	
	//Option 
	public String languagelbl = "Language Setting";
	public String languageEng = "English";
	public String languageZh = "中文";
	public String language_french = "Français";
	public String language_spain = "Español";
	public String colorBlind = "Color blind mode";
	
	

	public static NLS getInstance() {
		NLS nls;
		try {
			nls = (NLS) Class.forName(Config.NLS_NAME).newInstance();
		} catch (Throwable e) {
			nls = new NLS();
		}
		return nls;
	}
}