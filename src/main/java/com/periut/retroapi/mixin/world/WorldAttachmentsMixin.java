package com.periut.retroapi.mixin.world;

import com.periut.retroapi.world.WorldAttachments;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashMap;
import java.util.Map;

/** Storage for {@link com.periut.retroapi.world.RetroWorlds#attached}: a map that lives and dies with its World. */
@Mixin(World.class)
public class WorldAttachmentsMixin implements WorldAttachments {

	@Unique private Map<Object, Object> retroapi$attached;

	@Override
	public Map<Object, Object> retroapi$attached() {
		if (this.retroapi$attached == null) {
			this.retroapi$attached = new HashMap<>();
		}
		return this.retroapi$attached;
	}
}
