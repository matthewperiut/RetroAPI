package com.periut.retroapi.client.particle;

import com.periut.retroapi.particle.RetroParticleContext;
import com.periut.retroapi.particle.RetroParticleOptions;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.particle.Particle;

/** Applies {@link RetroParticleOptions} to a freshly built particle (client side of the options API). */
@Environment(EnvType.CLIENT)
public final class RetroParticleOptionsApplier {

	private RetroParticleOptionsApplier() {}

	/** Applies the options of the current {@link RetroParticleContext} scope, if any. */
	public static void applyCurrent(Particle particle) {
		apply(particle, RetroParticleContext.current());
	}

	public static void apply(Particle particle, RetroParticleOptions options) {
		if (particle == null || options == null || options.isEmpty()) {
			return;
		}
		if (options.hasTint()) {
			particle.red *= options.red();
			particle.green *= options.green();
			particle.blue *= options.blue();
		}
	}
}
