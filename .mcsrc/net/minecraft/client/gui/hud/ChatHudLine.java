package net.minecraft.client.gui.hud;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ChatHudLine {
	public String text;
	public int age;

	public ChatHudLine(String text) {
		this.text = text;
		this.age = 0;
	}
}
