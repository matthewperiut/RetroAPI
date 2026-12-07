package com.periut.retroapi.sound.hook;

import java.util.ArrayList;
import java.util.List;

import com.periut.retroapi.sound.api.RetroSoundCategory;

/** Offline handle bookkeeping check for {@link SoundHooks}; plain main, fake backend, exits non-zero on failure. */
public final class SoundHookTest {
	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	public static void main(String[] args) {
		List<String> log = new ArrayList<>();
		SoundBackend fake = new SoundBackend() {
			public boolean start(String n, String id, double x, double y, double z, float v, float p, boolean loop) {
				log.add("start " + n + " " + id);
				return !id.equals("missing");
			}
			public void stop(String n) { log.add("stop " + n); }
			public void setVolume(String n, float v) { log.add("vol " + n + " " + v); }
			public void setPitch(String n, float p) { log.add("pitch " + n + " " + p); }
			public void setPosition(String n, double x, double y, double z) { log.add("pos " + n); }
			public boolean isPlaying(String n) { return true; }
		};

		check("no backend -> NONE", SoundHooks.play("a:b", 0, 0, 0, 1, 1) == SoundHooks.NONE);
		SoundHooks.setBackend(fake);
		int h = SoundHooks.play("a:b", 1, 2, 3, 1f, 1f);
		check("play returns handle", h > 0 && SoundHooks.isLive(h) && SoundHooks.liveCount() == 1);
		check("failed start -> NONE, not tracked", SoundHooks.play("missing", 0, 0, 0, 1, 1) == SoundHooks.NONE && SoundHooks.liveCount() == 1);
		SoundHooks.setVolume(h, 0.5f);
		check("setVolume forwarded", log.stream().anyMatch(s -> s.startsWith("vol ")));
		SoundHooks.stop(h);
		check("stop removes", !SoundHooks.isLive(h) && SoundHooks.liveCount() == 0);
		long stops = log.stream().filter(s -> s.startsWith("stop")).count();
		SoundHooks.stop(h);
		SoundHooks.stop(SoundHooks.NONE);
		SoundHooks.setVolume(h, 1f);
		check("double stop harmless", log.stream().filter(s -> s.startsWith("stop")).count() == stops && !log.get(log.size() - 1).startsWith("vol 1") );
		int a = SoundHooks.play("a:b", 0, 0, 0, 1, 1), b = SoundHooks.play("a:c", 0, 0, 0, 1, 1);
		check("distinct handles", a != b && SoundHooks.liveCount() == 2);
		SoundHooks.stopAll();
		check("stopAll clears", SoundHooks.liveCount() == 0 && log.stream().filter(s -> s.startsWith("stop")).count() == stops + 2);
		SoundHooks.play("a:b", 0, 0, 0, 1, 1);
		SoundHooks.dropAll();
		check("dropAll forgets without engine call", SoundHooks.liveCount() == 0);
		// Sound categories: ambient volume scales, mutes and resumes.
		float[] amb = {0.5F};
		RetroSoundCategory.AMBIENT.include("amb:");
		RetroSoundCategory.AMBIENT.setVolumeSource(() -> amb[0]);
		check("category membership", RetroSoundCategory.AMBIENT.contains("amb:wind") && RetroSoundCategory.AMBIENT.contains("ambient.cave.cave")
			&& !RetroSoundCategory.AMBIENT.contains("ambient.weather.rain") && !RetroSoundCategory.AMBIENT.contains("a:b"));
		check("volumeFor", RetroSoundCategory.volumeFor("amb:wind") == 0.5F && RetroSoundCategory.volumeFor("a:b") == 1.0F);
		int w = SoundHooks.loop("amb:wind", 0, 0, 0, 0.8F, 1);
		check("ambient loop starts scaled", w > 0 && log.get(log.size() - 1).startsWith("start ") && SoundHooks.getVolume(w) == 0.8F);
		amb[0] = 0.0F;
		check("muted ambient one-shot skipped", SoundHooks.play("amb:bird", 0, 0, 0, 1, 1) == SoundHooks.NONE);
		int muted = SoundHooks.loop("amb:crickets", 0, 0, 0, 1, 1);
		check("muted ambient loop tracked without source", muted > 0 && SoundHooks.isLive(muted) && !log.get(log.size() - 1).contains("amb:crickets"));
		SoundHooks.tick();
		check("mute re-volumes running loop to 0", log.contains("vol retroapi_hook_" + w + " 0.0"));
		amb[0] = 1.0F;
		SoundHooks.tick();
		check("unmute restores volume", log.contains("vol retroapi_hook_" + w + " 0.8"));
		SoundHooks.stopAll();
		RetroSoundCategory.AMBIENT.setVolumeSource(null);
		System.out.println("SoundHookTest OK (" + checks + " checks)");
	}
}
