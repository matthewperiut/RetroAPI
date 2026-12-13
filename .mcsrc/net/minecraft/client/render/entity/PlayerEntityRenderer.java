package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class PlayerEntityRenderer extends LivingEntityRenderer<PlayerEntity> {
	private BipedEntityModel bipedModel = (BipedEntityModel)this.model;
	private BipedEntityModel armor1 = new BipedEntityModel(1.0F);
	private BipedEntityModel armor2 = new BipedEntityModel(0.5F);
	private static final String[] armorTextureNames = new String[]{"cloth", "chain", "iron", "diamond", "gold"};

	public PlayerEntityRenderer() {
		super(new BipedEntityModel(0.0F), 0.5F);
	}

	protected boolean bindTexture(PlayerEntity playerEntity, int i, float f) {
		ItemStack itemStack = playerEntity.inventory.getArmorStack(3 - i);
		if (itemStack != null) {
			Item item = itemStack.getItem();
			if (item instanceof ArmorItem) {
				ArmorItem armorItem = (ArmorItem)item;
				this.bindTexture("/armor/" + armorTextureNames[armorItem.textureIndex] + "_" + (i == 2 ? 2 : 1) + ".png");
				BipedEntityModel bipedEntityModel = i == 2 ? this.armor2 : this.armor1;
				bipedEntityModel.head.visible = i == 0;
				bipedEntityModel.hat.visible = i == 0;
				bipedEntityModel.body.visible = i == 1 || i == 2;
				bipedEntityModel.rightArm.visible = i == 1;
				bipedEntityModel.leftArm.visible = i == 1;
				bipedEntityModel.rightLeg.visible = i == 2 || i == 3;
				bipedEntityModel.leftLeg.visible = i == 2 || i == 3;
				this.setDecorationModel(bipedEntityModel);
				return true;
			}
		}

		return false;
	}

	public void render(PlayerEntity playerEntity, double d, double e, double f, float g, float h) {
		ItemStack itemStack = playerEntity.inventory.getSelectedItem();
		this.armor1.rightArmPose = this.armor2.rightArmPose = this.bipedModel.rightArmPose = itemStack != null;
		this.armor1.sneaking = this.armor2.sneaking = this.bipedModel.sneaking = playerEntity.isSneaking();
		double d8 = e - playerEntity.standingEyeHeight;
		if (playerEntity.isSneaking() && !(playerEntity instanceof ClientPlayerEntity)) {
			d8 -= 0.125;
		}

		super.render(playerEntity, d, d8, f, g, h);
		this.armor1.sneaking = this.armor2.sneaking = this.bipedModel.sneaking = false;
		this.armor1.rightArmPose = this.armor2.rightArmPose = this.bipedModel.rightArmPose = false;
	}

	protected void renderNameTag(PlayerEntity playerEntity, double d, double e, double f) {
		if (Minecraft.isDisplayGui() && playerEntity != this.dispatcher.cameraEntity) {
			float f5 = 1.6F;
			float g = 0.016666668F * f5;
			float h = playerEntity.getDistance(this.dispatcher.cameraEntity);
			float i8 = playerEntity.isSneaking() ? 32.0F : 64.0F;
			if (h < i8) {
				String string = playerEntity.name;
				if (!playerEntity.isSneaking()) {
					if (playerEntity.isSleeping()) {
						this.renderNameTag(playerEntity, string, d, e - 1.5, f, 64);
					} else {
						this.renderNameTag(playerEntity, string, d, e, f, 64);
					}
				} else {
					TextRenderer textRenderer = this.getTextRenderer();
					GL11.glPushMatrix();
					GL11.glTranslatef((float)d + 0.0F, (float)e + 2.3F, (float)f);
					GL11.glNormal3f(0.0F, 1.0F, 0.0F);
					GL11.glRotatef(-this.dispatcher.yaw, 0.0F, 1.0F, 0.0F);
					GL11.glRotatef(this.dispatcher.pitch, 1.0F, 0.0F, 0.0F);
					GL11.glScalef(-g, -g, g);
					GL11.glDisable(2896);
					GL11.glTranslatef(0.0F, 0.25F / g, 0.0F);
					GL11.glDepthMask(false);
					GL11.glEnable(3042);
					GL11.glBlendFunc(770, 771);
					Tessellator tessellator = Tessellator.INSTANCE;
					GL11.glDisable(3553);
					tessellator.startQuads();
					int i12 = textRenderer.getWidth(string) / 2;
					tessellator.color(0.0F, 0.0F, 0.0F, 0.25F);
					tessellator.vertex(-i12 - 1, -1.0, 0.0);
					tessellator.vertex(-i12 - 1, 8.0, 0.0);
					tessellator.vertex(i12 + 1, 8.0, 0.0);
					tessellator.vertex(i12 + 1, -1.0, 0.0);
					tessellator.draw();
					GL11.glEnable(3553);
					GL11.glDepthMask(true);
					textRenderer.draw(string, -textRenderer.getWidth(string) / 2, 0, 553648127);
					GL11.glEnable(2896);
					GL11.glDisable(3042);
					GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
					GL11.glPopMatrix();
				}
			}
		}
	}

	protected void renderMore(PlayerEntity playerEntity, float f) {
		ItemStack itemStack3 = playerEntity.inventory.getArmorStack(3);
		if (itemStack3 != null && itemStack3.getItem().id < 256) {
			GL11.glPushMatrix();
			this.bipedModel.head.transform(0.0625F);
			if (BlockRenderManager.isSideLit(Block.BLOCKS[itemStack3.itemId].getRenderType())) {
				float f4 = 0.625F;
				GL11.glTranslatef(0.0F, -0.25F, 0.0F);
				GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
				GL11.glScalef(f4, -f4, f4);
			}

			this.dispatcher.heldItemRenderer.renderItem(playerEntity, itemStack3);
			GL11.glPopMatrix();
		}

		if (playerEntity.name.equals("deadmau5") && this.bindDownloadedTexture(playerEntity.skinUrl, null)) {
			for (int i5 = 0; i5 < 2; i5++) {
				float g8 = playerEntity.prevYaw
					+ (playerEntity.yaw - playerEntity.prevYaw) * f
					- (playerEntity.lastBodyYaw + (playerEntity.bodyYaw - playerEntity.lastBodyYaw) * f);
				float k = playerEntity.prevPitch + (playerEntity.pitch - playerEntity.prevPitch) * f;
				GL11.glPushMatrix();
				GL11.glRotatef(g8, 0.0F, 1.0F, 0.0F);
				GL11.glRotatef(k, 1.0F, 0.0F, 0.0F);
				GL11.glTranslatef(0.375F * (i5 * 2 - 1), 0.0F, 0.0F);
				GL11.glTranslatef(0.0F, -0.375F, 0.0F);
				GL11.glRotatef(-k, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(-g8, 0.0F, 1.0F, 0.0F);
				float l = 1.3333334F;
				GL11.glScalef(l, l, l);
				this.bipedModel.renderEars(0.0625F);
				GL11.glPopMatrix();
			}
		}

		if (this.bindDownloadedTexture(playerEntity.playerCapeUrl, null)) {
			GL11.glPushMatrix();
			GL11.glTranslatef(0.0F, 0.0F, 0.125F);
			double d = playerEntity.prevCapeX + (playerEntity.capeX - playerEntity.prevCapeX) * f - (playerEntity.prevX + (playerEntity.x - playerEntity.prevX) * f);
			double e = playerEntity.prevCapeY + (playerEntity.capeY - playerEntity.prevCapeY) * f - (playerEntity.prevY + (playerEntity.y - playerEntity.prevY) * f);
			double f15 = playerEntity.prevCapeZ + (playerEntity.capeZ - playerEntity.prevCapeZ) * f - (playerEntity.prevZ + (playerEntity.z - playerEntity.prevZ) * f);
			float m = playerEntity.lastBodyYaw + (playerEntity.bodyYaw - playerEntity.lastBodyYaw) * f;
			double g17 = MathHelper.sin(m * (float) Math.PI / 180.0F);
			double h18 = -MathHelper.cos(m * (float) Math.PI / 180.0F);
			float n = (float)e * 10.0F;
			if (n < -6.0F) {
				n = -6.0F;
			}

			if (n > 32.0F) {
				n = 32.0F;
			}

			float o = (float)(d * g17 + f15 * h18) * 100.0F;
			float p = (float)(d * h18 - f15 * g17) * 100.0F;
			if (o < 0.0F) {
				o = 0.0F;
			}

			float q = playerEntity.prevStepBobbingAmount + (playerEntity.stepBobbingAmount - playerEntity.prevStepBobbingAmount) * f;
			n += MathHelper.sin((playerEntity.prevHorizontalSpeed + (playerEntity.horizontalSpeed - playerEntity.prevHorizontalSpeed) * f) * 6.0F) * 32.0F * q;
			if (playerEntity.isSneaking()) {
				n += 25.0F;
			}

			GL11.glRotatef(6.0F + o / 2.0F + n, 1.0F, 0.0F, 0.0F);
			GL11.glRotatef(p / 2.0F, 0.0F, 0.0F, 1.0F);
			GL11.glRotatef(-p / 2.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
			this.bipedModel.renderCape(0.0625F);
			GL11.glPopMatrix();
		}

		ItemStack itemStack7 = playerEntity.inventory.getSelectedItem();
		if (itemStack7 != null) {
			GL11.glPushMatrix();
			this.bipedModel.rightArm.transform(0.0625F);
			GL11.glTranslatef(-0.0625F, 0.4375F, 0.0625F);
			if (playerEntity.fishHook != null) {
				itemStack7 = new ItemStack(Item.STICK);
			}

			if (itemStack7.itemId < 256 && BlockRenderManager.isSideLit(Block.BLOCKS[itemStack7.itemId].getRenderType())) {
				float h9 = 0.5F;
				GL11.glTranslatef(0.0F, 0.1875F, -0.3125F);
				h9 *= 0.75F;
				GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
				GL11.glScalef(h9, -h9, h9);
			} else if (Item.ITEMS[itemStack7.itemId].isHandheld()) {
				float i10 = 0.625F;
				if (Item.ITEMS[itemStack7.itemId].isHandheldRod()) {
					GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
					GL11.glTranslatef(0.0F, -0.125F, 0.0F);
				}

				GL11.glTranslatef(0.0F, 0.1875F, 0.0F);
				GL11.glScalef(i10, -i10, i10);
				GL11.glRotatef(-100.0F, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
			} else {
				float j = 0.375F;
				GL11.glTranslatef(0.25F, 0.1875F, -0.1875F);
				GL11.glScalef(j, j, j);
				GL11.glRotatef(60.0F, 0.0F, 0.0F, 1.0F);
				GL11.glRotatef(-90.0F, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(20.0F, 0.0F, 0.0F, 1.0F);
			}

			this.dispatcher.heldItemRenderer.renderItem(playerEntity, itemStack7);
			GL11.glPopMatrix();
		}
	}

	protected void applyScale(PlayerEntity playerEntity, float f) {
		float f3 = 0.9375F;
		GL11.glScalef(f3, f3, f3);
	}

	public void renderHand() {
		this.bipedModel.handSwingProgress = 0.0F;
		this.bipedModel.setAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
		this.bipedModel.rightArm.render(0.0625F);
	}

	protected void applyTranslation(PlayerEntity playerEntity, double d, double e, double f) {
		if (playerEntity.isAlive() && playerEntity.isSleeping()) {
			super.applyTranslation(playerEntity, d + playerEntity.sleepOffsetX, e + playerEntity.sleepOffsetY, f + playerEntity.sleepOffsetZ);
		} else {
			super.applyTranslation(playerEntity, d, e, f);
		}
	}

	protected void applyHandSwingRotation(PlayerEntity playerEntity, float f, float g, float h) {
		if (playerEntity.isAlive() && playerEntity.isSleeping()) {
			GL11.glRotatef(playerEntity.getSleepingRotation(), 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(this.getDeathYaw(playerEntity), 0.0F, 0.0F, 1.0F);
			GL11.glRotatef(270.0F, 0.0F, 1.0F, 0.0F);
		} else {
			super.applyHandSwingRotation(playerEntity, f, g, h);
		}
	}
}
