package com.periut.retronetwork.predict.mixin.server;

import com.periut.retronetwork.predict.debug.PredictBenchServer;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bench only: logs each attack packet with the server's distance and line-of-sight verdict. Observes only. */
@Mixin(ServerPlayNetworkHandler.class)
public class ServerInteractEntityMixin {

	@Shadow private MinecraftServer server;
	@Shadow private ServerPlayerEntity player;

	@Inject(method = "handleInteractEntity", at = @At("HEAD"))
	private void retronetwork$benchLogAttack(PlayerInteractEntityC2SPacket packet, CallbackInfo ci) {
		if (!PredictBenchServer.LOG_HITS || packet.isLeftClick != 1) return;
		Entity target = this.server.getWorld(this.player.dimensionId).getEntity(packet.entityId);
		if (target == null) {
			System.out.println("[PBENCH-S] attack e" + packet.entityId + " missing");
			return;
		}
		System.out.println(String.format(java.util.Locale.ROOT, "[PBENCH-S] attack e%d dist=%.2f see=%b ok=%b",
			packet.entityId, Math.sqrt(this.player.getSquaredDistance(target)), this.player.canSee(target),
			this.player.canSee(target) && this.player.getSquaredDistance(target) < 36.0));
	}
}
