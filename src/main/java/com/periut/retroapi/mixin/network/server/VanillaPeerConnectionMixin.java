package com.periut.retroapi.mixin.network.server;

import java.io.IOException;
import com.periut.retroapi.registry.RetroIds;
import net.minecraft.network.packet.play.DisconnectPacket;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.network.RetroWire;
import com.periut.retroapi.network.VanillaPeer;
import java.io.DataOutputStream;
import net.minecraft.network.Connection;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Connection.class)
public class VanillaPeerConnectionMixin implements VanillaPeer {
	@Unique private volatile boolean retroapi$vanilla;

	@Override
	public void retroapi$setVanilla() {
		retroapi$vanilla = true;
	}

	@WrapOperation(method = "write", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/network/packet/Packet;write(Lnet/minecraft/network/packet/Packet;Ljava/io/DataOutputStream;)V"))
	private void retroapi$perPeer(Packet packet, DataOutputStream out, Operation<Void> original) throws IOException {
		if (retroapi$vanilla && packet instanceof WorldEventS2CPacket event && event.eventId == 2001) {
			// a broken block: RetroAPI keeps the metadata from bit 28 up, vanilla from bit 8
			out.write(packet.getRawId());
			out.writeInt(event.eventId);
			out.writeInt(event.x);
			out.writeByte(event.y);
			out.writeInt(event.z);
			out.writeInt((event.data & 0xFF) | (event.data >>> RetroIds.BREAK_EVENT_META_SHIFT) << 8);
			return;
		}
		if (retroapi$vanilla && packet instanceof DisconnectPacket kick) {
			out.write(packet.getRawId());
			Packet.writeString(RetroWire.vanillaReason(kick.reason), out);
			return;
		}
		RetroWire.writingVanilla(retroapi$vanilla);
		try {
			original.call(packet, out);
		} finally {
			RetroWire.writingVanilla(false);
		}
	}
}
