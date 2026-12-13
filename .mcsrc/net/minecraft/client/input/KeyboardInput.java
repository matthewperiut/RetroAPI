package net.minecraft.client.input;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.player.PlayerEntity;

@Environment(EnvType.CLIENT)
public class KeyboardInput extends Input {
	private boolean[] keys = new boolean[10];
	private GameOptions options;

	public KeyboardInput(GameOptions options) {
		this.options = options;
	}

	@Override
	public void updateKey(int key, boolean keyDown) {
		int i = -1;
		if (key == this.options.forwardKey.code) {
			i = 0;
		}

		if (key == this.options.backKey.code) {
			i = 1;
		}

		if (key == this.options.leftKey.code) {
			i = 2;
		}

		if (key == this.options.rightKey.code) {
			i = 3;
		}

		if (key == this.options.jumpKey.code) {
			i = 4;
		}

		if (key == this.options.sneakKey.code) {
			i = 5;
		}

		if (i >= 0) {
			this.keys[i] = (boolean)keyDown;
		}
	}

	@Override
	public void reset() {
		for (int i = 0; i < 10; i++) {
			this.keys[i] = false;
		}
	}

	@Override
	public void update(PlayerEntity player) {
		this.movementSideways = 0.0F;
		this.movementForward = 0.0F;
		if (this.keys[0]) {
			this.movementForward++;
		}

		if (this.keys[1]) {
			this.movementForward--;
		}

		if (this.keys[2]) {
			this.movementSideways++;
		}

		if (this.keys[3]) {
			this.movementSideways--;
		}

		this.jumping = this.keys[4];
		this.sneaking = this.keys[5];
		if (this.sneaking) {
			this.movementSideways = (float)(this.movementSideways * 0.3);
			this.movementForward = (float)(this.movementForward * 0.3);
		}
	}
}
