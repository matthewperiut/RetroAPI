package com.periut.retroapi.mixin.redstone;

import com.periut.retroapi.redstone.RedstoneConnect;
import com.periut.retroapi.redstone.RedstoneConnectable;
import net.minecraft.block.RedstoneWireBlock;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets blocks registered with {@link RedstoneConnect} decide whether dust connects to them. Covers both
 * dust power routing and dust rendering, which share this static check. Cancels only for registered ids.
 */
@Mixin(RedstoneWireBlock.class)
public class RedstoneWireConnectMixin {
	@Inject(method = "shouldConnectTo", at = @At("HEAD"), cancellable = true)
	private static void retroapi$registeredConnect(BlockView view, int x, int y, int z, int side, CallbackInfoReturnable<Boolean> cir) {
		RedstoneConnectable connectable = RedstoneConnect.get(view.getBlockId(x, y, z));
		if (connectable != null) {
			cir.setReturnValue(connectable.canConnectRedstone(view, x, y, z, side));
		}
	}
}
