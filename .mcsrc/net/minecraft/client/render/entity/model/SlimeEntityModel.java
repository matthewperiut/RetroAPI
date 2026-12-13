package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;

@Environment(EnvType.CLIENT)
public class SlimeEntityModel extends EntityModel {
	ModelPart cube;
	ModelPart rightEye;
	ModelPart leftEye;
	ModelPart mouth;

	public SlimeEntityModel(int v) {
		this.cube = new ModelPart(0, v);
		this.cube.addCuboid(-4.0F, 16.0F, -4.0F, 8, 8, 8);
		if (v > 0) {
			this.cube = new ModelPart(0, v);
			this.cube.addCuboid(-3.0F, 17.0F, -3.0F, 6, 6, 6);
			this.rightEye = new ModelPart(32, 0);
			this.rightEye.addCuboid(-3.25F, 18.0F, -3.5F, 2, 2, 2);
			this.leftEye = new ModelPart(32, 4);
			this.leftEye.addCuboid(1.25F, 18.0F, -3.5F, 2, 2, 2);
			this.mouth = new ModelPart(32, 8);
			this.mouth.addCuboid(0.0F, 21.0F, -3.5F, 1, 1, 1);
		}
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.cube.render(scale);
		if (this.rightEye != null) {
			this.rightEye.render(scale);
			this.leftEye.render(scale);
			this.mouth.render(scale);
		}
	}
}
