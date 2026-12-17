package com.darkdensity.core;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.darkdensity.core.ControlManager.LeftButtonListener;
import com.darkdensity.core.ControlManager.LeftDraggedListener;
import com.darkdensity.core.ControlManager.LeftDraggingListener;
import com.darkdensity.factory.CommandFactory;
import com.darkdensity.gui.AbstractPanel;
import com.darkdensity.gui.BuildPanel;
import com.darkdensity.gui.FuncPanel;
import com.darkdensity.gui.GameLoadingPanel;
import com.darkdensity.gui.InfoPanel;
import com.darkdensity.gui.MapForegroundPanel;
import com.darkdensity.gui.MapPanel;
import com.darkdensity.gui.MiniMapPanel;
import com.darkdensity.gui.ShadowPanel;
import com.darkdensity.gui.TilePanel;
import com.darkdensity.gui.TopMenuPanel;
import com.darkdensity.maprender.GridMap;
import com.darkdensity.net.chat.ChatPanel;
import com.darkdensity.player.Resource;
import com.darkdensity.player.Team;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant;
import com.darkdensity.setting.Constant.GameMode;
import com.darkdensity.setting.Constant.GameState;
import com.darkdensity.setting.Constant.PlayerRole;
import com.darkdensity.setting.Constant.TileManagerState;
import com.darkdensity.sound.MusicPlayer;
import com.darkdensity.tile.Survivor;
import com.darkdensity.tile.Tile;
import com.darkdensity.util.ImageLoader;

/**
 * @ClassName: GameWorld
 * @Description: TODO(What the class do)
 * @author Team A1
 * @date 24 Mar 2014 23:01:48
 */

/**
 * @ClassName: GameWorld
 * @Description: A class that implements all game logic and hold the game loop.
 *               It will use different "Manager" to complete work
 * @author Team A1
 */

public class GameWorld extends JLayeredPane {
	// private static boolean isFinishLoading = false;
	private static GameMode gameMode;
	private ControlManager controlManager;
	private FocusManager focusManager;
	private GridMapManager gridMapManager;
	private NetworkManager networkManager;
	private CommandFactory commandFactory;
	private TileManager tileManager;
	// parent frame
	private JFrame frame;

	// game render beginning point
	public static int iRenderX = 0;
	public static int iRenderY = 0;
	// mouse position at the panel
	public static int actualX = 0;
	public static int actualY = 0;

	// add panels
	private MapPanel mapPanel;
	private MiniMapPanel miniMapPanel;
	private TopMenuPanel topMenuPanel;
	private FuncPanel funcPanel;
	private InfoPanel infoPanel;
	private BuildPanel buildPanel;
	private TilePanel tilePanel;
	private MapForegroundPanel mapForegroundPanel;
	private static ShadowPanel shadowPanel;
	private static SoundManager soundManager;

	private CommandPool commandPool;
	private JLabel fpsLbl;
	private JLabel controlsHint;
	private Timer controlsHintTimer;
	private boolean controlsHintShown;

	private GameState gameState = GameState.INIT;
	private ChatPanel chatPanel;
	private static PlayerRole winningTeam;
	private boolean gameEndRequested;

	private static HashMap<PlayerRole, Team> teams;

	// time counter for the game
	private long currentTime;
	private long elapsedTime;
	private static long timeLeft;
	private long zombieGenerationTimer;
	private long consumeFoodTimer;

	// sount the FPS
	private long nextSecond = System.currentTimeMillis() + 1000;
	private int FPS = 0;
	private int FPSCounter = 0;

	private Timer loadingTimer;
	private Timer gameLoopTimer;
	private GameLoadingPanel gameLoadingPanel;
	private boolean clientLoadingFinished;
	private boolean gameBeginReceived;
	private JLabel waitingLabel;

