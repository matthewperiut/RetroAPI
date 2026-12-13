package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;

@Environment(EnvType.CLIENT)
public class BoatEntityModel extends EntityModel {
	public ModelPart[] parts = new ModelPart[5];

	public BoatEntityModel() {
		this.parts[0] = new ModelPart(0, 8);
		this.parts[1] = new ModelPart(0, 0);
		this.parts[2] = new ModelPart(0, 0);
		this.parts[3] = new ModelPart(0, 0);
		this.parts[4] = new ModelPart(0, 0);
		int i = 24;
		int j = 6;
		int k = 20;
		int l = 4;
		this.parts[0].addCuboid(-i / 2, -k / 2 + 2, -3.0F, i, k - 4, 4, 0.0F);
		this.parts[0].setPivot(0.0F, 0 + l, 0.0F);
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
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		for (int i = 0; i < 5; i++) {
			this.parts[i].render(scale);
		}
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
	}
}
