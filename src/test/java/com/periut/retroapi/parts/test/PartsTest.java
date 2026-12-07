package com.periut.retroapi.parts.test;

import com.periut.retroapi.commands.test.Tests;
import com.periut.retroapi.parts.Part;
import com.periut.retroapi.parts.PartHost;
import com.periut.retroapi.parts.PartHostBlockEntity;
import com.periut.retroapi.parts.PartSlot;
import com.periut.retroapi.parts.PartType;
import com.periut.retroapi.parts.RetroParts;
import com.periut.retroapi.util.RetroDirection;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.math.Box;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/** Offline checks for the multi-part API: no world, so no block is placed or broken. */
public final class PartsTest {
	private PartsTest() {
	}

	/** BuildCraft-style: joins other pipes of the same family only. */
	static final class Pipe extends Part {
		int family;
		int added;
		int removed;

		@Override public Box getBoundingBox() { return Box.create(0.25, 0.25, 0.25, 0.75, 0.75, 0.75); }
		@Override public boolean canConnect(RetroDirection direction, Part other) {
			return other instanceof Pipe pipe && pipe.family == family;
		}
		@Override public void onAdded() { added++; }
		@Override public void onRemoved() { removed++; }
		@Override public void writeNbt(NbtCompound nbt) { nbt.putInt("family", family); }
		@Override public void readNbt(NbtCompound nbt) { family = nbt.getInt("family"); }
	}

	/** Wants to join everything; must still be refused by a pipe that does not agree. */
	static final class Greedy extends Part {
		@Override public Box getBoundingBox() { return Box.create(0, 0, 0, 1, 0.125, 1); }
		@Override public boolean canConnect(RetroDirection direction, Part other) { return true; }
	}

	public static void run() {
		PartType<Pipe> pipeType = RetroParts.register(NamespacedIdentifiers.from("partstest", "pipe"), Pipe::new);
		PartType<Greedy> greedyType = RetroParts.register(NamespacedIdentifiers.from("partstest", "greedy"), Greedy::new);

		Tests.group("parts add");
		PartHostBlockEntity host = new PartHostBlockEntity();
		Pipe pipe = pipeType.create();
		pipe.family = 7;
		Greedy cover = greedyType.create();
		Tests.check("add centre", host.addPart(PartSlot.CENTER, pipe));
		Tests.check("add face", host.addPart(PartSlot.DOWN, cover));
		Tests.check("slot taken refused", !host.addPart(PartSlot.CENTER, pipeType.create()));
		Tests.check("same part twice refused", !host.addPart(PartSlot.UP, pipe));
		Tests.eq("two parts", 2, host.getParts().size());
		Tests.eq("onAdded once", 1, pipe.added);
		Tests.check("part knows host", pipe.getHost() == host && pipe.getSlot() == PartSlot.CENTER);
		Tests.throwsError("new without type refused", IllegalArgumentException.class,
			() -> host.addPart(PartSlot.UP, new Pipe()));

		Tests.group("parts save/load");
		NbtCompound loadedNbt = roundTrip(host);
		PartHostBlockEntity loaded = new PartHostBlockEntity();
		loaded.readParts(loadedNbt);
		Tests.eq("two parts back", 2, loaded.getParts().size());
		Tests.check("pipe back in centre", loaded.getPart(PartSlot.CENTER) instanceof Pipe);
		Tests.check("cover back on floor", loaded.getPart(PartSlot.DOWN) instanceof Greedy);
		Tests.eq("pipe data back", 7, ((Pipe) loaded.getPart(PartSlot.CENTER)).family);
		Tests.check("loaded part bound", loaded.getPart(PartSlot.CENTER).getHost() == loaded);
		Tests.eq("type kept", pipeType, loaded.getPart(PartSlot.CENTER).getType());

		Tests.group("parts unknown type");
		NbtCompound withUnknown = roundTrip(host);
		NbtCompound stray = new NbtCompound();
		stray.putByte("slot", (byte) PartSlot.EAST.ordinal());
		stray.putString("type", "removedmod:wire");
		stray.put("data", new NbtCompound());
		withUnknown.getList("parts").add(stray);
		PartHostBlockEntity partial = new PartHostBlockEntity();
		partial.readParts(withUnknown);
		Tests.eq("known parts load", 2, partial.getParts().size());
		Tests.eq("unknown part written back", 3, roundTrip(partial).getList("parts").size());

		Tests.group("parts remove");
		Part removed = host.removePart(PartSlot.DOWN, true);
		Tests.check("removed the cover", removed == cover && cover.getHost() == null);
		Tests.check("pipe stays", host.getPart(PartSlot.CENTER) == pipe && host.getParts().size() == 1);
		Tests.check("remove empty slot is null", host.removePart(PartSlot.DOWN, false) == null);
		host.removePart(PartSlot.CENTER, false);
		Tests.eq("onRemoved once", 1, pipe.removed);
		Tests.check("host empty", host.isEmpty());

		Tests.group("parts connect");
		Pipe a = pipeType.create();
		Pipe b = pipeType.create();
		Pipe other = pipeType.create();
		other.family = 1;
		Greedy greedy = greedyType.create();
		for (RetroDirection d : RetroDirection.values()) {
			Tests.check("same family joins " + d, PartHost.connects(a, d, b));
			Tests.eq("symmetric pipe " + d, PartHost.connects(a, d, b), PartHost.connects(b, d.opposite(), a));
			Tests.check("other family refused " + d, !PartHost.connects(a, d, other));
			Tests.check("greedy refused by pipe " + d, !PartHost.connects(greedy, d, a));
			Tests.eq("symmetric greedy " + d, PartHost.connects(greedy, d, a), PartHost.connects(a, d.opposite(), greedy));
		}
		Tests.check("no world, no neighbours", host.getNeighbourParts(RetroDirection.UP).isEmpty());
	}

	private static NbtCompound roundTrip(PartHostBlockEntity host) {
		try {
			NbtCompound nbt = new NbtCompound();
			host.writeParts(nbt);
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			NbtIo.write(nbt, new DataOutputStream(bytes));
			return NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}
}
