package net.minecraft.screen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

public abstract class ScreenHandler {
	public List<ItemStack> trackedStacks = new ArrayList<>();
	public List<Slot> slots = new ArrayList<>();
	public int syncId = 0;
	private short revision = 0;
	protected List<ScreenHandlerListener> listeners = new ArrayList<>();
	private Set<PlayerEntity> players = new HashSet<>();

	protected void addSlot(Slot slot) {
		slot.id = this.slots.size();
		this.slots.add(slot);
		this.trackedStacks.add(null);
	}

	@Environment(EnvType.SERVER)
	public void addListener(ScreenHandlerListener listener) {
		if (this.listeners.contains(listener)) {
			throw new IllegalArgumentException("Listener already listening");
		}

		this.listeners.add(listener);
		listener.onContentsUpdate(this, this.getStacks());
		this.sendContentUpdates();
	}

	@Environment(EnvType.SERVER)
	public List<ItemStack> getStacks() {
		ArrayList arrayList = new ArrayList();

		for (int i = 0; i < this.slots.size(); i++) {
			arrayList.add(this.slots.get(i).getStack());
		}

		return arrayList;
	}

	public void sendContentUpdates() {
		for (int i = 0; i < this.slots.size(); i++) {
			ItemStack itemStack2 = this.slots.get(i).getStack();
			ItemStack itemStack3 = this.trackedStacks.get(i);
			if (!ItemStack.areEqual(itemStack3, itemStack2)) {
				itemStack3 = itemStack2 == null ? null : itemStack2.copy();
				this.trackedStacks.set(i, itemStack3);

				for (int j = 0; j < this.listeners.size(); j++) {
					this.listeners.get(j).onSlotUpdate(this, i, itemStack3);
				}
			}
		}
	}

	@Environment(EnvType.SERVER)
	public Slot getSlot(Inventory inventory, int index) {
		for (int i = 0; i < this.slots.size(); i++) {
			Slot slot = this.slots.get(i);
			if (slot.equals(inventory, index)) {
				return slot;
			}
		}

		return null;
	}

	public Slot getSlot(int index) {
		return this.slots.get(index);
	}

	public ItemStack quickMove(int slot) {
		Slot slot2 = this.slots.get(slot);
		return slot2 != null ? slot2.getStack() : null;
	}

	public ItemStack onSlotClick(int index, int button, boolean shift, PlayerEntity player) {
		Object object5 = null;
		if (button == 0 || button == 1) {
			PlayerInventory playerInventory = player.inventory;
			if (index == -999) {
				if (playerInventory.getCursorStack() != null && index == -999) {
					if (button == 0) {
						player.dropItem(playerInventory.getCursorStack());
						playerInventory.setCursorStack(null);
					}

					if (button == 1) {
						player.dropItem(playerInventory.getCursorStack().split(1));
						if (playerInventory.getCursorStack().count == 0) {
							playerInventory.setCursorStack(null);
						}
					}
				}
			} else if (shift) {
				ItemStack itemStack10 = this.quickMove(index);
				if (itemStack10 != null) {
					int i = itemStack10.count;
					object5 = itemStack10.copy();
					Slot slot14 = this.slots.get(index);
					if (slot14 != null && slot14.getStack() != null) {
						int j = slot14.getStack().count;
						if (j < i) {
							this.onSlotClick(index, button, (boolean)shift, player);
						}
					}
				}
			} else {
				Slot slot11 = this.slots.get(index);
				if (slot11 != null) {
					slot11.markDirty();
					ItemStack itemStack13 = slot11.getStack();
					ItemStack itemStack15 = playerInventory.getCursorStack();
					if (itemStack13 != null) {
						object5 = itemStack13.copy();
					}

					if (itemStack13 == null) {
						if (itemStack15 != null && slot11.canInsert(itemStack15)) {
							int k = button == 0 ? itemStack15.count : 1;
							if (k > slot11.getMaxItemCount()) {
								k = slot11.getMaxItemCount();
							}

							slot11.setStack(itemStack15.split(k));
							if (itemStack15.count == 0) {
								playerInventory.setCursorStack(null);
							}
						}
					} else if (itemStack15 == null) {
						int l = button == 0 ? itemStack13.count : (itemStack13.count + 1) / 2;
						ItemStack itemStack22 = slot11.takeStack(l);
						playerInventory.setCursorStack(itemStack22);
						if (itemStack13.count == 0) {
							slot11.setStack(null);
						}

						slot11.onTakeItem(playerInventory.getCursorStack());
					} else if (slot11.canInsert(itemStack15)) {
						if (itemStack13.itemId != itemStack15.itemId || itemStack13.hasSubtypes() && itemStack13.getDamage() != itemStack15.getDamage()) {
							if (itemStack15.count <= slot11.getMaxItemCount()) {
								ItemStack itemStack19 = itemStack13;
								slot11.setStack(itemStack15);
								playerInventory.setCursorStack(itemStack19);
							}
						} else {
							int m = button == 0 ? itemStack15.count : 1;
							if (m > slot11.getMaxItemCount() - itemStack13.count) {
								m = slot11.getMaxItemCount() - itemStack13.count;
							}

							if (m > itemStack15.getMaxCount() - itemStack13.count) {
								m = itemStack15.getMaxCount() - itemStack13.count;
							}

							itemStack15.split(m);
							if (itemStack15.count == 0) {
								playerInventory.setCursorStack(null);
							}

							itemStack13.count += m;
						}
					} else if (itemStack13.itemId == itemStack15.itemId
						&& itemStack15.getMaxCount() > 1
						&& (!itemStack13.hasSubtypes() || itemStack13.getDamage() == itemStack15.getDamage())) {
						int n = itemStack13.count;
						if (n > 0 && n + itemStack15.count <= itemStack15.getMaxCount()) {
							itemStack15.count += n;
							itemStack13.split(n);
							if (itemStack13.count == 0) {
								slot11.setStack(null);
							}

							slot11.onTakeItem(playerInventory.getCursorStack());
						}
					}
				}
			}
		}

		return (ItemStack)object5;
	}

