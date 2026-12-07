package com.periut.retroapi.sound.sync;

import com.periut.retroapi.sound.hook.SoundBackend;
import com.periut.retroapi.sound.hook.SoundHooks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Offline suite for the sound API extension: loop/stop bookkeeping, position updates, fades, and
 * prediction vs authority reconciliation (including the singleplayer in-process path). Plain main, fake
 * backend, exits non-zero on the first failure.
 */
public final class SoundApiExtTest {
	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 1.0e-3F;
	}

	/** Fake engine: one record per source name. */
	static final class Fake implements SoundBackend {
		static final class Src {
			String id;
			boolean loop, playing = true;
			double x, y, z;
			float volume, pitch;
		}

		final Map<String, Src> sources = new HashMap<>();
		final List<String> log = new ArrayList<>();
		int starts, positionCalls;
		float master = 1.0F;

		@Override
		public boolean start(String name, String soundId, double x, double y, double z, float volume, float pitch, boolean loop) {
			if (soundId.equals("missing") || volume <= 0.0F || master == 0.0F) {
				return false;
			}
			Src s = new Src();
			s.id = soundId;
			s.loop = loop;
			s.x = x;
			s.y = y;
			s.z = z;
			s.volume = volume;
			s.pitch = pitch;
			sources.put(name, s);
			starts++;
			log.add("start " + soundId + (loop ? " loop" : ""));
			return true;
		}

		@Override
		public void stop(String name) {
			sources.remove(name);
			log.add("stop " + name);
		}

		@Override
		public void setVolume(String name, float volume) {
			Src s = sources.get(name);
			if (s != null) {
				s.volume = volume;
			}
		}

		@Override
		public void setPitch(String name, float pitch) {
			Src s = sources.get(name);
			if (s != null) {
				s.pitch = pitch;
			}
		}

		@Override
		public void setPosition(String name, double x, double y, double z) {
			positionCalls++;
			Src s = sources.get(name);
			if (s != null) {
				s.x = x;
				s.y = y;
				s.z = z;
			}
		}

		@Override
		public boolean isPlaying(String name) {
			Src s = sources.get(name);
			return s != null && s.playing;
		}

		@Override
		public float masterVolume() {
			return master;
		}

		Src of(int handle) {
			return sources.get("retroapi_hook_" + handle);
		}
	}

	private static Fake fresh() {
		SoundHooks.setBackend(null);
		Fake f = new Fake();
		SoundHooks.setBackend(f);
		ClientSoundSync.reset();
		ClientSoundSync.install();
		ClientSoundSync.setPredictionTimeout(ClientSoundSync.DEFAULT_PREDICTION_TIMEOUT);
		return f;
	}

	private static void ticks(int n) {
		for (int i = 0; i < n; i++) {
			SoundHooks.tick();
		}
	}

	public static void main(String[] args) {
		loopAndStop();
		positionAndFade();
		codecRoundTrip();
		reconcile();
		singleplayer();
		System.out.println("SoundApiExtTest OK (" + checks + " checks)");
	}

	// ------------------------------------------------------------------ primitives

	private static void loopAndStop() {
		Fake f = fresh();
		int h = SoundHooks.loop("m:rain", 1, 2, 3, 0.5F, 1.0F);
		check("loop returns live looping handle", h != SoundHooks.NONE && SoundHooks.isLive(h) && SoundHooks.isLooping(h));
		check("loop flag reaches engine", f.of(h) != null && f.of(h).loop);
		int o = SoundHooks.play("m:drip", 0, 0, 0, 1, 1);
		check("one-shot not looping", !SoundHooks.isLooping(o) && !f.of(o).loop);
		check("failed start -> NONE, untracked", SoundHooks.loop("missing", 0, 0, 0, 1, 1) == SoundHooks.NONE && SoundHooks.liveCount() == 2);

		// One-shot finishes: reaped after the grace period. Loop dropped by the engine: restarted in place.
		f.of(o).playing = false;
		f.of(h).playing = false;
		int startsBefore = f.starts;
		ticks(SoundHooks.START_GRACE_TICKS);
		check("finished one-shot reaped", !SoundHooks.isLive(o));
		check("dropped loop restarted, same handle", SoundHooks.isLive(h) && f.starts == startsBefore + 1 && f.of(h).playing);

		SoundHooks.stop(h);
		check("stop removes handle and source", !SoundHooks.isLive(h) && f.of(h) == null && SoundHooks.liveCount() == 0);
		SoundHooks.stop(h);
		SoundHooks.setVolume(h, 1F);
		SoundHooks.setPosition(h, 9, 9, 9);
		check("dead handle calls harmless", SoundHooks.getPosition(h) == null && SoundHooks.getVolume(h) == 0F);

		int a = SoundHooks.loop("m:a", 0, 0, 0, 1, 1), b = SoundHooks.loop("m:b", 0, 0, 0, 1, 1);
		SoundHooks.stopAll();
		check("stopAll stops engine sources", SoundHooks.liveCount() == 0 && f.sources.isEmpty() && a != b);

		// Re-installing a backend (forceResourceReload) stops the old one's sources.
		SoundHooks.loop("m:a", 0, 0, 0, 1, 1);
		SoundHooks.setBackend(new Fake());
		check("backend swap stops old sources", f.sources.isEmpty() && SoundHooks.liveCount() == 0);
	}

	private static void positionAndFade() {
		Fake f = fresh();
		int h = SoundHooks.loop("m:wind", 0, 64, 0, 1.0F, 1.0F);
		SoundHooks.setPosition(h, 5, 65, -3);
		check("position forwarded", f.of(h).x == 5 && f.of(h).y == 65 && f.of(h).z == -3);
		int calls = f.positionCalls;
		SoundHooks.setPosition(h, 5, 65, -3);
		check("unchanged position not resent", f.positionCalls == calls);
		check("position query", SoundHooks.getPosition(h)[0] == 5);

		SoundHooks.fadeTo(h, 0.0F, 10);
		ticks(5);
		check("fade halfway", near(f.of(h).volume, 0.5F) && near(SoundHooks.getVolume(h), 0.5F));
		ticks(5);
		check("fade done, still live", near(f.of(h).volume, 0.0F) && SoundHooks.isLive(h));
		SoundHooks.fadeTo(h, 0.8F, 4);
		SoundHooks.setVolume(h, 0.3F);
		ticks(4);
		check("setVolume cancels fade", near(f.of(h).volume, 0.3F));

		SoundHooks.pitchTo(h, 2.0F, 4);
		ticks(2);
		check("pitch glide halfway", near(f.of(h).pitch, 1.5F));
		ticks(2);
		check("pitch glide done", near(f.of(h).pitch, 2.0F));

		SoundHooks.fadeOut(h, 4);
		check("fading out flagged", SoundHooks.isFadingOut(h));
		ticks(3);
		check("fade-out still live before end", SoundHooks.isLive(h));
		ticks(1);
		check("fade-out stops at end", !SoundHooks.isLive(h) && f.of(h) == null);

		// Player volume setting change: re-applied to live handles (the backend multiplies it in).
		int g = SoundHooks.loop("m:wind", 0, 0, 0, 0.7F, 1.0F);
		f.of(g).volume = -1F;
		f.master = 0.5F;
		ticks(1);
		check("master volume change re-applies volume", near(f.of(g).volume, 0.7F));
		SoundHooks.stopAll();
	}

	private static void codecRoundTrip() {
		SoundState s = SoundState.loop("m:k", "m:snd", 1.5, -2, 3, 0.25F, 1.25F);
		List<Object> got = new ArrayList<>();
		SoundSyncCodec.Handler h = new SoundSyncCodec.Handler() {
			public void onStart(SoundState st, int fade) { got.add(st); got.add(fade); }
			public void onUpdate(String key, int mask, double x, double y, double z, float v, float p, int fade) {
				got.add(key); got.add(mask); got.add(x); got.add(v); got.add(p); got.add(fade);
			}
			public void onStop(String key, int fade) { got.add(key); got.add(fade); }
			public void onSync(List<String> prefixes, List<SoundState> states) { got.add(prefixes); got.add(states); }
		};
		SoundSyncCodec.decode(SoundSyncCodec.START, SoundSyncCodec.start(s, 7), h);
		check("START round trip", s.equals(got.get(0)) && got.get(1).equals(7));
		got.clear();
		SoundSyncCodec.decode(SoundSyncCodec.UPDATE, SoundSyncCodec.update("m:k", SoundSyncCodec.MASK_POSITION | SoundSyncCodec.MASK_PITCH, 4, 5, 6, 9F, 0.5F, 3), h);
		check("UPDATE round trip (masked fields only)", got.get(0).equals("m:k") && got.get(2).equals(4.0) && got.get(3).equals(0F)
			&& got.get(4).equals(0.5F) && got.get(5).equals(3));
		got.clear();
		SoundSyncCodec.decode(SoundSyncCodec.STOP, SoundSyncCodec.stop("m:k", 20), h);
		check("STOP round trip", got.get(0).equals("m:k") && got.get(1).equals(20));
		got.clear();
		SoundSyncCodec.decode(SoundSyncCodec.SYNC, SoundSyncCodec.sync(List.of("m:"), List.of(s)), h);
		check("SYNC round trip", got.get(0).equals(List.of("m:")) && got.get(1).equals(List.of(s)));
	}

	// ------------------------------------------------------------------ reconcile

	private static void server(int type, byte[] payload) {
		ClientSoundSync.receive(type, payload);
	}

	private static void reconcile() {
		Fake f = fresh();
		SoundState rain = SoundState.loop("m:rain", "m:rain", 0, 64, 0, 0.8F, 1.0F);

		// Prediction alone (unowned key, no server): plays at once, final.
		ClientSoundSync.predict(rain, 0);
		ticks(1);
		int h = ClientSoundSync.handle("m:rain");
		check("prediction starts a loop", h != SoundHooks.NONE && f.starts == 1 && near(f.of(h).volume, 0.8F));
		ticks(ClientSoundSync.DEFAULT_PREDICTION_TIMEOUT + 5);
		check("unowned prediction never rolled back", ClientSoundSync.handle("m:rain") == h);

		// Server confirms the same sound with other values: adopted, not restarted; server values win.
		server(SoundSyncCodec.START, SoundSyncCodec.start(rain.withVolume(0.4F), 0));
		ticks(1);
		check("server start adopts predicted handle (no duplicate)", ClientSoundSync.handle("m:rain") == h && f.starts == 1);
		check("server volume overrides predicted", near(f.of(h).volume, 0.4F) && ClientSoundSync.isOwned("m:rain"));

		// Prediction made after the server leads; the next server message overrides it again.
		ClientSoundSync.predict(rain.withVolume(0.9F), 0);
		ticks(1);
		check("later prediction leads", near(f.of(h).volume, 0.9F));
		server(SoundSyncCodec.UPDATE, SoundSyncCodec.update("m:rain", SoundSyncCodec.MASK_VOLUME, 0, 0, 0, 0.2F, 0, 10));
		ticks(5);
		check("server update overrides prediction (fading)", near(f.of(h).volume, 0.55F));
		ticks(5);
		check("server update fade lands", near(f.of(h).volume, 0.2F) && ClientSoundSync.playing("m:rain").volume == 0.2F);

		// Server move: position follows.
		server(SoundSyncCodec.UPDATE, SoundSyncCodec.update("m:rain", SoundSyncCodec.MASK_POSITION, 10, 70, -10, 0, 0, 0));
		ticks(1);
		check("server move applied", f.of(h).x == 10 && f.of(h).y == 70 && f.of(h).z == -10);

		// Server stop beats a prediction that wants it playing (owned key) - after the timeout.
		server(SoundSyncCodec.STOP, SoundSyncCodec.stop("m:rain", 0));
		ticks(1);
		check("server stop stops", ClientSoundSync.handle("m:rain") == SoundHooks.NONE && !SoundHooks.isLive(h));

		// Owned by prefix: an unconfirmed prediction leads for the timeout, then rolls back and stays back
		// even though the mod keeps predicting every tick.
		ClientSoundSync.setPredictionTimeout(10);
		server(SoundSyncCodec.SYNC, SoundSyncCodec.sync(List.of("m:cave"), List.of()));
		SoundState drip = SoundState.loop("m:cave_drip", "m:drip", 0, 30, 0, 1.0F, 1.0F);
		ClientSoundSync.predict(drip, 0);
		ticks(1);
		int d = ClientSoundSync.handle("m:cave_drip");
		check("owned-key prediction plays immediately", d != SoundHooks.NONE && ClientSoundSync.isOwned("m:cave_drip"));
		for (int i = 0; i < 9; i++) {
			ClientSoundSync.predict(drip, 0);
			ticks(1);
		}
		check("still predicted within timeout", ClientSoundSync.handle("m:cave_drip") == d);
		ClientSoundSync.predict(drip, 0);
		ticks(1);
		check("rolled back to server (fading out)", ClientSoundSync.handle("m:cave_drip") == SoundHooks.NONE && SoundHooks.isFadingOut(d));
		for (int i = 0; i < ClientSoundSync.ROLLBACK_FADE_TICKS + 5; i++) {
			ClientSoundSync.predict(drip, 0);
			ticks(1);
		}
		check("rollback sticks while prediction disagrees", ClientSoundSync.handle("m:cave_drip") == SoundHooks.NONE && !SoundHooks.isLive(d));
		int startsBefore = f.starts;
		server(SoundSyncCodec.START, SoundSyncCodec.start(drip, 0));
		ClientSoundSync.predict(drip, 0);
		ticks(1);
		check("server agreement brings it back once", ClientSoundSync.handle("m:cave_drip") != SoundHooks.NONE && f.starts == startsBefore + 1);

		// Full sync is authoritative: a server-started loop missing from it stops; listed ones play.
		SoundState wind = SoundState.loop("m:wind", "m:wind", 0, 80, 0, 0.5F, 1.0F);
		server(SoundSyncCodec.SYNC, SoundSyncCodec.sync(List.of("m:cave"), List.of(wind)));
		ticks(1);
		check("sync stops unlisted server loop", ClientSoundSync.handle("m:cave_drip") == SoundHooks.NONE);
		check("sync starts listed loop", ClientSoundSync.handle("m:wind") != SoundHooks.NONE);

		// Fade-in on a server start: begins near silent, reaches the target.
		SoundState birds = SoundState.loop("m:birds", "m:birds", 0, 70, 0, 0.6F, 1.0F);
		server(SoundSyncCodec.START, SoundSyncCodec.start(birds, 20));
		ticks(1);
		int bh = ClientSoundSync.handle("m:birds");
		check("fade-in starts quiet", bh != SoundHooks.NONE && f.of(bh).volume < 0.1F);
		ticks(20);
		check("fade-in reaches target", near(f.of(bh).volume, 0.6F));

		// One-shots: a predicted one-shot confirmed by the server is not played twice.
		startsBefore = f.starts;
		SoundState thunder = SoundState.oneShot("m:thunder", "m:thunder", 0, 90, 0, 1.0F, 1.0F);
		ClientSoundSync.predict(thunder, 0);
		server(SoundSyncCodec.START, SoundSyncCodec.start(thunder, 0));
		check("confirmed one-shot plays once", f.starts == startsBefore + 1);
		server(SoundSyncCodec.START, SoundSyncCodec.start(thunder, 0));
		check("unpredicted server one-shot plays", f.starts == startsBefore + 2);

		// World replaced (dimension change): sources gone, server loops come back next tick, predictions dropped.
		ClientSoundSync.predict(SoundState.loop("x:local", "x:local", 0, 0, 0, 1, 1), 0);
		ticks(1);
		SoundHooks.stopAll();
		ClientSoundSync.onWorldReplaced();
		ticks(1);
		check("server loop restarted after world change", ClientSoundSync.handle("m:wind") != SoundHooks.NONE);
		check("prediction dropped on world change", ClientSoundSync.handle("x:local") == SoundHooks.NONE);

		ClientSoundSync.reset();
		SoundHooks.stopAll();
		ticks(1);
		check("reset forgets all keys", ClientSoundSync.trackedKeys() == 0 && SoundHooks.liveCount() == 0);
	}

	/** Singleplayer: the authority is in-process and feeds ClientSoundSync directly. */
	private static void singleplayer() {
		Fake f = fresh();
		SoundAuthority.forgetAll();
		SoundAuthority.declareOwned("mm:");
		List<Integer> sent = new ArrayList<>();
		SoundAuthority.setTransport((name, player, type, payload) -> {
			sent.add(type);
			ClientSoundSync.receive(type, payload);
		});
		ClientSoundSync.beginLocalSession(SoundAuthority.ownedPrefixes());

		SoundState rain = SoundState.loop("mm:rain", "mm:rain", 0, 64, 0, 0.7F, 1.0F);
		// Same tick: the client's predictive logic and the local "server" logic both decide rain.
		ClientSoundSync.predict(rain, 0);
		SoundAuthority.start("Player", null, rain, 0);
		ticks(1);
		check("SP: prediction + authority = one source", f.starts == 1 && ClientSoundSync.handle("mm:rain") != SoundHooks.NONE);
		check("SP: authority table holds the loop", SoundAuthority.get("Player", "mm:rain") != null);

		check("SP: update of unknown key refused", !SoundAuthority.update("Player", null, "mm:none", SoundSyncCodec.MASK_VOLUME, 0, 0, 0, 1, 0, 0));
		check("SP: update applies", SoundAuthority.update("Player", null, "mm:rain", SoundSyncCodec.MASK_VOLUME, 0, 0, 0, 0.1F, 0, 0));
		ticks(1);
		check("SP: authority volume reached the engine", near(f.of(ClientSoundSync.handle("mm:rain")).volume, 0.1F));

		SoundAuthority.start("Player", null, SoundState.oneShot("mm:clap", "mm:clap", 0, 0, 0, 1, 1), 0);
		check("SP: one-shot not kept in table", SoundAuthority.get("Player", "mm:clap") == null && f.starts == 2);

		// Owned prefix comes straight from the in-process authority: an unconfirmed prediction rolls back.
		ClientSoundSync.setPredictionTimeout(5);
		ClientSoundSync.predict(SoundState.loop("mm:wind", "mm:wind", 0, 0, 0, 1, 1), 0);
		ticks(6);
		check("SP: owned-prefix prediction rolled back", ClientSoundSync.handle("mm:wind") == SoundHooks.NONE);

		SoundAuthority.stop("Player", null, "mm:rain", 0);
		ticks(1);
		check("SP: authority stop", ClientSoundSync.handle("mm:rain") == SoundHooks.NONE && SoundAuthority.get("Player", "mm:rain") == null);

		SoundAuthority.start("Player", null, rain, 0);
		SoundAuthority.sendSync("Player", null);
		check("SP: sync carries table", sent.get(sent.size() - 1) == SoundSyncCodec.SYNC);
		ticks(1);
		check("SP: sync keeps the playing loop (no restart)", ClientSoundSync.handle("mm:rain") != SoundHooks.NONE);

		SoundAuthority.forget("Player");
		check("forget drops the table", SoundAuthority.snapshot("Player").isEmpty());
		SoundAuthority.setTransport(null);
		SoundAuthority.start("Player", null, rain, 0);
		check("no transport: nothing recorded", SoundAuthority.snapshot("Player").isEmpty());
	}
}
