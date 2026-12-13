package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class DoorItem extends Item {
	private Material material;

	public DoorItem(int id, Material material) {
		super(id);
		this.material = material;
		this.maxCount = 1;
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (side != 1) {
			return false;
		}

		y++;
		Block block9;
		if (this.material == Material.WOOD) {
			block9 = Block.DOOR;
		} else {
			block9 = Block.IRON_DOOR;
		}

		if (!block9.canPlaceAt(world, x, y, z)) {
			return false;
		}

		int i = MathHelper.floor((user.yaw + 180.0F) * 4.0F / 360.0F - 0.5) & 3;
		int j = 0;
		int k = 0;
		if (i == 0) {
			k = 1;
		}

		if (i == 1) {
			j = -1;
		}

		if (i == 2) {
			k = -1;
		}

		if (i == 3) {
			j = 1;
		}

		int l = (world.shouldSuffocate(x - j, y, z - k) ? 1 : 0) + (world.shouldSuffocate(x - j, y + 1, z - k) ? 1 : 0);
		int m = (world.shouldSuffocate(x + j, y, z + k) ? 1 : 0) + (world.shouldSuffocate(x + j, y + 1, z + k) ? 1 : 0);
		int n = world.getBlockId(x - j, y, z - k) != block9.id && world.getBlockId(x - j, y + 1, z - k) != block9.id ? 0 : 1;
		int o = world.getBlockId(x + j, y, z + k) != block9.id && world.getBlockId(x + j, y + 1, z + k) != block9.id ? 0 : 1;
		int p = 0;
		if (n != 0 && o == 0) {
			p = 1;
		} else if (m > l) {
			p = 1;
		}

		if (p != 0) {
			i = i - 1 & 3;
			i += 4;
		}

		world.pauseTicking = true;
		world.setBlock(x, y, z, block9.id, i);
		world.setBlock(x, y + 1, z, block9.id, i + 8);
		world.pauseTicking = false;
		world.notifyNeighbors(x, y, z, block9.id);
		world.notifyNeighbors(x, y + 1, z, block9.id);
		stack.count--;
		return true;
	}
}
