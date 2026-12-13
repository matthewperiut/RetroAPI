package net.minecraft.client.render.entity.model;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class GhastEntityModel extends EntityModel {
	ModelPart root;
	ModelPart[] tentacles = new ModelPart[9];

	public GhastEntityModel() {
		int i = -16;
		this.root = new ModelPart(0, 0);
		this.root.addCuboid(-8.0F, -8.0F, -8.0F, 16, 16, 16);
		this.root.pivotY += 24 + i;
		Random random = new Random(1660L);

		for (int j = 0; j < this.tentacles.length; j++) {
			this.tentacles[j] = new ModelPart(0, 0);
			float f = ((j % 3 - j / 3 % 2 * 0.5F + 0.25F) / 2.0F * 2.0F - 1.0F) * 5.0F;
			float g = (j / 3 / 2.0F * 2.0F - 1.0F) * 5.0F;
			int k = random.nextInt(7) + 8;
			this.tentacles[j].addCuboid(-1.0F, 0.0F, -1.0F, 2, k, 2);
			this.tentacles[j].pivotX = f;
			this.tentacles[j].pivotZ = g;
			this.tentacles[j].pivotY = 31 + i;
		}
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		for (int i = 0; i < this.tentacles.length; i++) {
			this.tentacles[i].pitch = 0.2F * MathHelper.sin(animationProgress * 0.3F + i) + 0.4F;
		}
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.root.render(scale);

		for (int i = 0; i < this.tentacles.length; i++) {
			this.tentacles[i].render(scale);
		}
	}
}
