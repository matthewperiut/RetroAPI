package com.periut.retroapi.mixin.facepart;

import com.periut.retroapi.facepart.RetroFaceParts;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** After a block set: parts of a host broken there are left as a loose part block ({@link RetroFaceParts#dropAll}). */
@Mixin(World.class)
public abstract class WorldFacePartMixin {
	@Inject(method = "setBlockWithoutNotifyingNeighbors(IIII)Z", at = @At("RETURN"))
	private void retroapi$settleParts(int x, int y, int z, int blockId, CallbackInfoReturnable<Boolean> cir) {
		RetroFaceParts.afterSetBlock((World) (Object) this, x, y, z);
	}

	@Inject(method = "setBlockWithoutNotifyingNeighbors(IIIII)Z", at = @At("RETURN"))
	private void retroapi$settlePartsMeta(int x, int y, int z, int blockId, int meta, CallbackInfoReturnable<Boolean> cir) {
		RetroFaceParts.afterSetBlock((World) (Object) this, x, y, z);
	}
}
