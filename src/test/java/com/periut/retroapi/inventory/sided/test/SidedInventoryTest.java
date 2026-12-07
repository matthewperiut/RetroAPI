package com.periut.retroapi.inventory.sided.test;

import com.periut.retroapi.inventory.sided.SidedInventories;
import com.periut.retroapi.inventory.sided.SidedInventory;
import com.periut.retroapi.util.RetroDirection;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

/**
 * Offline check of the sided-inventory rules. Plain {@code main}; the only game classes touched are ItemStack
 * and the vanilla Item table (for max stack size). Exits non-zero on the first failure.
 */
public final class SidedInventoryTest {

	private static final int IRON = 265;
	private static final int GOLD = 266;

	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	/** Furnace-like 4-slot machine: top -> slots 0..1 (gold refused), bottom -> slot 2, sides -> slot 3 (extract only). */
	static class Machine implements SidedInventory {
		final ItemStack[] slots = new ItemStack[4];
		int dirty;

		@Override
		public int getSideStartSlot(RetroDirection side) {
			if (side == null) return 0;
			return switch (side) {
				case UP -> 0;
				case DOWN -> 2;
				default -> 3;
			};
		}

		@Override
		public int getSideSlotCount(RetroDirection side) {
			if (side == null) return 4;
			return side == RetroDirection.UP ? 2 : 1;
		}

		@Override
		public boolean canInsertItem(int slot, ItemStack stack, RetroDirection side) {
			return slot != 3 && stack.itemId != GOLD;
		}

		@Override
		public boolean canExtractItem(int slot, ItemStack stack, RetroDirection side) {
			return slot != 0;
		}

		@Override public int size() { return slots.length; }
		@Override public ItemStack getStack(int slot) { return slots[slot]; }
		@Override public ItemStack removeStack(int slot, int amount) {
			ItemStack s = slots[slot];
			if (s == null) return null;
			if (s.count <= amount) { slots[slot] = null; return s; }
			return s.split(amount);
		}
		@Override public void setStack(int slot, ItemStack stack) { slots[slot] = stack; }
		@Override public String getName() { return "machine"; }
		@Override public int getMaxCountPerStack() { return 64; }
		@Override public void markDirty() { dirty++; }
		@Override public boolean canPlayerUse(PlayerEntity player) { return true; }
	}

	public static void main(String[] args) throws Exception {
		// ItemStack.getMaxCount reads Item.ITEMS; initialise Block first, as the game does, to avoid the
		// Item -> Stats -> Achievements static-init cycle.
		Class.forName("net.minecraft.block.Block");
		Machine m = new Machine();

		// slot ranges
		check("top range", SidedInventories.startSlot(m, RetroDirection.UP) == 0 && SidedInventories.slotCount(m, RetroDirection.UP) == 2);
		check("bottom range", SidedInventories.startSlot(m, RetroDirection.DOWN) == 2 && SidedInventories.slotCount(m, RetroDirection.DOWN) == 1);
		check("null side = whole", SidedInventories.slotCount(m, null) == 4);

		// insert honours range, canInsert, stacking, simulate
		ItemStack iron = new ItemStack(IRON, 100, 0);
		check("simulate", SidedInventories.insert(m, iron, RetroDirection.UP, true) == 100 && m.slots[0] == null && m.dirty == 0);
		check("insert top fills 0..1", SidedInventories.insert(m, iron, RetroDirection.UP, false) == 100);
		check("stack untouched", iron.count == 100);
		check("split 64/36", m.slots[0].count == 64 && m.slots[1].count == 36 && m.slots[2] == null && m.dirty == 1);
		check("top full after 28 more", SidedInventories.insert(m, new ItemStack(IRON, 40, 0), RetroDirection.UP, false) == 28);
		check("canInsert refuses gold", SidedInventories.insert(m, new ItemStack(GOLD, 5, 0), RetroDirection.DOWN, false) == 0);
		check("side slot refuses insert", SidedInventories.insert(m, new ItemStack(IRON, 5, 0), RetroDirection.EAST, false) == 0);
		check("bottom accepts iron", SidedInventories.insert(m, new ItemStack(IRON, 5, 0), RetroDirection.DOWN, false) == 5);
		check("damage differs: no merge", SidedInventories.insert(m, new ItemStack(IRON, 1, 3), RetroDirection.DOWN, false) == 0);

		// extract honours range and canExtract
		check("top: slot 0 locked, slot 1 gives", SidedInventories.extract(m, RetroDirection.UP, 10, null, false).count == 10
			&& m.slots[0].count == 64 && m.slots[1].count == 54);
		ItemStack sim = SidedInventories.extract(m, RetroDirection.DOWN, 64, null, true);
		check("simulated extract", sim.count == 5 && sim.itemId == IRON && m.slots[2].count == 5);
		check("filter rejects", SidedInventories.extract(m, RetroDirection.DOWN, 64, s -> s.itemId == GOLD, false) == null);
		check("extract empties slot", SidedInventories.extract(m, RetroDirection.DOWN, 64, null, false).count == 5 && m.slots[2] == null);
		check("empty side gives null", SidedInventories.extract(m, RetroDirection.EAST, 64, null, false) == null);
		m.slots[3] = new ItemStack(GOLD, 3, 0);
		check("side extracts slot 3", SidedInventories.extract(m, RetroDirection.WEST, 64, null, false).count == 3);

		// broken / unknown sides are handled, not thrown
		SidedInventory broken = new Machine() {
			@Override public int getSideStartSlot(RetroDirection side) { return side == RetroDirection.NORTH ? -1 : 9; }
		};
		check("negative start = no slots", SidedInventories.slotCount(broken, RetroDirection.NORTH) == 0);
		check("start past end = no slots", SidedInventories.insert(broken, new ItemStack(IRON, 1, 0), RetroDirection.UP, false) == 0);
		check("fromFace out of range", RetroDirection.fromFace(-1) == RetroDirection.DOWN);
		check("null inventory", SidedInventories.insert(null, iron, RetroDirection.UP, false) == 0
			&& SidedInventories.extract(null, RetroDirection.UP, 1, null, false) == null);

		System.out.println("sided inventory: PASS (" + checks + " checks)");
	}
}
