package net.minecraft.world;

public enum LightType {
	SKY(15),
	BLOCK(0);

	public final int lightValue;

	LightType(int lightValue) {
		this.lightValue = lightValue;
	}
}
