package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class HoeItem extends Item {
	public HoeItem(int id, ToolMaterial toolMaterial) {
		super(id);
		this.maxCount = 1;
		this.setMaxDamage(toolMaterial.getDurability());
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		int i = world.getBlockId(x, y, z);
		int j = world.getBlockId(x, y + 1, z);
		if ((side == 0 || j != 0 || i != Block.GRASS_BLOCK.id) && i != Block.DIRT.id) {
			return false;
		}

		Block block = Block.FARMLAND;
		world.playSound(x + 0.5F, y + 0.5F, z + 0.5F, block.soundGroup.getSound(), (block.soundGroup.getVolume() + 1.0F) / 2.0F, block.soundGroup.getPitch() * 0.8F);
		if (world.isRemote) {
			return true;
		}

		world.setBlock(x, y, z, block.id);
		stack.damage(1, user);
		return true;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isHandheld() {
		return true;
	}
}
