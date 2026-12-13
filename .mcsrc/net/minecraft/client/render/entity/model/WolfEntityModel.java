package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class WolfEntityModel extends EntityModel {
	public ModelPart head;
	public ModelPart torso;
	public ModelPart rightHindLeg;
	public ModelPart leftHindLeg;
	public ModelPart rightFrontLeg;
	public ModelPart leftFrontLeg;
	ModelPart f_00474711;
	ModelPart f_12817683;
	ModelPart f_32702278;
	ModelPart tail;
	ModelPart neck;

	public WolfEntityModel() {
		float f = 0.0F;
		float g = 13.5F;
		this.head = new ModelPart(0, 0);
		this.head.addCuboid(-3.0F, -3.0F, -2.0F, 6, 6, 4, f);
		this.head.setPivot(-1.0F, g, -7.0F);
		this.torso = new ModelPart(18, 14);
		this.torso.addCuboid(-4.0F, -2.0F, -3.0F, 6, 9, 6, f);
		this.torso.setPivot(0.0F, 14.0F, 2.0F);
		this.neck = new ModelPart(21, 0);
		this.neck.addCuboid(-4.0F, -3.0F, -3.0F, 8, 6, 7, f);
		this.neck.setPivot(-1.0F, 14.0F, 2.0F);
		this.rightHindLeg = new ModelPart(0, 18);
		this.rightHindLeg.addCuboid(-1.0F, 0.0F, -1.0F, 2, 8, 2, f);
		this.rightHindLeg.setPivot(-2.5F, 16.0F, 7.0F);
		this.leftHindLeg = new ModelPart(0, 18);
		this.leftHindLeg.addCuboid(-1.0F, 0.0F, -1.0F, 2, 8, 2, f);
		this.leftHindLeg.setPivot(0.5F, 16.0F, 7.0F);
		this.rightFrontLeg = new ModelPart(0, 18);
		this.rightFrontLeg.addCuboid(-1.0F, 0.0F, -1.0F, 2, 8, 2, f);
		this.rightFrontLeg.setPivot(-2.5F, 16.0F, -4.0F);
		this.leftFrontLeg = new ModelPart(0, 18);
		this.leftFrontLeg.addCuboid(-1.0F, 0.0F, -1.0F, 2, 8, 2, f);
		this.leftFrontLeg.setPivot(0.5F, 16.0F, -4.0F);
		this.tail = new ModelPart(9, 18);
		this.tail.addCuboid(-1.0F, 0.0F, -1.0F, 2, 8, 2, f);
		this.tail.setPivot(-1.0F, 12.0F, 8.0F);
		this.f_00474711 = new ModelPart(16, 14);
		this.f_00474711.addCuboid(-3.0F, -5.0F, 0.0F, 2, 2, 1, f);
		this.f_00474711.setPivot(-1.0F, g, -7.0F);
		this.f_12817683 = new ModelPart(16, 14);
		this.f_12817683.addCuboid(1.0F, -5.0F, 0.0F, 2, 2, 1, f);
		this.f_12817683.setPivot(-1.0F, g, -7.0F);
		this.f_32702278 = new ModelPart(0, 10);
		this.f_32702278.addCuboid(-2.0F, 0.0F, -5.0F, 3, 3, 4, f);
		this.f_32702278.setPivot(-0.5F, g, -7.0F);
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		super.render(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.head.renderForceTransform(scale);
		this.torso.render(scale);
		this.rightHindLeg.render(scale);
		this.leftHindLeg.render(scale);
		this.rightFrontLeg.render(scale);
		this.leftFrontLeg.render(scale);
		this.f_00474711.renderForceTransform(scale);
		this.f_12817683.renderForceTransform(scale);
		this.f_32702278.renderForceTransform(scale);
		this.tail.renderForceTransform(scale);
		this.neck.render(scale);
	}

	@Override
	public void animateModel(LivingEntity entity, float limbAngle, float limbDistance, float tickDelta) {
		WolfEntity wolfEntity = (WolfEntity)entity;
		if (wolfEntity.isAngry()) {
			this.tail.yaw = 0.0F;
		} else {
			this.tail.yaw = MathHelper.cos(limbAngle * 0.6662F) * 1.4F * limbDistance;
		}

		if (wolfEntity.isInSittingPose()) {
			this.neck.setPivot(-1.0F, 16.0F, -3.0F);
			this.neck.pitch = (float) (Math.PI * 2.0 / 5.0);
			this.neck.yaw = 0.0F;
			this.torso.setPivot(0.0F, 18.0F, 0.0F);
			this.torso.pitch = (float) (Math.PI / 4);
			this.tail.setPivot(-1.0F, 21.0F, 6.0F);
			this.rightHindLeg.setPivot(-2.5F, 22.0F, 2.0F);
			this.rightHindLeg.pitch = (float) (Math.PI * 3.0 / 2.0);
			this.leftHindLeg.setPivot(0.5F, 22.0F, 2.0F);
			this.leftHindLeg.pitch = (float) (Math.PI * 3.0 / 2.0);
			this.rightFrontLeg.pitch = 5.811947F;
			this.rightFrontLeg.setPivot(-2.49F, 17.0F, -4.0F);
			this.leftFrontLeg.pitch = 5.811947F;
			this.leftFrontLeg.setPivot(0.51F, 17.0F, -4.0F);
		} else {
			this.torso.setPivot(0.0F, 14.0F, 2.0F);
			this.torso.pitch = (float) (Math.PI / 2);
			this.neck.setPivot(-1.0F, 14.0F, -3.0F);
			this.neck.pitch = this.torso.pitch;
			this.tail.setPivot(-1.0F, 12.0F, 8.0F);
			this.rightHindLeg.setPivot(-2.5F, 16.0F, 7.0F);
			this.leftHindLeg.setPivot(0.5F, 16.0F, 7.0F);
			this.rightFrontLeg.setPivot(-2.5F, 16.0F, -4.0F);
			this.leftFrontLeg.setPivot(0.5F, 16.0F, -4.0F);
			this.rightHindLeg.pitch = MathHelper.cos(limbAngle * 0.6662F) * 1.4F * limbDistance;
			this.leftHindLeg.pitch = MathHelper.cos(limbAngle * 0.6662F + (float) Math.PI) * 1.4F * limbDistance;
			this.rightFrontLeg.pitch = MathHelper.cos(limbAngle * 0.6662F + (float) Math.PI) * 1.4F * limbDistance;
			this.leftFrontLeg.pitch = MathHelper.cos(limbAngle * 0.6662F) * 1.4F * limbDistance;
		}

		float f = wolfEntity.getBegAnimationProgress(tickDelta) + wolfEntity.getShakeAnimationProgress(tickDelta, 0.0F);
		this.head.roll = f;
		this.f_00474711.roll = f;
		this.f_12817683.roll = f;
		this.f_32702278.roll = f;
		this.neck.roll = wolfEntity.getShakeAnimationProgress(tickDelta, -0.08F);
		this.torso.roll = wolfEntity.getShakeAnimationProgress(tickDelta, -0.16F);
		this.tail.roll = wolfEntity.getShakeAnimationProgress(tickDelta, -0.2F);
		if (wolfEntity.isFurWet()) {
			float g = wolfEntity.getBrightnessAtEyes(tickDelta) * wolfEntity.getFurBrightnessMultiplier(tickDelta);
			GL11.glColor3f(g, g, g);
		}
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		super.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.head.pitch = headPitch / (180.0F / (float)Math.PI);
		this.head.yaw = headYaw / (180.0F / (float)Math.PI);
		this.f_00474711.yaw = this.head.yaw;
		this.f_00474711.pitch = this.head.pitch;
		this.f_12817683.yaw = this.head.yaw;
		this.f_12817683.pitch = this.head.pitch;
		this.f_32702278.yaw = this.head.yaw;
		this.f_32702278.pitch = this.head.pitch;
		this.tail.pitch = animationProgress;
	}
}
