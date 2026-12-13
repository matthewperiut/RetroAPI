package net.minecraft.client;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Panel;
import java.awt.TextArea;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.crash.CrashReport;
import org.lwjgl.Sys;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class CrashReportPanel extends Panel {
	public CrashReportPanel(CrashReport report) {
		this.setBackground(new Color(3028036));
		this.setLayout(new BorderLayout());
		StringWriter stringWriter = new StringWriter();
		report.exception.printStackTrace(new PrintWriter(stringWriter));
		String string3 = stringWriter.toString();
		String string4 = "";
		String string5 = "";

		try {
			string5 = string5 + "Generated " + new SimpleDateFormat().format(new Date()) + "\n";
			string5 = string5 + "\n";
			string5 = string5 + "Minecraft: Minecraft Beta 1.7.3\n";
			string5 = string5 + "OS: " + System.getProperty("os.name") + " (" + System.getProperty("os.arch") + ") version " + System.getProperty("os.version") + "\n";
			string5 = string5 + "Java: " + System.getProperty("java.version") + ", " + System.getProperty("java.vendor") + "\n";
			string5 = string5
				+ "VM: "
				+ System.getProperty("java.vm.name")
				+ " ("
				+ System.getProperty("java.vm.info")
				+ "), "
				+ System.getProperty("java.vm.vendor")
				+ "\n";
			string5 = string5 + "LWJGL: " + Sys.getVersion() + "\n";
			string4 = GL11.glGetString(7936);
			string5 = string5 + "OpenGL: " + GL11.glGetString(7937) + " version " + GL11.glGetString(7938) + ", " + GL11.glGetString(7936) + "\n";
		} catch (Throwable throwable) {
			string5 = string5 + "[failed to get system properties (" + throwable + ")]\n";
		}

		string5 = string5 + "\n";
		string5 = string5 + string3;
		String string7 = "";
		string7 = string7 + "\n";
		string7 = string7 + "\n";
		if (string3.contains("Pixel format not accelerated")) {
			string7 = string7 + "      Bad video card drivers!      \n";
			string7 = string7 + "      -----------------------      \n";
			string7 = string7 + "\n";
			string7 = string7 + "Minecraft was unable to start because it failed to find an accelerated OpenGL mode.\n";
			string7 = string7 + "This can usually be fixed by updating the video card drivers.\n";
			if (string4.toLowerCase().contains("nvidia")) {
				string7 = string7 + "\n";
				string7 = string7 + "You might be able to find drivers for your video card here:\n";
				string7 = string7 + "  http://www.nvidia.com/\n";
			} else if (string4.toLowerCase().contains("ati")) {
				string7 = string7 + "\n";
				string7 = string7 + "You might be able to find drivers for your video card here:\n";
				string7 = string7 + "  http://www.amd.com/\n";
			}
		} else {
			string7 = string7 + "      Minecraft has crashed!      \n";
			string7 = string7 + "      ----------------------      \n";
			string7 = string7 + "\n";
			string7 = string7 + "Minecraft has stopped running because it encountered a problem.\n";
			string7 = string7 + "\n";
			string7 = string7 + "If you wish to report this, please copy this entire text and email it to support@mojang.com.\n";
			string7 = string7 + "Please include a description of what you did when the error occured.\n";
		}

		string7 = string7 + "\n";
		string7 = string7 + "\n";
		string7 = string7 + "\n";
		string7 = string7 + "--- BEGIN ERROR REPORT " + Integer.toHexString(string7.hashCode()) + " --------\n";
		string7 = string7 + string5;
		string7 = string7 + "--- END ERROR REPORT " + Integer.toHexString(string7.hashCode()) + " ----------\n";
		string7 = string7 + "\n";
		string7 = string7 + "\n";
		TextArea textArea = new TextArea(string7, 0, 0, 1);
		textArea.setFont(new Font("Monospaced", 0, 12));
		this.add(new LogoCanvas(), "North");
		this.add(new BorderCanvas(80), "East");
		this.add(new BorderCanvas(80), "West");
		this.add(new BorderCanvas(100), "South");
		this.add(textArea, "Center");
	}
}
