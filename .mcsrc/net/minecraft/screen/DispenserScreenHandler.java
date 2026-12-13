package net.minecraft.screen;

import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.slot.Slot;

public class DispenserScreenHandler extends ScreenHandler {
	private DispenserBlockEntity dispenserBlockEntity;

	public DispenserScreenHandler(Inventory playerInventory, DispenserBlockEntity dispenserBlockEntity) {
		this.dispenserBlockEntity = dispenserBlockEntity;

		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				this.addSlot(new Slot(dispenserBlockEntity, j + i * 3, 62 + j * 18, 17 + i * 18));
			}
		}

		for (int var5 = 0; var5 < 3; var5++) {
			for (int k = 0; k < 9; k++) {
				this.addSlot(new Slot(playerInventory, k + var5 * 9 + 9, 8 + k * 18, 84 + var5 * 18));
			}
		}

		for (int var6 = 0; var6 < 9; var6++) {
			this.addSlot(new Slot(playerInventory, var6, 8 + var6 * 18, 142));
		}
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return this.dispenserBlockEntity.canPlayerUse(player);
	}
}
