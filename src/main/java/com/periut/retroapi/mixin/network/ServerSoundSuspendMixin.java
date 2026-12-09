package com.periut.retroapi.mixin.network;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retroapi.sound.api.RetroWorldSounds;
import net.minecraft.entity.Entity;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Explosions and note blocks/pistons have their own vanilla packets, and every client plays their sound
 * when it handles that packet. Never relay their server-side sound too, even inside a relay scope
 * (a placed redstone torch firing a piston), or the other players would hear it twice.
 */
@Mixin(ServerWorld.class)
public class ServerSoundSuspendMixin {

	@WrapMethod(method = "createExplosion")
	private Explosion retroapi$noRelayExplosion(Entity source, double x, double y, double z, float power, boolean fire, Operation<Explosion> original) {
		Object prev = RetroWorldSounds.suspendRelay();
		try {
			return original.call(source, x, y, z, power, fire);
		} finally {
			RetroWorldSounds.endRelay(prev);
		}
	}

	@WrapMethod(method = "playNoteBlockActionAt")
	private void retroapi$noRelayBlockAction(int x, int y, int z, int soundType, int pitch, Operation<Void> original) {
		Object prev = RetroWorldSounds.suspendRelay();
		try {
			original.call(x, y, z, soundType, pitch);
		} finally {
			RetroWorldSounds.endRelay(prev);
		}
	}
}
