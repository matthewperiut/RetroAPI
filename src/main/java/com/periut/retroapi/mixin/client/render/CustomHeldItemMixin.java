package com.periut.retroapi.mixin.client.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retroapi.client.render.RetroItemRenderer;
import com.periut.retroapi.client.render.RetroItemRenderers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * {@link RetroItemRenderer} for an item held in hand. {@code renderItem} is shared by the
 * first-person pass ({@code render(F)}) and every entity renderer that draws a held item, so the
 * first-person pass is marked while it runs to tell the two apart.
 *
 * <p>First person: the caller's transform is the same for blocks and items, so the model is drawn
 * where a held block would be. Third person: the caller has already chosen its flat-item hand
 * transform (beta decides on {@code id < 256}), so the model is drawn in the flat sprite's frame,
 * centred on the sprite.
 */
@Mixin(HeldItemRenderer.class)
@Environment(EnvType.CLIENT)
public class CustomHeldItemMixin {

	@Shadow
	private Minecraft minecraft;

	@Shadow
	private BlockRenderManager blockRenderManager;

	@Unique
	private static boolean retroapi$firstPerson;

	@WrapMethod(method = "render(F)V")
	private void retroapi$markFirstPerson(float tickDelta, Operation<Void> original) {
		boolean outer = retroapi$firstPerson;
		retroapi$firstPerson = true;
		try {
			original.call(tickDelta);
		} finally {
			retroapi$firstPerson = outer;
		}
	}

	@WrapMethod(method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V")
	private void retroapi$customHeld(LivingEntity entity, ItemStack stack, Operation<Void> original) {
		RetroItemRenderer.Context context = retroapi$firstPerson
			? RetroItemRenderer.Context.FIRST_PERSON : RetroItemRenderer.Context.THIRD_PERSON;
		RetroItemRenderer renderer = RetroItemRenderers.get(stack, context);
		if (renderer == null) {
			original.call(entity, stack);
			return;
		}
		GL11.glPushMatrix();
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.minecraft.textureManager.getTextureId("/terrain.png"));
		int tint = stack.getItem().getColorMultiplier(stack.getDamage());
		float light = entity.getBrightnessAtEyes(1.0F);
		GL11.glColor4f(((tint >> 16) & 0xFF) / 255.0F * light, ((tint >> 8) & 0xFF) / 255.0F * light,
			(tint & 0xFF) / 255.0F * light, 1.0F);
		boolean thirdPerson = context == RetroItemRenderer.Context.THIRD_PERSON;
		if (thirdPerson) {
			// renderItem's own flat-sprite transform, then to the middle of the 1x1 sprite.
			GL11.glEnable(0x803A /* GL_RESCALE_NORMAL */);
			GL11.glTranslatef(0.0F, -0.3F, 0.0F);
			GL11.glScalef(1.5F, 1.5F, 1.5F);
			GL11.glRotatef(50.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(335.0F, 0.0F, 0.0F, 1.0F);
			GL11.glTranslatef(-0.9375F, -0.0625F, 0.0F);
			GL11.glTranslatef(0.5F, 0.5F, -0.03125F);
		}
		try {
			renderer.render(context, stack, this.blockRenderManager);
		} finally {
			if (thirdPerson) {
				GL11.glDisable(0x803A /* GL_RESCALE_NORMAL */);
			}
			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			GL11.glPopMatrix();
		}
	}
}
