package net.minecraft.server.dedicated.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.logging.Logger;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.EtchedBorder;
import javax.swing.border.TitledBorder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandOutput;

@Environment(EnvType.SERVER)
public class DedicatedServerGui extends JComponent implements CommandOutput {
	public static Logger LOGGER = Logger.getLogger("Minecraft");
	private MinecraftServer server;

	public static void create(MinecraftServer server) {
		try {
			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
		} catch (Exception var3) {
		}

		DedicatedServerGui dedicatedServerGui = new DedicatedServerGui(server);
		JFrame jFrame = new JFrame("Minecraft server");
		jFrame.add(dedicatedServerGui);
		jFrame.pack();
		jFrame.setLocationRelativeTo(null);
		jFrame.setVisible(true);
		jFrame.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent windowEvent) {
				server.stop();

				while (!server.stopped) {
					try {
						Thread.sleep(100L);
					} catch (InterruptedException interruptedException) {
						interruptedException.printStackTrace();
					}
				}

				System.exit(0);
			}
		});
	}

	public DedicatedServerGui(MinecraftServer server) {
		this.server = server;
		this.setPreferredSize(new Dimension(854, 480));
		this.setLayout(new BorderLayout());

		try {
			this.add(this.createLogPanel(), "Center");
			this.add(this.createStatsPanel(), "West");
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	private JComponent createStatsPanel() {
		JPanel jPanel = new JPanel(new BorderLayout());
		jPanel.add(new PlayerStatsGui(), "North");
		jPanel.add(this.createPlaysPanel(), "Center");
		jPanel.setBorder(new TitledBorder(new EtchedBorder(), "Stats"));
		return jPanel;
	}

	private JComponent createPlaysPanel() {
		PlayerListGui playerListGui = new PlayerListGui(this.server);
		JScrollPane jScrollPane = new JScrollPane(playerListGui, 22, 30);
		jScrollPane.setBorder(new TitledBorder(new EtchedBorder(), "Players"));
		return jScrollPane;
	}

	private JComponent createLogPanel() {
		JPanel jPanel = new JPanel(new BorderLayout());
		JTextArea jTextArea = new JTextArea();
		LOGGER.addHandler(new LogHandler(jTextArea));
		JScrollPane jScrollPane = new JScrollPane(jTextArea, 22, 30);
		jTextArea.setEditable(false);
		final JTextField jTextField = new JTextField();
		jTextField.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent actionEvent) {
				String string = jTextField.getText().trim();
				if (string.length() > 0) {
					DedicatedServerGui.this.server.queueCommands(string, DedicatedServerGui.this);
				}

				jTextField.setText("");
			}
		});
		jTextArea.addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(FocusEvent focusEvent) {
			}
		});
		jPanel.add(jScrollPane, "Center");
		jPanel.add(jTextField, "South");
		jPanel.setBorder(new TitledBorder(new EtchedBorder(), "Log and chat"));
		return jPanel;
	}

	@Override
	public void sendMessage(String message) {
		LOGGER.info(message);
	}

	@Override
	public String getName() {
		return "CONSOLE";
	}
}
