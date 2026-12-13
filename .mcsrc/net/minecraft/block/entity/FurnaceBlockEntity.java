package net.minecraft.block.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.FurnaceBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.recipe.SmeltingRecipeManager;

public class FurnaceBlockEntity extends BlockEntity implements Inventory {
	private ItemStack[] inventory = new ItemStack[3];
	public int burnTime = 0;
	public int fuelTime = 0;
	public int cookTime = 0;

	@Override
	public int size() {
		return this.inventory.length;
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
				return itemStack3;
			}

			ItemStack itemStack4 = this.inventory[slot].split(amount);
			if (this.inventory[slot].count == 0) {
				this.inventory[slot] = null;
			}

			return itemStack4;
		} else {
			return null;
		}
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		this.inventory[slot] = stack;
		if (stack != null && stack.count > this.getMaxCountPerStack()) {
			stack.count = this.getMaxCountPerStack();
		}
	}

	@Override
	public String getName() {
		return "Furnace";
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		NbtList nbtList = nbt.getList("Items");
		this.inventory = new ItemStack[this.size()];

		for (int i = 0; i < nbtList.size(); i++) {
			NbtCompound nbtCompound = (NbtCompound)nbtList.get(i);
			int j = nbtCompound.getByte("Slot");
			if (j >= 0 && j < this.inventory.length) {
				this.inventory[j] = new ItemStack(nbtCompound);
			}
		}

		this.burnTime = nbt.getShort("BurnTime");
		this.cookTime = nbt.getShort("CookTime");
		this.fuelTime = this.getFuelTime(this.inventory[1]);
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putShort("BurnTime", (short)this.burnTime);
		nbt.putShort("CookTime", (short)this.cookTime);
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

	@Environment(EnvType.CLIENT)
	public int getCookTimeDelta(int multiplier) {
		return this.cookTime * multiplier / 200;
	}

	@Environment(EnvType.CLIENT)
	public int getFuelTimeDelta(int multiplier) {
		if (this.fuelTime == 0) {
			this.fuelTime = 200;
		}

		return this.burnTime * multiplier / this.fuelTime;
	}

	public boolean isBurning() {
		return this.burnTime > 0;
	}

	@Override
	public void tick() {
		int i = this.burnTime > 0 ? 1 : 0;
		int j = 0;
		if (this.burnTime > 0) {
			this.burnTime--;
		}

		if (!this.world.isRemote) {
			if (this.burnTime == 0 && this.canAcceptRecipeOutput()) {
				this.fuelTime = this.burnTime = this.getFuelTime(this.inventory[1]);
				if (this.burnTime > 0) {
					j = 1;
					if (this.inventory[1] != null) {
						this.inventory[1].count--;
						if (this.inventory[1].count == 0) {
							this.inventory[1] = null;
						}
					}
				}
			}

			if (this.isBurning() && this.canAcceptRecipeOutput()) {
				this.cookTime++;
				if (this.cookTime == 200) {
					this.cookTime = 0;
					this.craftRecipe();
					j = 1;
				}
			} else {
				this.cookTime = 0;
			}

			if (i != (this.burnTime > 0 ? 1 : 0)) {
				j = 1;
				FurnaceBlock.updateLitState(this.burnTime > 0, this.world, this.x, this.y, this.z);
			}
		}

		if (j != 0) {
			this.markDirty();
		}
	}

	private boolean canAcceptRecipeOutput() {
		if (this.inventory[0] == null) {
			return false;
		} else {
			ItemStack itemStack = SmeltingRecipeManager.getInstance().craft(this.inventory[0].getItem().id);
			if (itemStack == null) {
				return false;
			} else if (this.inventory[2] == null) {
				return true;
			} else if (!this.inventory[2].isItemEqual(itemStack)) {
				return false;
			} else {
				return this.inventory[2].count < this.getMaxCountPerStack() && this.inventory[2].count < this.inventory[2].getMaxCount()
					? true
					: this.inventory[2].count < itemStack.getMaxCount();
			}
		}
	}

	public void craftRecipe() {
		if (this.canAcceptRecipeOutput()) {
			ItemStack itemStack = SmeltingRecipeManager.getInstance().craft(this.inventory[0].getItem().id);
			if (this.inventory[2] == null) {
				this.inventory[2] = itemStack.copy();
			} else if (this.inventory[2].itemId == itemStack.itemId) {
				this.inventory[2].count++;
			}

			this.inventory[0].count--;
			if (this.inventory[0].count <= 0) {
				this.inventory[0] = null;
			}
		}
	}

	private int getFuelTime(ItemStack itemStack) {
		if (itemStack == null) {
			return 0;
		} else {
			int i = itemStack.getItem().id;
			if (i < 256 && Block.BLOCKS[i].material == Material.WOOD) {
				return 300;
			} else if (i == Item.STICK.id) {
				return 100;
			} else if (i == Item.COAL.id) {
				return 1600;
			} else if (i == Item.LAVA_BUCKET.id) {
				return 20000;
			} else {
				return i == Block.SAPLING.id ? 100 : 0;
			}
		}
	}

	@Override
	public boolean canPlayerUse(PlayerEntity player) {
		return this.world.getBlockEntity(this.x, this.y, this.z) != this ? false : !(player.getSquaredDistance(this.x + 0.5, this.y + 0.5, this.z + 0.5) > 64.0);
	}
}
