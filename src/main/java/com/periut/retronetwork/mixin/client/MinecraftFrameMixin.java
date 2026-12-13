package com.periut.retronetwork.mixin.client;

import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.debug.NetTrace;
import com.periut.retronetwork.debug.client.NetBench;
import com.periut.retronetwork.transport.NetConnection;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Handle Packets Every Frame". Vanilla applies server packets only in {@code ClientWorld.tick}, 20 times a
 * second, so an answer that reached the socket just after a tick sits in the read queue for up to 50 ms.
 * This applies whatever has arrived right before each frame is rendered, so it shows in that frame.
 * The tick still applies anything left, with vanilla's cap of 100.
 *
 * <p>"Frame Packet Budget": the per-frame drain stops on time, not on a count. A fixed 100 per frame let a
 * join's flood (thousands of entity, chunk and block packets, ~15 us each) pile up into a queue that new block
 * changes waited behind for seconds while the frame itself had time to spare.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftFrameMixin {

	@Shadow public World world;

	@Shadow public abstract ClientNetworkHandler getNetworkHandler();

	@Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;onFrameUpdate(F)V"))
	private void retronetwork$drainBeforeFrame(CallbackInfo ci) {
		NetTrace.frame++;
		if (!NetConfig.TRANSPORT.handleEveryFrame || this.world == null || !this.world.isRemote) return;
		ClientNetworkHandler handler = this.getNetworkHandler();
		if (handler == null) return;
		ClientNetworkHandlerAccessor access = (ClientNetworkHandlerAccessor) handler;
		if (access.retronetwork$isDisconnected()) return;
		NetTrace.applySite = "frame";
		try {
			int budget = NetConfig.TRANSPORT.framePacketBudgetMs == null ? 0 : NetConfig.TRANSPORT.framePacketBudgetMs;
			NetConnection connection = (NetConnection) access.retronetwork$getConnection();
			if (budget > 0) {
				// A backlog (a join: chunks, entities, the first flood of block changes) earns more time, up to 8x:
				// each packet costs ~15 us, so a few thousand queued is a few dozen ms of work that would otherwise
				// trickle out at the base budget per frame while every new packet waits behind it.
				long nanos = budget * 1_000_000L;
				nanos += Math.min(7L * nanos, connection.retronetwork$queued() * 4_000L);
				connection.retronetwork$drainFor(1, nanos);
			} else {
				connection.retronetwork$drain(100);
			}
		} finally {
			NetTrace.applySite = "tick";
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void retronetwork$bench(CallbackInfo ci) {
		if (NetBench.ACTIVE) NetBench.tick((Minecraft) (Object) this);
	}
}
