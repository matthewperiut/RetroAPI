package net.minecraft.entity.player;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

public class PlayerInventory implements Inventory {
	public ItemStack[] main = new ItemStack[36];
	public ItemStack[] armor = new ItemStack[4];
	public int selectedSlot = 0;
	public PlayerEntity player;
	private ItemStack cursorStack;
	public boolean dirty = false;

	public PlayerInventory(PlayerEntity player) {
		this.player = player;
	}

	public ItemStack getSelectedItem() {
		return this.selectedSlot < 9 && this.selectedSlot >= 0 ? this.main[this.selectedSlot] : null;
	}

	@Environment(EnvType.SERVER)
	public static int getHotbarSize() {
		return 9;
	}

	private int indexOf(int itemId) {
		for (int i = 0; i < this.main.length; i++) {
			if (this.main[i] != null && this.main[i].itemId == itemId) {
				return i;
			}
		}

		return -1;
	}

	private int indexOf(ItemStack stack) {
		for (int i = 0; i < this.main.length; i++) {
			if (this.main[i] != null
				&& this.main[i].itemId == stack.itemId
				&& this.main[i].isStackable()
				&& this.main[i].count < this.main[i].getMaxCount()
				&& this.main[i].count < this.getMaxCountPerStack()
				&& (!this.main[i].hasSubtypes() || this.main[i].getDamage() == stack.getDamage())) {
				return i;
			}
		}

		return -1;
	}

	private int getEmptySlot() {
		for (int i = 0; i < this.main.length; i++) {
			if (this.main[i] == null) {
				return i;
			}
		}

		return -1;
	}

	@Environment(EnvType.CLIENT)
	public void setHeldItem(int itemId, boolean testInteractionManager) {
		int i = this.indexOf(itemId);
		if (i >= 0 && i < 9) {
			this.selectedSlot = i;
		}
	}

	@Environment(EnvType.CLIENT)
	public void scrollInHotbar(int direction) {
		if (direction > 0) {
			direction = 1;
		}

		if (direction < 0) {
			direction = -1;
		}

		this.selectedSlot -= direction;

		while (this.selectedSlot < 0) {
			this.selectedSlot += 9;
		}

		while (this.selectedSlot >= 9) {
			this.selectedSlot -= 9;
		}
	}

	private int combineStacks(ItemStack stack) {
		int i = stack.itemId;
		int j = stack.count;
		int k = this.indexOf(stack);
		if (k < 0) {
			k = this.getEmptySlot();
		}

		if (k < 0) {
			return j;
		}

		if (this.main[k] == null) {
			this.main[k] = new ItemStack(i, 0, stack.getDamage());
		}

		int l = j;
		if (l > this.main[k].getMaxCount() - this.main[k].count) {
			l = this.main[k].getMaxCount() - this.main[k].count;
		}

		if (l > this.getMaxCountPerStack() - this.main[k].count) {
			l = this.getMaxCountPerStack() - this.main[k].count;
		}

		if (l == 0) {
			return j;
		}

		j -= l;
		this.main[k].count += l;
		this.main[k].bobbingAnimationTime = 5;
		return j;
	}

	public void inventoryTick() {
		for (int i = 0; i < this.main.length; i++) {
			if (this.main[i] != null) {
				this.main[i].inventoryTick(this.player.world, this.player, i, this.selectedSlot == i);
			}
		}
	}

	public boolean remove(int itemId) {
		int i = this.indexOf(itemId);
		if (i < 0) {
			return false;
		}

		if (--this.main[i].count <= 0) {
			this.main[i] = null;
		}

		return true;
	}

	public boolean addStack(ItemStack stack) {
		if (stack.isDamaged()) {
			int j = this.getEmptySlot();
			if (j >= 0) {
				this.main[j] = ItemStack.clone(stack);
				this.main[j].bobbingAnimationTime = 5;
				stack.count = 0;
				return true;
			} else {
				return false;
			}
		} else {
			int i;
			do {
				i = stack.count;
				stack.count = this.combineStacks(stack);
			} while (stack.count > 0 && stack.count < i);

			return stack.count < i;
		}
	}

	@Override
	public ItemStack removeStack(int slot, int amount) {
		ItemStack[] itemStacks = this.main;
		if (slot >= this.main.length) {
			itemStacks = this.armor;
			slot -= this.main.length;
		}

		if (itemStacks[slot] != null) {
			if (itemStacks[slot].count <= amount) {
				ItemStack itemStack4 = itemStacks[slot];
				itemStacks[slot] = null;
				return itemStack4;
			}

			ItemStack itemStack5 = itemStacks[slot].split(amount);
			if (itemStacks[slot].count == 0) {
				itemStacks[slot] = null;
			}

			return itemStack5;
		} else {
			return null;
		}
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		ItemStack[] itemStacks = this.main;
		if (slot >= itemStacks.length) {
			slot -= itemStacks.length;
			itemStacks = this.armor;
		}

		itemStacks[slot] = stack;
	}

