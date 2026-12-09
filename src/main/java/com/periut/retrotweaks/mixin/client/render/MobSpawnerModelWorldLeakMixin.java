package com.periut.retrotweaks.mixin.client.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.block.entity.MobSpawnerBlockEntityRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla memory leak. The spawner renderer keeps one display entity per mob type for good, and each
 * still points at the world it was last drawn in. A skeleton spawner seen once in an old world keeps
 * that whole world, every chunk of it, until the game closes. The renderer sets the entity's world
 * again before every draw, so it can simply be let go of afterwards.
 */
@Mixin(MobSpawnerBlockEntityRenderer.class)
public class MobSpawnerModelWorldLeakMixin {

	@WrapOperation(method = "render(Lnet/minecraft/block/entity/MobSpawnerBlockEntity;DDDF)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;render(Lnet/minecraft/entity/Entity;DDDFF)V"))
	private void retrotweaks$releaseWorld(EntityRenderDispatcher dispatcher, Entity entity, double x, double y, double z, float yaw, float tickDelta, Operation<Void> original) {
		try {
			original.call(dispatcher, entity, x, y, z, yaw, tickDelta);
		} finally {
			entity.setWorld(null);
		}
	}
}
