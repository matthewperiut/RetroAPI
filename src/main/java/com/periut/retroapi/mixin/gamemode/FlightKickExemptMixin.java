package com.periut.retroapi.mixin.gamemode;

import com.periut.retroapi.commands.util.ServerUtil;
import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * "Flying is not enabled on this server" does not apply to the people who are meant to be flying.
 *
 * <p>Beta disconnects a player after eighty ticks with no block under them unless
 * {@code allow-flight} is set, which is all-or-nothing. So, as modern does by asking the player's
 * abilities, the server's {@code flightEnabled} is read as true for a player who is opped, in
 * creative, or spectating - taking vanilla's own "reset the counter" branch. Everyone else, and
 * {@code allow-flight} itself, is left exactly as beta had them.
 */
@Mixin(ServerPlayNetworkHandler.class)
public class FlightKickExemptMixin {

	@Shadow private ServerPlayerEntity player;

	@WrapOperation(method = "onPlayerMove",
		at = @At(value = "FIELD", target = "Lnet/minecraft/server/MinecraftServer;flightEnabled:Z"))
	private boolean retroapi$allowIntendedFlight(MinecraftServer server, Operation<Boolean> original) {
		if (original.call(server)) {
			return true;
		}
		return retroapi$mayFly();
	}

	/**
	 * Same players skip "moved too quickly": their fly speed is configurable (10x and more), and the
	 * check's 10 blocks a packet is a survival walking limit.
	 */
	@ModifyConstant(method = "onPlayerMove", constant = @Constant(doubleValue = 100.0))
	private double retroapi$noSpeedKickForFlyers(double limit) {
		return retroapi$mayFly() ? Double.MAX_VALUE : limit;
	}

	@org.spongepowered.asm.mixin.Unique
	private boolean retroapi$mayFly() {
		if (player == null || player.name == null) {
			return false;
		}
		final RetroGameMode mode = RetroGameModes.get(player.name);
		return mode == RetroGameMode.CREATIVE || mode == RetroGameMode.SPECTATOR
			|| ServerUtil.isOp(player.name);
	}
}
