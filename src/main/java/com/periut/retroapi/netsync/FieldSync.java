package com.periut.retroapi.netsync;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Finds the plain fields a modded class declares and turns their values into bytes and back. Pure Java: which
 * superclass ends the search, and the types that need the game (item stacks, entities), are supplied.
 *
 * <p>Synced: primitives and their boxes, strings, enums, arrays of primitives and strings, and whatever a
 * {@link Type} handles. Skipped: static, final, transient and synthetic fields, mixin-added fields, and every other
 * type (lists, maps, the mod's own objects).
 */
public final class FieldSync {

	/** A type this class cannot encode on its own. */
	public interface Type {
		boolean handles(Class<?> fieldType);

		void write(DataOutputStream out, Object value) throws IOException;

		/** The value to store, or {@link #UNRESOLVED} when it names something that is not here yet. */
		Object read(DataInputStream in, Class<?> fieldType) throws IOException;
	}

	public static final Object UNRESOLVED = new Object();

	private static final class Synced {
		final Field field;
		final Type type;
		final String key;

		Synced(Field field, Type type, String key) {
			this.field = field;
			this.type = type;
			this.key = key;
		}
	}

	private final Map<String, Synced> fields = new LinkedHashMap<>();
	private final List<String> unreadable = new ArrayList<>();

	/**
	 * @param type    the class whose instances are synced
	 * @param stop    true for the first superclass whose fields (and everything above it) are left alone
	 * @param exclude field names never synced
	 * @param types   handlers for further field types, tried before the built-in ones
	 */
	public FieldSync(Class<?> type, Predicate<Class<?>> stop, Set<String> exclude, List<Type> types) {
		int depth = 0;
		for (Class<?> c = type; c != null && c != Object.class && !stop.test(c); c = c.getSuperclass(), depth++) {
			Field[] declared;
			try {
				declared = c.getDeclaredFields();
			} catch (LinkageError | RuntimeException missing) {
				// a field whose type is not on this side (a client class, on a dedicated server)
				this.unreadable.add(c.getName());
				continue;
			}
			Arrays.sort(declared, Comparator.comparing(Field::getName));
			for (Field field : declared) {
				int m = field.getModifiers();
				if (Modifier.isStatic(m) || Modifier.isFinal(m) || Modifier.isTransient(m) || field.isSynthetic()
						|| field.getName().indexOf('$') >= 0 || exclude.contains(field.getName())) {
					continue;
				}
				Type handler = null;
				for (Type t : types) {
					if (t.handles(field.getType())) {
						handler = t;
						break;
					}
				}
				if (handler == null && !builtIn(field.getType())) continue;
				try {
					field.setAccessible(true);
				} catch (RuntimeException inaccessible) {
					continue;
				}
				String key = "f" + depth + ":" + field.getName();
				this.fields.put(key, new Synced(field, handler, key));
			}
		}
	}

	/** Classes whose fields could not be listed, and so are not synced. */
	public List<String> unreadable() {
		return this.unreadable;
	}

	public Set<String> keys() {
		return this.fields.keySet();
	}

	private static boolean builtIn(Class<?> t) {
		if (t.isArray()) {
			Class<?> c = t.getComponentType();
			return c.isPrimitive() || c == String.class;
		}
		return t.isPrimitive() || t == String.class || t.isEnum() || t == Boolean.class || t == Byte.class
			|| t == Short.class || t == Character.class || t == Integer.class || t == Long.class
			|| t == Float.class || t == Double.class;
	}

	/** Adds every synced field's current value to {@code into}. */
	public void write(Object target, Map<String, byte[]> into) {
		for (Synced s : this.fields.values()) {
			try {
				Object value = s.field.get(target);
				ByteArrayOutputStream bytes = new ByteArrayOutputStream();
				DataOutputStream out = new DataOutputStream(bytes);
				out.writeBoolean(value != null);
				if (value != null) {
					if (s.type != null) s.type.write(out, value);
					else writeValue(out, s.field.getType(), value);
				}
				into.put(s.key, bytes.toByteArray());
			} catch (IOException | IllegalAccessException | RuntimeException skipped) {
				// a value that cannot be written is left out; the client keeps what it has
			}
		}
	}

	/**
	 * Applies the field entries found in {@code entries}. Returns those that named something not here yet, to be
	 * applied again later; unknown keys and unreadable values are ignored.
	 */
	public Map<String, byte[]> read(Object target, Map<String, byte[]> entries) {
		Map<String, byte[]> unresolved = new LinkedHashMap<>();
		for (Map.Entry<String, byte[]> e : entries.entrySet()) {
			Synced s = this.fields.get(e.getKey());
			if (s == null) continue;
			try {
				DataInputStream in = new DataInputStream(new ByteArrayInputStream(e.getValue()));
				Class<?> type = s.field.getType();
				if (!in.readBoolean()) {
					if (!type.isPrimitive()) s.field.set(target, null);
					continue;
				}
				Object value = s.type != null ? s.type.read(in, type) : readValue(in, type);
				if (value == UNRESOLVED) {
					unresolved.put(e.getKey(), e.getValue());
					continue;
				}
				Object old = s.field.get(target);
				if (type.isArray() && old != null && value != null && Array.getLength(old) == Array.getLength(value)) {
					System.arraycopy(value, 0, old, 0, Array.getLength(value)); // others may hold the array
				} else if (value == null || type.isPrimitive() || type.isInstance(value)) {
					s.field.set(target, value);
				}
			} catch (IOException | IllegalAccessException | RuntimeException bad) {
				// version mismatch between the two sides: keep the local value
			}
		}
		return unresolved;
	}

	/** The local values, to put back after something (the class's own read method) has overwritten them. */
	public Object[] save(Object target) {
		List<Object> values = new ArrayList<>();
		for (Synced s : this.fields.values()) {
			try {
				values.add(s.field.get(target));
			} catch (IllegalAccessException e) {
				values.add(null);
			}
		}
		return values.toArray();
	}

	public void restore(Object target, Object[] saved) {
		int i = 0;
		for (Synced s : this.fields.values()) {
			try {
				s.field.set(target, saved[i++]);
			} catch (IllegalAccessException | IllegalArgumentException ignored) {
				// cannot happen for a value read from this field
			}
		}
	}

	private static void writeValue(DataOutputStream out, Class<?> type, Object value) throws IOException {
		if (type.isArray()) {
			int length = Array.getLength(value);
			out.writeInt(length);
			Class<?> c = type.getComponentType();
			for (int i = 0; i < length; i++) {
				Object element = Array.get(value, i);
				out.writeBoolean(element != null);
				if (element != null) writeValue(out, c, element);
			}
		} else if (type == boolean.class || type == Boolean.class) out.writeBoolean((Boolean) value);
		else if (type == byte.class || type == Byte.class) out.writeByte((Byte) value);
		else if (type == short.class || type == Short.class) out.writeShort((Short) value);
		else if (type == char.class || type == Character.class) out.writeChar((Character) value);
		else if (type == int.class || type == Integer.class) out.writeInt((Integer) value);
		else if (type == long.class || type == Long.class) out.writeLong((Long) value);
		else if (type == float.class || type == Float.class) out.writeFloat((Float) value);
		else if (type == double.class || type == Double.class) out.writeDouble((Double) value);
		else if (type == String.class) out.writeUTF((String) value);
		else out.writeUTF(((Enum<?>) value).name());
	}

	private static Object readValue(DataInputStream in, Class<?> type) throws IOException {
		if (type.isArray()) {
			int length = in.readInt();
			if (length < 0 || length > in.available()) throw new IOException("bad array length " + length);
			Class<?> c = type.getComponentType();
			Object array = Array.newInstance(c, length);
			for (int i = 0; i < length; i++) {
				if (in.readBoolean()) Array.set(array, i, readValue(in, c));
			}
			return array;
		}
		if (type == boolean.class || type == Boolean.class) return in.readBoolean();
		if (type == byte.class || type == Byte.class) return in.readByte();
		if (type == short.class || type == Short.class) return in.readShort();
		if (type == char.class || type == Character.class) return in.readChar();
		if (type == int.class || type == Integer.class) return in.readInt();
		if (type == long.class || type == Long.class) return in.readLong();
		if (type == float.class || type == Float.class) return in.readFloat();
		if (type == double.class || type == Double.class) return in.readDouble();
		if (type == String.class) return in.readUTF();
		String name = in.readUTF();
		for (Object constant : type.getEnumConstants()) {
			if (((Enum<?>) constant).name().equals(name)) return constant;
		}
		throw new IOException("no enum constant " + name);
	}
}
