package com.periut.retroapi.netsync.server;

import com.periut.retroapi.entity.EntityRegistration;
import com.periut.retroapi.mixin.netsync.LivingEntityInputAccessor;
import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.registry.RetroRegistry;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.util.Set;
import java.util.WeakHashMap;
import java.util.Collections;

/**
 * Beta's client never tells the server a rider's controls, so a mount that reads its rider's jump or movement
 * keys does nothing on a server. A RetroAPI client sends them while riding a registered entity.
 */
public final class RiderInputServer {
	private RiderInputServer() {}

	private static final Set<ServerPlayerEntity> DRIVING = Collections.newSetFromMap(new WeakHashMap<>());

	public static void register() {
		ServerPlayNetworking.registerListener(RetroAPINetworking.RIDER_INPUT_CHANNEL, (context, buffer) -> {
			boolean jumping = buffer.readBoolean();
			float sideways = clamp(buffer.readFloat());
			float forward = clamp(buffer.readFloat());
			context.ensureOnMainThread();
			ServerPlayerEntity player = context.player();
			EntityRegistration reg = player.vehicle == null ? null
				: RetroRegistry.getEntityRegistration(player.vehicle.getClass());
			boolean riding = reg != null && reg.takesRiderInput();
			// Off the mount, only undo what was set here.
			if (!riding && !DRIVING.remove(player)) return;
			if (riding) DRIVING.add(player);
			LivingEntityInputAccessor input = (LivingEntityInputAccessor) player;
			input.retroapi$setJumping(riding && jumping);
			input.retroapi$setSidewaysSpeed(riding ? sideways : 0);
			input.retroapi$setForwardSpeed(riding ? forward : 0);
		});
	}

	private static float clamp(float v) {
		return v >= -1 && v <= 1 ? v : 0;
	}
}
