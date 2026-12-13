package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;

@Environment(EnvType.CLIENT)
public class SquidEntityModel extends EntityModel {
	ModelPart root;
	ModelPart[] tentacles = new ModelPart[8];

	public SquidEntityModel() {
		int i = -16;
		this.root = new ModelPart(0, 0);
		this.root.addCuboid(-6.0F, -8.0F, -6.0F, 12, 16, 12);
		this.root.pivotY += 24 + i;

		for (int j = 0; j < this.tentacles.length; j++) {
			this.tentacles[j] = new ModelPart(48, 0);
			double d = j * Math.PI * 2.0 / this.tentacles.length;
			float f = (float)Math.cos(d) * 5.0F;
			float g = (float)Math.sin(d) * 5.0F;
			this.tentacles[j].addCuboid(-1.0F, 0.0F, -1.0F, 2, 18, 2);
			this.tentacles[j].pivotX = f;
			this.tentacles[j].pivotZ = g;
			this.tentacles[j].pivotY = 31 + i;
			d = j * Math.PI * -2.0 / this.tentacles.length + (Math.PI / 2);
			this.tentacles[j].yaw = (float)d;
		}
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		for (int i = 0; i < this.tentacles.length; i++) {
			this.tentacles[i].pitch = animationProgress;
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
