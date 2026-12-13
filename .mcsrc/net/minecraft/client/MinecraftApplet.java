package net.minecraft.client;

import java.applet.Applet;
import java.awt.BorderLayout;
import java.awt.Canvas;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.Session;
import net.minecraft.util.crash.CrashReport;

@Environment(EnvType.CLIENT)
public class MinecraftApplet extends Applet {
	private Canvas canvas;
	private Minecraft minecraft;
	private Thread thread = null;

	@Override
	public void init() {
		this.canvas = new Canvas() {
			@Override
			public synchronized void addNotify() {
				super.addNotify();
				MinecraftApplet.this.startThread();
			}

			@Override
			public synchronized void removeNotify() {
				MinecraftApplet.this.stopThread();
				super.removeNotify();
			}
		};
		int i = 0;
		if (this.getParameter("fullscreen") != null) {
			i = this.getParameter("fullscreen").equalsIgnoreCase("true");
		}

		this.minecraft = new Minecraft(this, this.canvas, this, this.getWidth(), this.getHeight(), (boolean)i) {
			@Override
			public void handleCrash(CrashReport crashReport) {
				MinecraftApplet.this.removeAll();
				MinecraftApplet.this.setLayout(new BorderLayout());
				MinecraftApplet.this.add(new CrashReportPanel(crashReport), "Center");
				MinecraftApplet.this.validate();
			}
		};
		this.minecraft.hostAddress = this.getDocumentBase().getHost();
		if (this.getDocumentBase().getPort() > 0) {
			this.minecraft.hostAddress = this.minecraft.hostAddress + ":" + this.getDocumentBase().getPort();
		}

		if (this.getParameter("username") != null && this.getParameter("sessionid") != null) {
			this.minecraft.session = new Session(this.getParameter("username"), this.getParameter("sessionid"));
			System.out.println("Setting user: " + this.minecraft.session.username + ", " + this.minecraft.session.sessionId);
			if (this.getParameter("mppass") != null) {
				this.minecraft.session.mpPass = this.getParameter("mppass");
			}
		} else {
			this.minecraft.session = new Session("Player", "");
		}

		if (this.getParameter("server") != null && this.getParameter("port") != null) {
			this.minecraft.setStartupServer(this.getParameter("server"), Integer.parseInt(this.getParameter("port")));
		}

		this.minecraft.isApplet = true;
		this.setLayout(new BorderLayout());
		this.add(this.canvas, "Center");
		this.canvas.setFocusable(true);
		this.validate();
	}

	public void startThread() {
		if (this.thread == null) {
			this.thread = new Thread(this.minecraft, "Minecraft main thread");
			this.thread.start();
		}
	}

	@Override
	public void start() {
		if (this.minecraft != null) {
			this.minecraft.paused = false;
		}
	}

	@Override
	public void stop() {
		if (this.minecraft != null) {
			this.minecraft.paused = true;
		}
	}

	@Override
	public void destroy() {
		this.stopThread();
	}

	public void stopThread() {
		if (this.thread != null) {
			this.minecraft.scheduleStop();

			try {
				this.thread.join(10000L);
			} catch (InterruptedException interruptedException) {
				try {
					this.minecraft.stop();
				} catch (Exception exception) {
					exception.printStackTrace();
				}
			}

			this.thread = null;
		}
	}

	public void clearMemory() {
		this.canvas = null;
		this.minecraft = null;
		this.thread = null;

		try {
			this.removeAll();
			this.validate();
		} catch (Exception var2) {
		}
	}
}
