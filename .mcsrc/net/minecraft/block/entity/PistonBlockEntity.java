package net.minecraft.block.entity;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.PistonConstants;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;

public class PistonBlockEntity extends BlockEntity {
	private int pushedBlockId;
	private int pushedBlockData;
	private int facing;
	private boolean extending;
	private boolean source;
	private float lastProgress;
	private float progress;
	private static List<Entity> pushedEntities = new ArrayList<>();

	public PistonBlockEntity() {
	}

	public PistonBlockEntity(int pushedBlockId, int pushedBlockData, int facing, boolean extending, boolean source) {
		this.pushedBlockId = pushedBlockId;
		this.pushedBlockData = pushedBlockData;
		this.facing = facing;
		this.extending = (boolean)extending;
		this.source = (boolean)source;
	}

	public int getPushedBlockId() {
		return this.pushedBlockId;
	}

	@Override
	public int getPushedBlockData() {
		return this.pushedBlockData;
	}

	public boolean isExtending() {
		return this.extending;
	}

	public int getFacing() {
		return this.facing;
	}

	@Environment(EnvType.CLIENT)
	public boolean isSource() {
		return this.source;
	}

	public float getProgress(float tickDelta) {
		if (tickDelta > 1.0F) {
			tickDelta = 1.0F;
		}

		return this.progress + (this.lastProgress - this.progress) * tickDelta;
	}

	@Environment(EnvType.CLIENT)
	public float getRenderOffsetX(float tickDelta) {
		return this.extending
			? (this.getProgress(tickDelta) - 1.0F) * PistonConstants.HEAD_OFFSET_X[this.facing]
			: (1.0F - this.getProgress(tickDelta)) * PistonConstants.HEAD_OFFSET_X[this.facing];
	}

	@Environment(EnvType.CLIENT)
	public float getRenderOffsetY(float tickDelta) {
		return this.extending
			? (this.getProgress(tickDelta) - 1.0F) * PistonConstants.HEAD_OFFSET_Y[this.facing]
			: (1.0F - this.getProgress(tickDelta)) * PistonConstants.HEAD_OFFSET_Y[this.facing];
	}

	@Environment(EnvType.CLIENT)
	public float getRenderOffsetZ(float tickDelta) {
		return this.extending
			? (this.getProgress(tickDelta) - 1.0F) * PistonConstants.HEAD_OFFSET_Z[this.facing]
			: (1.0F - this.getProgress(tickDelta)) * PistonConstants.HEAD_OFFSET_Z[this.facing];
	}

	private void pushEntities(float collisionShapeSizeMultiplier, float entityMoveMultiplier) {
		if (!this.extending) {
			collisionShapeSizeMultiplier--;
		} else {
			collisionShapeSizeMultiplier = 1.0F - collisionShapeSizeMultiplier;
		}

		Box box = Block.MOVING_PISTON.getPushedBlockCollisionShape(this.world, this.x, this.y, this.z, this.pushedBlockId, collisionShapeSizeMultiplier, this.facing);
		if (box != null) {
			List list = this.world.getEntities(null, box);
			if (!list.isEmpty()) {
				pushedEntities.addAll(list);

				for (Entity entity : pushedEntities) {
					entity.move(
						entityMoveMultiplier * PistonConstants.HEAD_OFFSET_X[this.facing],
						entityMoveMultiplier * PistonConstants.HEAD_OFFSET_Y[this.facing],
						entityMoveMultiplier * PistonConstants.HEAD_OFFSET_Z[this.facing]
					);
				}

				pushedEntities.clear();
			}
		}
	}

	public void finish() {
		if (this.progress < 1.0F) {
			this.progress = this.lastProgress = 1.0F;
			this.world.removeBlockEntity(this.x, this.y, this.z);
			this.markRemoved();
			if (this.world.getBlockId(this.x, this.y, this.z) == Block.MOVING_PISTON.id) {
				this.world.setBlock(this.x, this.y, this.z, this.pushedBlockId, this.pushedBlockData);
			}
		}
	}

	@Override
	public void tick() {
		this.progress = this.lastProgress;
		if (this.progress >= 1.0F) {
			this.pushEntities(1.0F, 0.25F);
			this.world.removeBlockEntity(this.x, this.y, this.z);
			this.markRemoved();
			if (this.world.getBlockId(this.x, this.y, this.z) == Block.MOVING_PISTON.id) {
				this.world.setBlock(this.x, this.y, this.z, this.pushedBlockId, this.pushedBlockData);
			}
		} else {
			this.lastProgress += 0.5F;
			if (this.lastProgress >= 1.0F) {
				this.lastProgress = 1.0F;
			}

			if (this.extending) {
				this.pushEntities(this.lastProgress, this.lastProgress - this.progress + 0.0625F);
			}
		}
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.pushedBlockId = nbt.getInt("blockId");
		this.pushedBlockData = nbt.getInt("blockData");
		this.facing = nbt.getInt("facing");
		this.progress = this.lastProgress = nbt.getFloat("progress");
		this.extending = nbt.getBoolean("extending");
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putInt("blockId", this.pushedBlockId);
		nbt.putInt("blockData", this.pushedBlockData);
		nbt.putInt("facing", this.facing);
		nbt.putFloat("progress", this.progress);
		nbt.putBoolean("extending", this.extending);
	}
}
