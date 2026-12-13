package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class SpiderEntityModel extends EntityModel {
	public ModelPart head;
	public ModelPart body0;
	public ModelPart body1;
	public ModelPart rightHindLeg;
	public ModelPart leftHindLeg;
	public ModelPart rightMiddleHindLeg;
	public ModelPart leftMiddleHindLeg;
	public ModelPart rightMiddleFrontLeg;
	public ModelPart leftMiddleFrontLeg;
	public ModelPart rightFrontLeg;
	public ModelPart leftFrontLeg;

	public SpiderEntityModel() {
		float f = 0.0F;
		int i = 15;
		this.head = new ModelPart(32, 4);
		this.head.addCuboid(-4.0F, -4.0F, -8.0F, 8, 8, 8, f);
		this.head.setPivot(0.0F, 0 + i, -3.0F);
		this.body0 = new ModelPart(0, 0);
		this.body0.addCuboid(-3.0F, -3.0F, -3.0F, 6, 6, 6, f);
		this.body0.setPivot(0.0F, i, 0.0F);
		this.body1 = new ModelPart(0, 12);
		this.body1.addCuboid(-5.0F, -4.0F, -6.0F, 10, 8, 12, f);
		this.body1.setPivot(0.0F, 0 + i, 9.0F);
		this.rightHindLeg = new ModelPart(18, 0);
		this.rightHindLeg.addCuboid(-15.0F, -1.0F, -1.0F, 16, 2, 2, f);
		this.rightHindLeg.setPivot(-4.0F, 0 + i, 2.0F);
		this.leftHindLeg = new ModelPart(18, 0);
		this.leftHindLeg.addCuboid(-1.0F, -1.0F, -1.0F, 16, 2, 2, f);
		this.leftHindLeg.setPivot(4.0F, 0 + i, 2.0F);
		this.rightMiddleHindLeg = new ModelPart(18, 0);
		this.rightMiddleHindLeg.addCuboid(-15.0F, -1.0F, -1.0F, 16, 2, 2, f);
		this.rightMiddleHindLeg.setPivot(-4.0F, 0 + i, 1.0F);
		this.leftMiddleHindLeg = new ModelPart(18, 0);
		this.leftMiddleHindLeg.addCuboid(-1.0F, -1.0F, -1.0F, 16, 2, 2, f);
		this.leftMiddleHindLeg.setPivot(4.0F, 0 + i, 1.0F);
		this.rightMiddleFrontLeg = new ModelPart(18, 0);
		this.rightMiddleFrontLeg.addCuboid(-15.0F, -1.0F, -1.0F, 16, 2, 2, f);
		this.rightMiddleFrontLeg.setPivot(-4.0F, 0 + i, 0.0F);
		this.leftMiddleFrontLeg = new ModelPart(18, 0);
		this.leftMiddleFrontLeg.addCuboid(-1.0F, -1.0F, -1.0F, 16, 2, 2, f);
		this.leftMiddleFrontLeg.setPivot(4.0F, 0 + i, 0.0F);
		this.rightFrontLeg = new ModelPart(18, 0);
		this.rightFrontLeg.addCuboid(-15.0F, -1.0F, -1.0F, 16, 2, 2, f);
		this.rightFrontLeg.setPivot(-4.0F, 0 + i, -1.0F);
		this.leftFrontLeg = new ModelPart(18, 0);
		this.leftFrontLeg.addCuboid(-1.0F, -1.0F, -1.0F, 16, 2, 2, f);
		this.leftFrontLeg.setPivot(4.0F, 0 + i, -1.0F);
	}

	@Override
	public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
		this.head.render(scale);
		this.body0.render(scale);
		this.body1.render(scale);
		this.rightHindLeg.render(scale);
		this.leftHindLeg.render(scale);
		this.rightMiddleHindLeg.render(scale);
		this.leftMiddleHindLeg.render(scale);
		this.rightMiddleFrontLeg.render(scale);
		this.leftMiddleFrontLeg.render(scale);
		this.rightFrontLeg.render(scale);
		this.leftFrontLeg.render(scale);
	}

	@Override
	public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
		this.head.yaw = headYaw / (180.0F / (float)Math.PI);
		this.head.pitch = headPitch / (180.0F / (float)Math.PI);
		float f = (float) (Math.PI / 4);
		this.rightHindLeg.roll = -f;
		this.leftHindLeg.roll = f;
		this.rightMiddleHindLeg.roll = -f * 0.74F;
		this.leftMiddleHindLeg.roll = f * 0.74F;
		this.rightMiddleFrontLeg.roll = -f * 0.74F;
		this.leftMiddleFrontLeg.roll = f * 0.74F;
		this.rightFrontLeg.roll = -f;
		this.leftFrontLeg.roll = f;
		float g = -0.0F;
		float h = (float) (Math.PI / 8);
		this.rightHindLeg.yaw = h * 2.0F + g;
		this.leftHindLeg.yaw = -h * 2.0F - g;
		this.rightMiddleHindLeg.yaw = h * 1.0F + g;
		this.leftMiddleHindLeg.yaw = -h * 1.0F - g;
		this.rightMiddleFrontLeg.yaw = -h * 1.0F + g;
		this.leftMiddleFrontLeg.yaw = h * 1.0F - g;
		this.rightFrontLeg.yaw = -h * 2.0F + g;
		this.leftFrontLeg.yaw = h * 2.0F - g;
		float i = -(MathHelper.cos(limbAngle * 0.6662F * 2.0F + 0.0F) * 0.4F) * limbDistance;
		float j = -(MathHelper.cos(limbAngle * 0.6662F * 2.0F + (float) Math.PI) * 0.4F) * limbDistance;
		float k = -(MathHelper.cos(limbAngle * 0.6662F * 2.0F + (float) (Math.PI / 2)) * 0.4F) * limbDistance;
		float l = -(MathHelper.cos(limbAngle * 0.6662F * 2.0F + (float) (Math.PI * 3.0 / 2.0)) * 0.4F) * limbDistance;
		float m = Math.abs(MathHelper.sin(limbAngle * 0.6662F + 0.0F) * 0.4F) * limbDistance;
		float n = Math.abs(MathHelper.sin(limbAngle * 0.6662F + (float) Math.PI) * 0.4F) * limbDistance;
		float o = Math.abs(MathHelper.sin(limbAngle * 0.6662F + (float) (Math.PI / 2)) * 0.4F) * limbDistance;
		float p = Math.abs(MathHelper.sin(limbAngle * 0.6662F + (float) (Math.PI * 3.0 / 2.0)) * 0.4F) * limbDistance;
		this.rightHindLeg.yaw += i;
		this.leftHindLeg.yaw += -i;
		this.rightMiddleHindLeg.yaw += j;
		this.leftMiddleHindLeg.yaw += -j;
		this.rightMiddleFrontLeg.yaw += k;
		this.leftMiddleFrontLeg.yaw += -k;
		this.rightFrontLeg.yaw += l;
		this.leftFrontLeg.yaw += -l;
		this.rightHindLeg.roll += m;
		this.leftHindLeg.roll += -m;
		this.rightMiddleHindLeg.roll += n;
		this.leftMiddleHindLeg.roll += -n;
		this.rightMiddleFrontLeg.roll += o;
		this.leftMiddleFrontLeg.roll += -o;
		this.rightFrontLeg.roll += p;
		this.leftFrontLeg.roll += -p;
	}
}
