package net.minecraft.client.sound;

import java.io.File;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SoundEntry {
	private Random random = new Random();
	private Map<String, List<Sound>> weightedSoundSet = new HashMap<>();
	private List<Sound> loadedSounds = new ArrayList<>();
	public int loadedSoundCount = 0;
	public boolean isRandom = true;

	public Sound loadStatic(String soundName, File soundFile) {
		try {
			String string = soundName;
			soundName = soundName.substring(0, soundName.indexOf("."));
			if (this.isRandom) {
				while (Character.isDigit(soundName.charAt(soundName.length() - 1))) {
					soundName = soundName.substring(0, soundName.length() - 1);
				}
			}

			soundName = soundName.replaceAll("/", ".");
			if (!this.weightedSoundSet.containsKey(soundName)) {
				this.weightedSoundSet.put(soundName, new ArrayList<>());
			}

			Sound sound = new Sound(string, soundFile.toURI().toURL());
			this.weightedSoundSet.get(soundName).add(sound);
			this.loadedSounds.add(sound);
			this.loadedSoundCount++;
			return sound;
		} catch (MalformedURLException malformedURLException) {
			malformedURLException.printStackTrace();
			throw new RuntimeException(malformedURLException);
		}
	}

	public Sound get(String id) {
		List list = this.weightedSoundSet.get(id);
		return list == null ? null : (Sound)list.get(this.random.nextInt(list.size()));
	}

	public Sound getSounds() {
		return this.loadedSounds.size() == 0 ? null : this.loadedSounds.get(this.random.nextInt(this.loadedSounds.size()));
	}
}
