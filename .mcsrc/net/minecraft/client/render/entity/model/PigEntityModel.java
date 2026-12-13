package net.minecraft.client.render.entity.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class PigEntityModel extends QuadrupedEntityModel {
	public PigEntityModel() {
		super(6, 0.0F);
	}

	public PigEntityModel(float dilation) {
		super(6, dilation);
	}
}
