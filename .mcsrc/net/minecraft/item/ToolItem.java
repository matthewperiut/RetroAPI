package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public class ToolItem extends Item {
	private Block[] effectiveOnBlocks;
	private float miningSpeed = 4.0F;
	private int damage;
	protected ToolMaterial toolMaterial;

	protected ToolItem(int id, int damageBoost, ToolMaterial toolMaterial, Block[] effectiveOn) {
		super(id);
		this.toolMaterial = toolMaterial;
		this.effectiveOnBlocks = effectiveOn;
		this.maxCount = 1;
		this.setMaxDamage(toolMaterial.getDurability());
		this.miningSpeed = toolMaterial.getMiningSpeedMultiplier();
		this.damage = damageBoost + toolMaterial.getAttackDamage();
	}

	@Override
	public float getMiningSpeedMultiplier(ItemStack stack, Block block) {
		for (int i = 0; i < this.effectiveOnBlocks.length; i++) {
			if (this.effectiveOnBlocks[i] == block) {
				return this.miningSpeed;
			}
		}

		return 1.0F;
	}

	@Override
	public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		stack.damage(2, attacker);
		return true;
	}

	@Override
	public boolean postMine(ItemStack stack, int blockId, int x, int y, int z, LivingEntity miner) {
		stack.damage(1, miner);
		return true;
	}

	@Override
	public int getAttackDamage(Entity attackedEntity) {
		return this.damage;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isHandheld() {
		return true;
	}
}
