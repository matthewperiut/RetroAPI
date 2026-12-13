package net.minecraft.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.client.network.MultiplayerClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class MultiplayerInteractionManager extends InteractionManager {
	private int breakingPosX = -1;
	private int breakingPosY = -1;
	private int breakingPosZ = -1;
	private float blockBreakingProgress = 0.0F;
	private float lastBlockBreakingProgress = 0.0F;
	private float breakingSoundDelayTicks = 0.0F;
	private int breakingDelayTicks = 0;
	private boolean breakingBlock = false;
	private ClientNetworkHandler networkHandler;
	private int selectedSlot = 0;

	public MultiplayerInteractionManager(Minecraft minecraft, ClientNetworkHandler networkHandler) {
		super(minecraft);
		this.networkHandler = networkHandler;
	}

	@Override
	public void preparePlayer(PlayerEntity player) {
		player.yaw = -180.0F;
	}

	@Override
	public boolean breakBlock(int x, int y, int z, int direction) {
		int i = this.minecraft.world.getBlockId(x, y, z);
		int j = super.breakBlock(x, y, z, direction);
		ItemStack itemStack = this.minecraft.player.getHand();
		if (itemStack != null) {
			itemStack.postMine(i, x, y, z, this.minecraft.player);
			if (itemStack.count == 0) {
				itemStack.onRemoved(this.minecraft.player);
				this.minecraft.player.clearStackInHand();
			}
		}

		return (boolean)j;
	}

	@Override
	public void attackBlock(int x, int y, int z, int direction) {
		if (!this.breakingBlock || x != this.breakingPosX || y != this.breakingPosY || z != this.breakingPosZ) {
			this.networkHandler.sendPacket(new PlayerActionC2SPacket(0, x, y, z, direction));
			int i = this.minecraft.world.getBlockId(x, y, z);
			if (i > 0 && this.blockBreakingProgress == 0.0F) {
				Block.BLOCKS[i].onBlockBreakStart(this.minecraft.world, x, y, z, this.minecraft.player);
			}

			if (i > 0 && Block.BLOCKS[i].getHardness(this.minecraft.player) >= 1.0F) {
				this.breakBlock(x, y, z, direction);
			} else {
				this.breakingBlock = true;
				this.breakingPosX = x;
				this.breakingPosY = y;
				this.breakingPosZ = z;
				this.blockBreakingProgress = 0.0F;
				this.lastBlockBreakingProgress = 0.0F;
				this.breakingSoundDelayTicks = 0.0F;
			}
		}
	}

	@Override
	public void cancelBlockBreaking() {
		this.blockBreakingProgress = 0.0F;
		this.breakingBlock = false;
	}

	@Override
	public void processBlockBreakingAction(int x, int y, int z, int side) {
		if (this.breakingBlock) {
			this.updateSelectedSlot();
			if (this.breakingDelayTicks > 0) {
				this.breakingDelayTicks--;
			} else {
				if (x == this.breakingPosX && y == this.breakingPosY && z == this.breakingPosZ) {
					int i = this.minecraft.world.getBlockId(x, y, z);
					if (i == 0) {
						this.breakingBlock = false;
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
						this.breakingBlock = false;
						this.networkHandler.sendPacket(new PlayerActionC2SPacket(2, x, y, z, side));
						this.breakBlock(x, y, z, side);
						this.blockBreakingProgress = 0.0F;
						this.lastBlockBreakingProgress = 0.0F;
						this.breakingSoundDelayTicks = 0.0F;
						this.breakingDelayTicks = 5;
					}
				} else {
					this.attackBlock(x, y, z, side);
				}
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
		this.updateSelectedSlot();
		this.lastBlockBreakingProgress = this.blockBreakingProgress;
		this.minecraft.soundManager.tick();
	}

	private void updateSelectedSlot() {
		int i = this.minecraft.player.inventory.selectedSlot;
		if (i != this.selectedSlot) {
			this.selectedSlot = i;
			this.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(this.selectedSlot));
		}
	}

	@Override
	public boolean interactBlock(PlayerEntity player, World world, ItemStack item, int x, int y, int z, int side) {
		this.updateSelectedSlot();
		this.networkHandler.sendPacket(new PlayerInteractBlockC2SPacket(x, y, z, side, player.inventory.getSelectedItem()));
		return super.interactBlock(player, world, item, x, y, z, side);
	}

	@Override
	public boolean interactItem(PlayerEntity player, World world, ItemStack item) {
		this.updateSelectedSlot();
		this.networkHandler.sendPacket(new PlayerInteractBlockC2SPacket(-1, -1, -1, 255, player.inventory.getSelectedItem()));
		return super.interactItem(player, world, item);
	}

	@Override
	public PlayerEntity createPlayer(World world) {
		return new MultiplayerClientPlayerEntity(this.minecraft, world, this.minecraft.session, this.networkHandler);
	}

	@Override
	public void attackEntity(PlayerEntity player, Entity target) {
		this.updateSelectedSlot();
		this.networkHandler.sendPacket(new PlayerInteractEntityC2SPacket(player.id, target.id, 1));
		player.attack(target);
	}

	@Override
	public void interactEntity(PlayerEntity player, Entity entity) {
		this.updateSelectedSlot();
		this.networkHandler.sendPacket(new PlayerInteractEntityC2SPacket(player.id, entity.id, 0));
		player.interact(entity);
	}

	@Override
	public ItemStack clickSlot(int syncId, int slotId, int button, boolean shift, PlayerEntity player) {
		int i = player.currentScreenHandler.nextRevision(player.inventory);
		ItemStack itemStack = super.clickSlot(syncId, slotId, button, (boolean)shift, player);
		this.networkHandler.sendPacket(new ClickSlotC2SPacket(syncId, slotId, button, (boolean)shift, itemStack, (short)i));
		return itemStack;
	}

	@Override
	public void onScreenRemoved(int syncId, PlayerEntity player) {
		if (syncId != -9999) {
			;
		}
	}
}
