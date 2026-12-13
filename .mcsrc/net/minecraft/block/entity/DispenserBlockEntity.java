package net.minecraft.block.entity;

import java.util.Random;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

public class DispenserBlockEntity extends BlockEntity implements Inventory {
	private ItemStack[] inventory = new ItemStack[9];
	private Random random = new Random();

	@Override
	public int size() {
		return 9;
	}

	@Override
	public ItemStack getStack(int slot) {
		return this.inventory[slot];
	}

	@Override
	public ItemStack removeStack(int slot, int amount) {
		if (this.inventory[slot] != null) {
			if (this.inventory[slot].count <= amount) {
				ItemStack itemStack3 = this.inventory[slot];
				this.inventory[slot] = null;
				this.markDirty();
				return itemStack3;
			}

			ItemStack itemStack4 = this.inventory[slot].split(amount);
			if (this.inventory[slot].count == 0) {
				this.inventory[slot] = null;
			}

			this.markDirty();
			return itemStack4;
		} else {
			return null;
		}
	}

	public ItemStack getItemToDispense() {
		int i = -1;
		int j = 1;

		for (int k = 0; k < this.inventory.length; k++) {
			if (this.inventory[k] != null && this.random.nextInt(j++) == 0) {
				i = k;
			}
		}

		return i >= 0 ? this.removeStack(i, 1) : null;
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		this.inventory[slot] = stack;
		if (stack != null && stack.count > this.getMaxCountPerStack()) {
			stack.count = this.getMaxCountPerStack();
		}

		this.markDirty();
	}

	@Override
	public String getName() {
		return "Trap";
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		NbtList nbtList = nbt.getList("Items");
		this.inventory = new ItemStack[this.size()];

		for (int i = 0; i < nbtList.size(); i++) {
			NbtCompound nbtCompound = (NbtCompound)nbtList.get(i);
			int j = nbtCompound.getByte("Slot") & 255;
			if (j >= 0 && j < this.inventory.length) {
				this.inventory[j] = new ItemStack(nbtCompound);
			}
		}
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		NbtList nbtList = new NbtList();

		for (int i = 0; i < this.inventory.length; i++) {
			if (this.inventory[i] != null) {
				NbtCompound nbtCompound = new NbtCompound();
				nbtCompound.putByte("Slot", (byte)i);
				this.inventory[i].writeNbt(nbtCompound);
				nbtList.add(nbtCompound);
			}
		}

		nbt.put("Items", nbtList);
	}

	@Override
	public int getMaxCountPerStack() {
		return 64;
	}

	@Override
	public boolean canPlayerUse(PlayerEntity player) {
		return this.world.getBlockEntity(this.x, this.y, this.z) != this ? false : !(player.getSquaredDistance(this.x + 0.5, this.y + 0.5, this.z + 0.5) > 64.0);
	}
}
