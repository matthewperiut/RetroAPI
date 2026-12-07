package com.periut.retroapi.mixin.entity;

import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A falling block saves its block as the byte {@code "Tile"}, so one with id &gt;= 256 caught mid-fall by
 * a save reloads as {@code id & 255} (300 becomes 44, a slab). The full id is written alongside in
 * {@code "retroapi:Tile"} and wins on load; vanilla's byte is left as it was, so the save stays readable
 * without RetroAPI.
 */
@Mixin(FallingBlockEntity.class)
public class FallingBlockIdMixin {
	@Shadow
	public int blockId;

	@Inject(method = "writeNbt", at = @At("TAIL"))
	private void retroapi$writeFullId(NbtCompound nbt, CallbackInfo ci) {
		if (this.blockId > 255) {
			nbt.putInt("retroapi:Tile", this.blockId);
		}
	}

	@Inject(method = "readNbt", at = @At("TAIL"))
	private void retroapi$readFullId(NbtCompound nbt, CallbackInfo ci) {
		if (nbt.contains("retroapi:Tile")) {
			this.blockId = nbt.getInt("retroapi:Tile");
		}
	}
}
