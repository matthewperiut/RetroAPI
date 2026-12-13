package net.minecraft.client.render.chunk;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.Culler;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldRegion;
import net.minecraft.world.chunk.Chunk;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ChunkBuilder {
	public World world;
	private int baseRenderList = -1;
	private static Tessellator tessellator = Tessellator.INSTANCE;
	public static int chunkUpdates = 0;
	public int x;
	public int y;
	public int z;
	public int sizeX;
	public int sizeY;
	public int sizeZ;
	public int cameraOffsetX;
	public int cameraOffsetY;
	public int cameraOffsetZ;
	public int renderX;
	public int renderY;
	public int renderZ;
	public boolean inFrustum = false;
	public boolean[] renderLayerEmpty = new boolean[2];
	public int centerX;
	public int centerY;
	public int centerZ;
	public float radius;
	public boolean dirty;
	public Box cullingBox;
	public int id;
	public boolean unoccluded = true;
	public boolean occlusionQueryReady;
	public int occlusionQueryId;
	public boolean hasSkyLight;
	private boolean built = false;
	public List<BlockEntity> blockEntities = new ArrayList<>();
	private List<BlockEntity> currentBlockEntities;

	public ChunkBuilder(World world, List<BlockEntity> blockEntitiesUpdateList, int x, int y, int z, int size, int baseRenderListId) {
		this.world = world;
		this.currentBlockEntities = blockEntitiesUpdateList;
		this.sizeX = this.sizeY = this.sizeZ = size;
		this.radius = MathHelper.sqrt(this.sizeX * this.sizeX + this.sizeY * this.sizeY + this.sizeZ * this.sizeZ) / 2.0F;
		this.baseRenderList = baseRenderListId;
		this.x = -999;
		this.setPosition(x, y, z);
		this.dirty = false;
	}

	public void setPosition(int x, int y, int z) {
		if (x != this.x || y != this.y || z != this.z) {
			this.reset();
			this.x = x;
			this.y = y;
			this.z = z;
			this.centerX = x + this.sizeX / 2;
			this.centerY = y + this.sizeY / 2;
			this.centerZ = z + this.sizeZ / 2;
			this.renderX = x & 1023;
			this.renderY = y;
			this.renderZ = z & 1023;
			this.cameraOffsetX = x - this.renderX;
			this.cameraOffsetY = y - this.renderY;
			this.cameraOffsetZ = z - this.renderZ;
			float f = 6.0F;
			this.cullingBox = Box.create(x - f, y - f, z - f, x + this.sizeX + f, y + this.sizeY + f, z + this.sizeZ + f);
			GL11.glNewList(this.baseRenderList + 2, 4864);
			ItemRenderer.renderShapeFlat(
				Box.createCached(
					this.renderX - f, this.renderY - f, this.renderZ - f, this.renderX + this.sizeX + f, this.renderY + this.sizeY + f, this.renderZ + this.sizeZ + f
				)
			);
			GL11.glEndList();
			this.invalidate();
		}
	}

	private void translateToRenderPosition() {
		GL11.glTranslatef(this.renderX, this.renderY, this.renderZ);
	}

	public void rebuild() {
		if (this.dirty) {
			chunkUpdates++;
			int i = this.x;
			int j = this.y;
			int k = this.z;
			int l = this.x + this.sizeX;
			int m = this.y + this.sizeY;
			int n = this.z + this.sizeZ;

			for (int o = 0; o < 2; o++) {
				this.renderLayerEmpty[o] = true;
			}

			Chunk.hasSkyLight = false;
			HashSet hashSet8 = new HashSet();
			hashSet8.addAll(this.blockEntities);
			this.blockEntities.clear();
			int p = 1;
			WorldRegion worldRegion = new WorldRegion(this.world, i - p, j - p, k - p, l + p, m + p, n + p);
			BlockRenderManager blockRenderManager = new BlockRenderManager(worldRegion);

			for (int q = 0; q < 2; q++) {
				int r = 0;
				int s = 0;
				int t = 0;

				for (int u = j; u < m; u++) {
					for (int v = k; v < n; v++) {
						for (int w = i; w < l; w++) {
							int x = worldRegion.getBlockId(w, u, v);
							if (x > 0) {
								if (t == 0) {
									t = 1;
									GL11.glNewList(this.baseRenderList + q, 4864);
									GL11.glPushMatrix();
									this.translateToRenderPosition();
									float f = 1.000001F;
									GL11.glTranslatef(-this.sizeZ / 2.0F, -this.sizeY / 2.0F, -this.sizeZ / 2.0F);
									GL11.glScalef(f, f, f);
									GL11.glTranslatef(this.sizeZ / 2.0F, this.sizeY / 2.0F, this.sizeZ / 2.0F);
									tessellator.startQuads();
									tessellator.setOffset(-this.x, -this.y, -this.z);
								}

								if (q == 0 && Block.BLOCKS_WITH_ENTITY[x]) {
									BlockEntity blockEntity = worldRegion.getBlockEntity(w, u, v);
									if (BlockEntityRenderDispatcher.INSTANCE.hasRenderer(blockEntity)) {
										this.blockEntities.add(blockEntity);
									}
								}

								Block block = Block.BLOCKS[x];
								int y = block.getRenderLayer();
								if (y != q) {
									r = 1;
								} else if (y == q) {
									s |= blockRenderManager.render(block, w, u, v);
								}
							}
						}
					}
				}

				if (t != 0) {
					tessellator.draw();
					GL11.glPopMatrix();
					GL11.glEndList();
					tessellator.setOffset(0.0, 0.0, 0.0);
				} else {
					s = 0;
				}

				if (s != 0) {
					this.renderLayerEmpty[q] = false;
				}

				if (r == 0) {
					break;
				}
			}

			HashSet hashSet13 = new HashSet();
			hashSet13.addAll(this.blockEntities);
			hashSet13.removeAll(hashSet8);
			this.currentBlockEntities.addAll(hashSet13);
			hashSet8.removeAll(this.blockEntities);
			this.currentBlockEntities.removeAll(hashSet8);
			this.hasSkyLight = Chunk.hasSkyLight;
			this.built = true;
		}
	}

	public float squaredDistanceTo(Entity entity) {
		float f = (float)(entity.x - this.centerX);
		float g = (float)(entity.y - this.centerY);
		float h = (float)(entity.z - this.centerZ);
		return f * f + g * g + h * h;
	}

	public void reset() {
		for (int i = 0; i < 2; i++) {
			this.renderLayerEmpty[i] = true;
		}

		this.inFrustum = false;
		this.built = false;
	}

	public void close() {
		this.reset();
		this.world = null;
	}

	public int getRenderListId(int layerId) {
		if (!this.inFrustum) {
			return -1;
		} else {
			return !this.renderLayerEmpty[layerId] ? this.baseRenderList + layerId : -1;
		}
	}

	public void updateFrustum(Culler culler) {
		this.inFrustum = culler.isVisible(this.cullingBox);
	}

	public void renderOcclusionBox() {
		GL11.glCallList(this.baseRenderList + 2);
	}

	public boolean hasNoGeometry() {
		return !this.built ? false : this.renderLayerEmpty[0] && this.renderLayerEmpty[1];
	}

	public void invalidate() {
		this.dirty = true;
	}
}
