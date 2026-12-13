package net.minecraft.stat;

import argo.jdom.JdomParser;
import argo.jdom.JsonNode;
import argo.jdom.JsonRootNode;
import argo.jdom.JsonStringNode;
import argo.saj.InvalidSyntaxException;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievement;
import net.minecraft.client.util.Session;
import net.minecraft.util.MD5MessageDigest;

@Environment(EnvType.CLIENT)
public class PlayerStats {
	private Map<Stat, Integer> stats = new HashMap<>();
	private Map<Stat, Integer> unsentStats = new HashMap<>();
	private boolean dirty = false;
	private StatsSyncer syncer;

	public PlayerStats(Session session, File parentDir) {
		File file3 = new File(parentDir, "stats");
		if (!file3.exists()) {
			file3.mkdir();
		}

		for (File file7 : parentDir.listFiles()) {
			if (file7.getName().startsWith("stats_") && file7.getName().endsWith(".dat")) {
				File file8 = new File(file3, file7.getName());
				if (!file8.exists()) {
					System.out.println("Relocating " + file7.getName());
					file7.renameTo(file8);
				}
			}
		}

		this.syncer = new StatsSyncer(session, this, file3);
	}

	public void increment(Stat stat, int amount) {
		this.doIncrement(this.unsentStats, stat, amount);
		this.doIncrement(this.stats, stat, amount);
		this.dirty = true;
	}

	private void doIncrement(Map<Stat, Integer> stats, Stat stat, int amount) {
		Integer integer = (Integer)stats.get(stat);
		int i = integer == null ? 0 : integer;
		stats.put(stat, i + amount);
	}

	public Map<Stat, Integer> doIncrement() {
		return new HashMap<>(this.unsentStats);
	}

	public void increment(Map<Stat, Integer> amounts) {
		if (amounts != null) {
			this.dirty = true;

			for (Stat stat : amounts.keySet()) {
				this.doIncrement(this.unsentStats, stat, (Integer)amounts.get(stat));
				this.doIncrement(this.stats, stat, (Integer)amounts.get(stat));
			}
		}
	}

	public void tick(Map<Stat, Integer> stats) {
		if (stats != null) {
			for (Stat stat : stats.keySet()) {
				Integer integer = this.unsentStats.get(stat);
				int i = integer == null ? 0 : integer;
				this.stats.put(stat, (Integer)stats.get(stat) + i);
			}
		}
	}

	public void tickUnsent(Map<Stat, Integer> stats) {
		if (stats != null) {
			this.dirty = true;

			for (Stat stat : stats.keySet()) {
				this.doIncrement(this.unsentStats, stat, (Integer)stats.get(stat));
			}
		}
	}

	public static Map<Stat, Integer> deserialize(String data) {
		HashMap hashMap = new HashMap();

		try {
			String string2 = "local";
			StringBuilder stringBuilder = new StringBuilder();
			JsonRootNode jsonRootNode = new JdomParser().parse(data);

			for (JsonNode jsonNode : jsonRootNode.getArrayNode("stats-change")) {
				Map map = jsonNode.getFields();
				Entry entry = (Entry)map.entrySet().iterator().next();
				int i = Integer.parseInt(((JsonStringNode)entry.getKey()).getText());
				int j = Integer.parseInt(((JsonNode)entry.getValue()).getText());
				Stat stat = Stats.getStatById(i);
				if (stat == null) {
					System.out.println(i + " is not a valid stat");
				} else {
					stringBuilder.append(Stats.getStatById(i).uuid).append(",");
					stringBuilder.append(j).append(",");
					hashMap.put(stat, j);
				}
			}

			MD5MessageDigest mD5MessageDigest = new MD5MessageDigest(string2);
			String string11 = mD5MessageDigest.digest(stringBuilder.toString());
			if (!string11.equals(jsonRootNode.getStringValue("checksum"))) {
				System.out.println("CHECKSUM MISMATCH");
				return null;
			}
		} catch (InvalidSyntaxException invalidSyntaxException) {
			invalidSyntaxException.printStackTrace();
		}

		return hashMap;
	}

	public static String serialize(String playerName, String sessionId, Map<Stat, Integer> stats) {
		StringBuilder stringBuilder3 = new StringBuilder();
		StringBuilder stringBuilder4 = new StringBuilder();
		int i = 1;
		stringBuilder3.append("{\r\n");
		if (playerName != null && sessionId != null) {
			stringBuilder3.append("  \"user\":{\r\n");
			stringBuilder3.append("    \"name\":\"").append(playerName).append("\",\r\n");
			stringBuilder3.append("    \"sessionid\":\"").append(sessionId).append("\"\r\n");
			stringBuilder3.append("  },\r\n");
		}

		stringBuilder3.append("  \"stats-change\":[");

		for (Stat stat : stats.keySet()) {
			if (i == 0) {
				stringBuilder3.append("},");
			} else {
				i = 0;
			}

			stringBuilder3.append("\r\n    {\"").append(stat.id).append("\":").append(stats.get(stat));
			stringBuilder4.append(stat.uuid).append(",");
			stringBuilder4.append(stats.get(stat)).append(",");
		}

		if (i == 0) {
			stringBuilder3.append("}");
		}

		MD5MessageDigest mD5MessageDigest = new MD5MessageDigest(sessionId);
		stringBuilder3.append("\r\n  ],\r\n");
		stringBuilder3.append("  \"checksum\":\"").append(mD5MessageDigest.digest(stringBuilder4.toString())).append("\"\r\n");
		stringBuilder3.append("}");
		return stringBuilder3.toString();
	}

	public boolean hasAchievement(Achievement achievement) {
		return this.stats.containsKey(achievement);
	}

	public boolean hasParentAchievement(Achievement achievement) {
		return achievement.parent == null || this.hasAchievement(achievement.parent);
	}

	public int get(Stat stat) {
		Integer integer = this.stats.get(stat);
		return integer == null ? 0 : integer;
	}

	public void m_08957619() {
	}

	public void save() {
		this.syncer.saveUnsent(this.doIncrement());
	}

	public void tick() {
		if (this.dirty && this.syncer.canSave()) {
			this.syncer.save(this.doIncrement());
		}

		this.syncer.tick();
	}
}
