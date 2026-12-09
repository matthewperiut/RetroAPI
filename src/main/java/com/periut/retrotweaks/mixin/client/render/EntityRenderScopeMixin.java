package com.periut.retrotweaks.mixin.client.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.util.EntityRenderScope;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Marks world-entity rendering for {@link EntityRenderScope}. */
@Environment(EnvType.CLIENT)
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderScopeMixin {
	@WrapMethod(method = "render(Lnet/minecraft/entity/Entity;F)V")
	private void retrotweaks$entityRenderScope(Entity entity, float tickDelta, Operation<Void> original) {
		EntityRenderScope.depth++;
		try {
			original.call(entity, tickDelta);
		} finally {
			EntityRenderScope.depth--;
		}
	}
}
