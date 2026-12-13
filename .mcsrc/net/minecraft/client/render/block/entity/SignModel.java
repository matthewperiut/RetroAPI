package net.minecraft.client.render.block.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;

@Environment(EnvType.CLIENT)
public class SignModel {
	public ModelPart root = new ModelPart(0, 0);
	public ModelPart stick;

	public SignModel() {
		this.root.addCuboid(-12.0F, -14.0F, -1.0F, 24, 12, 2, 0.0F);
		this.stick = new ModelPart(0, 14);
		this.stick.addCuboid(-1.0F, -2.0F, -1.0F, 2, 14, 2, 0.0F);
	}

	public void render() {
		this.root.render(0.0625F);
		this.stick.render(0.0625F);
	}
}
