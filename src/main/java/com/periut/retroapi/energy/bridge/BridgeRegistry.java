package com.periut.retroapi.energy.bridge;

import com.periut.retroapi.energy.EnergyLookup;
import com.periut.retroapi.energy.EnergyStorage;
import com.periut.retroapi.energy.EnergyUnits;
import com.periut.retroapi.util.RetroDirection;
import net.minecraft.block.Block;
import net.minecraft.world.World;

/**
 * Routes the foreign energy shapes ({@link IEnergySinkBridge}, {@link IPowerReceptorBridge},
 * {@link IEEPowerNetBridge}, {@link IEnergySourceBridge}) through {@link EnergyStorage}, so an IC2
 * generator can feed a BuildCraft machine and a BC engine an IC2 one, each only through
 * {@link EnergyLookup}.
 *
 * <ul>
 *   <li>Receiving: {@link #register(Block)} makes {@link EnergyLookup} return {@link #storageOf} of the
 *       block entity. Those storages are insert-only (push-based: nothing pulls from a foreign tile).</li>
 *   <li>Sending: a foreign source calls {@link #push} or {@link #emitEnergyFrom} with native units;
 *       the target can be any {@link EnergyStorage}, bridged or native.</li>
 * </ul>
 *
 * <p><b>Rounding</b> never creates energy. Native to E uses {@link EnergyUnits#toE} and E to native
 * {@link EnergyUnits#fromE}, both rounding <em>down</em>. When a crossing must report what it took on the
 * other side (E taken by a sink, native taken from a source), that report is rounded <em>up</em>, so the
 * sending side pays the fraction. Example: 5 E into a BC receptor delivers {@code fromE("bc",5)} = 2 MJ and
 * reports 5 E taken; 3 E delivers 1 MJ and reports 3 E taken (2.5 rounded up), so 0.5 E is lost. With IC2
 * (1.0) nothing is ever lost.
 *
 * <p>Known losses, ported as-is: PowerConverters' Energy Link has an unfixed ~10% loss on top of
 * its 2/5 ratio ({@code PowerConverters.cfg}); BC engines lose overflow because
 * {@code PowerProvider.receiveEnergy} clamps to capacity; EE relays add {@code relayBonus} (a gain, EE-to-EE only).
 */
public final class BridgeRegistry {
	private BridgeRegistry() {
	}

	/**
	 * Makes {@link EnergyLookup} see the bridged block entity of {@code block}. Call from {@code initRetro()}.
	 * Throws if the block already has an energy provider.
	 */
	public static void register(Block block) {
		EnergyLookup.register(block, (world, x, y, z, side) -> storageOf(world.getBlockEntity(x, y, z), side));
	}

	/**
	 * The {@link EnergyStorage} view of a bridged object (normally a block entity), or null if it implements
	 * no receiving bridge. Checked in order: IC2 sink, BC receptor, EE power net.
	 *
	 * @param side the object's own face that energy enters through, or null for the whole storage
	 */
	public static EnergyStorage storageOf(Object tile, RetroDirection side) {
		if (tile instanceof IEnergySinkBridge sink) {
			return new SinkStorage(sink, side);
		}
		if (tile instanceof IPowerReceptorBridge receptor) {
			return new ReceptorStorage(receptor);
		}
		if (tile instanceof IEEPowerNetBridge net) {
			return new EeStorage(net, side);
		}
		return null;
	}

	/**
	 * Pushes native energy out of the block at x, y, z through its face {@code dir}, into whatever
	 * {@link EnergyLookup} finds on the neighbour's facing side. A BC engine calls this with its facing.
	 *
	 * @return native units taken, rounded up from the E accepted (never more than {@code nativeAmount})
	 */
	public static long push(World world, int x, int y, int z, RetroDirection dir, String modId, long nativeAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(nativeAmount);
		EnergyStorage target = EnergyLookup.find(world, x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ, dir.opposite());
		if (target == null || nativeAmount == 0) {
			return 0;
		}
		long accepted = target.insert(EnergyUnits.toE(modId, nativeAmount), simulate);
		return Math.min(nativeAmount, fromECeil(modId, accepted));
	}

	/**
	 * Stand-in for IC2's {@code EnergyNet.emitEnergyFrom(source, amount)}: offers the packet (capped at
	 * {@link IEnergySourceBridge#getMaxEnergyOutput}) to each neighbour the source emits to, in face order.
	 * IC2's cable network, path loss and random split are not modelled; neighbours only.
	 *
	 * @return the amount <b>not</b> emitted, native units (IC2 semantics)
	 */
	public static int emitEnergyFrom(World world, int x, int y, int z, IEnergySourceBridge source, int amount) {
		int left = Math.min(amount, source.getMaxEnergyOutput());
		int over = amount - left;
		for (RetroDirection dir : RetroDirection.values()) {
			if (left <= 0) {
				break;
			}
			if (source.emitsEnergyTo(dir)) {
				left -= (int) push(world, x, y, z, dir, source.modId(), left, false);
			}
		}
		return left + over;
	}

