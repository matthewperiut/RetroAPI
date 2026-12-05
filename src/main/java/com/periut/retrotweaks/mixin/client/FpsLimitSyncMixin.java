package com.periut.retrotweaks.mixin.client;

import com.periut.retrotweaks.compat.ApiBridge;
import com.periut.retrotweaks.feature.options.ModOptions;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The half of the FPS limit slider that actually paces frames: a numeric cap via
 * {@code Display.sync(fps)}, or VSync via {@code Display.setVSyncEnabled}, once every pass through
 * the main loop. From UniTweaks (mixin.tweaks.fpslimitslider.MinecraftMixin), extended with the
 * VSync stop.
 *
 * <p>{@link com.periut.retrotweaks.mixin.client.render.FpsLimitMixin} only stops vanilla's
 * three-step Performance option from overriding the slider's target; without this half nothing
 * blocks the thread, and the slider does nothing. Injected after {@code run()}'s second
 * {@code logGlError("Post render")} call, the same point UniTweaks hooks.
 *
 * <p><b>VSync and RetroDragon.</b> RetroDragon ships its own {@code org.lwjgl.opengl.Display} shim
 * with the same {@code setVSyncEnabled(boolean)}, so this call reaches whichever class is on the
 * classpath and needs no bridge. Do not call GLFW directly: RetroDragon defaults to an SDL3 backend
 * where GLFW is never initialised. A driver swap interval does not fight RetroDragon's pacing, so
 * VSync is applied whether or not {@link ModOptions#fpsLimitActive()} stands down.
 */
@Environment(EnvType.CLIENT)
@Mixin(Minecraft.class)
public class FpsLimitSyncMixin {

	/**
	 * VSync state last pushed to the driver, so the setter only runs on a change. Null until the
	 * first frame, which therefore always pushes an explicit state.
	 */
	@Unique
	private static Boolean retrotweaks$vsyncApplied = null;

	/** Last cap pushed into RetroDragon (0 = cleared), written only on a change. Null until the first push. */
	@Unique
	private static Integer retrotweaks$limitApplied = null;

	@Inject(method = "run",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;logGlError(Ljava/lang/String;)V", ordinal = 1),
		require = 1)
	private void retrotweaks$sync(CallbackInfo ci) {
		// Gated on the config toggle alone, not ModOptions.fpsLimitActive(): VSync applies with or
		// without RetroDragon (see the class doc).
		if (!ModOptions.fpsLimitEnabled()) return;

		boolean wantVSync = ModOptions.frameLimitMode() == ModOptions.FrameLimitMode.VSYNC;
		if (retrotweaks$vsyncApplied == null || retrotweaks$vsyncApplied != wantVSync) {
			Display.setVSyncEnabled(wantVSync);
			retrotweaks$vsyncApplied = wantVSync;
		}

		// Numeric cap. RetroDragon 0.1.6+ has its own frame limiter, fed through RetroSettings;
		// without it LWJGL 2's Display.sync sleeps per frame. Display.sync only acts while it is
		// called, but RetroDragon's limit is STATE: leaving CAPPED must clear it explicitly (0) or the
		// old cap stays in force.
		boolean capped = ModOptions.frameLimitMode() == ModOptions.FrameLimitMode.CAPPED;

		if (ApiBridge.hasFrameLimit()) {
			int wanted = capped ? ModOptions.frameLimit() : 0;
			if (retrotweaks$limitApplied == null || retrotweaks$limitApplied != wanted) {
				ApiBridge.setFrameLimit(wanted);
				retrotweaks$limitApplied = wanted;
			}
			return;
		}

		// No RetroDragon frame limiter (absent, or older than 0.1.6): vanilla's own sleep.
		if (capped) {
			Display.sync(ModOptions.frameLimit());
		}
	}
}
