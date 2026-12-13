package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;

@Environment(EnvType.CLIENT)
public class MinecartEntityModel extends EntityModel {
	public ModelPart[] parts = new ModelPart[7];

	public MinecartEntityModel() {
		this.parts[0] = new ModelPart(0, 10);
		this.parts[1] = new ModelPart(0, 0);
		this.parts[2] = new ModelPart(0, 0);
		this.parts[3] = new ModelPart(0, 0);
		this.parts[4] = new ModelPart(0, 0);
		this.parts[5] = new ModelPart(44, 10);
		int i = 20;
		int j = 8;
		int k = 16;
		int l = 4;
		this.parts[0].addCuboid(-i / 2, -k / 2, -1.0F, i, k, 2, 0.0F);
		this.parts[0].setPivot(0.0F, 0 + l, 0.0F);
		this.parts[5].addCuboid(-i / 2 + 1, -k / 2 + 1, -1.0F, i - 2, k - 2, 1, 0.0F);
		this.parts[5].setPivot(0.0F, 0 + l, 0.0F);
		this.parts[1].addCuboid(-i / 2 + 2, -j - 1, -1.0F, i - 4, j, 2, 0.0F);
		this.parts[1].setPivot(-i / 2 + 1, 0 + l, 0.0F);
		this.parts[2].addCuboid(-i / 2 + 2, -j - 1, -1.0F, i - 4, j, 2, 0.0F);
		this.parts[2].setPivot(i / 2 - 1, 0 + l, 0.0F);
		this.parts[3].addCuboid(-i / 2 + 2, -j - 1, -1.0F, i - 4, j, 2, 0.0F);
		this.parts[3].setPivot(0.0F, 0 + l, -k / 2 + 1);
		this.parts[4].addCuboid(-i / 2 + 2, -j - 1, -1.0F, i - 4, j, 2, 0.0F);
		this.parts[4].setPivot(0.0F, 0 + l, k / 2 - 1);
		this.parts[0].pitch = (float) (Math.PI / 2);
		this.parts[1].yaw = (float) (Math.PI * 3.0 / 2.0);
		this.parts[2].yaw = (float) (Math.PI / 2);
		this.parts[3].yaw = (float) Math.PI;
		this.parts[5].pitch = (float) (-Math.PI / 2);
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.parts[5].pivotY = 4.0F - animationProgress;

		for (int i = 0; i < 6; i++) {
			this.parts[i].render(scale);
		}
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
	}
}
