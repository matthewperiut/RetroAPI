package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.MinecartEntityModel;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class MinecartEntityRenderer extends EntityRenderer<MinecartEntity> {
	protected EntityModel model;

	public MinecartEntityRenderer() {
		this.shadowRadius = 0.5F;
		this.model = new MinecartEntityModel();
	}

	public void render(MinecartEntity minecartEntity, double d, double e, double f, float g, float h) {
		GL11.glPushMatrix();
		double d7 = minecartEntity.lastTickX + (minecartEntity.x - minecartEntity.lastTickX) * h;
		double e8 = minecartEntity.lastTickY + (minecartEntity.y - minecartEntity.lastTickY) * h;
		double f9 = minecartEntity.lastTickZ + (minecartEntity.z - minecartEntity.lastTickZ) * h;
		double g10 = 0.3F;
		Vec3d vec3d11 = minecartEntity.snapPositionToRail(d7, e8, f9);
		float f12 = minecartEntity.prevPitch + (minecartEntity.pitch - minecartEntity.prevPitch) * h;
		if (vec3d11 != null) {
			Vec3d vec3d13 = minecartEntity.snapPositionToRailWithOffset(d7, e8, f9, g10);
			Vec3d vec3d15 = minecartEntity.snapPositionToRailWithOffset(d7, e8, f9, -g10);
			if (vec3d13 == null) {
				vec3d13 = vec3d11;
			}

			if (vec3d15 == null) {
				vec3d15 = vec3d11;
			}

			d += vec3d11.x - d7;
			e += (vec3d13.y + vec3d15.y) / 2.0 - e8;
			f += vec3d11.z - f9;
			Vec3d vec3d17 = vec3d15.add(-vec3d13.x, -vec3d13.y, -vec3d13.z);
			if (vec3d17.length() != 0.0) {
				vec3d17 = vec3d17.normalize();
				g = (float)(Math.atan2(vec3d17.z, vec3d17.x) * 180.0 / Math.PI);
				f12 = (float)(Math.atan(vec3d17.y) * 73.0);
			}
		}

		GL11.glTranslatef((float)d, (float)e, (float)f);
		GL11.glRotatef(180.0F - g, 0.0F, 1.0F, 0.0F);
		GL11.glRotatef(-f12, 0.0F, 0.0F, 1.0F);
		float g14 = minecartEntity.damageWobbleTicks - h;
		float h16 = minecartEntity.damageWobbleStrength - h;
		if (h16 < 0.0F) {
			h16 = 0.0F;
		}

		if (g14 > 0.0F) {
			GL11.glRotatef(MathHelper.sin(g14) * g14 * h16 / 10.0F * minecartEntity.damageWobbleSide, 1.0F, 0.0F, 0.0F);
		}

		if (minecartEntity.type != 0) {
			this.bindTexture("/terrain.png");
			float i = 0.75F;
			GL11.glScalef(i, i, i);
			GL11.glTranslatef(0.0F, 0.3125F, 0.0F);
			GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
			if (minecartEntity.type == 1) {
				new BlockRenderManager().render(Block.CHEST, 0, minecartEntity.getBrightnessAtEyes(h));
			} else if (minecartEntity.type == 2) {
				new BlockRenderManager().render(Block.FURNACE, 0, minecartEntity.getBrightnessAtEyes(h));
			}

			GL11.glRotatef(-90.0F, 0.0F, 1.0F, 0.0F);
			GL11.glTranslatef(0.0F, -0.3125F, 0.0F);
			GL11.glScalef(1.0F / i, 1.0F / i, 1.0F / i);
		}

		this.bindTexture("/item/cart.png");
		GL11.glScalef(-1.0F, -1.0F, 1.0F);
		this.model.render(0.0F, 0.0F, -0.1F, 0.0F, 0.0F, 0.0625F);
		GL11.glPopMatrix();
	}
}
