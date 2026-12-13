package com.periut.retroapi.mixin.redstone;

import com.periut.retroapi.redstone.RetroRedstone;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A neighbour notification marks the notifying position's chunk changed for {@link RetroRedstone}: block entities
 * whose redstone output is a field announce a change this way, without writing a block.
 */
@Mixin(World.class)
public class WorldNotifyStampMixin {
	@Inject(method = "notifyNeighbors", at = @At("HEAD"))
	private void retroapi$stampNotify(int x, int y, int z, int blockId, CallbackInfo ci) {
		RetroRedstone.markChanged((World) (Object) this, x, z);
	}
}
