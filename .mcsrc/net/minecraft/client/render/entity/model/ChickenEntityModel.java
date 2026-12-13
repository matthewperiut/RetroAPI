package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class ChickenEntityModel extends EntityModel {
	public ModelPart head;
	public ModelPart body;
	public ModelPart rightLeg;
	public ModelPart leftLeg;
	public ModelPart rightWing;
	public ModelPart leftWing;
	public ModelPart beak;
	public ModelPart wattle;

	public ChickenEntityModel() {
		int i = 16;
		this.head = new ModelPart(0, 0);
		this.head.addCuboid(-2.0F, -6.0F, -2.0F, 4, 6, 3, 0.0F);
		this.head.setPivot(0.0F, -1 + i, -4.0F);
		this.beak = new ModelPart(14, 0);
		this.beak.addCuboid(-2.0F, -4.0F, -4.0F, 4, 2, 2, 0.0F);
		this.beak.setPivot(0.0F, -1 + i, -4.0F);
		this.wattle = new ModelPart(14, 4);
		this.wattle.addCuboid(-1.0F, -2.0F, -3.0F, 2, 2, 2, 0.0F);
		this.wattle.setPivot(0.0F, -1 + i, -4.0F);
		this.body = new ModelPart(0, 9);
		this.body.addCuboid(-3.0F, -4.0F, -3.0F, 6, 8, 6, 0.0F);
		this.body.setPivot(0.0F, 0 + i, 0.0F);
		this.rightLeg = new ModelPart(26, 0);
		this.rightLeg.addCuboid(-1.0F, 0.0F, -3.0F, 3, 5, 3);
		this.rightLeg.setPivot(-2.0F, 3 + i, 1.0F);
		this.leftLeg = new ModelPart(26, 0);
		this.leftLeg.addCuboid(-1.0F, 0.0F, -3.0F, 3, 5, 3);
		this.leftLeg.setPivot(1.0F, 3 + i, 1.0F);
		this.rightWing = new ModelPart(24, 13);
		this.rightWing.addCuboid(0.0F, 0.0F, -3.0F, 1, 4, 6);
		this.rightWing.setPivot(-4.0F, -3 + i, 0.0F);
		this.leftWing = new ModelPart(24, 13);
		this.leftWing.addCuboid(-1.0F, 0.0F, -3.0F, 1, 4, 6);
		this.leftWing.setPivot(4.0F, -3 + i, 0.0F);
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.head.render(scale);
		this.beak.render(scale);
		this.wattle.render(scale);
		this.body.render(scale);
		this.rightLeg.render(scale);
		this.leftLeg.render(scale);
		this.rightWing.render(scale);
		this.leftWing.render(scale);
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.head.pitch = -(headPitch / (180.0F / (float)Math.PI));
		this.head.yaw = headYaw / (180.0F / (float)Math.PI);
		this.beak.pitch = this.head.pitch;
		this.beak.yaw = this.head.yaw;
		this.wattle.pitch = this.head.pitch;
		this.wattle.yaw = this.head.yaw;
		this.body.pitch = (float) (Math.PI / 2);
		this.rightLeg.pitch = MathHelper.cos(limbAngle * 0.6662F) * 1.4F * limbDistance;
		this.leftLeg.pitch = MathHelper.cos(limbAngle * 0.6662F + (float) Math.PI) * 1.4F * limbDistance;
		this.rightWing.roll = animationProgress;
		this.leftWing.roll = -animationProgress;
	}
}
