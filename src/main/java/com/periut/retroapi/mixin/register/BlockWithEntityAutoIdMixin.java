package com.periut.retroapi.mixin.register;

import com.periut.retroapi.register.block.RetroBlockAccess;
import com.periut.retroapi.register.block.RetroBlockIds;
import net.minecraft.block.BlockWithEntity;
import net.ornithemc.osl.blocks.api.block.BlockExtension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * BlockWithEntity's constructors index {@code BLOCKS_WITH_ENTITY[id]} with their own parameter after
 * {@code super(...)}, so resolving {@link RetroBlockAccess#AUTO_ID} in Block's constructor alone leaves the
 * sentinel here and the store throws. Resolve it at this constructor's head instead; Block's constructor
 * then receives a real id and allocates nothing.
 */
@Mixin(BlockWithEntity.class)
public class BlockWithEntityAutoIdMixin {
	@ModifyVariable(method = "<init>(ILnet/minecraft/block/material/Material;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static int retroapi$resolveAutoId(int id) {
		return id == RetroBlockAccess.AUTO_ID || id == BlockExtension.AUTO_ASSIGN_ID ? RetroBlockIds.allocate() : id;
	}

	@ModifyVariable(method = "<init>(IILnet/minecraft/block/material/Material;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static int retroapi$resolveAutoIdTextured(int id) {
		return id == RetroBlockAccess.AUTO_ID || id == BlockExtension.AUTO_ASSIGN_ID ? RetroBlockIds.allocate() : id;
	}
}
