package net.minecraft.stat.achievement;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

public class AchievementMap {
	public static AchievementMap INSTANCE = new AchievementMap();
	private Map<Integer, String> uuids = new HashMap<>();

	private AchievementMap() {
		try {
			BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(AchievementMap.class.getResourceAsStream("/achievement/map.txt")));

			String string;
			while ((string = bufferedReader.readLine()) != null) {
				String[] strings = string.split(",");
				int i = Integer.parseInt(strings[0]);
				this.uuids.put(i, strings[1]);
			}

			bufferedReader.close();
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	public static String getUuid(int id) {
		return INSTANCE.uuids.get(id);
	}
}
