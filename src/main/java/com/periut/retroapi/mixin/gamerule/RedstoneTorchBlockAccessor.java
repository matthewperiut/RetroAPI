package com.periut.retroapi.mixin.gamerule;

import net.minecraft.block.RedstoneTorchBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** The torch burnout memory, cleared when the clock goes back. */
@Mixin(RedstoneTorchBlock.class)
public interface RedstoneTorchBlockAccessor {
	@Accessor("burnoutEntries")
	static List<?> retroapi$getBurnoutEntries() {
		throw new AssertionError();
	}
}
