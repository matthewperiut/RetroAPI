package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class BucketItem extends Item {
	private int fluidBlockId;

	public BucketItem(int id, int fluidBlockId) {
		super(id);
		this.maxCount = 1;
		this.fluidBlockId = fluidBlockId;
	}

	@Override
	public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
		float f4 = 1.0F;
		float g5 = user.prevPitch + (user.pitch - user.prevPitch) * f4;
		float h = user.prevYaw + (user.yaw - user.prevYaw) * f4;
		double d = user.prevX + (user.x - user.prevX) * f4;
		double e = user.prevY + (user.y - user.prevY) * f4 + 1.62 - user.standingEyeHeight;
		double f9 = user.prevZ + (user.z - user.prevZ) * f4;
		Vec3d vec3d10 = Vec3d.createCached(d, e, f9);
		float i11 = MathHelper.cos(-h * (float) (Math.PI / 180.0) - (float) Math.PI);
		float j12 = MathHelper.sin(-h * (float) (Math.PI / 180.0) - (float) Math.PI);
		float k13 = -MathHelper.cos(-g5 * (float) (Math.PI / 180.0));
		float l14 = MathHelper.sin(-g5 * (float) (Math.PI / 180.0));
		float m = j12 * k13;
		float n = l14;
		float o = i11 * k13;
		double g18 = 5.0;
		Vec3d vec3d19 = vec3d10.add(m * g18, n * g18, o * g18);
		HitResult hitResult = world.raycast(vec3d10, vec3d19, this.fluidBlockId == 0);
		if (hitResult == null) {
			return stack;
		}

		if (hitResult.type == HitResultType.BLOCK) {
			int i21 = hitResult.blockX;
			int j22 = hitResult.blockY;
			int k23 = hitResult.blockZ;
			if (!world.canInteract(user, i21, j22, k23)) {
				return stack;
			}

			if (this.fluidBlockId == 0) {
				if (world.getMaterial(i21, j22, k23) == Material.WATER && world.getBlockMeta(i21, j22, k23) == 0) {
					world.setBlock(i21, j22, k23, 0);
					return new ItemStack(Item.WATER_BUCKET);
				}

				if (world.getMaterial(i21, j22, k23) == Material.LAVA && world.getBlockMeta(i21, j22, k23) == 0) {
					world.setBlock(i21, j22, k23, 0);
					return new ItemStack(Item.LAVA_BUCKET);
				}
			} else {
				if (this.fluidBlockId < 0) {
					return new ItemStack(Item.BUCKET);
				}

				if (hitResult.side == 0) {
					j22--;
				}

				if (hitResult.side == 1) {
					j22++;
				}

				if (hitResult.side == 2) {
					k23--;
				}

				if (hitResult.side == 3) {
					k23++;
				}

				if (hitResult.side == 4) {
					i21--;
				}

				if (hitResult.side == 5) {
					i21++;
				}

				if (world.isAir(i21, j22, k23) || !world.getMaterial(i21, j22, k23).isSolid()) {
					if (world.dimension.evaporatesWater && this.fluidBlockId == Block.FLOWING_WATER.id) {
						world.playSound(d + 0.5, e + 0.5, f9 + 0.5, "random.fizz", 0.5F, 2.6F + (world.random.nextFloat() - world.random.nextFloat()) * 0.8F);

						for (int l24 = 0; l24 < 8; l24++) {
							world.addParticle("largesmoke", i21 + Math.random(), j22 + Math.random(), k23 + Math.random(), 0.0, 0.0, 0.0);
						}
					} else {
						world.setBlock(i21, j22, k23, this.fluidBlockId, 0);
					}

					return new ItemStack(Item.BUCKET);
				}
			}
		} else if (this.fluidBlockId == 0 && hitResult.entity instanceof CowEntity) {
			return new ItemStack(Item.MILK_BUCKET);
		}

		return stack;
	}
}
