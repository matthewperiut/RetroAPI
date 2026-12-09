package com.periut.retroapi.mixin.register;

import java.util.Map;
import net.minecraft.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Vanilla's block entity id table, so a sidecar can tell an unknown id apart before vanilla drops it. */
@Mixin(BlockEntity.class)
public interface BlockEntityIdsAccessor {

	@Accessor("idToClass")
	static Map<String, Class<? extends BlockEntity>> retroapi$getIdToClass() {
		throw new AssertionError();
	}
}
