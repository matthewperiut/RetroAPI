package net.minecraft.item;

public enum ToolMaterial {
	WOOD(0, 59, 2.0F, 0),
	STONE(1, 131, 4.0F, 1),
	IRON(2, 250, 6.0F, 2),
	DIAMOND(3, 1561, 8.0F, 3),
	GOLD(0, 32, 12.0F, 0);

	private final int miningLevel;
	private final int itemDurability;
	private final float miningSpeed;
	private final int attackDamage;

	ToolMaterial(int miningLevel, int itemDurability, float miningSpeed, int attackDamage) {
		this.miningLevel = miningLevel;
		this.itemDurability = itemDurability;
		this.miningSpeed = miningSpeed;
		this.attackDamage = attackDamage;
	}

	public int getDurability() {
		return this.itemDurability;
	}

	public float getMiningSpeedMultiplier() {
		return this.miningSpeed;
	}

	public int getAttackDamage() {
		return this.attackDamage;
	}

	public int getMiningLevel() {
		return this.miningLevel;
	}
}
