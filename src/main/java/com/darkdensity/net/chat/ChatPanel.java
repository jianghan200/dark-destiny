package com.darkdensity.net.chat;

import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;

import com.darkdensity.core.CommandPool;
import com.darkdensity.core.GameWorld;
import com.darkdensity.factory.CommandFactory;
import com.darkdensity.setting.Cheat;
import com.darkdensity.setting.Config;
import com.darkdensity.setting.Constant.GameMode;
import com.darkdensity.setting.NLS;

public class ChatPanel extends JPanel implements KeyListener {
	/**
	 * 
	 * @ClassName: ChatPanel
	 * @Description: Chat panel provices a ui for player send & receive text
	 *               message
	 * @author Team A1 - Hei Yin Wong
	 * @date Mar 28, 2014 3:27:21 AM
	 */
	private static final long serialVersionUID = 6003306592117278779L;
	// TODO: change the udp address, and other variable into config.java
	private NLS nls;
	private final Color fillColor = new Color(0, 0, 0, 70);
	BufferedImage buffer = null;
	private ChatManager cm;
	private final boolean networkChat;
	private JTextField tf;
	private JTextArea tv;
	private int x = 0;
	private int y = 0;
	private final int width = 400;
	private final int height = 230;
	private Runnable receiveMessageRunnable;
	private Thread receiveMessageThread;
	private volatile boolean isReceiveMessage;
	private Cheat cheat;
	private CommandPool commandPool;
	private CommandFactory commandFactory;

	public ChatPanel() {
		this(true);
	}

	/**
	 * @param enableNetwork
	 *            false creates a local input box used for cheats in single
	 *            player; it does not bind the multicast chat port.
	 */
	public ChatPanel(boolean enableNetwork) {
		this.networkChat = enableNetwork;
		this.cm = enableNetwork ? new ChatManager() : null;
		cheat = new Cheat();
		this.setBackground(fillColor);
		this.nls = NLS.getInstance();
		this.setLayout(null);

		JLabel jl = new JLabel(nls.chatlbl);
		jl.setLocation(5, 3);
		jl.setSize(80, 18);
		jl.setForeground(Color.WHITE);
		this.add(jl);

		tv = new JTextArea(10, 30);
		Border border = BorderFactory.createLineBorder(Color.BLACK, 1);
		tv.setBorder(border);
		tv.setBackground(Color.WHITE);
		tv.setEditable(false);
		tv.setFocusable(false);
		tv.setLineWrap(true);
		tv.setWrapStyleWord(true);
		tv.setLocation(5, 23);
		tv.setSize(this.width - 10, 145);
		this.add(tv);

		tf = new JTextField();
		tf.setLocation(5, 173);
		tf.setSize(this.width - 90, 24);
		this.add(tf);

		JButton btnSend = new JButton(nls.sendBtn);
		btnSend.setLocation(this.width - 80, 173);
		btnSend.setSize(75, 24);
		btnSend.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				ChatPanel.this.sendMessage();
			}

		});
		this.add(btnSend);
		this.setSize(this.width, this.height);

		this.tf.addKeyListener(this);

	}

	protected void sendMessage() {
		// Send out the message
		String message = tf.getText();
		try {
			if (!message.isEmpty()) {
				// If the input message is a cheat, trigger cheat and return
				System.out.println("Cheat size: " + cheat.size());
				String cheatCommandName = cheat.get(message);
				if (cheatCommandName != null && commandPool != null
						&& Config.IS_CHEAT_ALLOWED) {
					commandFactory.setPlayerRole(Config.PLAYER_ROLE);
					commandFactory.createCommand(cheatCommandName);
				} else if (cm != null) {
					cm.sendMessage(message);
				}
				tf.setText("");
				if (GameWorld.getGameMode() == GameMode.SOLO) {
					this.setVisible(false);
				}
				SwingUtilities.getRoot(this).requestFocusInWindow();
			}
		} catch (Throwable t) {
			if (Config.DEBUGMODE) {
				t.printStackTrace();
			}
		}

	}

	public void receiveMessage() {
		while (this.isReceiveMessage && cm != null) {
			try {
				String message = cm.receiveMessage();
				if (message == null) {
					break;
				}
				SwingUtilities.invokeLater(() -> tv.append(message + "\n"));
			} catch (java.net.SocketException e) {
				break;
			} catch (Exception e) {
				if (Config.DEBUGMODE) {
					e.printStackTrace();
				}
			}
		}
	}

	public void startReceiveMessage() {
		if (cm == null || !cm.isAvailable() || isReceiveMessage) {
			return;
		}
		this.isReceiveMessage = true;
		this.receiveMessageThread = new Thread(this::receiveMessage,
				"chat-receiver");
		this.receiveMessageThread.setDaemon(true);
		this.receiveMessageThread.start();
	}

	public void stopReceiveMessage() {
		this.isReceiveMessage = false;
		if (this.cm != null) {
			this.cm.closeSocket();
		}
		if (this.receiveMessageThread != null
				&& this.receiveMessageThread != Thread.currentThread()) {
			try {
				this.receiveMessageThread.join(1000);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			this.receiveMessageThread = null;
		}
	}

	public void focusTf() {
		this.tf.requestFocusInWindow();
	}

	@Override
	public void keyPressed(KeyEvent e) {
		try {
			if (e.getKeyCode() == KeyEvent.VK_ENTER) {
				this.sendMessage();
			} else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
				setVisible(false);
				if (SwingUtilities.getRoot(this) != null) {
					SwingUtilities.getRoot(this).requestFocusInWindow();
				}
			}
		} catch (Exception e1) {
			e1.printStackTrace();
		}
	}

	@Override
	public void keyReleased(KeyEvent e) {
		// Do nothing , but do not consume key event
	}

	@Override
	public void keyTyped(KeyEvent e) {
		// Do nothing , but do not consume key event
	}

	public void setCommandPool(GameWorld gameWorld) {
		this.commandPool = gameWorld.getCommandPool();
		this.commandFactory = gameWorld.getCommandFactory();
		if (cm != null) {
			cm.setCommandPool(gameWorld);
		}
	}
}
