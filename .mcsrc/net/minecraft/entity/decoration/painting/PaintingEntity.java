package net.minecraft.entity.decoration.painting;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class PaintingEntity extends Entity {
	private int obstructionCheckCounter = 0;
	public int facing = 0;
	public int attachmentX;
	public int attachmentY;
	public int attachmentZ;
	public PaintingVariants variant;

	public PaintingEntity(World world) {
		super(world);
		this.standingEyeHeight = 0.0F;
		this.setBoundingBoxSpacing(0.5F, 0.5F);
	}

	public PaintingEntity(World world, int x, int y, int z, int facing) {
		this(world);
		this.attachmentX = x;
		this.attachmentY = y;
		this.attachmentZ = z;
		ArrayList arrayList = new ArrayList();

		for (PaintingVariants paintingVariants : PaintingVariants.values()) {
			this.variant = paintingVariants;
			this.setFacing(facing);
			if (this.canStayAttached()) {
				arrayList.add(paintingVariants);
			}
		}

		if (arrayList.size() > 0) {
			this.variant = (PaintingVariants)arrayList.get(this.random.nextInt(arrayList.size()));
		}

		this.setFacing(facing);
	}

	@Environment(EnvType.CLIENT)
	public PaintingEntity(World world, int x, int y, int z, int facing, String variant) {
		this(world);
		this.attachmentX = x;
		this.attachmentY = y;
		this.attachmentZ = z;

		for (PaintingVariants paintingVariants : PaintingVariants.values()) {
			if (paintingVariants.id.equals(variant)) {
				this.variant = paintingVariants;
				break;
			}
		}

		this.setFacing(facing);
	}

	@Override
	protected void initDataTracker() {
	}

	public void setFacing(int facing) {
		this.facing = facing;
		this.prevYaw = this.yaw = facing * 90;
		float f = this.variant.width;
		float g = this.variant.height;
		float h = this.variant.width;
		if (facing != 0 && facing != 2) {
			f = 0.5F;
		} else {
			h = 0.5F;
		}

		f /= 32.0F;
		g /= 32.0F;
		h /= 32.0F;
		float i = this.attachmentX + 0.5F;
		float j = this.attachmentY + 0.5F;
		float k = this.attachmentZ + 0.5F;
		float l = 0.5625F;
		if (facing == 0) {
			k -= l;
		}

		if (facing == 1) {
			i -= l;
		}

		if (facing == 2) {
			k += l;
		}

		if (facing == 3) {
			i += l;
		}

		if (facing == 0) {
			i -= this.getHorizontalOffset(this.variant.width);
		}

		if (facing == 1) {
			k += this.getHorizontalOffset(this.variant.width);
		}

		if (facing == 2) {
			i += this.getHorizontalOffset(this.variant.width);
		}

		if (facing == 3) {
			k -= this.getHorizontalOffset(this.variant.width);
		}

		j += this.getHorizontalOffset(this.variant.height);
		this.setPosition(i, j, k);
		float m = -0.00625F;
		this.boundingBox.set(i - f - m, j - g - m, k - h - m, i + f + m, j + g + m, k + h + m);
	}

	private float getHorizontalOffset(int width) {
		if (width == 32) {
			return 0.5F;
		} else {
			return width == 64 ? 0.5F : 0.0F;
		}
	}

	@Override
	public void tick() {
		if (this.obstructionCheckCounter++ == 100 && !this.world.isRemote) {
			this.obstructionCheckCounter = 0;
			if (!this.canStayAttached()) {
				this.markDead();
				this.world.spawnEntity(new ItemEntity(this.world, this.x, this.y, this.z, new ItemStack(Item.PAINTING)));
			}
		}
	}

	public boolean canStayAttached() {
		if (this.world.getEntityCollisions(this, this.boundingBox).size() > 0) {
			return false;
		}

		int i = this.variant.width / 16;
		int j = this.variant.height / 16;
		int k = this.attachmentX;
		int l = this.attachmentY;
		int m = this.attachmentZ;
		if (this.facing == 0) {
			k = MathHelper.floor(this.x - this.variant.width / 32.0F);
		}

		if (this.facing == 1) {
			m = MathHelper.floor(this.z - this.variant.width / 32.0F);
		}

		if (this.facing == 2) {
			k = MathHelper.floor(this.x - this.variant.width / 32.0F);
		}

		if (this.facing == 3) {
			m = MathHelper.floor(this.z - this.variant.width / 32.0F);
		}

		l = MathHelper.floor(this.y - this.variant.height / 32.0F);

		for (int n = 0; n < i; n++) {
			for (int o = 0; o < j; o++) {
				Material material11;
				if (this.facing != 0 && this.facing != 2) {
					material11 = this.world.getMaterial(this.attachmentX, l + o, m + n);
				} else {
					material11 = this.world.getMaterial(k + n, l + o, this.attachmentZ);
				}

				if (!material11.isSolid()) {
					return false;
				}
			}
		}

		List list = this.world.getEntities(this, this.boundingBox);

		for (int p = 0; p < list.size(); p++) {
			if (list.get(p) instanceof PaintingEntity) {
				return false;
			}
		}

		return true;
	}

	@Override
	public boolean isCollidable() {
		return true;
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		if (!this.dead && !this.world.isRemote) {
			this.markDead();
			this.scheduleVelocityUpdate();
			this.world.spawnEntity(new ItemEntity(this.world, this.x, this.y, this.z, new ItemStack(Item.PAINTING)));
		}

		return true;
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		nbt.putByte("Dir", (byte)this.facing);
		nbt.putString("Motive", this.variant.id);
		nbt.putInt("TileX", this.attachmentX);
		nbt.putInt("TileY", this.attachmentY);
		nbt.putInt("TileZ", this.attachmentZ);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		this.facing = nbt.getByte("Dir");
		this.attachmentX = nbt.getInt("TileX");
		this.attachmentY = nbt.getInt("TileY");
		this.attachmentZ = nbt.getInt("TileZ");
		String string = nbt.getString("Motive");

		for (PaintingVariants paintingVariants : PaintingVariants.values()) {
			if (paintingVariants.id.equals(string)) {
				this.variant = paintingVariants;
			}
		}

		if (this.variant == null) {
			this.variant = PaintingVariants.KEBAB;
		}

		this.setFacing(this.facing);
	}

	@Override
	public void move(double dx, double dy, double dz) {
		if (!this.world.isRemote && dx * dx + dy * dy + dz * dz > 0.0) {
			this.markDead();
			this.world.spawnEntity(new ItemEntity(this.world, this.x, this.y, this.z, new ItemStack(Item.PAINTING)));
		}
	}

	@Override
	public void addVelocity(double x, double y, double z) {
		if (!this.world.isRemote && x * x + y * y + z * z > 0.0) {
			this.markDead();
			this.world.spawnEntity(new ItemEntity(this.world, this.x, this.y, this.z, new ItemStack(Item.PAINTING)));
		}
	}
}
