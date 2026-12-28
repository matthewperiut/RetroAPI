package com.periut.retroapi.netsync;

import com.periut.retroapi.RetroAPI;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

/** The game's types for {@link FieldSync}: item stacks, and references to entities by their network id. */
public final class GameValues {
	private GameValues() {}

	/** Finds an entity by id on the receiving side; set by the client. */
	private static IntFunction<Entity> entities = id -> null;

	public static void setEntityLookup(IntFunction<Entity> lookup) {
		entities = lookup;
	}

	public static Entity entity(int id) {
		return entities.apply(id);
	}

	/** Whether a class is the game's own: its fields are vanilla's business. */
	public static boolean isVanilla(Class<?> type) {
		GameJar game = GameJar.GAME;
		CodeSource source = type.getProtectionDomain().getCodeSource();
		if (game.location != null && source != null && source.getLocation() != null) {
			return type.getName().startsWith("net.minecraft.")
				&& game.location.equals(source.getLocation().toExternalForm());
		}
		return type.getName().startsWith("net.minecraft.");
	}

	private static final class GameJar {
		static final GameJar GAME = new GameJar();
		final String location;

		GameJar() {
			CodeSource source = Entity.class.getProtectionDomain().getCodeSource();
			this.location = source == null || source.getLocation() == null ? null : source.getLocation().toExternalForm();
		}
	}

	public static FieldSync fields(Class<?> type, Set<String> excluded) {
		List<FieldSync.Type> types = new ArrayList<>();
		types.add(new Stacks());
		types.add(new EntityRefs());
		FieldSync fields = new FieldSync(type, c -> c == Entity.class || c == BlockEntity.class || isVanilla(c), excluded, types);
		if (!fields.unreadable().isEmpty()) {
			RetroAPI.LOGGER.warn("Cannot list the fields of {} (a field type is missing on this side); they are not synced",
				fields.unreadable());
		}
		return fields;
	}

	public static byte[] bytes(NbtCompound nbt) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(bytes)) {
			NbtIo.write(nbt, out);
		}
		return bytes.toByteArray();
	}

	public static NbtCompound nbt(byte[] data) throws IOException {
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
			return NbtIo.read(in);
		}
	}

	private static void writeStack(DataOutputStream out, ItemStack stack) throws IOException {
		out.writeBoolean(stack != null);
		if (stack == null) return;
		byte[] data = bytes(stack.writeNbt(new NbtCompound()));
		out.writeInt(data.length);
		out.write(data);
	}

	private static ItemStack readStack(DataInputStream in) throws IOException {
		if (!in.readBoolean()) return null;
		int length = in.readInt();
		if (length < 0 || length > in.available()) throw new IOException("bad stack length " + length);
		byte[] data = new byte[length];
		in.readFully(data);
		ItemStack stack = new ItemStack(nbt(data));
		return stack.itemId == 0 ? null : stack;
	}

	private static final class Stacks implements FieldSync.Type {
		@Override
		public boolean handles(Class<?> t) {
			return t == ItemStack.class || t == ItemStack[].class;
		}

		@Override
		public void write(DataOutputStream out, Object value) throws IOException {
			if (value instanceof ItemStack stack) {
				writeStack(out, stack);
			} else {
				ItemStack[] stacks = (ItemStack[]) value;
				out.writeInt(stacks.length);
				for (ItemStack stack : stacks) writeStack(out, stack);
			}
		}

		@Override
		public Object read(DataInputStream in, Class<?> type) throws IOException {
			if (type == ItemStack.class) return readStack(in);
			int length = in.readInt();
			if (length < 0 || length > in.available()) throw new IOException("bad stack count " + length);
			ItemStack[] stacks = new ItemStack[length];
			for (int i = 0; i < length; i++) stacks[i] = readStack(in);
			return stacks;
		}
	}

	private static final class EntityRefs implements FieldSync.Type {
		@Override
		public boolean handles(Class<?> t) {
			return Entity.class.isAssignableFrom(t);
		}

		@Override
		public void write(DataOutputStream out, Object value) throws IOException {
			out.writeInt(((Entity) value).id);
		}

		@Override
		public Object read(DataInputStream in, Class<?> type) throws IOException {
			Entity found = entity(in.readInt());
			return found == null ? FieldSync.UNRESOLVED : found;
		}
	}

	private static final Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** Logs a failure of a modded class once. */
	public static void warnOnce(Class<?> type, String what, Throwable t) {
		if (WARNED.add(type.getName() + what)) {
			RetroAPI.LOGGER.warn("{} failed for {}; skipped from now on", what, type.getName(), t);
		}
	}

	public static boolean failed(Class<?> type, String what) {
		return WARNED.contains(type.getName() + what);
	}
}
