package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;

@Environment(EnvType.CLIENT)
public class SkeletonEntityModel extends ZombieEntityModel {
	public SkeletonEntityModel() {
		float f = 0.0F;
		this.rightArm = new ModelPart(40, 16);
		this.rightArm.addCuboid(-1.0F, -2.0F, -1.0F, 2, 12, 2, f);
		this.rightArm.setPivot(-5.0F, 2.0F, 0.0F);
		this.leftArm = new ModelPart(40, 16);
		this.leftArm.mirror = true;
		this.leftArm.addCuboid(-1.0F, -2.0F, -1.0F, 2, 12, 2, f);
		this.leftArm.setPivot(5.0F, 2.0F, 0.0F);
		this.rightLeg = new ModelPart(0, 16);
		this.rightLeg.addCuboid(-1.0F, 0.0F, -1.0F, 2, 12, 2, f);
		this.rightLeg.setPivot(-2.0F, 12.0F, 0.0F);
		this.leftLeg = new ModelPart(0, 16);
		this.leftLeg.mirror = true;
		this.leftLeg.addCuboid(-1.0F, 0.0F, -1.0F, 2, 12, 2, f);
		this.leftLeg.setPivot(2.0F, 12.0F, 0.0F);
	}
}
