package com.periut.retrotweaks.mixin.client.render;

import com.periut.retrotweaks.feature.render.ItemTint;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;

import org.lwjgl.opengl.GL11;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tints the dropped item entity and the pickup animation (same method) - one of the three renderers
 * that draw a flat item sprite without asking the block for its colour (see {@link ItemTint}).
 *
 * <p>Separate from {@link ItemRendererMixin}, which carries UniTweaks' dropped-item-size
 * {@code @ModifyConstant} and is skipped wholesale when UniTweaks is installed; the tint must
 * survive that. These injectors (a FIELD-read {@code @ModifyExpressionValue}, a
 * {@code @WrapOperation} on {@code Item.getColorMultiplier}, an {@code @Inject} at RETURN) do not
 * touch the 0.5F constant UniTweaks 0.29.0 consumes.
 *
 * <p>Stood down under StationAPI ({@code STATIONAPI_SUPERSEDED_MIXINS}): arsenic
 * {@code @Overwrite}s this method, so injecting is a hard error there, and items get their tint
 * from {@code StationApiItemColors} instead.
 */
@Mixin(ItemRenderer.class)
public class DroppedItemTintMixin {

	/**
	 * Opens vanilla's own colour branch for a stack that has a tint.
	 *
	 * <p>The flat-sprite half of {@code render} only sets a colour behind
	 * {@code if (this.useCustomDisplayColor)}; otherwise the item inherits whatever colour was
	 * current (white from the world pass, flat grey from {@code PickupParticle}). Widening the flag
	 * keeps vanilla's arithmetic, including the {@code getBrightnessAtEyes} shading.
	 */
	@ModifyExpressionValue(method = "render(Lnet/minecraft/entity/ItemEntity;DDDFF)V",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/item/ItemRenderer;useCustomDisplayColor:Z"))
	private boolean retrotweaks$tintDroppedSprite(boolean vanilla, ItemEntity entity) {
		return vanilla || (entity != null && ItemTint.of(entity.stack) != ItemTint.NONE);
	}

	/** Feeds that branch the block's colour, for the stacks {@code getColorMultiplier} answers white for. */
	@WrapOperation(method = "render(Lnet/minecraft/entity/ItemEntity;DDDFF)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/item/Item;getColorMultiplier(I)I"))
	private int retrotweaks$droppedSpriteColor(Item item, int meta, Operation<Integer> original,
			ItemEntity entity) {
		int color = entity == null ? ItemTint.NONE : ItemTint.of(entity.stack);
		return color == ItemTint.NONE ? original.call(item, meta) : color;
	}

	/**
	 * Resets the colour afterwards. Vanilla never reaches its tinted branch so never had to; without
	 * this the next entity in the pass (or the rest of the pickup particle batch) inherits the tint.
	 */
	@Inject(method = "render(Lnet/minecraft/entity/ItemEntity;DDDFF)V", at = @At("RETURN"))
	private void retrotweaks$untintDroppedSprite(ItemEntity entity, double x, double y, double z,
			float yaw, float tickDelta, CallbackInfo ci) {
		if (entity == null || ItemTint.of(entity.stack) == ItemTint.NONE) return;
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}
}
