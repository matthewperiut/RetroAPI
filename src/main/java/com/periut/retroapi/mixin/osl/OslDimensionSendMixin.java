package com.periut.retroapi.mixin.osl;

import java.util.ArrayList;
import java.util.List;

import com.periut.retroapi.commands.util.ServerUtil;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.function.IOConsumer;
import net.ornithemc.osl.networking.api.PacketBuffer;
import net.ornithemc.osl.networking.api.PacketPayload;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * OSL networking 0.12.2 filters "players in dimension N" by reading a player field (f_11819711) that does not
 * exist in the b1.7.3 server jar: every {@code send(int dimension, ...)} threw NoSuchFieldError on the server
 * thread and stopped the dedicated server (IC2 machine events, BuildCraft pipe items). Do the same filter on the
 * real field and hand off to OSL's per-player-list overloads, which keep OSL's own channel checks.
 */
@Mixin(value = ServerPlayNetworking.class, remap = false)
public class OslDimensionSendMixin {
	@org.spongepowered.asm.mixin.Unique
	private static List<ServerPlayerEntity> retroapi$inDimension(int dimension) {
		List<ServerPlayerEntity> out = new ArrayList<>();
		MinecraftServer server = ServerUtil.getServer();
		if (server != null && server.playerManager != null) {
			for (ServerPlayerEntity p : server.playerManager.players) {
				if (p.dimensionId == dimension) {
					out.add(p);
				}
			}
		}
		return out;
	}

	@Inject(method = "send(ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;Lnet/ornithemc/osl/networking/api/PacketPayload;)V", at = @At("HEAD"), cancellable = true)
	private static void retroapi$sendPayload(int dim, NamespacedIdentifier channel, PacketPayload payload, CallbackInfo ci) {
		ServerPlayNetworking.send(retroapi$inDimension(dim), channel, payload);
		ci.cancel();
	}

	@Inject(method = "send(ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;Lnet/ornithemc/osl/core/api/util/function/IOConsumer;)V", at = @At("HEAD"), cancellable = true)
	private static void retroapi$sendWriter(int dim, NamespacedIdentifier channel, IOConsumer<PacketBuffer> writer, CallbackInfo ci) {
		ServerPlayNetworking.send(retroapi$inDimension(dim), channel, writer);
		ci.cancel();
	}

	@Inject(method = "send(ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;Lnet/ornithemc/osl/networking/api/PacketBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void retroapi$sendBuffer(int dim, NamespacedIdentifier channel, PacketBuffer buffer, CallbackInfo ci) {
		ServerPlayNetworking.send(retroapi$inDimension(dim), channel, buffer);
		ci.cancel();
	}

	@Inject(method = "send(ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;[B)V", at = @At("HEAD"), cancellable = true)
	private static void retroapi$sendBytes(int dim, NamespacedIdentifier channel, byte[] bytes, CallbackInfo ci) {
		ServerPlayNetworking.send(retroapi$inDimension(dim), channel, bytes);
		ci.cancel();
	}

	@Inject(method = "sendNoCheck(ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;Lnet/ornithemc/osl/networking/api/PacketPayload;)V", at = @At("HEAD"), cancellable = true)
	private static void retroapi$sendNoCheckPayload(int dim, NamespacedIdentifier channel, PacketPayload payload, CallbackInfo ci) {
		ServerPlayNetworking.sendNoCheck(retroapi$inDimension(dim), channel, payload);
		ci.cancel();
	}

	@Inject(method = "sendNoCheck(ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;Lnet/ornithemc/osl/core/api/util/function/IOConsumer;)V", at = @At("HEAD"), cancellable = true)
	private static void retroapi$sendNoCheckWriter(int dim, NamespacedIdentifier channel, IOConsumer<PacketBuffer> writer, CallbackInfo ci) {
		ServerPlayNetworking.sendNoCheck(retroapi$inDimension(dim), channel, writer);
		ci.cancel();
	}

	@Inject(method = "sendNoCheck(ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;Lnet/ornithemc/osl/networking/api/PacketBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void retroapi$sendNoCheckBuffer(int dim, NamespacedIdentifier channel, PacketBuffer buffer, CallbackInfo ci) {
		ServerPlayNetworking.sendNoCheck(retroapi$inDimension(dim), channel, buffer);
		ci.cancel();
	}

	@Inject(method = "sendNoCheck(ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;[B)V", at = @At("HEAD"), cancellable = true)
	private static void retroapi$sendNoCheckBytes(int dim, NamespacedIdentifier channel, byte[] bytes, CallbackInfo ci) {
		ServerPlayNetworking.sendNoCheck(retroapi$inDimension(dim), channel, bytes);
		ci.cancel();
	}
}