	public float getStrengthOnBlock(Block block) {
		float f = 1.0F;
		if (this.main[this.selectedSlot] != null) {
			f *= this.main[this.selectedSlot].getMiningSpeedMultiplier(block);
		}

		return f;
	}

	public NbtList writeNbt(NbtList nbt) {
		for (int i = 0; i < this.main.length; i++) {
			if (this.main[i] != null) {
				NbtCompound nbtCompound3 = new NbtCompound();
				nbtCompound3.putByte("Slot", (byte)i);
				this.main[i].writeNbt(nbtCompound3);
				nbt.add(nbtCompound3);
			}
		}

		for (int var4 = 0; var4 < this.armor.length; var4++) {
			if (this.armor[var4] != null) {
				NbtCompound nbtCompound4 = new NbtCompound();
				nbtCompound4.putByte("Slot", (byte)(var4 + 100));
				this.armor[var4].writeNbt(nbtCompound4);
				nbt.add(nbtCompound4);
			}
		}

		return nbt;
	}

	public void readNbt(NbtList nbt) {
		this.main = new ItemStack[36];
		this.armor = new ItemStack[4];

		for (int i = 0; i < nbt.size(); i++) {
			NbtCompound nbtCompound = (NbtCompound)nbt.get(i);
			int j = nbtCompound.getByte("Slot") & 255;
			ItemStack itemStack = new ItemStack(nbtCompound);
			if (itemStack.getItem() != null) {
				if (j >= 0 && j < this.main.length) {
					this.main[j] = itemStack;
				}

				if (j >= 100 && j < this.armor.length + 100) {
					this.armor[j - 100] = itemStack;
				}
			}
		}
	}

	@Override
	public int size() {
		return this.main.length + 4;
	}

	@Override
	public ItemStack getStack(int slot) {
		ItemStack[] itemStacks = this.main;
		if (slot >= itemStacks.length) {
			slot -= itemStacks.length;
			itemStacks = this.armor;
		}

		return itemStacks[slot];
	}

	@Override
	public String getName() {
		return "Inventory";
	}

	@Override
	public int getMaxCountPerStack() {
		return 64;
	}

	public int getAttackDamage(Entity entity) {
		ItemStack itemStack = this.getStack(this.selectedSlot);
		return itemStack != null ? itemStack.getAttackDamage(entity) : 1;
	}

	public boolean isUsingEffectiveTool(Block block) {
		if (block.material.isHandHarvestable()) {
			return true;
		}

		ItemStack itemStack = this.getStack(this.selectedSlot);
		return itemStack != null ? itemStack.isSuitableFor(block) : false;
	}

	@Environment(EnvType.CLIENT)
	public ItemStack getArmorStack(int index) {
		return this.armor[index];
	}

	public int getTotalArmorDurability() {
		int i = 0;
		int j = 0;
		int k = 0;

		for (int l = 0; l < this.armor.length; l++) {
			if (this.armor[l] != null && this.armor[l].getItem() instanceof ArmorItem) {
				int m = this.armor[l].getMaxDamage();
				int n = this.armor[l].getDamage2();
				int o = m - n;
				j += o;
				k += m;
				int p = ((ArmorItem)this.armor[l].getItem()).maxProtection;
				i += p;
			}
		}

		return k == 0 ? 0 : (i - 1) * j / k + 1;
	}

	public void damageArmor(int amount) {
		for (int i = 0; i < this.armor.length; i++) {
			if (this.armor[i] != null && this.armor[i].getItem() instanceof ArmorItem) {
				this.armor[i].damage(amount, this.player);
				if (this.armor[i].count == 0) {
					this.armor[i].onRemoved(this.player);
					this.armor[i] = null;
				}
			}
		}
	}

	public void dropInventory() {
		for (int i = 0; i < this.main.length; i++) {
			if (this.main[i] != null) {
				this.player.dropItem(this.main[i], true);
				this.main[i] = null;
			}
		}

		for (int var2 = 0; var2 < this.armor.length; var2++) {
			if (this.armor[var2] != null) {
				this.player.dropItem(this.armor[var2], true);
				this.armor[var2] = null;
			}
		}
	}

	@Override
	public void markDirty() {
		this.dirty = true;
	}

	public void setCursorStack(ItemStack cursorStack) {
		this.cursorStack = cursorStack;
		this.player.onCursorStackChanged(cursorStack);
	}

	public ItemStack getCursorStack() {
		return this.cursorStack;
	}

	@Override
	public boolean canPlayerUse(PlayerEntity player) {
		return this.player.dead ? false : !(player.getSquaredDistance(this.player) > 64.0);
	}

	public boolean contains(ItemStack stack) {
		for (int i = 0; i < this.armor.length; i++) {
			if (this.armor[i] != null && this.armor[i].equals(stack)) {
				return true;
			}
		}

		for (int var3 = 0; var3 < this.main.length; var3++) {
			if (this.main[var3] != null && this.main[var3].equals(stack)) {
				return true;
			}
		}

		return false;
	}
}
