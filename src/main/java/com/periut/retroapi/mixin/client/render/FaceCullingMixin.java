package com.periut.retroapi.mixin.client.render;

import com.periut.retroapi.register.block.RetroFaceCulling;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link RetroFaceCulling}: a neighbour that says it hides this face wins over beta's opaque-cube test. */
@Mixin(Block.class)
@Environment(EnvType.CLIENT)
public class FaceCullingMixin {
	private static final int[] DX = {0, 0, 0, 0, -1, 1}, DY = {-1, 1, 0, 0, 0, 0}, DZ = {0, 0, -1, 1, 0, 0};

	@Inject(method = "isSideVisible", at = @At("HEAD"), cancellable = true)
	private void retroapi$neighbourCulls(BlockView view, int x, int y, int z, int side, CallbackInfoReturnable<Boolean> cir) {
		if (side < 0 || side > 5 || y < 0 || y > 127) return;
		int id = view.getBlockId(x, y, z);
		if (id <= 0 || id >= Block.BLOCKS.length || !(Block.BLOCKS[id] instanceof RetroFaceCulling culling)) return;
		// x, y, z is the neighbour; the face being asked about is this block's side, which touches its side ^ 1.
		if (culling.hidesFace(view, x, y, z, side ^ 1, x - DX[side], y - DY[side], z - DZ[side])) {
			cir.setReturnValue(false);
		}
	}
}
