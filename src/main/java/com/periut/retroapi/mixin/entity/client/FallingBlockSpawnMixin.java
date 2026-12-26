package com.periut.retroapi.mixin.entity.client;

import net.minecraft.block.Block;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The client half of {@code TrackedEntityMixin}'s falling blocks: sand whose packet names another block becomes that block. */
@Mixin(ClientNetworkHandler.class)
public class FallingBlockSpawnMixin {

	@Shadow private ClientWorld world;

	@Inject(method = "onEntitySpawn", at = @At("TAIL"))
	private void retroapi$fallingBlockId(EntitySpawnS2CPacket packet, CallbackInfo ci) {
		int id = packet.entityData;
		if (packet.entityType == 70 && id > 0 && id < Block.BLOCKS.length && Block.BLOCKS[id] != null
			&& this.world.getEntity(packet.id) instanceof FallingBlockEntity falling) {
			falling.blockId = id;
		}
	}
}
