package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class CreeperEntityModel extends EntityModel {
	public ModelPart head;
	public ModelPart hat;
	public ModelPart body;
	public ModelPart rightHindLeg;
	public ModelPart leftHindLeg;
	public ModelPart rightFrontLeg;
	public ModelPart leftFrontLeg;

	public CreeperEntityModel() {
		this(0.0F);
	}

	public CreeperEntityModel(float dilation) {
		int i = 4;
		this.head = new ModelPart(0, 0);
		this.head.addCuboid(-4.0F, -8.0F, -4.0F, 8, 8, 8, dilation);
		this.head.setPivot(0.0F, i, 0.0F);
		this.hat = new ModelPart(32, 0);
		this.hat.addCuboid(-4.0F, -8.0F, -4.0F, 8, 8, 8, dilation + 0.5F);
		this.hat.setPivot(0.0F, i, 0.0F);
		this.body = new ModelPart(16, 16);
		this.body.addCuboid(-4.0F, 0.0F, -2.0F, 8, 12, 4, dilation);
		this.body.setPivot(0.0F, i, 0.0F);
		this.rightHindLeg = new ModelPart(0, 16);
		this.rightHindLeg.addCuboid(-2.0F, 0.0F, -2.0F, 4, 6, 4, dilation);
		this.rightHindLeg.setPivot(-2.0F, 12 + i, 4.0F);
		this.leftHindLeg = new ModelPart(0, 16);
		this.leftHindLeg.addCuboid(-2.0F, 0.0F, -2.0F, 4, 6, 4, dilation);
		this.leftHindLeg.setPivot(2.0F, 12 + i, 4.0F);
		this.rightFrontLeg = new ModelPart(0, 16);
		this.rightFrontLeg.addCuboid(-2.0F, 0.0F, -2.0F, 4, 6, 4, dilation);
		this.rightFrontLeg.setPivot(-2.0F, 12 + i, -4.0F);
		this.leftFrontLeg = new ModelPart(0, 16);
		this.leftFrontLeg.addCuboid(-2.0F, 0.0F, -2.0F, 4, 6, 4, dilation);
		this.leftFrontLeg.setPivot(2.0F, 12 + i, -4.0F);
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.head.render(scale);
		this.body.render(scale);
		this.rightHindLeg.render(scale);
		this.leftHindLeg.render(scale);
		this.rightFrontLeg.render(scale);
		this.leftFrontLeg.render(scale);
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.head.yaw = headYaw / (180.0F / (float)Math.PI);
		this.head.pitch = headPitch / (180.0F / (float)Math.PI);
		this.rightHindLeg.pitch = MathHelper.cos(limbAngle * 0.6662F) * 1.4F * limbDistance;
		this.leftHindLeg.pitch = MathHelper.cos(limbAngle * 0.6662F + (float) Math.PI) * 1.4F * limbDistance;
		this.rightFrontLeg.pitch = MathHelper.cos(limbAngle * 0.6662F + (float) Math.PI) * 1.4F * limbDistance;
		this.leftFrontLeg.pitch = MathHelper.cos(limbAngle * 0.6662F) * 1.4F * limbDistance;
	}
}
