package com.periut.retroapi.mixin.network;

import net.minecraft.network.packet.play.DisconnectPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Beta reads a kick reason of at most 100 characters and drops the connection with an IOException
 * when it is longer, so the player sees "Received string length longer than maximum allowed" instead
 * of the reason. A reason that carries an exception (a failed login, a mod's error) easily passes 100.
 * Accept anything writeString can send.
 */
@Mixin(DisconnectPacket.class)
public class DisconnectReasonLengthMixin {
	@ModifyConstant(method = "read", constant = @Constant(intValue = 100))
	private int retroapi$longerReason(int max) {
		return Short.MAX_VALUE;
	}
}
