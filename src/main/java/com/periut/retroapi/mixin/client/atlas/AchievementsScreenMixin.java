package com.periut.retroapi.mixin.client.atlas;

import com.periut.retroapi.client.texture.AtlasExpander;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.AchievementsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.Tessellator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(AchievementsScreen.class)
@Environment(EnvType.CLIENT)
public abstract class AchievementsScreenMixin extends Screen {

	@WrapOperation(
		method = "renderIcons",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/AchievementsScreen;drawTexture(IIIIII)V", ordinal = 0)
	)
	private void retroapi$fixTerrainDrawTexture(AchievementsScreen self, int x, int y, int u, int v, int width, int height,
			Operation<Void> original) {
		float scale = 1.0F / AtlasExpander.terrainAtlasSize;
		Tessellator tesselator = Tessellator.INSTANCE;
		tesselator.startQuads();
		tesselator.vertex(x, y + height, this.zOffset, u * scale, (v + height) * scale);
		tesselator.vertex(x + width, y + height, this.zOffset, (u + width) * scale, (v + height) * scale);
		tesselator.vertex(x + width, y, this.zOffset, (u + width) * scale, v * scale);
		tesselator.vertex(x, y, this.zOffset, u * scale, v * scale);
		tesselator.draw();
	}
}

