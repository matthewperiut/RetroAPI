package com.periut.retronetwork.predict.client;

import com.periut.retroapi.entrypoint.RetroClientModInitializer;
import com.periut.retronetwork.predict.PredictChannels;
import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.RetroPrediction;
import com.periut.retronetwork.predict.RetroPredict;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.ClientWorld;
import net.minecraft.world.World;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

/**
 * Client half of prediction: sequence numbers, the ack listener, the per-tick timeouts and the sweep that
 * keeps predicted blocks on screen while server packets for them arrive.
 */
public final class PredictClient implements RetroClientModInitializer {

	private static int nextSeq = 1;
	/** Client ticks since start; drives timeouts. */
	static int tick;
	private static World lastWorld;
	/** The server's PvP setting, or null when it has not said (vanilla or older servers). */
	private static Boolean serverPvp;
	private static int infoSeq = -1;
	private static boolean infoAsked;

	@Override
	public void initRetroClient() {
		if (com.periut.retronetwork.predict.debug.GroundTrace.ACTIVE)
			com.periut.retroapi.event.client.ClientTick.EVENT.register(com.periut.retronetwork.predict.debug.GroundTraceClient::tick);
		ClientPlayNetworking.registerListener(PredictChannels.PREDICT_ACK, (context, buffer) -> {
			final int type = buffer.readVarInt();
			final int seq = buffer.readVarInt();
			final boolean broken = type == PredictChannels.BREAK && buffer.readBoolean();
			final int entityId = type == PredictChannels.DROP ? buffer.readInt() : -1;
			final boolean pvp = type == PredictChannels.INFO && buffer.readBoolean();
			final float hurtDir = type == PredictChannels.HURT ? buffer.readFloat() : 0.0F;
			context.ensureOnMainThread();
			final ClientWorld world = world();
			if (world == null) return;
			switch (type) {
				case PredictChannels.BREAK, PredictChannels.USE -> {
					BlockPredictions.onAck(world, seq, broken);
					ScreenPredictions.onAck(seq);
				}
				case PredictChannels.DROP -> DropPredictions.onAck(world, seq, entityId);
				case PredictChannels.INFO -> {
					serverPvp = pvp;
					RetroPredict.log("server info: pvp=" + pvp);
				}
				case PredictChannels.HURT -> {
					if (FabricLoader.getInstance().getGameInstance() instanceof Minecraft mc && mc.player != null) {
						HurtTilt.direction(mc.player, hurtDir);
					}
				}
				default -> { }
			}
		});
		RetroPrediction.clientHook = new RetroPrediction.ClientHook() {
			@Override
			public boolean predict(World world, int[][] positions, Runnable action) {
				return BlockPredictions.predictUse(world, positions, action);
			}

			@Override
			public boolean openScreen(net.minecraft.entity.player.PlayerEntity player, String guiId) {
				return ScreenPredictions.openRetroGui(player, guiId);
			}
		};
		GhostEntities.install();
	}

	public static int tickNow() {
		return tick;
	}

	static int nextSeq() {
		return nextSeq++;
	}

	/** True when the server speaks the prediction protocol (RetroNetwork on both ends). */
	public static boolean serverPredicts() {
		return ClientPlayNetworking.isPlayReady(PredictChannels.PREDICT);
	}

	/** True only when a RetroNetwork server has said PvP is on. */
	public static boolean serverPvp() {
		return Boolean.TRUE.equals(serverPvp);
	}

	public static boolean enabled() {
		return Boolean.TRUE.equals(PredictConfig.PREDICT.enabled);
	}

	public static ClientWorld world() {
		Object game = FabricLoader.getInstance().getGameInstance();
		return game instanceof Minecraft mc && mc.world instanceof ClientWorld cw ? cw : null;
	}

	/** End of ClientWorld.tick. */
	public static void onWorldTick(ClientWorld world) {
		tick++;
		checkWorld(world);
		askInfo();
		BlockPredictions.sweep(world);
		BlockPredictions.tickTimeouts(world);
		DropPredictions.tick(world);
		GhostEntities.tick(world);
		ScreenPredictions.tick();
		HitFeedback.tick();
	}

	/** Before each frame: packets may have been applied since the last tick (RetroNetwork drains per frame). */
	public static void beforeFrame() {
		ClientWorld world = world();
		if (world != null) {
			checkWorld(world);
			BlockPredictions.sweep(world);
		}
	}

	private static void checkWorld(World world) {
		if (world != lastWorld) {
			lastWorld = world;
			BlockPredictions.clear();
			DropPredictions.clear();
			GhostEntities.clear();
			ScreenPredictions.clear();
			HitFeedback.clear();
			EntitySmoothing.clear();
			RemoteMotion.clear();
			MobSounds.clear();
			serverPvp = null;
			infoAsked = false;
		}
	}

	/** Once per world: ask a RetroNetwork server for its PvP setting. */
	private static void askInfo() {
		if (infoAsked || !serverPredicts()) return;
		infoAsked = true;
		infoSeq = nextSeq();
		final int seq = infoSeq;
		ClientPlayNetworking.send(PredictChannels.PREDICT, buffer -> {
			buffer.writeVarInt(PredictChannels.INFO);
			buffer.writeVarInt(seq);
		});
	}
}
