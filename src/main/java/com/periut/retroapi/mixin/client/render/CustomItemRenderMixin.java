package com.periut.retroapi.mixin.client.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retroapi.client.render.DroppedItemScale;
import com.periut.retroapi.client.render.RetroItemRenderer;
import com.periut.retroapi.client.render.RetroItemRenderers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Random;

/**
 * {@link RetroItemRenderer} in the two ItemRenderer sites: the GUI icon and the dropped item.
 * For a stack with a renderer the whole vanilla method is skipped and RetroAPI sets up the same
 * frame beta uses for a 3D block item, then hands over. Every other stack runs the original
 * untouched, so the other wrappers and injectors on these methods (layered items, the atlas
 * fixes, osl-items' block checks) still see vanilla behaviour.
 */
@Mixin(ItemRenderer.class)
@Environment(EnvType.CLIENT)
public class CustomItemRenderMixin {

	@Shadow
	private BlockRenderManager blockRenderer;

	@Shadow
	public boolean useCustomDisplayColor;

	@Unique
	private final Random retroapi$customRandom = new Random();

	@WrapMethod(method = "renderGuiItem(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/client/texture/TextureManager;Lnet/minecraft/item/ItemStack;II)V")
	private void retroapi$customGui(TextRenderer font, TextureManager textures, ItemStack stack,
			int x, int y, Operation<Void> original) {
		RetroItemRenderer renderer = RetroItemRenderers.get(stack, RetroItemRenderer.Context.GUI);
		if (renderer == null) {
			original.call(font, textures, stack, x, y);
			return;
		}
		// Item renderers (Forge habit) reach for EntityRenderDispatcher.INSTANCE.textureManager, which stays null
		// until the first world render: a modded item on the title screen/hotbar before that crashed (RedPower wires).
		if (EntityRenderDispatcher.INSTANCE.textureManager == null) {
			EntityRenderDispatcher.INSTANCE.textureManager = textures;
		}
		// The block branch of renderGuiItem(..., int item, ...), transform for transform.
		textures.bindTexture(textures.getTextureId("/terrain.png"));
		GL11.glPushMatrix();
		GL11.glTranslatef(x - 2, y + 3, -3.0F);
		GL11.glScalef(10.0F, 10.0F, 10.0F);
		GL11.glTranslatef(1.0F, 0.5F, 1.0F);
		GL11.glScalef(1.0F, 1.0F, -1.0F);
		GL11.glRotatef(210.0F, 1.0F, 0.0F, 0.0F);
		GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
		if (this.useCustomDisplayColor) {
			retroapi$color(stack, 1.0F);
		}
		GL11.glRotatef(-90.0F, 0.0F, 1.0F, 0.0F);
		try {
			renderer.render(RetroItemRenderer.Context.GUI, stack, this.blockRenderer);
		} finally {
			GL11.glPopMatrix();
			GL11.glEnable(GL11.GL_CULL_FACE);
		}
	}

	@WrapMethod(method = "render(Lnet/minecraft/entity/ItemEntity;DDDFF)V")
	private void retroapi$customDropped(ItemEntity entity, double x, double y, double z,
			float yaw, float tickDelta, Operation<Void> original) {
		ItemStack stack = entity.stack;
		RetroItemRenderer renderer = RetroItemRenderers.get(stack, RetroItemRenderer.Context.ENTITY);
		if (renderer == null) {
			original.call(entity, x, y, z, yaw, tickDelta);
			return;
		}
		// The block branch of render(ItemEntity, ...): bob, spin, a few copies for a stack.
		Random random = this.retroapi$customRandom;
		random.setSeed(187L);
		float bob = MathHelper.sin((entity.itemAge + tickDelta) / 10.0F + entity.initialRotationAngle) * 0.1F + 0.1F;
		float spin = ((entity.itemAge + tickDelta) / 20.0F + entity.initialRotationAngle) * (180.0F / (float) Math.PI);
		int copies = stack.count > 20 ? 4 : stack.count > 5 ? 3 : stack.count > 1 ? 2 : 1;
		// A model is not a full cube, so beta's non-cube size; a declared/configured size still wins.
		float scale = DroppedItemScale.of(stack, 0.5F);

		TextureManager textures = EntityRenderDispatcher.INSTANCE.textureManager;
		textures.bindTexture(textures.getTextureId("/terrain.png"));
		GL11.glPushMatrix();
		GL11.glTranslatef((float) x, (float) y + bob, (float) z);
		GL11.glEnable(0x803A /* GL_RESCALE_NORMAL */);
		GL11.glRotatef(spin, 0.0F, 1.0F, 0.0F);
		GL11.glScalef(scale, scale, scale);
		try {
			for (int i = 0; i < copies; i++) {
				GL11.glPushMatrix();
				if (i > 0) {
					float ox = (random.nextFloat() * 2.0F - 1.0F) * 0.2F / scale;
					float oy = (random.nextFloat() * 2.0F - 1.0F) * 0.2F / scale;
					float oz = (random.nextFloat() * 2.0F - 1.0F) * 0.2F / scale;
					GL11.glTranslatef(ox, oy, oz);
				}
				retroapi$color(stack, this.useCustomDisplayColor ? entity.getBrightnessAtEyes(tickDelta) : 1.0F);
				try {
					renderer.render(RetroItemRenderer.Context.ENTITY, stack, this.blockRenderer);
				} finally {
					GL11.glPopMatrix();
				}
			}
		} finally {
			GL11.glDisable(0x803A /* GL_RESCALE_NORMAL */);
			GL11.glPopMatrix();
		}
	}

	@Unique
	private static void retroapi$color(ItemStack stack, float brightness) {
		int tint = stack.getItem().getColorMultiplier(stack.getDamage());
		GL11.glColor4f(((tint >> 16) & 0xFF) / 255.0F * brightness, ((tint >> 8) & 0xFF) / 255.0F * brightness,
			(tint & 0xFF) / 255.0F * brightness, 1.0F);
	}
}
