package com.periut.retroapi.mixin.client.render;

import com.periut.retroapi.mixin.client.InteractionManagerAccessor;
import com.periut.retroapi.register.block.RetroDisguises;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MultiplayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * How fast a disguised block gives way: the worn block's speed, not the frame's. See
 * {@link com.periut.retroapi.register.block.RetroBlockDisguise}.
 *
 * <p>{@code getHardness(PlayerEntity)} returns the fraction broken this tick, folding together the
 * block's hardness and how well the held tool bites it, so asking the worn block gets both at once.
 *
 * <p>Its own class, separate from the sound hook in the same method, because StationAPI replaces
 * this call and not that one. It is disabled under StationAPI by {@code RetroAPIMixinPlugin} rather
 * than made optional, so it can never silently stop applying.
 */
@Mixin(MultiplayerInteractionManager.class)
@Environment(EnvType.CLIENT)
public class DisguisedHardnessMpMixin {

	@WrapOperation(method = "processBlockBreakingAction",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getHardness(Lnet/minecraft/entity/player/PlayerEntity;)F"))
	private float retroapi$disguisedHardness(Block block, PlayerEntity player, Operation<Float> original,
			int x, int y, int z, int side) {
		Minecraft minecraft = ((InteractionManagerAccessor) this).retroapi$minecraft();
		Block worn = minecraft == null || minecraft.world == null
			? null
			: RetroDisguises.at(minecraft.world, x, y, z);
		return worn == null
			? com.periut.retroapi.register.block.RetroPositionalHardness.breakingDelta(block, player, minecraft == null ? null : minecraft.world, x, y, z)
			: RetroDisguises.breakingDelta(player, block, worn);
	}
}
