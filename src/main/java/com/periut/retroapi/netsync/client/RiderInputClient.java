package com.periut.retroapi.netsync.client;

import com.periut.retroapi.entity.EntityRegistration;
import com.periut.retroapi.mixin.netsync.LivingEntityInputAccessor;
import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.registry.RetroRegistry;
import net.minecraft.client.Minecraft;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

/** See {@link com.periut.retroapi.netsync.server.RiderInputServer}. */
final class RiderInputClient {
	private RiderInputClient() {}

	private static boolean driving;

	static void tick(Minecraft minecraft) {
		if (minecraft.player == null || minecraft.world == null || !minecraft.world.isRemote) {
			driving = false;
			return;
		}
		EntityRegistration reg = minecraft.player.vehicle == null ? null
			: RetroRegistry.getEntityRegistration(minecraft.player.vehicle.getClass());
		boolean riding = reg != null && reg.takesRiderInput();
		if (!riding && !driving) return;
		driving = riding;
		if (!ClientPlayNetworking.isPlayReady(RetroAPINetworking.RIDER_INPUT_CHANNEL)) return;
		LivingEntityInputAccessor input = (LivingEntityInputAccessor) minecraft.player;
		boolean jumping = riding && input.retroapi$jumping();
		float sideways = riding ? input.retroapi$sidewaysSpeed() : 0;
		float forward = riding ? input.retroapi$forwardSpeed() : 0;
		ClientPlayNetworking.send(RetroAPINetworking.RIDER_INPUT_CHANNEL, buf -> {
			buf.writeBoolean(jumping);
			buf.writeFloat(sideways);
			buf.writeFloat(forward);
		});
	}
}
