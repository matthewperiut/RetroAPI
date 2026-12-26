package com.periut.retroapi.energy.test;

import com.periut.retroapi.energy.EnergyLookup;
import com.periut.retroapi.energy.EnergyStorage;
import com.periut.retroapi.energy.EnergyUnits;
import com.periut.retroapi.energy.base.AccumulatingEnergyStorage;
import com.periut.retroapi.energy.bridge.BridgeRegistry;
import com.periut.retroapi.energy.bridge.IElectricItemBridge;
import com.periut.retroapi.energy.bridge.IEEPowerNetBridge;
import com.periut.retroapi.energy.bridge.IEnergySinkBridge;
import com.periut.retroapi.energy.bridge.IPowerReceptorBridge;
import com.periut.retroapi.energy.bridge.PowerProviderBridge;
import com.periut.retroapi.util.RetroDirection;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Offline energy-bridge checks (no world): bc 2.5x, ic2 passthrough, round-down, unknown mod id, stacked batteries.
 * Run from {@link EnergyTest#main}, so {@code ./gradlew energyTest} covers it.
 */
public final class BridgeTest {
	private static int checks = 0;

	public static void main(String[] args) {
		// IC2 sink: 1.0 passthrough
		int[] eu = {0};
		IEnergySinkBridge sink = new IEnergySinkBridge() {
			public String modId() { return "ic2"; }
			public boolean acceptsEnergyFrom(RetroDirection side) { return side != RetroDirection.UP; }
			public boolean demandsEnergy() { return eu[0] < 100; }
			public int injectEnergy(RetroDirection side, int amount) {
				int take = Math.min(amount, 100 - eu[0]);
				eu[0] += take;
				return amount - take;
			}
			public int getMaxSafeInput() { return 32; }
		};
		EnergyStorage ic2 = BridgeRegistry.storageOf(sink, RetroDirection.NORTH);
		eq(32, ic2.insert(50, true), "ic2 simulate clamps to safe input");
		eq(0, eu[0], "ic2 simulate does not inject");
		eq(7, ic2.insert(7, false), "ic2 7 E -> 7 EU");
		eq(7, eu[0], "ic2 passthrough stored");
		eq(0, BridgeRegistry.storageOf(sink, RetroDirection.UP).insert(10, false), "ic2 refused side");

		// BC receptor: 2.5 E per MJ, delivered MJ rounded down, E charged rounded up
		PowerProviderBridge pp = new PowerProviderBridge();
		pp.configure(0, 1, 100, 1, 1000);
		IPowerReceptorBridge receptor = new IPowerReceptorBridge() {
			public String modId() { return "bc"; }
			public PowerProviderBridge getPowerProvider() { return pp; }
			public void doWork() { }
			public int powerRequest() { return 0; }
		};
		EnergyStorage bc = BridgeRegistry.storageOf(receptor, null);
		eq(25, bc.insert(25, false), "bc 25 E -> 10 MJ, 25 E taken");
		eq(10, pp.energyStored, "bc 10 MJ stored");
		eq(5, bc.insert(6, false), "bc 6 E -> 2 MJ (2.4 floored), 5 E taken");
		eq(12, pp.energyStored, "bc fraction not delivered");
		eq(3, bc.insert(3, false), "bc 3 E -> 1 MJ, 3 E taken (2.5 rounded up, 0.5 lost)");
		eq(0, bc.insert(2, false), "bc 2 E -> 0 MJ, nothing taken");
		eq(32, bc.getAmount(), "bc 13 MJ reads 32 E (32.5 floored)");
		eq(25, EnergyUnits.toE("bc", 10), "bc 10 MJ -> 25 E");
		eq(12, EnergyUnits.toE("bc", 5), "bc 5 MJ -> 12 E (12.5 floored)");

		// unknown mod id throws on first crossing
		IEEPowerNetBridge ee = new IEEPowerNetBridge() {
			public String modId() { return "nosuchmod"; }
			public boolean receiveEnergy(int amount, RetroDirection side, boolean doIt) { return true; }
			public int relayBonus() { return 0; }
		};
		throwsIae(() -> BridgeRegistry.storageOf(ee, null).insert(10, false), "unknown mod id throws");

		directInterconnect();
		stackedBatteries();

		System.out.println("BridgeTest: all " + checks + " checks passed");
	}

	/**
	 * Direct EU <-> MJ interconnection (no converter block): an IC2-sized packet stream feeds a BC receptor with
	 * a minimum packet (quarry: min 25 / max 25 MJ) through an {@link AccumulatingEnergyStorage}; MJ pushed
	 * into an IC2 sink arrive at 2.5 E per MJ, never above the sink's safe input; emitter registry by id.
	 */
	private static void directInterconnect() {
		PowerProviderBridge quarry = new PowerProviderBridge();
		quarry.configure(20, 25, 25, 25, 50);
		IPowerReceptorBridge q = new IPowerReceptorBridge() {
			public String modId() { return "bc"; }
			public PowerProviderBridge getPowerProvider() { return quarry; }
			public void doWork() { }
			public int powerRequest() { return 25; }
		};
		EnergyStorage direct = BridgeRegistry.storageOf(q, null);
		eq(0, direct.insert(10, false), "quarry refuses a 10 EU packet (4 MJ < min 25)");
		AccumulatingEnergyStorage acc = new AccumulatingEnergyStorage(() -> direct, 512);
		long taken = 0;
		for (int i = 0; i < 6; i++) {
			taken += acc.insert(10, false);
		}
		eq(60, taken, "accumulator takes six 10 EU packets");
		eq(0, quarry.energyStored, "60 E (24 MJ) still below the quarry minimum");
		eq(10, acc.insert(10, false), "seventh packet");
		eq(25, quarry.energyStored, "70 E -> 25 MJ delivered");
		eq(7, acc.getAmount(), "63 E paid (62.5 rounded up), 7 E kept");
		for (int i = 0; i < 20; i++) {
			acc.insert(10, false);
		}
		eq(50, quarry.energyStored, "quarry fills to its 50 MJ store");
		eq(0, acc.insert(10, false), "full target: accumulator stops buffering");
		eq(0, acc.extract(10, false), "accumulator is insert-only");
		quarry.useEnergy(25, 25, true);
		eq(10, acc.insert(10, false), "room again: buffering resumes");
		eq(0, new AccumulatingEnergyStorage(() -> null, 512).insert(10, false), "no target: nothing taken");

		// MJ -> EU: BC engine pushing 20 MJ (50 E) into an LV IC2 sink: one 32 EU packet, 13 MJ paid (32/2.5 ceil)
		int[] eu = {0};
		IEnergySinkBridge lv = new IEnergySinkBridge() {
			public String modId() { return "ic2"; }
			public boolean acceptsEnergyFrom(RetroDirection side) { return true; }
			public boolean demandsEnergy() { return eu[0] < 10000; }
			public int injectEnergy(RetroDirection side, int amount) { eu[0] += amount; return 0; }
			public int getMaxSafeInput() { return 32; }
		};
		long e = BridgeRegistry.storageOf(lv, RetroDirection.WEST).insert(EnergyUnits.toE("bc", 20), false);
		eq(32, e, "20 MJ into LV sink: 32 E (safe input) taken");
		eq(32, eu[0], "LV sink never gets more than 32 EU per packet");
		eq(13, (long) Math.ceil(e / EnergyUnits.multiplier("bc")), "engine pays 13 MJ for 32 EU");

		// emitter registry (connectivity for source-only faces) is keyed by block id
		int id = 4093;
		eq(0, EnergyLookup.hasEmitter(id) ? 1 : 0, "no emitter before registration");
		EnergyLookup.registerEmitter(id, (world, x, y, z, side) -> side == RetroDirection.UP);
		eq(1, EnergyLookup.hasEmitter(id) ? 1 : 0, "emitter registered");
		eq(0, EnergyLookup.hasProvider(id) ? 1 : 0, "emitter does not imply a storage provider");
		checks++;
		try {
			EnergyLookup.registerEmitter(id, (world, x, y, z, side) -> true);
			throw new AssertionError("second emitter for one id must throw");
		} catch (IllegalStateException expected) {
		}
	}

	/** A 100 EU battery, 32 EU at a time. Keeps the charge itself: stacks have no components without the mixins. */
	private static final class Battery extends Item implements IElectricItemBridge {
		private long stored;

		Battery() { super(4000); }
		public String modId() { return "ic2"; }
		public boolean canProvideEnergy() { return true; }
		public int getMaxCharge() { return 100; }
		public int getTier() { return 1; }
		public int getTransferLimit() { return 32; }
		public long getStoredEnergy(ItemStack stack) { return this.stored; }
		public void setStoredEnergy(ItemStack stack, long amount) { this.stored = amount; }
	}

	/** One battery charges and drains; a stack of them shares one charge and must do neither, as in IC2. */
	private static void stackedBatteries() {
		Battery battery = new Battery();
		ItemStack one = new ItemStack(battery, 1);
		ItemStack two = new ItemStack(battery, 2);
		eq(32, IElectricItemBridge.charge(one, 50, 1, false, false), "one battery takes its transfer limit");
		eq(0, IElectricItemBridge.charge(two, 50, 1, false, false), "a stack of batteries takes nothing");
		eq(0, IElectricItemBridge.discharge(two, 50, 1, false, false), "a stack of batteries gives nothing");
		eq(32, IElectricItemBridge.discharge(one, 50, 1, false, false), "one battery gives it back");
	}

	private static void eq(long expected, long actual, String what) {
		checks++;
		if (expected != actual) {
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
		}
	}

	private static void throwsIae(Runnable r, String what) {
		checks++;
		try {
			r.run();
		} catch (IllegalArgumentException expected) {
			return;
		}
		throw new AssertionError(what + ": expected IllegalArgumentException");
	}
}
