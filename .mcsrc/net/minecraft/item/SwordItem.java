package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public class SwordItem extends Item {
	private int damage;

	public SwordItem(int id, ToolMaterial toolMaterial) {
		super(id);
		this.maxCount = 1;
		this.setMaxDamage(toolMaterial.getDurability());
		this.damage = 4 + toolMaterial.getAttackDamage() * 2;
	}

	@Override
	public float getMiningSpeedMultiplier(ItemStack stack, Block block) {
		return block.id == Block.COBWEB.id ? 15.0F : 1.5F;
	}

	@Override
	public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		stack.damage(1, attacker);
		return true;
	}

	@Override
	public boolean postMine(ItemStack stack, int blockId, int x, int y, int z, LivingEntity miner) {
		stack.damage(2, miner);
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

	@Override
	public boolean isSuitableFor(Block block) {
		return block.id == Block.COBWEB.id;
	}
}
