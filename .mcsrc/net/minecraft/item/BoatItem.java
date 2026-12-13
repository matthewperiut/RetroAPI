package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class BoatItem extends Item {
	public BoatItem(int i) {
		super(i);
		this.maxCount = 1;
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
		float l = MathHelper.sin(-g5 * (float) (Math.PI / 180.0));
		float m = j12 * k13;
		float n = l;
		float o = i11 * k13;
		double g18 = 5.0;
		Vec3d vec3d19 = vec3d10.add(m * g18, n * g18, o * g18);
		HitResult hitResult = world.raycast(vec3d10, vec3d19, true);
		if (hitResult == null) {
			return stack;
		}

		if (hitResult.type == HitResultType.BLOCK) {
			int i21 = hitResult.blockX;
			int j22 = hitResult.blockY;
			int k23 = hitResult.blockZ;
			if (!world.isRemote) {
				if (world.getBlockId(i21, j22, k23) == Block.SNOW.id) {
					j22--;
				}

				world.spawnEntity(new BoatEntity(world, i21 + 0.5F, j22 + 1.0F, k23 + 0.5F));
			}

			stack.count--;
		}

		return stack;
	}
}