	/**
	 * 
	 * <p>
	 * Title:
	 * </p>
	 * Game World
	 * <p>
	 * Description:
	 * </p>
	 * this is where the game logic is handle
	 * 
	 * @param frame
	 *            : parent fame
	 * @param gameMode
	 *            : solo game mode or cooperate game mode
	 * @throws Throwable
	 */
	public GameWorld(JFrame frame, final GameMode gameMode) throws Throwable {
		this.frame = frame;
		setLayout(null);
		setSize(Config.PANEL_WIDTH, Config.PANEL_HEIGHT);
		setOpaque(true);
		setBackground(Color.BLACK);
		this.gameMode = gameMode;

		init();

		if (gameMode == GameMode.SOLO) {
			startGame();
		}
	}

	/**
	 * 
	 * @Title: init
	 * @Description: intial the game , load resources and add panels
	 * @param @throws IOException
	 * @param @throws InterruptedException
	 * @return void
	 * @throws
	 */
	public void init() throws IOException, InterruptedException {
		this.winningTeam = null;
		this.gameEndRequested = false;
		this.timeLeft = Config.GAME_WINNING_TIME;
		if (gameMode == GameMode.SOLO) {
			Config.IS_NETWORK_MODE = false;
			Config.IS_SERVER = true;
			Config.AI_SURVIVOR = Config.PLAYER_ROLE == PlayerRole.ZOMBIE;
			Config.AI_ZOMBIE = Config.PLAYER_ROLE != PlayerRole.ZOMBIE;
			Config.GAME_SEED = new java.util.Random().nextLong();
		}
		if (GameCore.mu != null) {
			GameCore.mu.setMusicStop();
		}
		soundManager = new SoundManager();
		Constant.initBarricadeConfig();
		zombieGenerationTimer = 0;

		mapPanel = new MapPanel(frame);

		controlManager = new ControlManager(this, frame);
		gridMapManager = new GridMapManager(mapPanel.getMapWidthPx(),
				mapPanel.getMapHeightPx(), this);

		focusManager = new FocusManager();
		// focusManager.setCommandPool(commandPool);
		focusManager.setGridMapManager(gridMapManager);
		tileManager = new TileManager(this);
		tileManager.setFocusManager(focusManager);
		commandPool = new CommandPool(this);

		commandFactory = new CommandFactory();
		commandFactory.setGameWorld(this);
		commandFactory.setGridMap(gridMapManager.gridMap);
		commandFactory.setCommandPool(commandPool);

		tileManager.setCommandFactory(commandFactory);
		focusManager.setCommandFactory(commandFactory);

		// set up the team
		teams = new HashMap<Constant.PlayerRole, Team>();
		Team survivorTeam = new Team(Config.SURVIVOR_START_FOOD,
				Config.SURVIVOR_START_WOOD, Config.SURVIVOR_START_IRON,
				PlayerRole.SURVIVOR);
		Team zombieTeam = new Team(Config.ZOMBIE_START_FOOD,
				Config.ZOMBIE_START_WOOD, Config.ZOMBIE_START_IRON,
				PlayerRole.ZOMBIE);
		survivorTeam.setTileManager(tileManager);
		zombieTeam.setTileManager(tileManager);
		teams.put(PlayerRole.SURVIVOR, survivorTeam);
		teams.put(PlayerRole.ZOMBIE, zombieTeam);

		miniMapPanel = new MiniMapPanel(frame, tileManager);
		topMenuPanel = new TopMenuPanel(frame);
		// initialize the fucntion panel and info panel
		funcPanel = new FuncPanel(frame);
		funcPanel.setGameWorld(this);
		funcPanel.setFocusManager(focusManager);
		infoPanel = new InfoPanel(frame);

		buildPanel = new BuildPanel(this);
		buildPanel.setGridMapManager(gridMapManager);
		buildPanel.setVisible(false);

		topMenuPanel.setLocation(Config.PANEL_WIDTH - topMenuPanel.getWidth(), 0);
		topMenuPanel.setVisible(true);
		miniMapPanel.setLocation(Config.PANEL_WIDTH - miniMapPanel.getWidth(),
				Config.PANEL_HEIGHT - miniMapPanel.getHeight());
		infoPanel.setLocation(
				(Config.PANEL_WIDTH - infoPanel.getWidth()) / 2 + 50,
				Config.PANEL_HEIGHT - infoPanel.getHeight());
		infoPanel.setVisible(false);

		funcPanel.setLocation(0,
				(Config.PANEL_HEIGHT - funcPanel.getHeight()) / 2);
		if (Config.PLAYER_ROLE == PlayerRole.ZOMBIE) {
			funcPanel.setVisible(false);
		}

		focusManager.setInfoPanel(infoPanel);
		focusManager.setFuncPanel(funcPanel);

		tilePanel = tileManager.getTilePanel();
		tilePanel.setVisible(true);
		tilePanel.setLocation(0, 0);

		mapForegroundPanel = new MapForegroundPanel(frame);
		mapForegroundPanel.setTileManager(tileManager);
		mapForegroundPanel.setLocation(0, 0);

		shadowPanel = null;
		if (!Config.IS_FULL_REVEAL) {
			shadowPanel = new ShadowPanel(frame);
			shadowPanel.setLocation(0, 0);
			shadowPanel.setTileManager(tileManager);
			shadowPanel.setVisible(true);
		}

		gameLoadingPanel = new GameLoadingPanel(frame);
		gameLoadingPanel.setVisible(true);

		fpsLbl = new JLabel();
		fpsLbl.setSize(60, 20);
		fpsLbl.setLocation(Config.PANEL_WIDTH - 60, 50);
		add(fpsLbl, JLayeredPane.DRAG_LAYER);
		fpsLbl.setVisible(true);
		fpsLbl.setForeground(Color.yellow);

		chatPanel = new ChatPanel(gameMode != GameMode.SOLO);
		chatPanel.setLocation(0, getHeight() - chatPanel.getHeight());
		chatPanel.setVisible(this.gameMode != GameMode.SOLO);
		chatPanel.startReceiveMessage();
		add(chatPanel, JLayeredPane.DRAG_LAYER);

		if (gameMode == GameMode.SOLO) {
			chatPanel.setCommandPool(this);
		}

		add(mapPanel, JLayeredPane.DEFAULT_LAYER);// 0
		add(tileManager.getTilePanel(), JLayeredPane.PALETTE_LAYER);// 100

		if (!Config.IS_FULL_REVEAL) {
			add(shadowPanel, JLayeredPane.MODAL_LAYER);
		}
		add(mapForegroundPanel, JLayeredPane.MODAL_LAYER);// 200

		add(buildPanel, JLayeredPane.POPUP_LAYER);// 300

		add(gameLoadingPanel, JLayeredPane.DRAG_LAYER);// 400
		add(funcPanel, JLayeredPane.DRAG_LAYER);
		add(miniMapPanel, JLayeredPane.DRAG_LAYER);
		add(topMenuPanel, JLayeredPane.DRAG_LAYER);
		add(infoPanel, JLayeredPane.DRAG_LAYER);

		controlsHint = createControlsHint();
		controlsHint.setVisible(false);
		add(controlsHint, JLayeredPane.DRAG_LAYER);

		controlManager.addLeftDraggingListener(new LeftDraggingListener() {

			@Override
			public void dragging(int sx, int sy, int ex, int ey) {
				sx += iRenderX;
				ex += iRenderX;
				sy += iRenderY;
				ey += iRenderY;
				focusManager.highlight(sx, sy, ex, ey);
			}
		});

		controlManager.addLeftDraggedListener(new LeftDraggedListener() {
			@Override
			public void dragged(int sx, int sy, int ex, int ey) {
				sx += iRenderX;
				ex += iRenderX;
				sy += iRenderY;
				ey += iRenderY;
				focusManager.focus(sx, sy, ex, ey);
			}
		});

		controlManager.addLeftButtonListener(new LeftButtonListener() {
			public void press(int x, int y) {
			}
		});

		gameState = GameState.READY;
	}

