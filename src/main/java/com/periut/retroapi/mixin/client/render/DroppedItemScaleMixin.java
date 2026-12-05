package com.periut.retroapi.mixin.client.render;

import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.client.render.DroppedItemScale;
import com.periut.retroapi.register.block.RetroBlockAccess;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * How big a dropped item is drawn: what the block asked for, else what the config asked for, else
 * beta's own number.
 *
 * <p>Two features want this one constant: {@link RetroBlockAccess#droppedItemScale(float)} (a block
 * states its own size instead of beta guessing from {@code isFullCube()}) and the tweaks half's
 * "Dropped Item Size" (the quarter size every later version draws). They MUST stay one injector:
 * two {@code @ModifyConstant}s on the same constant make mixin skip the lower priority one with
 * only a warning. Precedence is explicit: a block's declared size wins, everything else takes the
 * config, and a config that is off leaves beta's 0.5F.
 *
 * <p>Priority 1100 orders this against other mods injecting here (UniTweaks' {@code droppeditemfix}
 * rewrites the same constant). It does nothing against a mod that REPLACES the method, as
 * StationAPI's arsenic renderer does: there this mixin is disabled by {@code RetroAPIMixinPlugin}
 * and {@code ArsenicDroppedItemScaleMixin} carries both rules.
 */
@Mixin(value = ItemRenderer.class, priority = 1100)
@Environment(EnvType.CLIENT)
public class DroppedItemScaleMixin {

	@ModifyConstant(method = "render(Lnet/minecraft/entity/ItemEntity;DDDFF)V",
		constant = @Constant(floatValue = 0.5F, ordinal = 0), require = 0)
	private float retroapi$droppedItemScale(float vanilla, @Local ItemStack stack) {
		return DroppedItemScale.of(stack, vanilla);
	}
}
