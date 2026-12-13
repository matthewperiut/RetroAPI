package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;

@Environment(EnvType.CLIENT)
public class CowEntityModel extends QuadrupedEntityModel {
	ModelPart udder;
	ModelPart rightHorn;
	ModelPart leftHorn;

	public CowEntityModel() {
		super(12, 0.0F);
		this.head = new ModelPart(0, 0);
		this.head.addCuboid(-4.0F, -4.0F, -6.0F, 8, 8, 6, 0.0F);
		this.head.setPivot(0.0F, 4.0F, -8.0F);
		this.rightHorn = new ModelPart(22, 0);
		this.rightHorn.addCuboid(-4.0F, -5.0F, -4.0F, 1, 3, 1, 0.0F);
		this.rightHorn.setPivot(0.0F, 3.0F, -7.0F);
		this.leftHorn = new ModelPart(22, 0);
		this.leftHorn.addCuboid(3.0F, -5.0F, -4.0F, 1, 3, 1, 0.0F);
		this.leftHorn.setPivot(0.0F, 3.0F, -7.0F);
		this.udder = new ModelPart(52, 0);
		this.udder.addCuboid(-2.0F, -3.0F, 0.0F, 4, 6, 2, 0.0F);
		this.udder.setPivot(0.0F, 14.0F, 6.0F);
		this.udder.pitch = (float) (Math.PI / 2);
		this.body = new ModelPart(18, 4);
		this.body.addCuboid(-6.0F, -10.0F, -7.0F, 12, 18, 10, 0.0F);
		this.body.setPivot(0.0F, 5.0F, 2.0F);
		this.rightHindLeg.pivotX--;
		this.leftHindLeg.pivotX++;
		this.rightHindLeg.pivotZ += 0.0F;
		this.leftHindLeg.pivotZ += 0.0F;
		this.rightFrontLeg.pivotX--;
		this.leftFrontLeg.pivotX++;
		this.rightFrontLeg.pivotZ--;
		this.leftFrontLeg.pivotZ--;
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		super.render(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.rightHorn.render(scale);
		this.leftHorn.render(scale);
		this.udder.render(scale);
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		super.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.rightHorn.yaw = this.head.yaw;
		this.rightHorn.pitch = this.head.pitch;
		this.leftHorn.yaw = this.head.yaw;
		this.leftHorn.pitch = this.head.pitch;
	}
}
