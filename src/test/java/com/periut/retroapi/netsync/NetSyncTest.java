package com.periut.retroapi.netsync;

import com.periut.retroapi.entity.EntityRegistration;
import com.periut.retroapi.entity.spawn.RetroEntitySpawnData;
import com.periut.retroapi.entity.RetroSyncedEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.SquidEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Offline: field discovery and encoding, state deltas, and what a registration detects. */
public final class NetSyncTest {
	private static int checks;

	private static void check(boolean ok, String what) {
		checks++;
		if (!ok) throw new AssertionError(what);
	}

	enum Mood { CALM, ANGRY }

	static class VanillaLike {
		int vanillaField = 1;
	}

	static class Base extends VanillaLike {
		protected int charge;
		public Mood mood = Mood.CALM;
	}

	static class Modded extends Base {
		static int shared;
		final int fixed = 3;
		transient int scratch;
		List<String> unsupported;
		Object alsoUnsupported;
		boolean saddled;
		String owner;
		Float boost;
		int[] counts = new int[3];
		String[] names;
		float wing;
		long charge; // hides Base.charge
	}

	private static FieldSync fieldSync(Set<String> exclude) {
		return new FieldSync(Modded.class, c -> c == VanillaLike.class, exclude, List.of());
	}

	private static void fields() {
		FieldSync sync = fieldSync(Set.of("wing"));
		check(sync.keys().equals(Set.of("f0:saddled", "f0:owner", "f0:boost", "f0:counts", "f0:names", "f0:charge",
			"f1:charge", "f1:mood")), "discovered " + sync.keys());

		Modded server = new Modded();
		server.saddled = true;
		server.owner = "Steve";
		server.counts = new int[] {4, 5, 6};
		server.names = new String[] {"a", null};
		server.charge = 1L << 40;
		((Base) server).charge = 7;
		server.mood = Mood.ANGRY;
		server.wing = 9;

		Map<String, byte[]> state = new LinkedHashMap<>();
		sync.write(server, state);
		Modded client = new Modded();
		int[] held = client.counts;
		client.boost = 2.0F; // the server's is null
		check(sync.read(client, state).isEmpty(), "nothing unresolved");
		check(client.saddled && "Steve".equals(client.owner) && client.boost == null, "simple values and null");
		check(client.counts == held && held[2] == 6, "arrays of the same length are filled in place");
		check(client.names.length == 2 && "a".equals(client.names[0]) && client.names[1] == null, "string array");
		check(client.charge == 1L << 40 && ((Base) client).charge == 7, "hidden field keeps both");
		check(client.mood == Mood.ANGRY && client.wing == 0, "enum synced, excluded field not");

		Object[] local = sync.save(client);
		client.saddled = false;
		client.owner = null;
		sync.restore(client, local);
		check(client.saddled && "Steve".equals(client.owner), "save and restore");

		Map<String, byte[]> bad = new LinkedHashMap<>();
		bad.put("f0:saddled", new byte[0]);
		bad.put("f0:counts", new byte[] {1, 127, -1, -1, -1});
		bad.put("f9:gone", new byte[] {1});
		sync.read(client, bad);
		check(client.saddled && client.counts[2] == 6, "bad and unknown entries change nothing");
	}

	private static void references() {
		class Ref {
			Ref() {}
		}
		class Holder {
			Ref target;
		}
		Ref there = new Ref();
		boolean[] arrived = {false};
		FieldSync.Type type = new FieldSync.Type() {
			public boolean handles(Class<?> t) { return t == Ref.class; }
			public void write(java.io.DataOutputStream out, Object value) throws IOException { out.writeInt(1); }
			public Object read(java.io.DataInputStream in, Class<?> t) throws IOException {
				in.readInt();
				return arrived[0] ? there : FieldSync.UNRESOLVED;
			}
		};
		FieldSync sync = new FieldSync(Holder.class, c -> false, Set.of("this"), List.of(type));
		Holder server = new Holder();
		server.target = there;
		Map<String, byte[]> state = new LinkedHashMap<>();
		sync.write(server, state);
		Holder client = new Holder();
		Map<String, byte[]> later = sync.read(client, state);
		check(later.size() == 1 && client.target == null, "a reference that has not arrived is returned");
		arrived[0] = true;
		check(sync.read(client, later).isEmpty() && client.target == there, "and resolves later");
	}

