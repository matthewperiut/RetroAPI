package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public abstract class EntityRenderer<T extends Entity> {
	protected EntityRenderDispatcher dispatcher;
	private EntityModel bipedModel = new BipedEntityModel();
	private BlockRenderManager renderManager = new BlockRenderManager();
	protected float shadowRadius = 0.0F;
	protected float shadowDarkness = 1.0F;

	public abstract void render(T entity, double x, double y, double z, float yaw, float pitch);

	protected void bindTexture(String texturePath) {
		TextureManager textureManager = this.dispatcher.textureManager;
		textureManager.bindTexture(textureManager.getTextureId(texturePath));
	}

	protected boolean bindDownloadedTexture(String url, String backup) {
		TextureManager textureManager = this.dispatcher.textureManager;
		int i = textureManager.downloadTexture(url, backup);
		if (i >= 0) {
			textureManager.bindTexture(i);
			return true;
		} else {
			return false;
		}
	}

	private void renderOnFire(Entity entity, double dx, double dy, double dz, float tickDelta) {
		GL11.glDisable(2896);
		int i6 = Block.FIRE.textureId;
		int j7 = (i6 & 15) << 4;
		int k8 = i6 & 240;
		float f = j7 / 256.0F;
		float g = (j7 + 15.99F) / 256.0F;
		float h = k8 / 256.0F;
		float i12 = (k8 + 15.99F) / 256.0F;
		GL11.glPushMatrix();
		GL11.glTranslatef((float)dx, (float)dy, (float)dz);
		float j13 = entity.width * 1.4F;
		GL11.glScalef(j13, j13, j13);
		this.bindTexture("/terrain.png");
		Tessellator tessellator = Tessellator.INSTANCE;
		float k15 = 0.5F;
		float l16 = 0.0F;
		float m = entity.height / j13;
		float n = (float)(entity.y - entity.boundingBox.minY);
		GL11.glRotatef(-this.dispatcher.yaw, 0.0F, 1.0F, 0.0F);
		GL11.glTranslatef(0.0F, 0.0F, -0.3F + (int)m * 0.02F);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		float o = 0.0F;
		int l20 = 0;
		tessellator.startQuads();

		while (m > 0.0F) {
			if (l20 % 2 == 0) {
				f = j7 / 256.0F;
				g = (j7 + 15.99F) / 256.0F;
				h = k8 / 256.0F;
				i12 = (k8 + 15.99F) / 256.0F;
			} else {
				f = j7 / 256.0F;
				g = (j7 + 15.99F) / 256.0F;
				h = (k8 + 16) / 256.0F;
				i12 = (k8 + 16 + 15.99F) / 256.0F;
			}

			if (l20 / 2 % 2 == 0) {
				float p = g;
				g = f;
				f = p;
			}

			tessellator.vertex(k15 - l16, 0.0F - n, o, g, i12);
			tessellator.vertex(-k15 - l16, 0.0F - n, o, f, i12);
			tessellator.vertex(-k15 - l16, 1.4F - n, o, f, h);
			tessellator.vertex(k15 - l16, 1.4F - n, o, g, h);
			m -= 0.45F;
			n -= 0.45F;
			k15 *= 0.9F;
			o += 0.03F;
			l20++;
		}

		tessellator.draw();
		GL11.glPopMatrix();
		GL11.glEnable(2896);
	}

	private void renderShadow(Entity entity, double dx, double dy, double dz, float yaw, float tickDelta) {
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		TextureManager textureManager = this.dispatcher.textureManager;
		textureManager.bindTexture(textureManager.getTextureId("%clamp%/misc/shadow.png"));
		World world = this.getWorld();
		GL11.glDepthMask(false);
		float f9 = this.shadowRadius;
		double d = entity.lastTickX + (entity.x - entity.lastTickX) * tickDelta;
		double e = entity.lastTickY + (entity.y - entity.lastTickY) * tickDelta + entity.getShadowRadius();
		double f12 = entity.lastTickZ + (entity.z - entity.lastTickZ) * tickDelta;
		int i13 = MathHelper.floor(d - f9);
		int j = MathHelper.floor(d + f9);
		int k = MathHelper.floor(e - f9);
		int l = MathHelper.floor(e);
		int m = MathHelper.floor(f12 - f9);
		int n = MathHelper.floor(f12 + f9);
		double g = dx - d;
		double h = dy - e;
		double i21 = dz - f12;
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();

		for (int o = i13; o <= j; o++) {
			for (int p = k; p <= l; p++) {
				for (int q = m; q <= n; q++) {
					int r = world.getBlockId(o, p - 1, q);
					if (r > 0 && world.getLightLevel(o, p, q) > 3) {
						this.renderShadowOnBlock(Block.BLOCKS[r], dx, dy + entity.getShadowRadius(), dz, o, p, q, yaw, f9, g, h + entity.getShadowRadius(), i21);
					}
				}
			}
		}

		tessellator.draw();
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glDisable(3042);
		GL11.glDepthMask(true);
	}

	private World getWorld() {
		return this.dispatcher.world;
	}

	private void renderShadowOnBlock(
		Block block, double dx, double dy, double dz, int x, int y, int z, float yaw, float shadowSize, double cx, double cy, double cz
	) {
		Tessellator tessellator = Tessellator.INSTANCE;
		if (block.isFullCube()) {
			double d = (yaw - (dy - (y + cy)) / 2.0) * 0.5 * this.getWorld().getLuminance(x, y, z);
			if (!(d < 0.0)) {
				if (d > 1.0) {
					d = 1.0;
				}

				tessellator.color(1.0F, 1.0F, 1.0F, (float)d);
				double e = x + block.minX + cx;
				double f16 = x + block.maxX + cx;
				double g17 = y + block.minY + cy + 0.015625;
				double h18 = z + block.minZ + cz;
				double i19 = z + block.maxZ + cz;
				float f20 = (float)((dx - e) / 2.0 / shadowSize + 0.5);
				float g21 = (float)((dx - f16) / 2.0 / shadowSize + 0.5);
				float h22 = (float)((dz - h18) / 2.0 / shadowSize + 0.5);
				float i23 = (float)((dz - i19) / 2.0 / shadowSize + 0.5);
				tessellator.vertex(e, g17, h18, f20, h22);
				tessellator.vertex(e, g17, i19, f20, i23);
				tessellator.vertex(f16, g17, i19, g21, i23);
				tessellator.vertex(f16, g17, h18, g21, h22);
			}
		}
	}

	public static void renderShape(Box box, double x, double y, double z) {
		GL11.glDisable(3553);
		Tessellator tessellator = Tessellator.INSTANCE;
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		tessellator.startQuads();
		tessellator.setOffset(x, y, z);
		tessellator.normal(0.0F, 0.0F, -1.0F);
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.minZ);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.normal(0.0F, 0.0F, 1.0F);
		tessellator.vertex(box.minX, box.minY, box.maxZ);
		tessellator.vertex(box.maxX, box.minY, box.maxZ);
		tessellator.vertex(box.maxX, box.maxY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.maxZ);
		tessellator.normal(0.0F, -1.0F, 0.0F);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.maxZ);
		tessellator.vertex(box.minX, box.minY, box.maxZ);
		tessellator.normal(0.0F, 1.0F, 0.0F);
		tessellator.vertex(box.minX, box.maxY, box.maxZ);
		tessellator.vertex(box.maxX, box.maxY, box.maxZ);
		tessellator.vertex(box.maxX, box.maxY, box.minZ);
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.normal(-1.0F, 0.0F, 0.0F);
		tessellator.vertex(box.minX, box.minY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.normal(1.0F, 0.0F, 0.0F);
		tessellator.vertex(box.maxX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.maxZ);
		tessellator.vertex(box.maxX, box.minY, box.maxZ);
		tessellator.setOffset(0.0, 0.0, 0.0);
		tessellator.draw();
		GL11.glEnable(3553);
	}

	public static void renderShapeFlat(Box box) {
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.minZ);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.vertex(box.minX, box.minY, box.maxZ);
		tessellator.vertex(box.maxX, box.minY, box.maxZ);
		tessellator.vertex(box.maxX, box.maxY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.maxZ);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.maxZ);
		tessellator.vertex(box.minX, box.minY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.maxZ);
		tessellator.vertex(box.maxX, box.maxY, box.maxZ);
		tessellator.vertex(box.maxX, box.maxY, box.minZ);
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.vertex(box.minX, box.minY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.maxZ);
		tessellator.vertex(box.maxX, box.minY, box.maxZ);
		tessellator.draw();
	}

	public void setDispatcher(EntityRenderDispatcher dispatcher) {
		this.dispatcher = dispatcher;
	}

	public void postRender(T entity, double dx, double dy, double dz, float yaw, float tickDelta) {
		if (this.dispatcher.options.fancyGraphics && this.shadowRadius > 0.0F) {
			double d = this.dispatcher.squaredDistanceTo(entity.x, entity.y, entity.z);
			float f = (float)((1.0 - d / 256.0) * this.shadowDarkness);
			if (f > 0.0F) {
				this.renderShadow(entity, dx, dy, dz, f, tickDelta);
			}
		}

		if (entity.isOnFire()) {
			this.renderOnFire(entity, dx, dy, dz, tickDelta);
		}
	}

	public TextRenderer getTextRenderer() {
		return this.dispatcher.getTextRenderer();
	}
}
