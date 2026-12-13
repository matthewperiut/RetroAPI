package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class ZombieEntityModel extends BipedEntityModel {
	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		super.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		float f = MathHelper.sin(this.handSwingProgress * (float) Math.PI);
		float g = MathHelper.sin((1.0F - (1.0F - this.handSwingProgress) * (1.0F - this.handSwingProgress)) * (float) Math.PI);
		this.rightArm.roll = 0.0F;
		this.leftArm.roll = 0.0F;
		this.rightArm.yaw = -(0.1F - f * 0.6F);
		this.leftArm.yaw = 0.1F - f * 0.6F;
		this.rightArm.pitch = (float) (-Math.PI / 2);
		this.leftArm.pitch = (float) (-Math.PI / 2);
		this.rightArm.pitch -= f * 1.2F - g * 0.4F;
		this.leftArm.pitch -= f * 1.2F - g * 0.4F;
		this.rightArm.roll = this.rightArm.roll + (MathHelper.cos(animationProgress * 0.09F) * 0.05F + 0.05F);
		this.leftArm.roll = this.leftArm.roll - (MathHelper.cos(animationProgress * 0.09F) * 0.05F + 0.05F);
		this.rightArm.pitch = this.rightArm.pitch + MathHelper.sin(animationProgress * 0.067F) * 0.05F;
		this.leftArm.pitch = this.leftArm.pitch - MathHelper.sin(animationProgress * 0.067F) * 0.05F;
	}
}
