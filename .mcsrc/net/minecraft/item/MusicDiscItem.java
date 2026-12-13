package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.JukeboxBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class MusicDiscItem extends Item {
	public final String sound;

	protected MusicDiscItem(int id, String sound) {
		super(id);
		this.sound = sound;
		this.maxCount = 1;
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (world.getBlockId(x, y, z) != Block.JUKEBOX.id || world.getBlockMeta(x, y, z) != 0) {
			return false;
		}

		if (world.isRemote) {
			return true;
		}

		((JukeboxBlock)Block.JUKEBOX).insertRecord(world, x, y, z, this.id);
		world.worldEvent(null, 1005, x, y, z, this.id);
		stack.count--;
		return true;
	}
}
