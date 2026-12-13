package com.periut.retronetwork.light.mixin.client;

import com.periut.retronetwork.light.client.LightPlaceholder;

import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** The flag of {@link LightPlaceholder}. */
@Mixin(Chunk.class)
public class ChunkPlaceholderMixin implements LightPlaceholder {

	@Unique private boolean retronetwork$placeholder;

	@Override
	public boolean retronetwork$isPlaceholder() {
		return this.retronetwork$placeholder;
	}

	@Override
	public void retronetwork$setPlaceholder(boolean placeholder) {
		this.retronetwork$placeholder = placeholder;
	}
}
