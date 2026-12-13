package net.minecraft.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.sound.BlockSoundGroup;

final class SandSoundGroup extends BlockSoundGroup {
	SandSoundGroup(String string, float f, float g) {
		super(string, f, g);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getBreakSound() {
		return "step.gravel";
	}
}
