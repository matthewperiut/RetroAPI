package com.periut.retroapi.particle.test;

import com.periut.retroapi.fluid.RetroLiquidAppearance;
import com.periut.retroapi.particle.RetroParticleContext;
import com.periut.retroapi.particle.RetroParticleOptions;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Offline check of the particle-options plumbing: option values, scope nesting/overlay, close
 * idempotence, thread isolation, and the liquid-appearance defaults. Plain {@code main}; exits
 * non-zero on the first failure.
 */
public final class ParticleOptionsTest {

	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 1e-6F;
	}

	public static void main(String[] args) throws Exception {
		RetroParticleOptions none = RetroParticleOptions.NONE;
		check("NONE is empty", none.isEmpty() && !none.hasTint());

		RetroParticleOptions hex = RetroParticleOptions.tint(0xFF8000);
		check("hex tint red", near(hex.red(), 1.0F));
		check("hex tint green", near(hex.green(), 128 / 255.0F));
		check("hex tint blue", near(hex.blue(), 0.0F));
		check("float tint equals", RetroParticleOptions.tint(0.5F, 0.25F, 0.125F).equals(RetroParticleOptions.tint(0.5F, 0.25F, 0.125F)));
		check("withoutTint is empty", hex.withoutTint().isEmpty());

		check("overlay: inner wins", none.overlay(hex) == hex && RetroParticleOptions.tint(1).overlay(hex) == hex);
		check("overlay: empty inner keeps outer", hex.overlay(none) == hex && hex.overlay(null) == hex);

		check("no scope -> NONE", RetroParticleContext.current() == RetroParticleOptions.NONE && RetroParticleContext.depth() == 0);
		RetroParticleOptions green = RetroParticleOptions.tint(0x00FF00);
		try (RetroParticleContext.Scope outer = RetroParticleContext.push(green)) {
			check("outer active", RetroParticleContext.current().equals(green));
			try (RetroParticleContext.Scope inner = RetroParticleContext.push(hex)) {
				check("inner overrides", RetroParticleContext.current().equals(hex));
				check("depth 2", RetroParticleContext.depth() == 2);
			}
			check("inner closed restores outer", RetroParticleContext.current().equals(green));
			try (RetroParticleContext.Scope empty = RetroParticleContext.push(null)) {
				check("null scope inherits outer", RetroParticleContext.current().equals(green));
			}
			// Other threads never see this thread's scope.
			AtomicReference<RetroParticleOptions> seen = new AtomicReference<>();
			Thread t = new Thread(() -> seen.set(RetroParticleContext.current()));
			t.start();
			t.join();
			check("thread isolation", seen.get() == RetroParticleOptions.NONE);
		}
		check("all closed", RetroParticleContext.depth() == 0 && RetroParticleContext.current().isEmpty());

		// Double close and out-of-order close never corrupt the stack.
		RetroParticleContext.Scope a = RetroParticleContext.push(green);
		RetroParticleContext.Scope b = RetroParticleContext.push(hex);
		a.close();
		check("closing outer closes inner", RetroParticleContext.depth() == 0);
		b.close();
		a.close();
		check("double close harmless", RetroParticleContext.depth() == 0);

		// run() restores even when the action throws.
		try {
			RetroParticleContext.run(green, () -> { throw new IllegalStateException("boom"); });
		} catch (IllegalStateException expected) {
			// fine
		}
		check("run restores after exception", RetroParticleContext.depth() == 0);

		RetroLiquidAppearance oil = RetroLiquidAppearance.of(0x1F1A12, 0.4F, 0.85F);
		check("appearance particle options", oil.particleOptions().equals(RetroParticleOptions.tint(0x1F1A12)));
		check("appearance fog defaults to tint", oil.fogColor() == 0x1F1A12 && oil.overlayTint() == 0x1F1A12);
		check("appearance fog/overlay values", near(oil.fogDensity(), 0.4F) && near(oil.overlayAlpha(), 0.85F));
		RetroLiquidAppearance plain = () -> 0x123456;
		check("vanilla density/alpha kept by default", plain.fogDensity() < 0 && plain.overlayAlpha() < 0);

		System.out.println("ParticleOptionsTest: " + checks + " checks passed");
	}
}
