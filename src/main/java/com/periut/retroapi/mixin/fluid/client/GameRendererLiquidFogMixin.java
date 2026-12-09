package com.periut.retroapi.mixin.fluid.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.client.render.CameraSubmersion;
import com.periut.retroapi.fluid.RetroLiquidAppearance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fog colour and density with the camera (its eyes in first person, the detached camera in third) in a liquid that declares a {@link RetroLiquidAppearance}. */
@Mixin(GameRenderer.class)
@Environment(EnvType.CLIENT)
public class GameRendererLiquidFogMixin {
	@Shadow private Minecraft client;
	@Shadow private boolean renderFog;
	@Shadow float fogRed;
	@Shadow float fogGreen;
	@Shadow float fogBlue;

	/** After vanilla's water/lava fog colour branch, before view-bob dimming and glClearColor. */
	@Inject(method = "updateSkyAndFogColors", at = @At(value = "FIELD",
		target = "Lnet/minecraft/client/render/GameRenderer;lastViewBob:F", ordinal = 0))
	private void retroapi$liquidFogColor(float tickDelta, CallbackInfo ci) {
		if (this.renderFog) {
			return;
		}
		RetroLiquidAppearance appearance = retroapi$cameraLiquid();
		if (appearance != null) {
			int rgb = appearance.fogColor();
			this.fogRed = ((rgb >> 16) & 0xFF) / 255.0F;
			this.fogGreen = ((rgb >> 8) & 0xFF) / 255.0F;
			this.fogBlue = (rgb & 0xFF) / 255.0F;
		}
	}

	@WrapOperation(method = "applyFog", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glFogf(IF)V", remap = false))
	private void retroapi$liquidFogDensity(int pname, float value, Operation<Void> original) {
		if (pname == GL11.GL_FOG_DENSITY && !this.renderFog) {
			RetroLiquidAppearance appearance = retroapi$cameraLiquid();
			if (appearance != null && appearance.fogDensity() >= 0.0F) {
				value = appearance.fogDensity();
			}
		}
		original.call(pname, value);
	}

	@Unique
	private RetroLiquidAppearance retroapi$cameraLiquid() {
		if (CameraSubmersion.isDetached()) {
			return RetroLiquidAppearance.at(this.client.world, CameraSubmersion.x(), CameraSubmersion.y(), CameraSubmersion.z());
		}
		return RetroLiquidAppearance.atEyes(this.client.camera);
	}
}
