package net.minecraft.screen;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipeManager;
import net.minecraft.screen.slot.CraftingResultSlot;
import net.minecraft.screen.slot.Slot;

public class PlayerScreenHandler extends ScreenHandler {
	public CraftingInventory craftingInput = new CraftingInventory(this, 2, 2);
	public Inventory craftingResult = new CraftingResultInventory();
	public boolean isLocal = false;

	public PlayerScreenHandler(PlayerInventory inventory) {
		this(inventory, true);
	}

	public PlayerScreenHandler(PlayerInventory inventory, boolean isLocal) {
		this.isLocal = (boolean)isLocal;
		this.addSlot(new CraftingResultSlot(inventory.player, this.craftingInput, this.craftingResult, 0, 144, 36));

		for (int i = 0; i < 2; i++) {
			for (int j = 0; j < 2; j++) {
				this.addSlot(new Slot(this.craftingInput, j + i * 2, 88 + j * 18, 26 + i * 18));
			}
		}

		for (int var5 = 0; var5 < 4; var5++) {
			final int k = var5;
			this.addSlot(new Slot(inventory, inventory.size() - 1 - var5, 8, 8 + var5 * 18) {
				@Override
				public int getMaxItemCount() {
					return 1;
				}

				@Override
				public boolean canInsert(ItemStack stack) {
					if (stack.getItem() instanceof ArmorItem) {
						return ((ArmorItem)stack.getItem()).equipmentSlot == k;
					} else {
						return stack.getItem().id == Block.PUMPKIN.id ? k == 0 : false;
					}
				}
			});
		}

		for (int var6 = 0; var6 < 3; var6++) {
			for (int l = 0; l < 9; l++) {
				this.addSlot(new Slot(inventory, l + (var6 + 1) * 9, 8 + l * 18, 84 + var6 * 18));
			}
		}

		for (int var7 = 0; var7 < 9; var7++) {
			this.addSlot(new Slot(inventory, var7, 8 + var7 * 18, 142));
		}

		this.onSlotUpdate(this.craftingInput);
	}

	@Override
	public void onSlotUpdate(Inventory inventory) {
		this.craftingResult.setStack(0, CraftingRecipeManager.getInstance().craft(this.craftingInput));
	}

	@Override
	public void onClosed(PlayerEntity player) {
		super.onClosed(player);

		for (int i = 0; i < 4; i++) {
			ItemStack itemStack = this.craftingInput.getStack(i);
			if (itemStack != null) {
				player.dropItem(itemStack);
				this.craftingInput.setStack(i, null);
			}
		}
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return true;
	}

	@Override
	public ItemStack quickMove(int slot) {
		Object object = null;
		Slot slot4 = this.slots.get(slot);
		if (slot4 != null && slot4.hasStack()) {
			ItemStack itemStack5 = slot4.getStack();
			object = itemStack5.copy();
			if (slot == 0) {
				this.insertItem(itemStack5, 9, 45, true);
			} else if (slot >= 9 && slot < 36) {
				this.insertItem(itemStack5, 36, 45, false);
			} else if (slot >= 36 && slot < 45) {
				this.insertItem(itemStack5, 9, 36, false);
			} else {
				this.insertItem(itemStack5, 9, 45, false);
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