	private static void messages() throws IOException {
		Map<String, byte[]> a = new LinkedHashMap<>();
		a.put("n", new byte[] {1, 2});
		a.put("@v", StateMessage.ofInt(-1));
		Map<String, byte[]> read = StateMessage.read(StateMessage.write(a));
		check(read.keySet().equals(a.keySet()) && StateMessage.toInt(read.get("@v")) == -1, "round trip");
		check(StateMessage.toInt(StateMessage.ofInt(123456789)) == 123456789, "int");
		check(StateMessage.delta(null, a) == a, "no earlier state: everything");
		check(StateMessage.delta(a, read).isEmpty(), "equal bytes: nothing");
		read.put("@v", StateMessage.ofInt(5));
		check(StateMessage.delta(a, read).keySet().equals(Set.of("@v")), "only what changed");
		try {
			StateMessage.read(new byte[] {127, 0, 0, 0});
			check(false, "bad count accepted");
		} catch (IOException expected) {
			checks++;
		}
	}

	abstract static class Plain extends Entity implements RetroEntitySpawnData {
		Plain() { super(null); }
	}

	abstract static class Hooked extends Entity implements RetroSyncedEntity {
		Hooked() { super(null); }
	}

	private static EntityRegistration reg(Class<? extends Entity> type) {
		return new EntityRegistration(NamespacedIdentifiers.from("test", "e"), type);
	}

	private static void tracking(Class<? extends Entity> type, int distance, int period, int velocity) {
		EntityRegistration r = reg(type);
		check(r.getTrackingDistance() == distance && r.getUpdatePeriod() == period && r.getSendVelocity() == velocity,
			type.getSimpleName() + ": " + r.getTrackingDistance() + "," + r.getUpdatePeriod() + "," + r.getSendVelocity());
	}

	private static void registrations() {
		tracking(ZombieEntity.class, 160, 3, EntityRegistration.SEND_VELOCITY_FALSE);
		tracking(SquidEntity.class, 160, 3, EntityRegistration.SEND_VELOCITY_TRUE);
		tracking(ArrowEntity.class, 64, 20, EntityRegistration.SEND_VELOCITY_FALSE);
		tracking(MinecartEntity.class, 160, 5, EntityRegistration.SEND_VELOCITY_TRUE);
		EntityRegistration set = reg(ZombieEntity.class).tracking(80, 3, EntityRegistration.SEND_VELOCITY_UNSET);
		check(set.getTrackingDistance() == 80 && set.getSendVelocity() == EntityRegistration.SEND_VELOCITY_UNSET,
			"explicit tracking wins");

		check(reg(ZombieEntity.class).isLiving() && !reg(ArrowEntity.class).isLiving(), "living detected");
		EntityRegistration zombie = reg(ZombieEntity.class);
		check(zombie.autoSyncs() && zombie.syncsNbt() && zombie.syncsFields(), "sync on by default");
		check(!zombie.autoSync(false).syncsNbt() && !zombie.syncsFields(), "and off when asked");
		EntityRegistration own = reg(Plain.class);
		check(!own.autoSyncs() && !own.syncsNbt() && !own.syncsFields(), "off for a class with its own spawn data");
		check(own.syncFields(true).syncsFields() && !own.syncsNbt(), "one half can be asked for");
		check(zombie.takesRiderInput() && !reg(MinecartEntity.class).takesRiderInput(), "rider input for mobs");
		check(GameValues.isVanilla(ZombieEntity.class) && !GameValues.isVanilla(Plain.class), "vanilla classes told apart");
		EntityRegistration hooked = reg(Hooked.class);
		check(hooked.syncsNbt() && !hooked.syncsFields(), "a sync hook replaces the fields");
	}

	static class OwnPacket extends BlockEntity {
		@Override
		public Packet createUpdatePacket() {
			return new ChatMessagePacket("own");
		}
	}

	static class Silent extends BlockEntity {
	}

	private static void blockEntities() {
		BlockEntityAutoSync.enableByDefault(OwnPacket.class);
		BlockEntityAutoSync.enableByDefault(Silent.class);
		check(BlockEntityAutoSync.isSynced(new Silent()), "registered block entity synced");
		check(!BlockEntityAutoSync.isSynced(new OwnPacket()), "one with its own packet left alone");
		check(BlockEntityAutoSync.configured(new OwnPacket()) != null, "a client still applies what is sent");
		BlockEntityAutoSync.enable(OwnPacket.class);
		check(BlockEntityAutoSync.isSynced(new OwnPacket()), "asked for explicitly");
	}

	public static void main(String[] args) throws IOException {
		fields();
		references();
		messages();
		registrations();
		blockEntities();
		System.out.println("NetSyncTest: " + checks + " checks passed");
	}
}
