package com.periut.retroapi.storage.test;

import com.periut.retroapi.component.ComponentNbt;
import com.periut.retroapi.component.RetroComponentHolder;
import com.periut.retroapi.component.RetroComponentType;
import com.periut.retroapi.storage.MissingContent;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Offline check: item components whose mod is missing survive a read/write round trip (through real NBT
 * bytes), and missing-content occurrences are counted per namespace. Run by `check`.
 */
public final class MissingContentTest {
	public static void main(String[] args) throws Exception {
		// 1. Unknown components are kept and written back unchanged.
		NbtCompound stackNbt = new NbtCompound();
		NbtCompound components = new NbtCompound();
		components.putInt("gonemod:charge", 1234);
		NbtCompound nested = new NbtCompound();
		nested.putString("owner", "steve");
		components.put("gonemod:bound", nested);
		stackNbt.put("retroapi:components", components);

		FakeHolder holder = new FakeHolder();
		ComponentNbt.read(holder, roundTrip(stackNbt));
		check(holder.components.isEmpty(), "no live components for an unregistered type");
		check(holder.unknown != null, "unknown components kept");

		NbtCompound written = new NbtCompound();
		ComponentNbt.write(holder, written);
		NbtCompound back = roundTrip(written).getCompound("retroapi:components");
		check(back.getInt("gonemod:charge") == 1234, "int component restored");
		check("steve".equals(back.getCompound("gonemod:bound").getString("owner")), "compound component restored");

		// A stack with no unknown components writes nothing.
		NbtCompound empty = new NbtCompound();
		ComponentNbt.write(new FakeHolder(), empty);
		check(!empty.contains("retroapi:components"), "no components tag for a plain stack");

		// 2. Occurrences counted per category + namespace.
		check(MissingContent.count(MissingContent.Category.COMPONENT, "gonemod") == 2, "component count");
		for (int i = 0; i < 10_000; i++) {
			MissingContent.report(MissingContent.Category.BLOCK, "gonemod:ore" + (i % 7));
		}
		MissingContent.report(MissingContent.Category.ITEM, "othermod:thing");
		check(MissingContent.count(MissingContent.Category.BLOCK, "gonemod") == 10_000, "block count");
		check(MissingContent.count(MissingContent.Category.ITEM, "othermod") == 1, "item count");
		MissingContent.logSummary();
		check(MissingContent.count(MissingContent.Category.BLOCK, "gonemod") == 0, "summary resets counts");

		System.out.println("MissingContentTest: PASS");
	}

	private static NbtCompound roundTrip(NbtCompound nbt) throws Exception {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		NbtIo.write(nbt, new DataOutputStream(bytes));
		return NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
	}

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	private static final class FakeHolder implements RetroComponentHolder {
		Map<RetroComponentType<?>, Object> components = new HashMap<>();
		NbtCompound unknown;

		@Override
		public Map<RetroComponentType<?>, Object> retroapi$components() {
			return components;
		}

		@Override
		public void retroapi$setComponents(Map<RetroComponentType<?>, Object> components) {
			this.components = components;
		}

		@Override
		public NbtCompound retroapi$unknownComponents() {
			return unknown;
		}

		@Override
		public void retroapi$setUnknownComponents(NbtCompound unknown) {
			this.unknown = unknown;
		}
	}
}
