package net.minecraft.world.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtShort;
import net.minecraft.world.PersistentState;

public class PersistentStateManager {
	private WorldStorage storage;
	private Map<String, PersistentState> loadedStatesById = new HashMap<>();
	private List<PersistentState> loadedStates = new ArrayList<>();
	private Map<String, Short> idCounts = new HashMap<>();

	public PersistentStateManager(WorldStorage storage) {
		this.storage = storage;
		this.loadIdCounts();
	}

	public <T extends PersistentState> T getOrCreate(Class<T> stateClass, String id) {
		PersistentState persistentState = this.loadedStatesById.get(id);
		if (persistentState != null) {
			return (T)persistentState;
		}

		if (this.storage != null) {
			try {
				File file = this.storage.getWorldPropertiesFile(id);
				if (file != null && file.exists()) {
					try {
						persistentState = (PersistentState)stateClass.getConstructor(String.class).newInstance(id);
					} catch (Exception exception6) {
						throw new RuntimeException("Failed to instantiate " + stateClass.toString(), exception6);
					}

					FileInputStream fileInputStream = new FileInputStream(file);
					NbtCompound nbtCompound = NbtIo.readCompressed(fileInputStream);
					fileInputStream.close();
					persistentState.readNbt(nbtCompound.getCompound("data"));
				}
			} catch (Exception exception5) {
				exception5.printStackTrace();
			}
		}

		if (persistentState != null) {
			this.loadedStatesById.put(id, persistentState);
			this.loadedStates.add(persistentState);
		}

		return (T)persistentState;
	}

	public void set(String id, PersistentState state) {
		if (state == null) {
			throw new RuntimeException("Can't set null data");
		}

		if (this.loadedStatesById.containsKey(id)) {
			this.loadedStates.remove(this.loadedStatesById.remove(id));
		}

		this.loadedStatesById.put(id, state);
		this.loadedStates.add(state);
	}

	public void save() {
		for (int i = 0; i < this.loadedStates.size(); i++) {
			PersistentState persistentState = this.loadedStates.get(i);
			if (persistentState.isDirty()) {
				this.save(persistentState);
				persistentState.setDirty(false);
			}
		}
	}

	private void save(PersistentState state) {
		if (this.storage != null) {
			try {
				File file = this.storage.getWorldPropertiesFile(state.id);
				if (file != null) {
					NbtCompound nbtCompound5 = new NbtCompound();
					state.writeNbt(nbtCompound5);
					NbtCompound nbtCompound6 = new NbtCompound();
					nbtCompound6.put("data", nbtCompound5);
					FileOutputStream fileOutputStream = new FileOutputStream(file);
					NbtIo.writeCompressed(nbtCompound6, fileOutputStream);
					fileOutputStream.close();
				}
			} catch (Exception exception) {
				exception.printStackTrace();
			}
		}
	}

	private void loadIdCounts() {
		try {
			this.idCounts.clear();
			if (this.storage == null) {
				return;
			}

			File file = this.storage.getWorldPropertiesFile("idcounts");
			if (file != null && file.exists()) {
				DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file));
				NbtCompound nbtCompound = NbtIo.read(dataInputStream);
				dataInputStream.close();

				for (NbtElement nbtElement : nbtCompound.values()) {
					if (nbtElement instanceof NbtShort) {
						NbtShort nbtShort = (NbtShort)nbtElement;
						String string = nbtShort.getKey();
						int i = nbtShort.value;
						this.idCounts.put(string, Short.valueOf((short)i));
					}
				}
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	public int getIdCount(String id) {
		Short short2 = this.idCounts.get(id);
		if (short2 == null) {
			short2 = (short)0;
		} else {
			short2 = (short)(short2 + 1);
		}

		this.idCounts.put(id, short2);
		if (this.storage == null) {
			return short2;
		}

		try {
			File file = this.storage.getWorldPropertiesFile("idcounts");
			if (file != null) {
				NbtCompound nbtCompound = new NbtCompound();

				for (String string : this.idCounts.keySet()) {
					int i = this.idCounts.get(string);
					nbtCompound.putShort(string, (short)i);
				}

				DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file));
				NbtIo.write(nbtCompound, dataOutputStream);
				dataOutputStream.close();
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}

		return short2;
	}
}
