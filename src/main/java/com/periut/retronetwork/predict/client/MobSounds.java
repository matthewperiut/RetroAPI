package com.periut.retronetwork.predict.client;

import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.mixin.client.SoundManagerAccessor;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.LivingEntity;

import paulscode.sound.SoundSystem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * A mob's hurt and death sounds as singleplayer plays them: one hurt sound per hit, and on the killing blow the
 * death sound only. A Beta server sends a killing blow as status 2 (the client plays the hurt sound) and status 3
 * (the death sound) in the same tick, so multiplayer played both; for a chicken, cow, sheep, skeleton or slime
 * they are the same sound, heard twice. Here a status-2 hurt sound waits for the end of the frame's packets and
 * is dropped if status 3 follows; a death within 20 ticks of a hurt sound already played (a predicted hit, or
 * packets split across frames) cuts the hurt sound off and plays the death sound. Client-only, multiplayer only.
 */
public final class MobSounds {

	private MobSounds() {}

	private static final int WINDOW = 20;

	private record Pending(LivingEntity entity, String sound, float volume, float pitch) {}

	private record Played(String sound, String source, int tick) {}

	private static final List<Pending> PENDING = new ArrayList<>();
	private static final Map<Integer, Played> PLAYED = new HashMap<>();

	static boolean on(LivingEntity entity) {
		return entity.world != null && entity.world.isRemote && PredictConfig.on(PredictConfig.PREDICT.singleDeathSound);
	}

	/** Plays a hurt sound now (a predicted hit) and remembers it for a death that may follow. */
	public static void playHurt(LivingEntity entity, String sound, float volume, float pitch) {
		int before = suffix();
		entity.world.playSound(entity, sound, volume, pitch);
		int after = suffix();
		if (on(entity)) PLAYED.put(entity.id, new Played(sound, after != before && after >= 0 ? "sound_" + after : null, PredictClient.tick));
	}

	/**
	 * From LivingEntity.processServerEntityStatus's own playSound: true when this class takes the sound over
	 * (the caller then does not play it).
	 */
	public static boolean onStatusSound(LivingEntity entity, byte status, String sound, float volume, float pitch) {
		if (!on(entity) || sound == null) return false;
		if (status == 2) {
			PENDING.add(new Pending(entity, sound, volume, pitch));
			return true;
		}
		if (status != 3) return false;
		for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
			if (it.next().entity == entity) it.remove(); // killing blow: its hurt sound never plays
		}
		Played p = PLAYED.remove(entity.id);
		if (p == null || PredictClient.tick - p.tick > WINDOW) return false;
		// The death sound always plays, even when it is the same as the hurt sound (chicken, cow, skeleton):
		// the predicted hurt sound is cut off and the death sound takes its place, so the kill is heard at death.
		if (com.periut.retronetwork.predict.debug.PredictBench.ACTIVE) com.periut.retronetwork.predict.debug.PredictBench.log("SNDSTOP " + p.sound + " source=" + p.source);
		if (p.source != null) {
			SoundSystem s = SoundManagerAccessor.retronetwork$getSoundSystem();
			if (s != null) s.stop(p.source);
		}
		if (p.sound.equals(sound)) {
			// ponytail: 2% louder so RetroTweaks' duplicate merge (skips repeats no louder within 50 ms) lets it through
			entity.world.playSound(entity, sound, volume * 1.02F, pitch);
			return true;
		}
		return false;
	}

	/** Once per frame, after its packets: play the hurt sounds no death followed. */
	public static void flush() {
		if (PredictClient.world() == null) { // kicked: nobody is left to hear them, and playing one reads the camera
			clear();
			return;
		}
		if (PENDING.isEmpty()) {
			if (PLAYED.size() > 64) PLAYED.values().removeIf(p -> PredictClient.tick - p.tick > WINDOW);
			return;
		}
		List<Pending> list = new ArrayList<>(PENDING);
		PENDING.clear();
		for (Pending p : list) playHurt(p.entity, p.sound, p.volume, p.pitch);
	}

	static void clear() {
		PENDING.clear();
		PLAYED.clear();
	}

	private static int suffix() {
		return FabricLoader.getInstance().getGameInstance() instanceof Minecraft mc && mc.soundManager != null
			? ((SoundManagerAccessor) mc.soundManager).retronetwork$getSourceSuffix() : -1;
	}
}
