package net.minecraft.screen;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

public class GenericContainerScreenHandler extends ScreenHandler {
	private Inventory inventory;
	private int rows;

	public GenericContainerScreenHandler(Inventory playerInventory, Inventory inventory) {
		this.inventory = inventory;
		this.rows = inventory.size() / 9;
		int i = (this.rows - 4) * 18;

		for (int j = 0; j < this.rows; j++) {
			for (int k = 0; k < 9; k++) {
				this.addSlot(new Slot(inventory, k + j * 9, 8 + k * 18, 18 + j * 18));
			}
		}

		for (int var6 = 0; var6 < 3; var6++) {
			for (int l = 0; l < 9; l++) {
				this.addSlot(new Slot(playerInventory, l + var6 * 9 + 9, 8 + l * 18, 103 + var6 * 18 + i));
			}
		}

		for (int var7 = 0; var7 < 9; var7++) {
			this.addSlot(new Slot(playerInventory, var7, 8 + var7 * 18, 161 + i));
		}
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return this.inventory.canPlayerUse(player);
	}

	@Override
	public ItemStack quickMove(int slot) {
		Object object = null;
		Slot slot4 = this.slots.get(slot);
		if (slot4 != null && slot4.hasStack()) {
			ItemStack itemStack5 = slot4.getStack();
			object = itemStack5.copy();
			if (slot < this.rows * 9) {
				this.insertItem(itemStack5, this.rows * 9, this.slots.size(), true);
			} else {
				this.insertItem(itemStack5, 0, this.rows * 9, false);
			}

			if (itemStack5.count == 0) {
				slot4.setStack(null);
			} else {
				slot4.markDirty();
			}
		}

		return (ItemStack)object;
	}
}
