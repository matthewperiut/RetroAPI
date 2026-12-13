package net.minecraft.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.sound.BlockSoundGroup;

final class GlassSoundGroup extends BlockSoundGroup {
	GlassSoundGroup(String string, float f, float g) {
		super(string, f, g);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getBreakSound() {
		return "random.glass";
	}
}
