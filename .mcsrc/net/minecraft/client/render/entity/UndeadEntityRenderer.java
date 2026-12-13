package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class UndeadEntityRenderer<T extends LivingEntity> extends LivingEntityRenderer<T> {
	protected BipedEntityModel entityModel;

	public UndeadEntityRenderer(BipedEntityModel model, float shadowSize) {
		super(model, shadowSize);
		this.entityModel = model;
	}

	@Override
	protected void renderMore(LivingEntity entity, float tickDelta) {
		ItemStack itemStack = entity.getHeldItem();
		if (itemStack != null) {
			GL11.glPushMatrix();
			this.entityModel.rightArm.transform(0.0625F);
			GL11.glTranslatef(-0.0625F, 0.4375F, 0.0625F);
			if (itemStack.itemId < 256 && BlockRenderManager.isSideLit(Block.BLOCKS[itemStack.itemId].getRenderType())) {
				float f = 0.5F;
				GL11.glTranslatef(0.0F, 0.1875F, -0.3125F);
				f *= 0.75F;
				GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
				GL11.glScalef(f, -f, f);
			} else if (Item.ITEMS[itemStack.itemId].isHandheld()) {
				float g = 0.625F;
				GL11.glTranslatef(0.0F, 0.1875F, 0.0F);
				GL11.glScalef(g, -g, g);
				GL11.glRotatef(-100.0F, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
			} else {
				float h = 0.375F;
				GL11.glTranslatef(0.25F, 0.1875F, -0.1875F);
				GL11.glScalef(h, h, h);
				GL11.glRotatef(60.0F, 0.0F, 0.0F, 1.0F);
				GL11.glRotatef(-90.0F, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(20.0F, 0.0F, 0.0F, 1.0F);
			}

			this.dispatcher.heldItemRenderer.renderItem(entity, itemStack);
			GL11.glPopMatrix();
		}
	}
}