	public void onClosed(PlayerEntity player) {
		PlayerInventory playerInventory = player.inventory;
		if (playerInventory.getCursorStack() != null) {
			player.dropItem(playerInventory.getCursorStack());
			playerInventory.setCursorStack(null);
		}
	}

	public void onSlotUpdate(Inventory inventory) {
		this.sendContentUpdates();
	}

	@Environment(EnvType.CLIENT)
	public void setStackInSlot(int index, ItemStack stack) {
		this.getSlot(index).setStack(stack);
	}

	@Environment(EnvType.CLIENT)
	public void updateSlotStacks(ItemStack[] stacks) {
		for (int i = 0; i < stacks.length; i++) {
			this.getSlot(i).setStack(stacks[i]);
		}
	}

	@Environment(EnvType.CLIENT)
	public void setProperty(int id, int value) {
	}

	@Environment(EnvType.CLIENT)
	public short nextRevision(PlayerInventory inventory) {
		this.revision++;
		return this.revision;
	}

	@Environment(EnvType.CLIENT)
	public void onAcknowledgementAccepted(short actionType) {
	}

	@Environment(EnvType.CLIENT)
	public void onAcknowledgementDenied(short actionType) {
	}

	@Environment(EnvType.SERVER)
	public boolean canOpen(PlayerEntity player) {
		return !this.players.contains(player);
	}

	@Environment(EnvType.SERVER)
	public void updatePlayerList(PlayerEntity player, boolean remove) {
		if (remove) {
			this.players.remove(player);
		} else {
			this.players.add(player);
		}
	}

	public abstract boolean canUse(PlayerEntity player);

	protected void insertItem(ItemStack stack, int startIndex, int endIndex, boolean fromLast) {
		int i = startIndex;
		if (fromLast) {
			i = endIndex - 1;
		}

		if (stack.isStackable()) {
			while (stack.count > 0 && (!fromLast && i < endIndex || fromLast && i >= startIndex)) {
				Slot slot6 = this.slots.get(i);
				ItemStack itemStack8 = slot6.getStack();
				if (itemStack8 != null && itemStack8.itemId == stack.itemId && (!stack.hasSubtypes() || stack.getDamage() == itemStack8.getDamage())) {
					int j = itemStack8.count + stack.count;
					if (j <= stack.getMaxCount()) {
						stack.count = 0;
						itemStack8.count = j;
						slot6.markDirty();
					} else if (itemStack8.count < stack.getMaxCount()) {
						stack.count = stack.count - (stack.getMaxCount() - itemStack8.count);
						itemStack8.count = stack.getMaxCount();
						slot6.markDirty();
					}
				}

				if (fromLast) {
					i--;
				} else {
					i++;
				}
			}
		}

		if (stack.count > 0) {
			if (fromLast) {
				i = endIndex - 1;
			} else {
				i = startIndex;
			}

			while (!fromLast && i < endIndex || fromLast && i >= startIndex) {
				Slot slot7 = this.slots.get(i);
				ItemStack itemStack9 = slot7.getStack();
				if (itemStack9 == null) {
					slot7.setStack(stack.copy());
					slot7.markDirty();
					stack.count = 0;
					break;
				}

				if (fromLast) {
					i--;
				} else {
					i++;
				}
			}
		}
	}
}
