package com.periut.retroapi.mixin.client.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.register.block.RetroDisguises;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.MultiplayerInteractionManager;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.periut.retroapi.mixin.client.InteractionManagerAccessor;
import net.minecraft.client.Minecraft;

/**
 * The tapping sound while a block is being mined (played every four ticks, separately from the
 * final break sound, and the one heard most), taken from the disguise. See
 * {@link com.periut.retroapi.register.block.RetroBlockDisguise}.
 *
 * <p>The multiplayer half of the same hook: the two interaction managers share no supertype that
 * carries this method.
 */
@Mixin(MultiplayerInteractionManager.class)
@Environment(EnvType.CLIENT)
public class DisguisedMiningSoundMpMixin {

	@WrapOperation(method = "processBlockBreakingAction",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/sound/SoundManager;playSound(Ljava/lang/String;FFFFF)V"),
		require = 1)
	private void retroapi$disguisedMiningSound(SoundManager sounds, String sound, float sx, float sy, float sz,
			float volume, float pitch, Operation<Void> original, int x, int y, int z, int side) {
		// The world comes through the accessor, not from a break record: that record is written by
		// a different mixin on a different class and must not be relied on to have run first.
		Minecraft minecraft =
			((InteractionManagerAccessor) this).retroapi$minecraft();
		Block worn = minecraft == null || minecraft.world == null
			? null
			: RetroDisguises.at(minecraft.world, x, y, z);
		if (worn == null) {
			original.call(sounds, sound, sx, sy, sz, volume, pitch);
			return;
		}
		// Vanilla's own arithmetic for this sound, on the group it should have come from.
		original.call(sounds, worn.soundGroup.getSound(), sx, sy, sz,
			(worn.soundGroup.getVolume() + 1.0F) / 8.0F, worn.soundGroup.getPitch() * 0.5F);
	}
}