	/** Native units worth {@code e} E, rounded up. Used where the sender must pay a fraction. */
	static long fromECeil(String modId, long e) {
		long n = EnergyUnits.fromE(modId, e);
		return EnergyUnits.toE(modId, n) < e ? n + 1 : n;
	}

	/** E worth {@code n} native units, rounded up. Used where the sender must pay a fraction. */
	static long toECeil(String modId, long n) {
		long e = EnergyUnits.toE(modId, n);
		return EnergyUnits.fromE(modId, e) < n ? e + 1 : e;
	}

	private static int clampInt(long v) {
		return (int) Math.min(v, Integer.MAX_VALUE);
	}

	/** Insert-only base: foreign tiles are never pulled from. */
	private abstract static class InsertOnly implements EnergyStorage {
		@Override
		public boolean supportsExtraction() {
			return false;
		}

		@Override
		public long extract(long maxAmount, boolean simulate) {
			EnergyStorage.checkNotNegative(maxAmount);
			return 0;
		}
	}

	private static final class SinkStorage extends InsertOnly {
		private final IEnergySinkBridge sink;
		private final RetroDirection side;

		SinkStorage(IEnergySinkBridge sink, RetroDirection side) {
			this.sink = sink;
			this.side = side;
		}

		@Override
		public long insert(long maxAmount, boolean simulate) {
			EnergyStorage.checkNotNegative(maxAmount);
			if ((side != null && !sink.acceptsEnergyFrom(side)) || !sink.demandsEnergy()) {
				return 0;
			}
			String id = sink.modId();
			int offer = clampInt(Math.min(EnergyUnits.fromE(id, maxAmount), sink.getMaxSafeInput()));
			if (sink instanceof IEnergyStorageBridge s) {
				offer = Math.min(offer, Math.max(0, s.getCapacity() - s.getStored()));
			}
			if (offer <= 0) {
				return 0;
			}
			int taken = simulate ? offer : offer - sink.injectEnergy(side, offer);
			return Math.min(maxAmount, toECeil(id, Math.max(0, taken)));
		}

		@Override
		public long getAmount() {
			return sink instanceof IEnergyStorageBridge s ? EnergyUnits.toE(s.modId(), s.getStored()) : 0;
		}

		@Override
		public long getCapacity() {
			return sink instanceof IEnergyStorageBridge s ? EnergyUnits.toE(s.modId(), s.getCapacity()) : 0;
		}
	}

	private static final class ReceptorStorage extends InsertOnly {
		private final IPowerReceptorBridge receptor;

		ReceptorStorage(IPowerReceptorBridge receptor) {
			this.receptor = receptor;
		}

		@Override
		public long insert(long maxAmount, boolean simulate) {
			EnergyStorage.checkNotNegative(maxAmount);
			PowerProviderBridge pp = receptor.getPowerProvider();
			if (pp == null || !pp.preConditions(receptor)) {
				return 0;
			}
			String id = receptor.modId();
			long offer = EnergyUnits.fromE(id, maxAmount);
			if (offer <= 0 || offer < pp.minEnergyReceived) {
				return 0;
			}
			int taken = clampInt(Math.min(Math.min(offer, pp.maxEnergyReceived), pp.maxEnergyStored - (long) pp.energyStored));
			if (taken <= 0) {
				return 0;
			}
			if (!simulate) {
				pp.receiveEnergy(taken);
			}
			return Math.min(maxAmount, toECeil(id, taken));
		}

		@Override
		public long getAmount() {
			PowerProviderBridge pp = receptor.getPowerProvider();
			return pp == null ? 0 : EnergyUnits.toE(receptor.modId(), pp.energyStored);
		}

		@Override
		public long getCapacity() {
			PowerProviderBridge pp = receptor.getPowerProvider();
			return pp == null ? 0 : EnergyUnits.toE(receptor.modId(), pp.maxEnergyStored);
		}
	}

	private static final class EeStorage extends InsertOnly {
		private final IEEPowerNetBridge net;
		private final RetroDirection side;

		EeStorage(IEEPowerNetBridge net, RetroDirection side) {
			this.net = net;
			this.side = side;
		}

		@Override
		public long insert(long maxAmount, boolean simulate) {
			EnergyStorage.checkNotNegative(maxAmount);
			String id = net.modId();
			int offer = clampInt(EnergyUnits.fromE(id, maxAmount));
			if (offer <= 0 || !net.receiveEnergy(offer, side, false)) {
				return 0;
			}
			if (!simulate && !net.receiveEnergy(offer, side, true)) {
				return 0;
			}
			return Math.min(maxAmount, toECeil(id, offer));
		}

		@Override
		public long getAmount() {
			return 0;
		}

		@Override
		public long getCapacity() {
			return 0;
		}
	}
}
