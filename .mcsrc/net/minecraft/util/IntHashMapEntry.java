package net.minecraft.util;

class IntHashMapEntry<V> {
	final int key;
	V value;
	IntHashMapEntry<V> next;
	final int hash;

	IntHashMapEntry(int hash, int key, V value, IntHashMapEntry<V> next) {
		this.value = (V)value;
		this.next = next;
		this.key = key;
		this.hash = hash;
	}

	public final int getKey() {
		return this.key;
	}

	public final V getValue() {
		return this.value;
	}

	@Override
	public final boolean equals(Object object) {
		if (!(object instanceof IntHashMapEntry)) {
			return false;
		}

		IntHashMapEntry intHashMapEntry = (IntHashMapEntry)object;
		Integer integer3 = this.getKey();
		Integer integer4 = intHashMapEntry.getKey();
		if (integer3 == integer4 || integer3 != null && integer3.equals(integer4)) {
			Object object5 = this.getValue();
			Object object6 = intHashMapEntry.getValue();
			if (object5 == object6 || object5 != null && object5.equals(object6)) {
				return true;
			}
		}

		return false;
	}

	@Override
	public final int hashCode() {
		return IntHashMap.synthHash(this.key);
	}

	@Override
	public final String toString() {
		return this.getKey() + "=" + this.getValue();
	}
}
