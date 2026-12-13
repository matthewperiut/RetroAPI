package net.minecraft.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.SERVER)
class LongObjectHashMapEntry<V> {
	final long key;
	V value;
	LongObjectHashMapEntry<V> next;
	final int hash;

	LongObjectHashMapEntry(int hash, long key, V value, LongObjectHashMapEntry<V> next) {
		this.value = (V)value;
		this.next = next;
		this.key = key;
		this.hash = hash;
	}

	public final long getKey() {
		return this.key;
	}

	public final V getValue() {
		return this.value;
	}

	@Override
	public final boolean equals(Object object) {
		if (!(object instanceof LongObjectHashMapEntry)) {
			return false;
		}

		LongObjectHashMapEntry longObjectHashMapEntry = (LongObjectHashMapEntry)object;
		Long long3 = this.getKey();
		Long long4 = longObjectHashMapEntry.getKey();
		if (long3 == long4 || long3 != null && long3.equals(long4)) {
			Object object5 = this.getValue();
			Object object6 = longObjectHashMapEntry.getValue();
			if (object5 == object6 || object5 != null && object5.equals(object6)) {
				return true;
			}
		}

		return false;
	}

	@Override
	public final int hashCode() {
		return LongObjectHashMap.synthHash(this.key);
	}

	@Override
	public final String toString() {
		return this.getKey() + "=" + this.getValue();
	}
}
