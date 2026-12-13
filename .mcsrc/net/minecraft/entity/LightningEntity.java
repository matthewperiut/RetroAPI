package net.minecraft.entity;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class LightningEntity extends AbstractLightningEntity {
	private int ambientTick;
	public long seed = 0L;
	private int remainingActions;

	public LightningEntity(World world, double x, double y, double z) {
		super(world);
		this.setPositionAndAnglesKeepPrevAngles(x, y, z, 0.0F, 0.0F);
		this.ambientTick = 2;
		this.seed = this.random.nextLong();
		this.remainingActions = this.random.nextInt(3) + 1;
		if (world.difficulty >= 2 && world.isRegionLoaded(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z), 10)) {
			int i = MathHelper.floor(x);
			int j = MathHelper.floor(y);
			int k = MathHelper.floor(z);
			if (world.getBlockId(i, j, k) == 0 && Block.FIRE.canPlaceAt(world, i, j, k)) {
				world.setBlock(i, j, k, Block.FIRE.id);
			}

			for (int var12 = 0; var12 < 4; var12++) {
				j = MathHelper.floor(x) + this.random.nextInt(3) - 1;
				k = MathHelper.floor(y) + this.random.nextInt(3) - 1;
				int l = MathHelper.floor(z) + this.random.nextInt(3) - 1;
				if (world.getBlockId(j, k, l) == 0 && Block.FIRE.canPlaceAt(world, j, k, l)) {
					world.setBlock(j, k, l, Block.FIRE.id);
				}
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.ambientTick == 2) {
			this.world.playSound(this.x, this.y, this.z, "ambient.weather.thunder", 10000.0F, 0.8F + this.random.nextFloat() * 0.2F);
			this.world.playSound(this.x, this.y, this.z, "random.explode", 2.0F, 0.5F + this.random.nextFloat() * 0.2F);
		}

		this.ambientTick--;
		if (this.ambientTick < 0) {
			if (this.remainingActions == 0) {
				this.markDead();
			} else if (this.ambientTick < -this.random.nextInt(10)) {
				this.remainingActions--;
				this.ambientTick = 1;
				this.seed = this.random.nextLong();
				if (this.world.isRegionLoaded(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z), 10)) {
					int i = MathHelper.floor(this.x);
					int j = MathHelper.floor(this.y);
					int k = MathHelper.floor(this.z);
					if (this.world.getBlockId(i, j, k) == 0 && Block.FIRE.canPlaceAt(this.world, i, j, k)) {
						this.world.setBlock(i, j, k, Block.FIRE.id);
					}
				}
			}
		}

		if (this.ambientTick >= 0) {
			double d = 3.0;
			List list = this.world.getEntities(this, Box.createCached(this.x - d, this.y - d, this.z - d, this.x + d, this.y + 6.0 + d, this.z + d));

			for (int l = 0; l < list.size(); l++) {
				Entity entity = (Entity)list.get(l);
				entity.onStruckByLightning(this);
			}

			this.world.lightningTicksLeft = 2;
		}
	}

	@Override
	protected void initDataTracker() {
	}

	@Override
	protected void readNbt(NbtCompound nbt) {
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean shouldRender(Vec3d pos) {
		return this.ambientTick >= 0;
	}
}
