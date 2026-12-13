package net.minecraft.client.sound;

import java.net.URL;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Sound {
	public String id;
	public URL soundFile;

	public Sound(String id, URL soundFile) {
		this.id = id;
		this.soundFile = soundFile;
	}
}
