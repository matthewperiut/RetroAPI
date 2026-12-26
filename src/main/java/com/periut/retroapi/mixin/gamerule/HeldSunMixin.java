package com.periut.retroapi.mixin.gamerule;

import com.periut.retroapi.gamerule.HeldSun;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.WorldProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stores {@link HeldSun} beside the clock in level.dat. Absent while zero, so untouched worlds save as vanilla. */
@Mixin(WorldProperties.class)
public class HeldSunMixin implements HeldSun {
	@Unique private long retroapi$heldSun;

	@Override
	public long retroapi$heldSun() {
		return this.retroapi$heldSun;
	}

	@Override
	public void retroapi$holdSun(long ticks) {
		this.retroapi$heldSun += ticks;
	}

	@Inject(method = "<init>(Lnet/minecraft/nbt/NbtCompound;)V", at = @At("TAIL"))
	private void retroapi$readHeldSun(NbtCompound nbt, CallbackInfo ci) {
		this.retroapi$heldSun = nbt.getLong("retroapi:HeldSun");
	}

	@Inject(method = "<init>(Lnet/minecraft/world/WorldProperties;)V", at = @At("TAIL"))
	private void retroapi$copyHeldSun(WorldProperties properties, CallbackInfo ci) {
		this.retroapi$heldSun = ((HeldSun) properties).retroapi$heldSun();
	}

	@Inject(method = "updateProperties", at = @At("TAIL"))
	private void retroapi$writeHeldSun(NbtCompound nbt, NbtCompound playerNbt, CallbackInfo ci) {
		if (this.retroapi$heldSun != 0) {
			nbt.putLong("retroapi:HeldSun", this.retroapi$heldSun);
		}
	}
}