	public void gameLoop() {
		if (gameLoopTimer != null) {
			gameLoopTimer.stop();
		}
		currentTime = System.currentTimeMillis();
		elapsedTime = 0;
		if (!controlsHintShown) {
			controlsHintShown = true;
			showControlsHint();
		}
		gameLoopTimer = new Timer(Config.SKIP_TICKS, new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				if (gameLoopCore() != GameState.RUNNING) {
					((Timer) e.getSource()).stop();
					return;
				}
				// Check whether the game should end.
				if (Config.IS_SERVER && winningTeam != null
						&& !gameEndRequested) {
					gameEndRequested = true;
					commandFactory.setPlayerRole(winningTeam);
					commandFactory.createCommand("GameEndCommand");
				}
			}
		});
		gameLoopTimer.start();
	}

	public GameState gameLoopCore() {
		elapsedTime = System.currentTimeMillis() - currentTime;
		currentTime = System.currentTimeMillis();
		timeLeft -= elapsedTime;
		zombieGenerationTimer += elapsedTime;
		// Generate zombies every X seconds.
		long zombieInterval = Config.getZombieGenerationInterval();
		if (Config.IS_SERVER && zombieGenerationTimer > zombieInterval) {
			if (tileManager.getZombiesNum() < Config.MAX_ZOMBIES) {
				tileManager.generateZombie();
			}
			zombieGenerationTimer -= zombieInterval;
		}

		// Implement the food consumption logic in survivor team.
		if (Config.IS_SERVER) {
			consumeFoodTimer += elapsedTime;
			if (consumeFoodTimer > Config.CONSUME_FOOD_TIMER) {
				commandFactory.createCommand("ConsumeFoodCommand");
				consumeFoodTimer -= Config.CONSUME_FOOD_TIMER;

				// Kill a survivor if the team has no food.
				ArrayList<Survivor> alive = tileManager.getAliveSurvivors();
				if (getTeam(PlayerRole.SURVIVOR).getFood() <= 0
						&& !alive.isEmpty()) {
					commandFactory.setFocusID(alive.get(0).getUUID());
					commandFactory.createCommand("DestroyTileCommand");
				}
			}
		}

		try {
			update(elapsedTime);
		} catch (Throwable e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		}
		if (Config.IS_SERVER && winningTeam == null
				&& tileManager.getAliveSurvivors().isEmpty()) {
			setWinningTeam(PlayerRole.ZOMBIE);
		}
		cameraScolling();
		repaint();
		return gameState;
	}

	// Trigger the update method in each tile so that visible changes appear.
	public void update(long elapsedTime) throws Throwable {
		commandPool.execute();
		ArrayList<Tile> tiles = tileManager.getAllTile();
		for (Tile tile : tiles) {
			tile.update(elapsedTime);
		}
		topMenuPanel.update(elapsedTime);
	}

	/**
	 * Scrolls the camera when the mouse pointer is close to the content edge.
	 * Uses the live pointer position so an untouched mouse at (0,0) does not
	 * scroll the map to the top-left corner on startup.
	 */
	public void cameraScolling() {
		if (!isShowing()) {
			return;
		}
		int speed = Config.SCREEN_MOVE_SPEED;
		Point pointer = MouseInfo.getPointerInfo() == null ? null
				: MouseInfo.getPointerInfo().getLocation();
		if (pointer != null) {
			Point origin = getLocationOnScreen();
			int localX = pointer.x - origin.x;
			int localY = pointer.y - origin.y;
			actualX = localX;
			actualY = localY;
			if (localX >= 0 && localX < getWidth() && localY >= 0
					&& localY < getHeight()) {
				int maxX = Math.max(0,
						mapPanel.getMapWidthPx() - Config.PANEL_WIDTH);
				int maxY = Math.max(0,
						mapPanel.getMapHeightPx() - Config.PANEL_HEIGHT);
				if (localX <= Config.SENSITIVE_AREA) {
					iRenderX = Math.max(0, iRenderX - speed);
				} else if (localX >= getWidth() - Config.SENSITIVE_AREA) {
					iRenderX = Math.min(maxX, iRenderX + speed);
				}
				if (localY <= Config.SENSITIVE_AREA) {
					iRenderY = Math.max(0, iRenderY - speed);
				} else if (localY >= getHeight() - Config.SENSITIVE_AREA) {
					iRenderY = Math.min(maxY, iRenderY + speed);
				}
			}
		}

		long now = System.currentTimeMillis();
		if (now > nextSecond) {
			nextSecond = now + 1000;
			FPS = FPSCounter;
			FPSCounter = 0;
		}
		FPSCounter++;
		fpsLbl.setText(FPS + " fps");
	}

	@Override
	public void paint(Graphics g) {
		super.paint(g);
		if (controlManager != null) {
			Graphics2D g2 = (Graphics2D) g.create();
			controlManager.dragActionDrawer(g2);
			g2.dispose();
		}
	}

	public void exitGameWorld() {
		if (gameLoopTimer != null) {
			gameLoopTimer.stop();
		}
		if (loadingTimer != null) {
			loadingTimer.stop();
		}
		gameState = GameState.INIT;
		if (buildPanel != null) {
			buildPanel.setVisible(false);
		}
		if (soundManager != null) {
			soundManager.getThreadPool().shutdownNow();
		}
		if (chatPanel != null) {
			chatPanel.stopReceiveMessage();
		}
		hideControlsHint();
		if (controlManager != null) {
			frame.removeKeyListener(controlManager);
		}
		if (buildPanel != null) {
			frame.removeKeyListener(buildPanel);
		}
		if (networkManager != null) {
			networkManager.close();
		}
		GameCore.showMainMenu();
	}

	public JFrame getFrame() {
		return frame;
	}

	public TileManager getTileManager() {
		return tileManager;
	}

	boolean isInDrag(int sx, int sy, int ex, int ey, int x, int y, int width,
			int length) {
		if (sx >= ex && sy > ey) { // from bottom right to top left
			Rectangle rect1 = new Rectangle(ex, ey, Math.abs(sx - ex),
					Math.abs(sy - ey));
			Rectangle rect2 = new Rectangle(x, y, width, length);
			return rect1.intersects(rect2);

		}
		if (sx <= ex && sy > ey) {// from bottom left to top right
			Rectangle rect1 = new Rectangle(sx, ey, Math.abs(sx - ex),
					Math.abs(sy - ey));
			Rectangle rect2 = new Rectangle(x, y, width, length);
			return rect1.intersects(rect2);
		}
		if (sx <= ex && sy < ey) {// from top left to bottom right
			Rectangle rect1 = new Rectangle(sx, sy, Math.abs(ex - sx),
					Math.abs(ey - sy));
			Rectangle rect2 = new Rectangle(x, y, width, length);
			return rect1.intersects(rect2);
		} else { // from top right to bottom left
			Rectangle rect1 = new Rectangle(ex, sy, Math.abs(sx - ex),
					Math.abs(ey - sx));
			Rectangle rect2 = new Rectangle(x, y, width, length);
			return rect1.intersects(rect2);

		}
	}

	/**
	 * 
	 * @Title: getWorldSize
	 * @Description: TODO(What the method do)
	 * @param @return
	 * @return Dimension
	 * @throws
	 */
	public Dimension getWorldSize() {
		return new Dimension(this.mapPanel.getMapWidthPx(),
				this.mapPanel.getMapHeightPx());
	}

	public FocusManager getFocusManager() {
		return focusManager;
	}

	public GridMap getGridMap() {
		return gridMapManager.gridMap;
	}

	public BuildPanel getBuildPanel() {
		return buildPanel;
	}

	public void setNetworkManager(NetworkManager networkManager) {
		this.networkManager = networkManager;
		this.commandPool.setNetworkManager(networkManager);
		// commandFactory.setTileManager(tileManager);
		commandFactory.setGameWorld(this);
		commandFactory.setGridMap(gridMapManager.gridMap);
		commandFactory.setCommandPool(commandPool);
		// commandFactory.setFocusManager(focusManager);
		chatPanel.setCommandPool(this);

		// this.preloadCommandThread.start();
		if (networkManager.getServerSocket() != null) {
			Config.IS_SERVER = true;
		} else {
			Config.IS_SERVER = false;
		}
	}

	public ChatPanel getChatPanel() {
		return chatPanel;
	}

	public NetworkManager getNetworkManager() {
		return networkManager;
	}

	public CommandPool getCommandPool() {
		return commandPool;
	}


	public void startGame() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::startGame);
			return;
		}
		if (loadingTimer != null && loadingTimer.isRunning()) {
			return;
		}
		iRenderX = 3200;
		iRenderY = 1200;
		initializeTiles();
		startLoadingAnimation();
	}

	private void initializeTiles() {
		try {
			while (tileManager.getState() != TileManagerState.READY) {
				tileManager.init();
				commandPool.executeInitialization();
			}
		} catch (Throwable e) {
			if (Config.DEBUGMODE) {
				e.printStackTrace();
			}
		}
	}

	private JLabel createControlsHint() {
		com.darkdensity.setting.NLS nls = com.darkdensity.setting.NLS
				.getInstance();
		String text = Config.PLAYER_ROLE == PlayerRole.ZOMBIE
				? nls.controlsHintZombie
				: nls.controlsHint + " " + nls.shelterHint;
		JLabel label = new JLabel("<html><body style='width: 740px'>" + text
				+ "</body></html>");
		label.setForeground(Color.WHITE);
		label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
		label.setOpaque(true);
		label.setBackground(new Color(0, 0, 0, 170));
		label.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
		Dimension size = label.getPreferredSize();
		label.setSize(size.width + 4, size.height);
		label.setLocation(20, 16);
		return label;
	}

	private void showControlsHint() {
		if (controlsHint == null) {
			return;
		}
		controlsHint.setVisible(true);
		if (controlsHintTimer != null) {
			controlsHintTimer.stop();
		}
		controlsHintTimer = new Timer(20000, e -> controlsHint.setVisible(false));
		controlsHintTimer.setRepeats(false);
		controlsHintTimer.start();
	}

	private void hideControlsHint() {
		if (controlsHintTimer != null) {
			controlsHintTimer.stop();
			controlsHintTimer = null;
		}
		if (controlsHint != null) {
			controlsHint.setVisible(false);
		}
	}

	private void startLoadingAnimation() {
		final int[] progress = { 0 };
		gameLoadingPanel.setProgress(0);
		gameLoadingPanel.setVisible(true);
		loadingTimer = new Timer(20, new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				progress[0]++;
				gameLoadingPanel.setProgress(progress[0]);
				gameLoadingPanel.repaint();
				if (progress[0] >= 100) {
					((Timer) e.getSource()).stop();
					finishLoading();
				}
			}
		});
		loadingTimer.start();
	}

	private void finishLoading() {
		gameLoadingPanel.setVisible(false);
		remove(gameLoadingPanel);
		revalidate();
		repaint();
		soundManager.getSoundPlayer("res/music/horror-ambient.wav").play();
		clientLoadingFinished = true;
		if (Config.IS_NETWORK_MODE && !Config.IS_SERVER) {
			gameState = GameState.READY;
			if (gameBeginReceived) {
				beginGame();
			} else {
				showWaitingForHost();
			}
			return;
		}
		if (Config.IS_NETWORK_MODE && Config.IS_SERVER && networkManager != null
				&& networkManager.getGameServer() != null) {
			networkManager.getGameServer().sendGameBegin();
		}
		gameState = GameState.RUNNING;
		gameLoop();
		frame.requestFocusInWindow();
	}

	private void showWaitingForHost() {
		if (waitingLabel == null) {
			waitingLabel = new JLabel(
					com.darkdensity.setting.NLS.getInstance().waitingForHostLbl,
					javax.swing.SwingConstants.CENTER);
			waitingLabel.setForeground(Color.WHITE);
			waitingLabel.setFont(new Font("Tahoma", Font.BOLD, 20));
			waitingLabel.setSize(400, 40);
			waitingLabel.setLocation(
					(Config.PANEL_WIDTH - waitingLabel.getWidth()) / 2,
					(Config.PANEL_HEIGHT - waitingLabel.getHeight()) / 2);
			add(waitingLabel, JLayeredPane.DRAG_LAYER);
		}
		waitingLabel.setVisible(true);
		revalidate();
		repaint();
	}

	private void hideWaitingForHost() {
		if (waitingLabel != null) {
			waitingLabel.setVisible(false);
			remove(waitingLabel);
			revalidate();
			repaint();
		}
	}

	/** Called when the server announces that the simulation has begun. */
	public void beginGame() {
		if (gameState == GameState.END || gameState == GameState.RUNNING) {
			return;
		}
		gameBeginReceived = true;
		if (!clientLoadingFinished) {
			return;
		}
		hideWaitingForHost();
		gameState = GameState.RUNNING;
		gameLoop();
		frame.requestFocusInWindow();
	}


	public CommandFactory getCommandFactory() {
		return commandFactory;
	}

	public static GameMode getGameMode() {
		return gameMode;
	}

	public static Team getTeam(PlayerRole playerRole) {
		return teams.get(playerRole);
	}

	public static long getTimeLeft() {
		return timeLeft;
	}

	public static SoundManager getSoundManager() {
		return soundManager;
	}

	public static void changeReval() {
		if (shadowPanel != null) {
			shadowPanel.setVisible(!shadowPanel.isVisible());
		}
	}

	public static void setWinningTeam(PlayerRole role) {
		winningTeam = role;
	}

	public void gameEnd(PlayerRole role) {
		if (gameState == GameState.END) {
			return;
		}
		gameState = GameState.END;
		if (gameLoopTimer != null) {
			gameLoopTimer.stop();
		}
		if (loadingTimer != null) {
			loadingTimer.stop();
		}
		hideControlsHint();
		if (buildPanel != null) {
			buildPanel.setVisible(false);
		}
		boolean win = role == Config.PLAYER_ROLE;
		Image image = ImageLoader.loadImage(
				role == PlayerRole.SURVIVOR ? Config.IMG_HUMAN_WIN_PATH
						: Config.IMG_ZOMBIE_WIN_PATH);
		if (image != null) {
			JLabel resultLabel = new JLabel(new ImageIcon(image));
			resultLabel.setLocation(
					(Config.PANEL_WIDTH - image.getWidth(null)) / 2, 250);
			resultLabel.setSize(image.getWidth(null), image.getHeight(null));
			add(resultLabel, JLayeredPane.DRAG_LAYER);
		}
		com.darkdensity.setting.NLS nls = com.darkdensity.setting.NLS
				.getInstance();
		JLabel outcome = new JLabel(win ? nls.victoryLbl : nls.defeatLbl);
		outcome.setForeground(win ? new Color(120, 230, 120)
				: new Color(255, 140, 120));
		outcome.setFont(new Font("Tahoma", Font.BOLD, 32));
		outcome.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
		outcome.setSize(400, 50);
		outcome.setLocation((Config.PANEL_WIDTH - 400) / 2, 180);
		add(outcome, JLayeredPane.DRAG_LAYER);
		JButton menuButton = AbstractPanel.getStyledFunctionButton(
				com.darkdensity.setting.NLS.getInstance().returnToMenuBtn);
		menuButton.setLocation(
				(Config.PANEL_WIDTH - menuButton.getWidth()) / 2, 570);
		menuButton.addActionListener(e -> exitGameWorld());
		add(menuButton, JLayeredPane.DRAG_LAYER);
		soundManager.getSoundPlayer(
				win ? Config.MUSIC_WINNING_PATH : Config.MUSIC_LOSING_PATH)
				.play();
		revalidate();
		repaint();
	}

	public boolean isRunning() {
		return gameState == GameState.RUNNING;
	}

	public boolean isEnded() {
		return gameState == GameState.END;
	}

	//Update player's team resource 
	public void consumeTeamResource(PlayerRole role, Resource resource) {
		commandFactory.setPlayerRole(role);
		commandFactory.setResourse(resource.getFood(), resource.getWood(),
				resource.getIron(), resource.getSurvivor());
		commandFactory.createCommand("ConsumeResourceCommand");
	}
}