package net.minecraft.screen;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipeManager;
import net.minecraft.screen.slot.CraftingResultSlot;
import net.minecraft.screen.slot.Slot;
import net.minecraft.world.World;

public class CraftingScreenHandler extends ScreenHandler {
	public CraftingInventory input = new CraftingInventory(this, 3, 3);
	public Inventory result = new CraftingResultInventory();
	private World world;
	private int x;
	private int y;
	private int z;

	public CraftingScreenHandler(PlayerInventory playerInventory, World world, int x, int y, int z) {
		this.world = world;
		this.x = x;
		this.y = y;
		this.z = z;
		this.addSlot(new CraftingResultSlot(playerInventory.player, this.input, this.result, 0, 124, 35));

		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				this.addSlot(new Slot(this.input, j + i * 3, 30 + j * 18, 17 + i * 18));
			}
		}

		for (int var8 = 0; var8 < 3; var8++) {
			for (int k = 0; k < 9; k++) {
				this.addSlot(new Slot(playerInventory, k + var8 * 9 + 9, 8 + k * 18, 84 + var8 * 18));
			}
		}

		for (int var9 = 0; var9 < 9; var9++) {
			this.addSlot(new Slot(playerInventory, var9, 8 + var9 * 18, 142));
		}

		this.onSlotUpdate(this.input);
	}

	@Override
	public void onSlotUpdate(Inventory inventory) {
		this.result.setStack(0, CraftingRecipeManager.getInstance().craft(this.input));
	}

	@Override
	public void onClosed(PlayerEntity player) {
		super.onClosed(player);
		if (!this.world.isRemote) {
			for (int i = 0; i < 9; i++) {
				ItemStack itemStack = this.input.getStack(i);
				if (itemStack != null) {
					player.dropItem(itemStack);
				}
			}
		}
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return this.world.getBlockId(this.x, this.y, this.z) != Block.CRAFTING_TABLE.id
			? false
			: !(player.getSquaredDistance(this.x + 0.5, this.y + 0.5, this.z + 0.5) > 64.0);
	}

	@Override
	public ItemStack quickMove(int slot) {
		Object object = null;
		Slot slot4 = this.slots.get(slot);
		if (slot4 != null && slot4.hasStack()) {
			ItemStack itemStack5 = slot4.getStack();
			object = itemStack5.copy();
			if (slot == 0) {
				this.insertItem(itemStack5, 10, 46, true);
			} else if (slot >= 10 && slot < 37) {
				this.insertItem(itemStack5, 37, 46, false);
			} else if (slot >= 37 && slot < 46) {
				this.insertItem(itemStack5, 10, 37, false);
			} else {
				this.insertItem(itemStack5, 10, 46, false);
			}

			if (itemStack5.count == 0) {
				slot4.setStack(null);
			} else {
				slot4.markDirty();
			}

			if (itemStack5.count == ((ItemStack)object).count) {
				return null;
			}

			slot4.onTakeItem(itemStack5);
		}

		return (ItemStack)object;
	}
}
