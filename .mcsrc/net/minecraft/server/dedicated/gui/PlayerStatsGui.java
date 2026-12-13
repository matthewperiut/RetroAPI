package net.minecraft.server.dedicated.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JComponent;
import javax.swing.Timer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.Connection;

@Environment(EnvType.SERVER)
public class PlayerStatsGui extends JComponent {
	private int[] memoryUsePercentage = new int[256];
	private int memoryUsage = 0;
	private String[] lines = new String[10];

	public PlayerStatsGui() {
		this.setPreferredSize(new Dimension(256, 196));
		this.setMinimumSize(new Dimension(256, 196));
		this.setMaximumSize(new Dimension(256, 196));
		new Timer(500, new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent actionEvent) {
				PlayerStatsGui.this.update();
			}
		}).start();
		this.setBackground(Color.BLACK);
	}

	private void update() {
		long l = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
		System.gc();
		this.lines[0] = "Memory use: " + l / 1024L / 1024L + " mb (" + Runtime.getRuntime().freeMemory() * 100L / Runtime.getRuntime().maxMemory() + "% free)";
		this.lines[1] = "Threads: " + Connection.READ_THREAD_COUNTER + " + " + Connection.WRITE_THREAD_COUNTER;
		this.memoryUsePercentage[this.memoryUsage++ & 0xFF] = (int)(l * 100L / Runtime.getRuntime().maxMemory());
		this.repaint();
	}

	@Override
	public void paint(Graphics graphics) {
		graphics.setColor(new Color(16777215));
		graphics.fillRect(0, 0, 256, 192);

		for (int i = 0; i < 256; i++) {
			int j = this.memoryUsePercentage[i + this.memoryUsage & 0xFF];
			graphics.setColor(new Color(j + 28 << 16));
			graphics.fillRect(i, 100 - j, 1, j);
		}

		graphics.setColor(Color.BLACK);

		for (int var4 = 0; var4 < this.lines.length; var4++) {
			String string = this.lines[var4];
			if (string != null) {
				graphics.drawString(string, 32, 116 + var4 * 16);
			}
		}
	}
}
