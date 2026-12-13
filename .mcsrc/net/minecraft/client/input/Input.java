package net.minecraft.client.input;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;

@Environment(EnvType.CLIENT)
public class Input {
	public float movementSideways = 0.0F;
	public float movementForward = 0.0F;
	public boolean unused = false;
	public boolean jumping = false;
	public boolean sneaking = false;

	public void update(PlayerEntity player) {
	}

	public void reset() {
	}

	public void updateKey(int key, boolean keyDown) {
	}
}
