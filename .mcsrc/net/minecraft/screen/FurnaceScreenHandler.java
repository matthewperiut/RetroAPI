package net.minecraft.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.FurnaceOutputSlot;
import net.minecraft.screen.slot.Slot;

public class FurnaceScreenHandler extends ScreenHandler {
	private FurnaceBlockEntity furnaceBlockEntity;
	private int cookTime = 0;
	private int burnTime = 0;
	private int fuelTime = 0;

	public FurnaceScreenHandler(PlayerInventory playerInventory, FurnaceBlockEntity furnaceBlockEntity) {
		this.furnaceBlockEntity = furnaceBlockEntity;
		this.addSlot(new Slot(furnaceBlockEntity, 0, 56, 17));
		this.addSlot(new Slot(furnaceBlockEntity, 1, 56, 53));
		this.addSlot(new FurnaceOutputSlot(playerInventory.player, furnaceBlockEntity, 2, 116, 35));

		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 9; j++) {
				this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
			}
		}

		for (int var5 = 0; var5 < 9; var5++) {
			this.addSlot(new Slot(playerInventory, var5, 8 + var5 * 18, 142));
		}
	}

	@Environment(EnvType.SERVER)
	@Override
	public void addListener(ScreenHandlerListener listener) {
		super.addListener(listener);
		listener.onPropertyUpdate(this, 0, this.furnaceBlockEntity.cookTime);
		listener.onPropertyUpdate(this, 1, this.furnaceBlockEntity.burnTime);
		listener.onPropertyUpdate(this, 2, this.furnaceBlockEntity.fuelTime);
	}

	@Override
	public void sendContentUpdates() {
		super.sendContentUpdates();

		for (int i = 0; i < this.listeners.size(); i++) {
			ScreenHandlerListener screenHandlerListener = this.listeners.get(i);
			if (this.cookTime != this.furnaceBlockEntity.cookTime) {
				screenHandlerListener.onPropertyUpdate(this, 0, this.furnaceBlockEntity.cookTime);
			}

			if (this.burnTime != this.furnaceBlockEntity.burnTime) {
				screenHandlerListener.onPropertyUpdate(this, 1, this.furnaceBlockEntity.burnTime);
			}

			if (this.fuelTime != this.furnaceBlockEntity.fuelTime) {
				screenHandlerListener.onPropertyUpdate(this, 2, this.furnaceBlockEntity.fuelTime);
			}
		}

		this.cookTime = this.furnaceBlockEntity.cookTime;
		this.burnTime = this.furnaceBlockEntity.burnTime;
		this.fuelTime = this.furnaceBlockEntity.fuelTime;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setProperty(int id, int value) {
		if (id == 0) {
			this.furnaceBlockEntity.cookTime = value;
		}

		if (id == 1) {
			this.furnaceBlockEntity.burnTime = value;
		}

		if (id == 2) {
			this.furnaceBlockEntity.fuelTime = value;
		}
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return this.furnaceBlockEntity.canPlayerUse(player);
	}

	@Override
	public ItemStack quickMove(int slot) {
		Object object = null;
		Slot slot4 = this.slots.get(slot);
		if (slot4 != null && slot4.hasStack()) {
			ItemStack itemStack5 = slot4.getStack();
			object = itemStack5.copy();
			if (slot == 2) {
				this.insertItem(itemStack5, 3, 39, true);
			} else if (slot >= 3 && slot < 30) {
				this.insertItem(itemStack5, 30, 39, false);
			} else if (slot >= 30 && slot < 39) {
				this.insertItem(itemStack5, 3, 30, false);
			} else {
				this.insertItem(itemStack5, 3, 39, false);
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
