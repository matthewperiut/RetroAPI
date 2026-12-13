package net.minecraft.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class SingleplayerInteractionManager extends InteractionManager {
	private int breakingPosX = -1;
	private int breakingPosY = -1;
	private int breakingPosZ = -1;
	private float blockBreakingProgress = 0.0F;
	private float lastBlockBreakingProgress = 0.0F;
	private float breakingSoundDelayTicks = 0.0F;
	private int breakingDelayTicks = 0;

	public SingleplayerInteractionManager(Minecraft minecraft) {
		super(minecraft);
	}

	@Override
	public void preparePlayer(PlayerEntity player) {
		player.yaw = -180.0F;
	}

	@Override
	public boolean breakBlock(int x, int y, int z, int direction) {
		int i = this.minecraft.world.getBlockId(x, y, z);
		int j = this.minecraft.world.getBlockMeta(x, y, z);
		int k = super.breakBlock(x, y, z, direction);
		ItemStack itemStack = this.minecraft.player.getHand();
		int l = this.minecraft.player.canHarvest(Block.BLOCKS[i]);
		if (itemStack != null) {
			itemStack.postMine(i, x, y, z, this.minecraft.player);
			if (itemStack.count == 0) {
				itemStack.onRemoved(this.minecraft.player);
				this.minecraft.player.clearStackInHand();
			}
		}

		if (k != 0 && l != 0) {
			Block.BLOCKS[i].afterBreak(this.minecraft.world, this.minecraft.player, x, y, z, j);
		}

		return (boolean)k;
	}

	@Override
	public void attackBlock(int x, int y, int z, int direction) {
		this.minecraft.world.extinguishFire(this.minecraft.player, x, y, z, direction);
		int i = this.minecraft.world.getBlockId(x, y, z);
		if (i > 0 && this.blockBreakingProgress == 0.0F) {
			Block.BLOCKS[i].onBlockBreakStart(this.minecraft.world, x, y, z, this.minecraft.player);
		}

		if (i > 0 && Block.BLOCKS[i].getHardness(this.minecraft.player) >= 1.0F) {
			this.breakBlock(x, y, z, direction);
		}
	}

	@Override
	public void cancelBlockBreaking() {
		this.blockBreakingProgress = 0.0F;
		this.breakingDelayTicks = 0;
	}

	@Override
	public void processBlockBreakingAction(int x, int y, int z, int side) {
		if (this.breakingDelayTicks > 0) {
			this.breakingDelayTicks--;
		} else {
			if (x == this.breakingPosX && y == this.breakingPosY && z == this.breakingPosZ) {
				int i = this.minecraft.world.getBlockId(x, y, z);
				if (i == 0) {
					return;
				}

				Block block = Block.BLOCKS[i];
				this.blockBreakingProgress = this.blockBreakingProgress + block.getHardness(this.minecraft.player);
				if (this.breakingSoundDelayTicks % 4.0F == 0.0F && block != null) {
					this.minecraft
						.soundManager
						.playSound(block.soundGroup.getSound(), x + 0.5F, y + 0.5F, z + 0.5F, (block.soundGroup.getVolume() + 1.0F) / 8.0F, block.soundGroup.getPitch() * 0.5F);
				}

				this.breakingSoundDelayTicks++;
				if (this.blockBreakingProgress >= 1.0F) {
					this.breakBlock(x, y, z, side);
					this.blockBreakingProgress = 0.0F;
					this.lastBlockBreakingProgress = 0.0F;
					this.breakingSoundDelayTicks = 0.0F;
					this.breakingDelayTicks = 5;
				}
			} else {
				this.blockBreakingProgress = 0.0F;
				this.lastBlockBreakingProgress = 0.0F;
				this.breakingSoundDelayTicks = 0.0F;
				this.breakingPosX = x;
				this.breakingPosY = y;
				this.breakingPosZ = z;
			}
		}
	}

	@Override
	public void update(float f) {
		if (this.blockBreakingProgress <= 0.0F) {
			this.minecraft.inGameHud.progress = 0.0F;
			this.minecraft.worldRenderer.miningProgress = 0.0F;
		} else {
			float f2 = this.lastBlockBreakingProgress + (this.blockBreakingProgress - this.lastBlockBreakingProgress) * f;
			this.minecraft.inGameHud.progress = f2;
			this.minecraft.worldRenderer.miningProgress = f2;
		}
	}

	@Override
	public float getReachDistance() {
		return 4.0F;
	}

	@Override
	public void setWorld(World world) {
		super.setWorld(world);
	}

	@Override
	public void tick() {
		this.lastBlockBreakingProgress = this.blockBreakingProgress;
		this.minecraft.soundManager.tick();
	}
}
