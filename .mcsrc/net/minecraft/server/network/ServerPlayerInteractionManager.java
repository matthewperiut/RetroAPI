package net.minecraft.server.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.World;

@Environment(EnvType.SERVER)
public class ServerPlayerInteractionManager {
	private ServerWorld world;
	public PlayerEntity player;
	private float blockBreakProgress = 0.0F;
	private int failedMiningStartTime;
	private int failedMiningX;
	private int failedMiningY;
	private int failedMiningZ;
	private int tickCounter;
	private boolean mining;
	private int miningX;
	private int miningY;
	private int miningZ;
	private int startMiningTime;

	public ServerPlayerInteractionManager(ServerWorld world) {
		this.world = world;
	}

	public void update() {
		this.tickCounter++;
		if (this.mining) {
			int i = this.tickCounter - this.startMiningTime;
			int j = this.world.getBlockId(this.miningX, this.miningY, this.miningZ);
			if (j != 0) {
				Block block = Block.BLOCKS[j];
				float f = block.getHardness(this.player) * (i + 1);
				if (f >= 1.0F) {
					this.mining = false;
					this.tryBreakBlock(this.miningX, this.miningY, this.miningZ);
				}
			} else {
				this.mining = false;
			}
		}
	}

	public void onBlockBreakingAction(int x, int y, int z, int direction) {
		this.world.extinguishFire(null, x, y, z, direction);
		this.failedMiningStartTime = this.tickCounter;
		int i = this.world.getBlockId(x, y, z);
		if (i > 0) {
			Block.BLOCKS[i].onBlockBreakStart(this.world, x, y, z, this.player);
		}

		if (i > 0 && Block.BLOCKS[i].getHardness(this.player) >= 1.0F) {
			this.tryBreakBlock(x, y, z);
		} else {
			this.failedMiningX = x;
			this.failedMiningY = y;
			this.failedMiningZ = z;
		}
	}

	public void continueMining(int x, int y, int z) {
		if (x == this.failedMiningX && y == this.failedMiningY && z == this.failedMiningZ) {
			int i = this.tickCounter - this.failedMiningStartTime;
			int j = this.world.getBlockId(x, y, z);
			if (j != 0) {
				Block block = Block.BLOCKS[j];
				float f = block.getHardness(this.player) * (i + 1);
				if (f >= 0.7F) {
					this.tryBreakBlock(x, y, z);
				} else if (!this.mining) {
					this.mining = true;
					this.miningX = x;
					this.miningY = y;
					this.miningZ = z;
					this.startMiningTime = this.failedMiningStartTime;
				}
			}
		}

		this.blockBreakProgress = 0.0F;
	}

	public boolean finishMining(int x, int y, int z) {
		Block block = Block.BLOCKS[this.world.getBlockId(x, y, z)];
		int i = this.world.getBlockMeta(x, y, z);
		int j = this.world.setBlock(x, y, z, 0);
		if (block != null && j != 0) {
			block.onMetadataChange(this.world, x, y, z, i);
		}

		return (boolean)j;
	}

	public boolean tryBreakBlock(int x, int y, int z) {
		int i = this.world.getBlockId(x, y, z);
		int j = this.world.getBlockMeta(x, y, z);
		this.world.worldEvent(this.player, 2001, x, y, z, i + this.world.getBlockMeta(x, y, z) * 256);
		int k = this.finishMining(x, y, z);
		ItemStack itemStack = this.player.getHand();
		if (itemStack != null) {
			itemStack.postMine(i, x, y, z, this.player);
			if (itemStack.count == 0) {
				itemStack.onRemoved(this.player);
				this.player.clearStackInHand();
			}
		}

		if (k != 0 && this.player.canHarvest(Block.BLOCKS[i])) {
			Block.BLOCKS[i].afterBreak(this.world, this.player, x, y, z, j);
			((ServerPlayerEntity)this.player).networkHandler.sendPacket(new BlockUpdateS2CPacket(x, y, z, this.world));
		}

		return (boolean)k;
	}

	public boolean interactItem(PlayerEntity player, World world, ItemStack stack) {
		int i = stack.count;
		ItemStack itemStack = stack.use(world, player);
		if (itemStack != stack || itemStack != null && itemStack.count != i) {
			player.inventory.main[player.inventory.selectedSlot] = itemStack;
			if (itemStack.count == 0) {
				player.inventory.main[player.inventory.selectedSlot] = null;
			}

			return true;
		} else {
			return false;
		}
	}

	public boolean interactBlock(PlayerEntity player, World world, ItemStack stack, int x, int y, int z, int side) {
		int i = world.getBlockId(x, y, z);
		if (i > 0 && Block.BLOCKS[i].onUse(world, x, y, z, player)) {
			return true;
		} else {
			return stack == null ? false : stack.useOnBlock(player, world, x, y, z, side);
		}
	}
}
