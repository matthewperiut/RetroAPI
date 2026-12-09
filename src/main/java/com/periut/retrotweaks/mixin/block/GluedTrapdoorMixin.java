package com.periut.retrotweaks.mixin.block;

import com.periut.retrotweaks.config.Config;

import net.minecraft.block.Block;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The glued-trapdoor enforcement half: a trapdoor with metadata bit 8 set refuses to toggle, by hand
 * or by redstone. From MiscTweaks. The glue-APPLYING half - consuming the slimeball and setting the
 * bit - is in {@code ItemUseMixin}.
 *
 * <p>Must stay separate from {@link TrapdoorBlockMixin}, which is skipped wholesale when UniTweaks
 * is installed: {@code ItemUseMixin} keeps glueing then, so the enforcement has to keep applying
 * too. These plain {@code @Inject}s do not collide with UniTweaks' trapdoor mixin (placement
 * methods only), so this class is deliberately NOT in {@code UNITWEAKS_SUPERSEDED_MIXINS}.
 */
@Mixin(TrapdoorBlock.class)
public abstract class GluedTrapdoorMixin extends Block {

	protected GluedTrapdoorMixin(int id, Material material) {
		super(id, material);
	}

	/** Metadata bit marking a trapdoor as glued shut. Vanilla uses bits 1-4 only. */
	@Unique
	private static final int RETROTWEAKS_GLUED_BIT = 0x8;

	@Inject(method = "onUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setBlockMeta(IIII)V"), cancellable = true)
	private void retrotweaks$glueOrRefuse(World world, int x, int y, int z, PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
		if (!Config.BLOCKS.glueTrapdoorsWithSlimeballs) return;

		// Holding a slimeball means glueing, not toggling; ItemUseMixin consumes it and sets the bit.
		ItemStack held = player == null || player.inventory == null ? null : player.inventory.getSelectedItem();
		if (held != null && held.itemId == Item.SLIMEBALL.id) {
			cir.setReturnValue(false);
			return;
		}
		if ((world.getBlockMeta(x, y, z) & RETROTWEAKS_GLUED_BIT) != 0) {
			retrotweaks$playRefusalSound(world, player, x, y, z);
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "setOpen", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setBlockMeta(IIII)V"), cancellable = true)
	private void retrotweaks$redstoneCannotMoveGlued(World world, int x, int y, int z, boolean open, CallbackInfo ci) {
		if (!Config.BLOCKS.glueTrapdoorsWithSlimeballs) return;
		if ((world.getBlockMeta(x, y, z) & RETROTWEAKS_GLUED_BIT) == 0) return;
		retrotweaks$playRefusalSound(world, null, x, y, z);
		ci.cancel();
	}

	@Unique
	private void retrotweaks$playRefusalSound(World world, PlayerEntity player, int x, int y, int z) {
		// getSound(), not getBreakSound(): the latter is client-only and threw NoSuchMethodError on a dedicated server.
		if (!Config.SOUNDS.trapdoorRefusalSound) return;
		float pitch = ((world.random.nextFloat() - world.random.nextFloat()) * 0.2F + 1.0F) * 0.8F;
		if (player != null) {
			world.playSound(player, this.soundGroup.getSound(), 1.0F, pitch);
		} else {
			// Redstone runs on the server only: send it, or multiplayer clients never hear it.
			com.periut.retroapi.sound.api.RetroWorldSounds.playToAll(world, x + 0.5F, y + 0.5F, z + 0.5F, this.soundGroup.getSound(), 1.0F, pitch);
		}
	}
}
