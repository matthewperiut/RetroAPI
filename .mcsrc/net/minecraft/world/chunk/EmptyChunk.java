package net.minecraft.world.chunk;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

public class EmptyChunk extends Chunk {
	public EmptyChunk(World world, int i, int j) {
		super(world, i, j);
		this.empty = true;
	}

	public EmptyChunk(World world, byte[] bs, int i, int j) {
		super(world, bs, i, j);
		this.empty = true;
	}

	@Override
	public boolean chunkPosEquals(int x, int z) {
		return x == this.x && z == this.z;
	}

	@Override
	public int getHeight(int x, int z) {
		return 0;
	}

	@Override
	public void populateLight() {
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void populateHeightMapOnly() {
	}

	@Override
	public void populateHeightMap() {
	}

	@Override
	public void populateBlockLight() {
	}

	@Override
	public int getBlockId(int x, int y, int z) {
		return 0;
	}

	@Override
	public boolean setBlock(int x, int y, int z, int rawId, int meta) {
		return true;
	}

	@Override
	public boolean setBlock(int x, int y, int z, int rawId) {
		return true;
	}

	@Override
	public int getBlockMeta(int x, int y, int z) {
		return 0;
	}

	@Override
	public void setBlockMeta(int x, int y, int z, int meta) {
	}

	@Override
	public int getLight(LightType lightType, int x, int y, int z) {
		return 0;
	}

	@Override
	public void setLight(LightType lightType, int x, int y, int z, int value) {
	}

	@Override
	public int getLight(int x, int y, int z, int ambientDarkness) {
		return 0;
	}

	@Override
	public void addEntity(Entity entity) {
	}

	@Override
	public void removeEntity(Entity entity) {
	}

	@Override
	public void removeEntity(Entity entity, int chunkSlice) {
	}

	@Override
	public boolean isAboveMaxHeight(int x, int y, int z) {
		return false;
	}

	@Override
	public BlockEntity getBlockEntity(int x, int y, int z) {
		return null;
	}

	@Override
	public void addBlockEntity(BlockEntity blockEntity) {
	}

	@Override
	public void setBlockEntity(int localX, int y, int localZ, BlockEntity blockEntity) {
	}

	@Override
	public void removeBlockEntityAt(int localX, int y, int localZ) {
	}

	@Override
	public void load() {
	}

	@Override
	public void unload() {
	}

	@Override
	public void markDirty() {
	}

	@Override
	public void collectOtherEntities(Entity except, Box box, List result) {
	}

	@Override
	public void collectEntitiesByClass(Class entityClass, Box box, List result) {
	}

	@Override
	public boolean shouldSave(boolean saveEntities) {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int loadFromPacket(byte[] bytes, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int offset) {
		int i = maxX - minX;
		int j = maxY - minY;
		int k = maxZ - minZ;
		int l = i * j * k;
		return l + l / 2 * 3;
	}

	@Environment(EnvType.SERVER)
	@Override
	public int toPacket(byte[] bytes, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int offset) {
		int i = maxX - minX;
		int j = maxY - minY;
		int k = maxZ - minZ;
		int l = i * j * k;
		int m = l + l / 2 * 3;
		Arrays.fill(bytes, offset, offset + m, (byte)0);
		return m;
	}

	@Override
	public Random getSlimeRandom(long scrambler) {
		return new Random(this.world.getSeed() + this.x * this.x * 4987142 + this.x * 5947611 + this.z * this.z * 4392871L + this.z * 389711 ^ scrambler);
	}

	@Override
	public boolean isEmpty() {
		return true;
	}
}
