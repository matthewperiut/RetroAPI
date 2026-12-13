package com.periut.retrotweaks.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import net.minecraft.block.FlowingLiquidBlock;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Every liquid block ticks randomly, and a random tick on a flowing liquid that has nowhere to go turns it
 * into the still liquid with the same level ({@code FlowingLiquidBlock.convertToSource}). The cave carver
 * fills every cave below y 10 with flowing lava, so for about a minute after a chunk is first loaded near a
 * player those blocks turn still one by one, and the server sent each one to the players around as a block
 * change (packet 53): over a thousand a second next to freshly generated land, fading over about 80 s.
 * Vanilla does the same. The client draws both blocks alike and does not tick liquids, and vanilla already
 * makes the opposite change (still to flowing, {@code StillLiquidBlock.convertToFlowing}) without telling
 * anyone; this makes this one silent too. The world itself changes exactly as before, and the next real
 * change at the position, or the chunk being sent again, carries the still id.
 */
@Mixin(FlowingLiquidBlock.class)
public abstract class QuietLiquidSettlingMixin {

	@WrapOperation(method = "convertToSource", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;blockUpdateEvent(III)V"))
	private void retrotweaks$quietSettling(World world, int x, int y, int z, Operation<Void> original) {
		if (!world.isRemote && Boolean.TRUE.equals(Config.SYSTEM.quietLiquidSettling)) return;
		original.call(world, x, y, z);
	}
}
