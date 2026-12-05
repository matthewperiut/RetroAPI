package com.periut.retroapi.mixin.client.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.register.block.RetroDisguises;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

/**
 * Makes a disguised block break with the sound of what it was wearing. See
 * {@link com.periut.retroapi.register.block.RetroBlockDisguise}.
 *
 * <p>The break sound is world event 2001. In singleplayer it fires immediately before
 * {@code setBlock(x, y, z, 0)}, so the block and its disguise still stand; from a server it is a
 * packet that may land after the block is gone. So the position is asked first and the record of
 * what left is only the fallback.
 *
 * <p>This hook is itself a fallback: {@link com.periut.retroapi.mixin.client.WorldRendererMixin}
 * replaces all of case 2001 at the head of the same method (to widen vanilla's eight bit block id)
 * and cancels, handling the disguise there; the call wrapped here is only reached when that
 * optional injection does not apply. The target method is {@code worldEvent}
 * ({@code processWorldEvent} does not exist).
 */
@Mixin(WorldRenderer.class)
@Environment(EnvType.CLIENT)
public class DisguisedBreakSoundMixin {

	@org.spongepowered.asm.mixin.Shadow private World world;

	@WrapOperation(method = "worldEvent",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/sound/SoundManager;playSound(Ljava/lang/String;FFFFF)V"),
		require = 1)
	private void retroapi$disguisedBreakSound(SoundManager sounds, String sound, float x, float y, float z,
			float volume, float pitch, Operation<Void> original,
			PlayerEntity player, int event, int px, int py, int pz, int data) {
		Block worn = RetroDisguises.liveOrRemembered(this.world, px, py, pz);
		if (worn == null) {
			original.call(sounds, sound, x, y, z, volume, pitch);
			return;
		}
		// The same arithmetic vanilla applies to a break sound, on the group it should have used.
		original.call(sounds, worn.soundGroup.getBreakSound(), x, y, z,
			(worn.soundGroup.getVolume() + 1.0F) / 2.0F, worn.soundGroup.getPitch() * 0.8F);
	}
}
