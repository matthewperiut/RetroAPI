package com.periut.retroapi.mixin.client;

import com.periut.retroapi.tag.RetroBreakTarget;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MultiplayerInteractionManager;
import net.minecraft.client.SingleplayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Records the block being broken on the classes that actually break blocks.
 *
 * <p>{@code BreakTargetClientMixin} marks the target on {@code InteractionManager}, but both subclasses
 * override {@code processBlockBreakingAction} without calling {@code super}, so the hook there never
 * runs while the button is held. Without this one, {@link
 * com.periut.retroapi.tag.RetroToolTier.Positional} and the per-position tool of a disguised block
 * silently fall back to the block-wide answer.
 */
@Environment(EnvType.CLIENT)
@Mixin({SingleplayerInteractionManager.class, MultiplayerInteractionManager.class})
public class BreakTargetSubclassMixin {

	@Inject(method = "processBlockBreakingAction", at = @At("HEAD"), require = 1)
	private void retroapi$markProgress(int x, int y, int z, int side, CallbackInfo ci) {
		Minecraft minecraft = ((InteractionManagerAccessor) this).retroapi$minecraft();
		if (minecraft != null && minecraft.player != null && minecraft.world != null) {
			RetroBreakTarget.set(minecraft.player, minecraft.world, x, y, z);
		}
	}
}
