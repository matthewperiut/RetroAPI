package com.periut.retroapi.mixin.netsync;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** A class's own save and load methods, without the position and motion vanilla writes around them. */
@Mixin(Entity.class)
public interface EntityNbtInvoker {
	@Invoker("writeNbt")
	void retroapi$writeNbt(NbtCompound nbt);

	@Invoker("readNbt")
	void retroapi$readNbt(NbtCompound nbt);
}
