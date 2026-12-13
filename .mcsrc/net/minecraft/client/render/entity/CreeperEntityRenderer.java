package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.model.CreeperEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class CreeperEntityRenderer extends LivingEntityRenderer<CreeperEntity> {
	private EntityModel model = new CreeperEntityModel(2.0F);

	public CreeperEntityRenderer() {
		super(new CreeperEntityModel(), 0.5F);
	}

	protected void applyScale(CreeperEntity creeperEntity, float f) {
		CreeperEntity creeperEntity3 = creeperEntity;
		float f4 = creeperEntity3.getScale(f);
		float g = 1.0F + MathHelper.sin(f4 * 100.0F) * f4 * 0.01F;
		if (f4 < 0.0F) {
			f4 = 0.0F;
		}

		if (f4 > 1.0F) {
			f4 = 1.0F;
		}

		f4 *= f4;
		f4 *= f4;
		float h = (1.0F + f4 * 0.4F) * g;
		float i = (1.0F + f4 * 0.1F) / g;
		GL11.glScalef(h, i, h);
	}

	protected int getOverlayColor(CreeperEntity creeperEntity, float f, float g) {
		CreeperEntity creeperEntity4 = creeperEntity;
		float f5 = creeperEntity4.getScale(g);
		if ((int)(f5 * 10.0F) % 2 == 0) {
			return 0;
		}

		int i = (int)(f5 * 0.2F * 255.0F);
		if (i < 0) {
			i = 0;
		}

		if (i > 255) {
			i = 255;
		}

		int j = 255;
		int k = 255;
		int l = 255;
		return i << 24 | j << 16 | k << 8 | l;
	}

	protected boolean bindTexture(CreeperEntity creeperEntity, int i, float f) {
		if (creeperEntity.isCharged()) {
			if (i == 1) {
				float f4 = creeperEntity.age + f;
				this.bindTexture("/armor/power.png");
				GL11.glMatrixMode(5890);
				GL11.glLoadIdentity();
				float g = f4 * 0.01F;
				float h = f4 * 0.01F;
				GL11.glTranslatef(g, h, 0.0F);
				this.setDecorationModel(this.model);
				GL11.glMatrixMode(5888);
				GL11.glEnable(3042);
				float i7 = 0.5F;
				GL11.glColor4f(i7, i7, i7, 1.0F);
				GL11.glDisable(2896);
				GL11.glBlendFunc(1, 1);
				return true;
			}

			if (i == 2) {
				GL11.glMatrixMode(5890);
				GL11.glLoadIdentity();
				GL11.glMatrixMode(5888);
				GL11.glEnable(2896);
				GL11.glDisable(3042);
			}
		}

		return false;
	}

	protected boolean bindDecorationTexture(CreeperEntity creeperEntity, int i, float f) {
		return false;
	}
}
