package net.minecraft.client.render;

import java.nio.Buffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ExplosionParticle;
import net.minecraft.client.particle.FireSmokeParticle;
import net.minecraft.client.particle.FlameParticle;
import net.minecraft.client.particle.FootstepParticle;
import net.minecraft.client.particle.HeartParticle;
import net.minecraft.client.particle.ItemParticle;
import net.minecraft.client.particle.LavaEmberParticle;
import net.minecraft.client.particle.NoteParticle;
import net.minecraft.client.particle.PortalParticle;
import net.minecraft.client.particle.RedDustParticle;
import net.minecraft.client.particle.SnowParticle;
import net.minecraft.client.particle.WaterBubbleParticle;
import net.minecraft.client.particle.WaterSplashParticle;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.render.world.ChunkRenderer;
import net.minecraft.client.render.world.DirtyChunkSorter;
import net.minecraft.client.render.world.DistanceChunkSorter;
import net.minecraft.client.texture.SkinImageProcessor;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.client.util.GlAllocationUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MusicDiscItem;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.listener.GameEventListener;
import org.lwjgl.opengl.ARBOcclusionQuery;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class WorldRenderer implements GameEventListener {
	public List<BlockEntity> globalBlockEntities = new ArrayList<>();
	private World world;
	private TextureManager textureManager;
	private List<ChunkBuilder> dirtyChunks = new ArrayList<>();
	private ChunkBuilder[] sortedChunks;
	private ChunkBuilder[] chunks;
	private int chunkCountX;
	private int chunkCountY;
	private int chunkCountZ;
	private int chunkGlList;
	private Minecraft client;
	private BlockRenderManager blockRenderManager;
	private IntBuffer occlusionBuffer;
	private boolean occlusion = false;
	private int ticks = 0;
	private int starsGlList;
	private int lightSkyGlList;
	private int darkSkyGlList;
	private int minChunkX;
	private int minChunkY;
	private int minChunkZ;
	private int maxChunkX;
	private int maxChunkY;
	private int maxChunkZ;
	private int lastViewDistance = -1;
	private int entityRenderCooldown = 2;
	private int entityCount;
	private int renderedEntityCount;
	private int culledEntityCount;
	int[] f_82117152 = new int[50000];
	IntBuffer occlusionQueryBuffer = GlAllocationUtils.allocateIntBuffer(64);
	private int chunkCount;
	private int invisibleChunkCount;
	private int occludedChunkCount;
	private int compiledChunkCount;
	private int emptyChunkCount;
	private int f_23111579;
	private List<ChunkBuilder> chunksInCurrentLayer = new ArrayList<>();
	private ChunkRenderer[] chunkRenderers = new ChunkRenderer[]{new ChunkRenderer(), new ChunkRenderer(), new ChunkRenderer(), new ChunkRenderer()};
	int f_75491149 = 0;
	int f_70644475 = GlAllocationUtils.generateDisplayLists(1);
	double prevCameraX = -9999.0;
	double prevCameraY = -9999.0;
	double prevCameraZ = -9999.0;
	public float miningProgress;
	int cullStep = 0;

	public WorldRenderer(Minecraft minecraft, TextureManager textureManager) {
		this.client = minecraft;
		this.textureManager = textureManager;
		int i = 64;
		this.chunkGlList = GlAllocationUtils.generateDisplayLists(i * i * i * 3);
		this.occlusion = minecraft.getOpenGlCapabilities().glArbOcclusionQuery();
		if (this.occlusion) {
			((Buffer)this.occlusionQueryBuffer).clear();
			this.occlusionBuffer = GlAllocationUtils.allocateIntBuffer(i * i * i);
			((Buffer)this.occlusionBuffer).clear();
			((Buffer)this.occlusionBuffer).position(0);
			((Buffer)this.occlusionBuffer).limit(i * i * i);
			ARBOcclusionQuery.glGenQueriesARB(this.occlusionBuffer);
		}

		this.starsGlList = GlAllocationUtils.generateDisplayLists(3);
		GL11.glPushMatrix();
		GL11.glNewList(this.starsGlList, 4864);
		this.renderStars();
		GL11.glEndList();
		GL11.glPopMatrix();
		Tessellator tessellator = Tessellator.INSTANCE;
		this.lightSkyGlList = this.starsGlList + 1;
		GL11.glNewList(this.lightSkyGlList, 4864);
		int j = 64;
		int k = 256 / j + 2;
		float f = 16.0F;

		for (int l = -j * k; l <= j * k; l += j) {
			for (int m = -j * k; m <= j * k; m += j) {
				tessellator.startQuads();
				tessellator.vertex(l + 0, f, m + 0);
				tessellator.vertex(l + j, f, m + 0);
				tessellator.vertex(l + j, f, m + j);
				tessellator.vertex(l + 0, f, m + j);
				tessellator.draw();
			}
		}

		GL11.glEndList();
		this.darkSkyGlList = this.starsGlList + 2;
		GL11.glNewList(this.darkSkyGlList, 4864);
		f = -16.0F;
		tessellator.startQuads();

		for (int var11 = -j * k; var11 <= j * k; var11 += j) {
			for (int n = -j * k; n <= j * k; n += j) {
				tessellator.vertex(var11 + j, f, n + 0);
				tessellator.vertex(var11 + 0, f, n + 0);
				tessellator.vertex(var11 + 0, f, n + j);
				tessellator.vertex(var11 + j, f, n + j);
			}
		}

		tessellator.draw();
		GL11.glEndList();
	}

	private void renderStars() {
		Random random = new Random(10842L);
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();

		for (int i3 = 0; i3 < 1500; i3++) {
			double d = random.nextFloat() * 2.0F - 1.0F;
			double e = random.nextFloat() * 2.0F - 1.0F;
			double f = random.nextFloat() * 2.0F - 1.0F;
			double g = 0.25F + random.nextFloat() * 0.25F;
			double h = d * d + e * e + f * f;
			if (h < 1.0 && h > 0.01) {
				h = 1.0 / Math.sqrt(h);
				d *= h;
				e *= h;
				f *= h;
				double i9 = d * 100.0;
				double j10 = e * 100.0;
				double k = f * 100.0;
				double l = Math.atan2(d, f);
				double m = Math.sin(l);
				double n = Math.cos(l);
				double o = Math.atan2(Math.sqrt(d * d + f * f), e);
				double p = Math.sin(o);
				double q = Math.cos(o);
				double r = random.nextDouble() * Math.PI * 2.0;
				double s = Math.sin(r);
				double t = Math.cos(r);

				for (int j21 = 0; j21 < 4; j21++) {
					double u = 0.0;
					double v = ((j21 & 2) - 1) * g;
					double w = ((j21 + 1 & 2) - 1) * g;
					double x = u;
					double y = v * t - w * s;
					double z = w * t + v * s;
					double a = z;
					double b = y * p + x * q;
					double c = x * p - y * q;
					double dd = c * m - a * n;
					double de = b;
					double df = a * m + c * n;
					tessellator.vertex(i9 + dd, j10 + de, k + df);
				}
			}
		}

		tessellator.draw();
	}

	public void setWorld(World world) {
		if (this.world != null) {
			this.world.removeEventListener(this);
		}

		this.prevCameraX = -9999.0;
		this.prevCameraY = -9999.0;
		this.prevCameraZ = -9999.0;
		EntityRenderDispatcher.INSTANCE.setWorld(world);
		this.world = world;
		this.blockRenderManager = new BlockRenderManager(world);
		if (world != null) {
			world.addEventListener(this);
			this.reload();
		}
	}

	public void reload() {
		Block.LEAVES.setFancyGraphics(this.client.options.fancyGraphics);
		this.lastViewDistance = this.client.options.viewDistance;
		if (this.chunks != null) {
			for (int i = 0; i < this.chunks.length; i++) {
				this.chunks[i].close();
			}
		}

		int j = 64 << 3 - this.lastViewDistance;
		if (j > 400) {
			j = 400;
		}

		this.chunkCountX = j / 16 + 1;
		this.chunkCountY = 8;
		this.chunkCountZ = j / 16 + 1;
		this.chunks = new ChunkBuilder[this.chunkCountX * this.chunkCountY * this.chunkCountZ];
		this.sortedChunks = new ChunkBuilder[this.chunkCountX * this.chunkCountY * this.chunkCountZ];
		int k = 0;
		int l = 0;
		this.minChunkX = 0;
		this.minChunkY = 0;
		this.minChunkZ = 0;
		this.maxChunkX = this.chunkCountX;
		this.maxChunkY = this.chunkCountY;
		this.maxChunkZ = this.chunkCountZ;

		for (int m = 0; m < this.dirtyChunks.size(); m++) {
			this.dirtyChunks.get(m).dirty = false;
		}

		this.dirtyChunks.clear();
		this.globalBlockEntities.clear();

		for (int var8 = 0; var8 < this.chunkCountX; var8++) {
			for (int n = 0; n < this.chunkCountY; n++) {
				for (int o = 0; o < this.chunkCountZ; o++) {
					this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8] = new ChunkBuilder(
						this.world, this.globalBlockEntities, var8 * 16, n * 16, o * 16, 16, this.chunkGlList + k
					);
					if (this.occlusion) {
						this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8].occlusionQueryId = this.occlusionBuffer.get(l);
					}

					this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8].occlusionQueryReady = false;
					this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8].unoccluded = true;
					this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8].inFrustum = true;
					this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8].id = l++;
					this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8].invalidate();
					this.sortedChunks[(o * this.chunkCountY + n) * this.chunkCountX + var8] = this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8];
					this.dirtyChunks.add(this.chunks[(o * this.chunkCountY + n) * this.chunkCountX + var8]);
					k += 3;
				}
			}
		}

		if (this.world != null) {
			LivingEntity livingEntity = this.client.camera;
			if (livingEntity != null) {
				this.sortChunks(MathHelper.floor(livingEntity.x), MathHelper.floor(livingEntity.y), MathHelper.floor(livingEntity.z));
				Arrays.sort(this.sortedChunks, new DistanceChunkSorter(livingEntity));
			}
		}

		this.entityRenderCooldown = 2;
	}

	public void renderEntities(Vec3d cameraPos, Culler culler, float tickDelta) {
		if (this.entityRenderCooldown > 0) {
			this.entityRenderCooldown--;
		} else {
			BlockEntityRenderDispatcher.INSTANCE.prepare(this.world, this.textureManager, this.client.textRenderer, this.client.camera, tickDelta);
			EntityRenderDispatcher.INSTANCE.init(this.world, this.textureManager, this.client.textRenderer, this.client.camera, this.client.options, tickDelta);
			this.entityCount = 0;
			this.renderedEntityCount = 0;
			this.culledEntityCount = 0;
			LivingEntity livingEntity = this.client.camera;
			EntityRenderDispatcher.offsetX = livingEntity.lastTickX + (livingEntity.x - livingEntity.lastTickX) * tickDelta;
			EntityRenderDispatcher.offsetY = livingEntity.lastTickY + (livingEntity.y - livingEntity.lastTickY) * tickDelta;
			EntityRenderDispatcher.offsetZ = livingEntity.lastTickZ + (livingEntity.z - livingEntity.lastTickZ) * tickDelta;
			BlockEntityRenderDispatcher.offsetX = livingEntity.lastTickX + (livingEntity.x - livingEntity.lastTickX) * tickDelta;
			BlockEntityRenderDispatcher.offsetY = livingEntity.lastTickY + (livingEntity.y - livingEntity.lastTickY) * tickDelta;
			BlockEntityRenderDispatcher.offsetZ = livingEntity.lastTickZ + (livingEntity.z - livingEntity.lastTickZ) * tickDelta;
			List list = this.world.getEntities();
			this.entityCount = list.size();

			for (int i = 0; i < this.world.globalEntities.size(); i++) {
				Entity entity7 = this.world.globalEntities.get(i);
				this.renderedEntityCount++;
				if (entity7.shouldRender(cameraPos)) {
					EntityRenderDispatcher.INSTANCE.render(entity7, tickDelta);
				}
			}

			for (int var9 = 0; var9 < list.size(); var9++) {
				Entity entity8 = (Entity)list.get(var9);
				if (entity8.shouldRender(cameraPos)
					&& (entity8.ignoreFrustumCull || culler.isVisible(entity8.boundingBox))
					&& (entity8 != this.client.camera || this.client.options.thirdPerson || this.client.camera.isSleeping())) {
					int j = MathHelper.floor(entity8.y);
					if (j < 0) {
						j = 0;
					}

					if (j >= 128) {
						j = 127;
					}

					if (this.world.isPosLoaded(MathHelper.floor(entity8.x), j, MathHelper.floor(entity8.z))) {
						this.renderedEntityCount++;
						EntityRenderDispatcher.INSTANCE.render(entity8, tickDelta);
					}
				}
			}

			for (int var10 = 0; var10 < this.globalBlockEntities.size(); var10++) {
				BlockEntityRenderDispatcher.INSTANCE.render(this.globalBlockEntities.get(var10), tickDelta);
			}
		}
	}

	public String getChunkDebugInfo() {
		return "C: "
			+ this.compiledChunkCount
			+ "/"
			+ this.chunkCount
			+ ". F: "
			+ this.invisibleChunkCount
			+ ", O: "
			+ this.occludedChunkCount
			+ ", E: "
			+ this.emptyChunkCount;
	}

	public String getEntityDebugInfo() {
		return "E: "
			+ this.renderedEntityCount
			+ "/"
			+ this.entityCount
			+ ". B: "
			+ this.culledEntityCount
			+ ", I: "
			+ (this.entityCount - this.culledEntityCount - this.renderedEntityCount);
	}

	private void sortChunks(int cameraX, int cameraY, int cameraZ) {
		cameraX -= 8;
		cameraY -= 8;
		cameraZ -= 8;
		this.minChunkX = Integer.MAX_VALUE;
		this.minChunkY = Integer.MAX_VALUE;
		this.minChunkZ = Integer.MAX_VALUE;
		this.maxChunkX = Integer.MIN_VALUE;
		this.maxChunkY = Integer.MIN_VALUE;
		this.maxChunkZ = Integer.MIN_VALUE;
		int i = this.chunkCountX * 16;
		int j = i / 2;

		for (int k = 0; k < this.chunkCountX; k++) {
			int l = k * 16;
			int m = l + j - cameraX;
			if (m < 0) {
				m -= i - 1;
			}

			m /= i;
			l -= m * i;
			if (l < this.minChunkX) {
				this.minChunkX = l;
			}

			if (l > this.maxChunkX) {
				this.maxChunkX = l;
			}

			for (int n = 0; n < this.chunkCountZ; n++) {
				int o = n * 16;
				int p = o + j - cameraZ;
				if (p < 0) {
					p -= i - 1;
				}

				p /= i;
				o -= p * i;
				if (o < this.minChunkZ) {
					this.minChunkZ = o;
				}

				if (o > this.maxChunkZ) {
					this.maxChunkZ = o;
				}

				for (int q = 0; q < this.chunkCountY; q++) {
					int r = q * 16;
					if (r < this.minChunkY) {
						this.minChunkY = r;
					}

					if (r > this.maxChunkY) {
						this.maxChunkY = r;
					}

					ChunkBuilder chunkBuilder = this.chunks[(n * this.chunkCountY + q) * this.chunkCountX + k];
					int s = chunkBuilder.dirty;
					chunkBuilder.setPosition(l, r, o);
					if (s == 0 && chunkBuilder.dirty) {
						this.dirtyChunks.add(chunkBuilder);
					}
				}
			}
		}
	}

	public int render(LivingEntity camera, int layer, double tickDelta) {
		for (int i4 = 0; i4 < 10; i4++) {
			this.f_23111579 = (this.f_23111579 + 1) % this.chunks.length;
			ChunkBuilder chunkBuilder6 = this.chunks[this.f_23111579];
			if (chunkBuilder6.dirty && !this.dirtyChunks.contains(chunkBuilder6)) {
				this.dirtyChunks.add(chunkBuilder6);
			}
		}

		if (this.client.options.viewDistance != this.lastViewDistance) {
			this.reload();
		}

		if (layer == 0) {
			this.chunkCount = 0;
			this.invisibleChunkCount = 0;
			this.occludedChunkCount = 0;
			this.compiledChunkCount = 0;
			this.emptyChunkCount = 0;
		}

		double d = camera.lastTickX + (camera.x - camera.lastTickX) * tickDelta;
		double e = camera.lastTickY + (camera.y - camera.lastTickY) * tickDelta;
		double f8 = camera.lastTickZ + (camera.z - camera.lastTickZ) * tickDelta;
		double g9 = camera.x - this.prevCameraX;
		double h10 = camera.y - this.prevCameraY;
		double i11 = camera.z - this.prevCameraZ;
		if (g9 * g9 + h10 * h10 + i11 * i11 > 16.0) {
			this.prevCameraX = camera.x;
			this.prevCameraY = camera.y;
			this.prevCameraZ = camera.z;
			this.sortChunks(MathHelper.floor(camera.x), MathHelper.floor(camera.y), MathHelper.floor(camera.z));
			Arrays.sort(this.sortedChunks, new DistanceChunkSorter(camera));
		}

		Lighting.turnOff();
		int j12 = 0;
		if (this.occlusion && this.client.options.advancedOpengl && !this.client.options.anaglyph3d && layer == 0) {
			int k13 = 0;
			int l14 = 16;
			this.checkOcclusionQueries(k13, l14);

			for (int m15 = k13; m15 < l14; m15++) {
				this.sortedChunks[m15].unoccluded = true;
			}

			j12 += this.renderChunks(k13, l14, layer, tickDelta);

			do {
				k13 = l14;
				l14 *= 2;
				if (l14 > this.sortedChunks.length) {
					l14 = this.sortedChunks.length;
				}

				GL11.glDisable(3553);
				GL11.glDisable(2896);
				GL11.glDisable(3008);
				GL11.glDisable(2912);
				GL11.glColorMask(false, false, false, false);
				GL11.glDepthMask(false);
				this.checkOcclusionQueries(k13, l14);
				GL11.glPushMatrix();
				float f16 = 0.0F;
				float g17 = 0.0F;
				float h18 = 0.0F;

				for (int n19 = k13; n19 < l14; n19++) {
					if (this.sortedChunks[n19].hasNoGeometry()) {
						this.sortedChunks[n19].inFrustum = false;
					} else {
						if (!this.sortedChunks[n19].inFrustum) {
							this.sortedChunks[n19].unoccluded = true;
						}

						if (this.sortedChunks[n19].inFrustum && !this.sortedChunks[n19].occlusionQueryReady) {
							float i20 = MathHelper.sqrt(this.sortedChunks[n19].squaredDistanceTo(camera));
							int o21 = (int)(1.0F + i20 / 128.0F);
							if (this.ticks % o21 == n19 % o21) {
								ChunkBuilder chunkBuilder22 = this.sortedChunks[n19];
								float j23 = (float)(chunkBuilder22.cameraOffsetX - d);
								float k24 = (float)(chunkBuilder22.cameraOffsetY - e);
								float l25 = (float)(chunkBuilder22.cameraOffsetZ - f8);
								float m26 = j23 - f16;
								float n27 = k24 - g17;
								float o28 = l25 - h18;
								if (m26 != 0.0F || n27 != 0.0F || o28 != 0.0F) {
									GL11.glTranslatef(m26, n27, o28);
									f16 += m26;
									g17 += n27;
									h18 += o28;
								}

								ARBOcclusionQuery.glBeginQueryARB(35092, this.sortedChunks[n19].occlusionQueryId);
								this.sortedChunks[n19].renderOcclusionBox();
								ARBOcclusionQuery.glEndQueryARB(35092);
								this.sortedChunks[n19].occlusionQueryReady = true;
							}
						}
					}
				}

				GL11.glPopMatrix();
				if (this.client.options.anaglyph3d) {
					if (GameRenderer.activeEye == 0) {
						GL11.glColorMask(false, true, true, true);
					} else {
						GL11.glColorMask(true, false, false, true);
					}
				} else {
					GL11.glColorMask(true, true, true, true);
				}

				GL11.glDepthMask(true);
				GL11.glEnable(3553);
				GL11.glEnable(3008);
				GL11.glEnable(2912);
				j12 += this.renderChunks(k13, l14, layer, tickDelta);
			} while (l14 < this.sortedChunks.length);
		} else {
			j12 += this.renderChunks(0, this.sortedChunks.length, layer, tickDelta);
		}

		return j12;
	}

	private void checkOcclusionQueries(int from, int to) {
		for (int i = from; i < to; i++) {
			if (this.sortedChunks[i].occlusionQueryReady) {
				((Buffer)this.occlusionQueryBuffer).clear();
				ARBOcclusionQuery.glGetQueryObjectuARB(this.sortedChunks[i].occlusionQueryId, 34919, this.occlusionQueryBuffer);
				if (this.occlusionQueryBuffer.get(0) != 0) {
					this.sortedChunks[i].occlusionQueryReady = false;
					((Buffer)this.occlusionQueryBuffer).clear();
					ARBOcclusionQuery.glGetQueryObjectuARB(this.sortedChunks[i].occlusionQueryId, 34918, this.occlusionQueryBuffer);
					this.sortedChunks[i].unoccluded = this.occlusionQueryBuffer.get(0) != 0;
				}
			}
		}
	}

	private int renderChunks(int from, int to, int layer, double tickDelta) {
		this.chunksInCurrentLayer.clear();
		int i = 0;

		for (int j = from; j < to; j++) {
			if (layer == 0) {
				this.chunkCount++;
				if (this.sortedChunks[j].renderLayerEmpty[layer]) {
					this.emptyChunkCount++;
				} else if (!this.sortedChunks[j].inFrustum) {
					this.invisibleChunkCount++;
				} else if (this.occlusion && !this.sortedChunks[j].unoccluded) {
					this.occludedChunkCount++;
				} else {
					this.compiledChunkCount++;
				}
			}

			if (!this.sortedChunks[j].renderLayerEmpty[layer] && this.sortedChunks[j].inFrustum && (!this.occlusion || this.sortedChunks[j].unoccluded)) {
				int k = this.sortedChunks[j].getRenderListId(layer);
				if (k >= 0) {
					this.chunksInCurrentLayer.add(this.sortedChunks[j]);
					i++;
				}
			}
		}

		LivingEntity livingEntity = this.client.camera;
		double d = livingEntity.lastTickX + (livingEntity.x - livingEntity.lastTickX) * tickDelta;
		double e = livingEntity.lastTickY + (livingEntity.y - livingEntity.lastTickY) * tickDelta;
		double f = livingEntity.lastTickZ + (livingEntity.z - livingEntity.lastTickZ) * tickDelta;
		int l = 0;

		for (int m = 0; m < this.chunkRenderers.length; m++) {
			this.chunkRenderers[m].clear();
		}

		for (int var21 = 0; var21 < this.chunksInCurrentLayer.size(); var21++) {
			ChunkBuilder chunkBuilder = this.chunksInCurrentLayer.get(var21);
			int n = -1;

			for (int o = 0; o < l; o++) {
				if (this.chunkRenderers[o].isAt(chunkBuilder.cameraOffsetX, chunkBuilder.cameraOffsetY, chunkBuilder.cameraOffsetZ)) {
					n = o;
				}
			}

			if (n < 0) {
				n = l++;
				this.chunkRenderers[n].init(chunkBuilder.cameraOffsetX, chunkBuilder.cameraOffsetY, chunkBuilder.cameraOffsetZ, d, e, f);
			}

			this.chunkRenderers[n].addGlList(chunkBuilder.getRenderListId(layer));
		}

		this.renderLastChunks(layer, tickDelta);
		return i;
	}

	public void renderLastChunks(int layer, double tickDelta) {
		for (int i = 0; i < this.chunkRenderers.length; i++) {
			this.chunkRenderers[i].render();
		}
	}

	public void tick() {
		this.ticks++;
	}

	public void renderSky(float tickDelta) {
		if (!this.client.world.dimension.isNether) {
			GL11.glDisable(3553);
			Vec3d vec3d = this.world.getSkyColor(this.client.camera, tickDelta);
			float f = (float)vec3d.x;
			float g = (float)vec3d.y;
			float h = (float)vec3d.z;
			if (this.client.options.anaglyph3d) {
				float i6 = (f * 30.0F + g * 59.0F + h * 11.0F) / 100.0F;
				float j8 = (f * 30.0F + g * 70.0F) / 100.0F;
				float l = (f * 30.0F + h * 70.0F) / 100.0F;
				f = i6;
				g = j8;
				h = l;
			}

			GL11.glColor3f(f, g, h);
			Tessellator tessellator = Tessellator.INSTANCE;
			GL11.glDepthMask(false);
			GL11.glEnable(2912);
			GL11.glColor3f(f, g, h);
			GL11.glCallList(this.lightSkyGlList);
			GL11.glDisable(2912);
			GL11.glDisable(3008);
			GL11.glEnable(3042);
			GL11.glBlendFunc(770, 771);
			Lighting.turnOff();
			float[] fs = this.world.dimension.getBackgroundColor(this.world.getTime(tickDelta), tickDelta);
			if (fs != null) {
				GL11.glDisable(3553);
				GL11.glShadeModel(7425);
				GL11.glPushMatrix();
				GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
				float m = this.world.getTime(tickDelta);
				GL11.glRotatef(m > 0.5F ? 180.0F : 0.0F, 0.0F, 0.0F, 1.0F);
				float o = fs[0];
				float q = fs[1];
				float s = fs[2];
				if (this.client.options.anaglyph3d) {
					float u = (o * 30.0F + q * 59.0F + s * 11.0F) / 100.0F;
					float w = (o * 30.0F + q * 70.0F) / 100.0F;
					float x = (o * 30.0F + s * 70.0F) / 100.0F;
					o = u;
					q = w;
					s = x;
				}

				tessellator.start(6);
				tessellator.color(o, q, s, fs[3]);
				tessellator.vertex(0.0, 100.0, 0.0);
				int i21 = 16;
				tessellator.color(fs[0], fs[1], fs[2], 0.0F);

				for (int j24 = 0; j24 <= i21; j24++) {
					float y = j24 * (float) Math.PI * 2.0F / i21;
					float z = MathHelper.sin(y);
					float a = MathHelper.cos(y);
					tessellator.vertex(z * 120.0F, a * 120.0F, -a * 40.0F * fs[3]);
				}

				tessellator.draw();
				GL11.glPopMatrix();
				GL11.glShadeModel(7424);
			}

			GL11.glEnable(3553);
			GL11.glBlendFunc(770, 1);
			GL11.glPushMatrix();
			float k = 1.0F - this.world.getRainGradient(tickDelta);
			float n = 0.0F;
			float p = 0.0F;
			float r = 0.0F;
			GL11.glColor4f(1.0F, 1.0F, 1.0F, k);
			GL11.glTranslatef(n, p, r);
			GL11.glRotatef(0.0F, 0.0F, 0.0F, 1.0F);
			GL11.glRotatef(this.world.getTime(tickDelta) * 360.0F, 1.0F, 0.0F, 0.0F);
			float t = 30.0F;
			GL11.glBindTexture(3553, this.textureManager.getTextureId("/terrain/sun.png"));
			tessellator.startQuads();
			tessellator.vertex(-t, 100.0, -t, 0.0, 0.0);
			tessellator.vertex(t, 100.0, -t, 1.0, 0.0);
			tessellator.vertex(t, 100.0, t, 1.0, 1.0);
			tessellator.vertex(-t, 100.0, t, 0.0, 1.0);
			tessellator.draw();
			t = 20.0F;
			GL11.glBindTexture(3553, this.textureManager.getTextureId("/terrain/moon.png"));
			tessellator.startQuads();
			tessellator.vertex(-t, -100.0, t, 1.0, 1.0);
			tessellator.vertex(t, -100.0, t, 0.0, 1.0);
			tessellator.vertex(t, -100.0, -t, 0.0, 0.0);
			tessellator.vertex(-t, -100.0, -t, 1.0, 0.0);
			tessellator.draw();
			GL11.glDisable(3553);
			float v = this.world.calculateSkyLightIntensity(tickDelta) * k;
			if (v > 0.0F) {
				GL11.glColor4f(v, v, v, v);
				GL11.glCallList(this.starsGlList);
			}

			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			GL11.glDisable(3042);
			GL11.glEnable(3008);
			GL11.glEnable(2912);
			GL11.glPopMatrix();
			if (this.world.dimension.hasGround()) {
				GL11.glColor3f(f * 0.2F + 0.04F, g * 0.2F + 0.04F, h * 0.6F + 0.1F);
			} else {
				GL11.glColor3f(f, g, h);
			}

			GL11.glDisable(3553);
			GL11.glCallList(this.darkSkyGlList);
			GL11.glEnable(3553);
			GL11.glDepthMask(true);
		}
	}

	public void renderClouds(float tickDelta) {
		if (!this.client.world.dimension.isNether) {
			if (this.client.options.fancyGraphics) {
				this.renderFancyClouds(tickDelta);
			} else {
				GL11.glDisable(2884);
				float f = (float)(this.client.camera.lastTickY + (this.client.camera.y - this.client.camera.lastTickY) * tickDelta);
				int i3 = 32;
				int j4 = 256 / i3;
				Tessellator tessellator = Tessellator.INSTANCE;
				GL11.glBindTexture(3553, this.textureManager.getTextureId("/environment/clouds.png"));
				GL11.glEnable(3042);
				GL11.glBlendFunc(770, 771);
				Vec3d vec3d = this.world.getCloudColor(tickDelta);
				float g = (float)vec3d.x;
				float h = (float)vec3d.y;
				float i9 = (float)vec3d.z;
				if (this.client.options.anaglyph3d) {
					float j10 = (g * 30.0F + h * 59.0F + i9 * 11.0F) / 100.0F;
					float l12 = (g * 30.0F + h * 70.0F) / 100.0F;
					float m14 = (g * 30.0F + i9 * 70.0F) / 100.0F;
					g = j10;
					h = l12;
					i9 = m14;
				}

				float k11 = 4.8828125E-4F;
				double d = this.client.camera.prevX + (this.client.camera.x - this.client.camera.prevX) * tickDelta + (this.ticks + tickDelta) * 0.03F;
				double e = this.client.camera.prevZ + (this.client.camera.z - this.client.camera.prevZ) * tickDelta;
				int k16 = MathHelper.floor(d / 2048.0);
				int l17 = MathHelper.floor(e / 2048.0);
				d -= k16 * 2048;
				e -= l17 * 2048;
				float n18 = this.world.dimension.getCloudHeight() - f + 0.33F;
				float o = (float)(d * k11);
				float p = (float)(e * k11);
				tessellator.startQuads();
				tessellator.color(g, h, i9, 0.8F);

				for (int m21 = -i3 * j4; m21 < i3 * j4; m21 += i3) {
					for (int n22 = -i3 * j4; n22 < i3 * j4; n22 += i3) {
						tessellator.vertex(m21 + 0, n18, n22 + i3, (m21 + 0) * k11 + o, (n22 + i3) * k11 + p);
						tessellator.vertex(m21 + i3, n18, n22 + i3, (m21 + i3) * k11 + o, (n22 + i3) * k11 + p);
						tessellator.vertex(m21 + i3, n18, n22 + 0, (m21 + i3) * k11 + o, (n22 + 0) * k11 + p);
						tessellator.vertex(m21 + 0, n18, n22 + 0, (m21 + 0) * k11 + o, (n22 + 0) * k11 + p);
					}
				}

				tessellator.draw();
				GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
				GL11.glDisable(3042);
				GL11.glEnable(2884);
			}
		}
	}

	public boolean hasFog(double x, double y, double z, float tickDelta) {
		return false;
	}

	public void renderFancyClouds(float tickDelta) {
		GL11.glDisable(2884);
		float f = (float)(this.client.camera.lastTickY + (this.client.camera.y - this.client.camera.lastTickY) * tickDelta);
		Tessellator tessellator = Tessellator.INSTANCE;
		float g = 12.0F;
		float h = 4.0F;
		double d = (this.client.camera.prevX + (this.client.camera.x - this.client.camera.prevX) * tickDelta + (this.ticks + tickDelta) * 0.03F) / g;
		double e = (this.client.camera.prevZ + (this.client.camera.z - this.client.camera.prevZ) * tickDelta) / g + 0.33F;
		float i8 = this.world.dimension.getCloudHeight() - f + 0.33F;
		int i9 = MathHelper.floor(d / 2048.0);
		int j10 = MathHelper.floor(e / 2048.0);
		d -= i9 * 2048;
		e -= j10 * 2048;
		GL11.glBindTexture(3553, this.textureManager.getTextureId("/environment/clouds.png"));
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		Vec3d vec3d = this.world.getCloudColor(tickDelta);
		float j12 = (float)vec3d.x;
		float k13 = (float)vec3d.y;
		float l14 = (float)vec3d.z;
		if (this.client.options.anaglyph3d) {
			float m15 = (j12 * 30.0F + k13 * 59.0F + l14 * 11.0F) / 100.0F;
			float o17 = (j12 * 30.0F + k13 * 70.0F) / 100.0F;
			float q19 = (j12 * 30.0F + l14 * 70.0F) / 100.0F;
			j12 = m15;
			k13 = o17;
			l14 = q19;
		}

		float n16 = (float)(d * 0.0);
		float p18 = (float)(e * 0.0);
		float r20 = 0.00390625F;
		n16 = MathHelper.floor(d) * r20;
		p18 = MathHelper.floor(e) * r20;
		float s21 = (float)(d - MathHelper.floor(d));
		float t = (float)(e - MathHelper.floor(e));
		int k23 = 8;
		int l24 = 3;
		float u = 9.765625E-4F;
		GL11.glScalef(g, 1.0F, g);

		for (int m26 = 0; m26 < 2; m26++) {
			if (m26 == 0) {
				GL11.glColorMask(false, false, false, false);
			} else if (this.client.options.anaglyph3d) {
				if (GameRenderer.activeEye == 0) {
					GL11.glColorMask(false, true, true, true);
				} else {
					GL11.glColorMask(true, false, false, true);
				}
			} else {
				GL11.glColorMask(true, true, true, true);
			}

			for (int n27 = -l24 + 1; n27 <= l24; n27++) {
				for (int o28 = -l24 + 1; o28 <= l24; o28++) {
					tessellator.startQuads();
					float v = n27 * k23;
					float w = o28 * k23;
					float x = v - s21;
					float y = w - t;
					if (i8 > -h - 1.0F) {
						tessellator.color(j12 * 0.7F, k13 * 0.7F, l14 * 0.7F, 0.8F);
						tessellator.normal(0.0F, -1.0F, 0.0F);
						tessellator.vertex(x + 0.0F, i8 + 0.0F, y + k23, (v + 0.0F) * r20 + n16, (w + k23) * r20 + p18);
						tessellator.vertex(x + k23, i8 + 0.0F, y + k23, (v + k23) * r20 + n16, (w + k23) * r20 + p18);
						tessellator.vertex(x + k23, i8 + 0.0F, y + 0.0F, (v + k23) * r20 + n16, (w + 0.0F) * r20 + p18);
						tessellator.vertex(x + 0.0F, i8 + 0.0F, y + 0.0F, (v + 0.0F) * r20 + n16, (w + 0.0F) * r20 + p18);
					}

					if (i8 <= h + 1.0F) {
						tessellator.color(j12, k13, l14, 0.8F);
						tessellator.normal(0.0F, 1.0F, 0.0F);
						tessellator.vertex(x + 0.0F, i8 + h - u, y + k23, (v + 0.0F) * r20 + n16, (w + k23) * r20 + p18);
						tessellator.vertex(x + k23, i8 + h - u, y + k23, (v + k23) * r20 + n16, (w + k23) * r20 + p18);
						tessellator.vertex(x + k23, i8 + h - u, y + 0.0F, (v + k23) * r20 + n16, (w + 0.0F) * r20 + p18);
						tessellator.vertex(x + 0.0F, i8 + h - u, y + 0.0F, (v + 0.0F) * r20 + n16, (w + 0.0F) * r20 + p18);
					}

					tessellator.color(j12 * 0.9F, k13 * 0.9F, l14 * 0.9F, 0.8F);
					if (n27 > -1) {
						tessellator.normal(-1.0F, 0.0F, 0.0F);

						for (int p33 = 0; p33 < k23; p33++) {
							tessellator.vertex(x + p33 + 0.0F, i8 + 0.0F, y + k23, (v + p33 + 0.5F) * r20 + n16, (w + k23) * r20 + p18);
							tessellator.vertex(x + p33 + 0.0F, i8 + h, y + k23, (v + p33 + 0.5F) * r20 + n16, (w + k23) * r20 + p18);
							tessellator.vertex(x + p33 + 0.0F, i8 + h, y + 0.0F, (v + p33 + 0.5F) * r20 + n16, (w + 0.0F) * r20 + p18);
							tessellator.vertex(x + p33 + 0.0F, i8 + 0.0F, y + 0.0F, (v + p33 + 0.5F) * r20 + n16, (w + 0.0F) * r20 + p18);
						}
					}

					if (n27 <= 1) {
						tessellator.normal(1.0F, 0.0F, 0.0F);

						for (int q34 = 0; q34 < k23; q34++) {
							tessellator.vertex(x + q34 + 1.0F - u, i8 + 0.0F, y + k23, (v + q34 + 0.5F) * r20 + n16, (w + k23) * r20 + p18);
							tessellator.vertex(x + q34 + 1.0F - u, i8 + h, y + k23, (v + q34 + 0.5F) * r20 + n16, (w + k23) * r20 + p18);
							tessellator.vertex(x + q34 + 1.0F - u, i8 + h, y + 0.0F, (v + q34 + 0.5F) * r20 + n16, (w + 0.0F) * r20 + p18);
							tessellator.vertex(x + q34 + 1.0F - u, i8 + 0.0F, y + 0.0F, (v + q34 + 0.5F) * r20 + n16, (w + 0.0F) * r20 + p18);
						}
					}

					tessellator.color(j12 * 0.8F, k13 * 0.8F, l14 * 0.8F, 0.8F);
					if (o28 > -1) {
						tessellator.normal(0.0F, 0.0F, -1.0F);

						for (int r35 = 0; r35 < k23; r35++) {
							tessellator.vertex(x + 0.0F, i8 + h, y + r35 + 0.0F, (v + 0.0F) * r20 + n16, (w + r35 + 0.5F) * r20 + p18);
							tessellator.vertex(x + k23, i8 + h, y + r35 + 0.0F, (v + k23) * r20 + n16, (w + r35 + 0.5F) * r20 + p18);
							tessellator.vertex(x + k23, i8 + 0.0F, y + r35 + 0.0F, (v + k23) * r20 + n16, (w + r35 + 0.5F) * r20 + p18);
							tessellator.vertex(x + 0.0F, i8 + 0.0F, y + r35 + 0.0F, (v + 0.0F) * r20 + n16, (w + r35 + 0.5F) * r20 + p18);
						}
					}

					if (o28 <= 1) {
						tessellator.normal(0.0F, 0.0F, 1.0F);

						for (int s36 = 0; s36 < k23; s36++) {
							tessellator.vertex(x + 0.0F, i8 + h, y + s36 + 1.0F - u, (v + 0.0F) * r20 + n16, (w + s36 + 0.5F) * r20 + p18);
							tessellator.vertex(x + k23, i8 + h, y + s36 + 1.0F - u, (v + k23) * r20 + n16, (w + s36 + 0.5F) * r20 + p18);
							tessellator.vertex(x + k23, i8 + 0.0F, y + s36 + 1.0F - u, (v + k23) * r20 + n16, (w + s36 + 0.5F) * r20 + p18);
							tessellator.vertex(x + 0.0F, i8 + 0.0F, y + s36 + 1.0F - u, (v + 0.0F) * r20 + n16, (w + s36 + 0.5F) * r20 + p18);
						}
					}

					tessellator.draw();
				}
			}
		}

		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glDisable(3042);
		GL11.glEnable(2884);
	}

	public boolean compileChunks(LivingEntity camera, boolean force) {
		int i = 0;
		if (i != 0) {
			Collections.sort(this.dirtyChunks, new DirtyChunkSorter(camera));
			int j = this.dirtyChunks.size() - 1;
			int l = this.dirtyChunks.size();

			for (int m = 0; m < l; m++) {
				ChunkBuilder chunkBuilder10 = this.dirtyChunks.get(j - m);
				if (!force) {
					if (chunkBuilder10.squaredDistanceTo(camera) > 256.0F) {
						if (chunkBuilder10.inFrustum) {
							if (m >= 3) {
								return false;
							}
						} else if (m >= 1) {
							return false;
						}
					}
				} else if (!chunkBuilder10.inFrustum) {
					continue;
				}

				chunkBuilder10.rebuild();
				this.dirtyChunks.remove(chunkBuilder10);
				chunkBuilder10.dirty = false;
			}

			return this.dirtyChunks.size() == 0;
		} else {
			int k = 2;
			DirtyChunkSorter dirtyChunkSorter = new DirtyChunkSorter(camera);
			ChunkBuilder[] chunkBuilders = new ChunkBuilder[k];
			Object object = null;
			int n = this.dirtyChunks.size();
			int o = 0;

			for (int p = 0; p < n; p++) {
				ChunkBuilder chunkBuilder16 = this.dirtyChunks.get(p);
				if (!force) {
					if (chunkBuilder16.squaredDistanceTo(camera) > 256.0F) {
						int r = 0;

						while (r < k && (chunkBuilders[r] == null || dirtyChunkSorter.compare(chunkBuilders[r], chunkBuilder16) <= 0)) {
							r++;
						}

						if (--r <= 0) {
							continue;
						}

						int t = r;

						while (--t != 0) {
							chunkBuilders[t - 1] = chunkBuilders[t];
						}

						chunkBuilders[r] = chunkBuilder16;
						continue;
					}
				} else if (!chunkBuilder16.inFrustum) {
					continue;
				}

				if (object == null) {
					object = new ArrayList();
				}

				o++;
				object.add(chunkBuilder16);
				this.dirtyChunks.set(p, null);
			}

			if (object != null) {
				if (object.size() > 1) {
					Collections.sort((List<ChunkBuilder>)object, dirtyChunkSorter);
				}

				for (int var21 = object.size() - 1; var21 >= 0; var21--) {
					ChunkBuilder chunkBuilder17 = (ChunkBuilder)object.get(var21);
					chunkBuilder17.rebuild();
					chunkBuilder17.dirty = false;
				}
			}

			int var22 = 0;

			for (int q = k - 1; q >= 0; q--) {
				ChunkBuilder chunkBuilder20 = chunkBuilders[q];
				if (chunkBuilder20 != null) {
					if (!chunkBuilder20.inFrustum && q != k - 1) {
						chunkBuilders[q] = null;
						chunkBuilders[0] = null;
						break;
					}

					chunkBuilders[q].rebuild();
					chunkBuilders[q].dirty = false;
					var22++;
				}
			}

			int var25 = 0;
			int s = 0;

			for (int u = this.dirtyChunks.size(); var25 != u; var25++) {
				ChunkBuilder chunkBuilder24 = this.dirtyChunks.get(var25);
				if (chunkBuilder24 != null) {
					int v = 0;

					for (int w = 0; w < k && v == 0; w++) {
						if (chunkBuilder24 == chunkBuilders[w]) {
							v = 1;
						}
					}

					if (v == 0) {
						if (s != var25) {
							this.dirtyChunks.set(s, chunkBuilder24);
						}

						s++;
					}
				}
			}

			while (--var25 >= s) {
				this.dirtyChunks.remove(var25);
			}

			return n == o + var22;
		}
	}

	public void renderMiningProgress(PlayerEntity entity, HitResult hit, int i, ItemStack handStack, float tickDelta) {
		Tessellator tessellator = Tessellator.INSTANCE;
		GL11.glEnable(3042);
		GL11.glEnable(3008);
		GL11.glBlendFunc(770, 1);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, (MathHelper.sin((float)System.currentTimeMillis() / 100.0F) * 0.2F + 0.4F) * 0.5F);
		if (i == 0) {
			if (this.miningProgress > 0.0F) {
				GL11.glBlendFunc(774, 768);
				int i7 = this.textureManager.getTextureId("/terrain.png");
				GL11.glBindTexture(3553, i7);
				GL11.glColor4f(1.0F, 1.0F, 1.0F, 0.5F);
				GL11.glPushMatrix();
				int j = this.world.getBlockId(hit.blockX, hit.blockY, hit.blockZ);
				Block block = j > 0 ? Block.BLOCKS[j] : null;
				GL11.glDisable(3008);
				GL11.glPolygonOffset(-3.0F, -3.0F);
				GL11.glEnable(32823);
				double d = entity.lastTickX + (entity.x - entity.lastTickX) * tickDelta;
				double e = entity.lastTickY + (entity.y - entity.lastTickY) * tickDelta;
				double f17 = entity.lastTickZ + (entity.z - entity.lastTickZ) * tickDelta;
				if (block == null) {
					block = Block.STONE;
				}

				GL11.glEnable(3008);
				tessellator.startQuads();
				tessellator.setOffset(-d, -e, -f17);
				tessellator.disableColor();
				this.blockRenderManager.renderWithTexture(block, hit.blockX, hit.blockY, hit.blockZ, 240 + (int)(this.miningProgress * 10.0F));
				tessellator.draw();
				tessellator.setOffset(0.0, 0.0, 0.0);
				GL11.glDisable(3008);
				GL11.glPolygonOffset(0.0F, 0.0F);
				GL11.glDisable(32823);
				GL11.glEnable(3008);
				GL11.glDepthMask(true);
				GL11.glPopMatrix();
			}
		} else if (handStack != null) {
			GL11.glBlendFunc(770, 771);
			float f8 = MathHelper.sin((float)System.currentTimeMillis() / 100.0F) * 0.2F + 0.8F;
			GL11.glColor4f(f8, f8, f8, MathHelper.sin((float)System.currentTimeMillis() / 200.0F) * 0.2F + 0.5F);
			int k = this.textureManager.getTextureId("/terrain.png");
			GL11.glBindTexture(3553, k);
			int l = hit.blockX;
			int m = hit.blockY;
			int n = hit.blockZ;
			if (hit.side == 0) {
				m--;
			}

			if (hit.side == 1) {
				m++;
			}

			if (hit.side == 2) {
				n--;
			}

			if (hit.side == 3) {
				n++;
			}

			if (hit.side == 4) {
				l--;
			}

			if (hit.side == 5) {
				l++;
			}
		}

		GL11.glDisable(3042);
		GL11.glDisable(3008);
	}

	public void renderBlockOutline(PlayerEntity player, HitResult hitResult, int i, ItemStack handStack, float tickDelta) {
		if (i == 0 && hitResult.type == HitResultType.BLOCK) {
			GL11.glEnable(3042);
			GL11.glBlendFunc(770, 771);
			GL11.glColor4f(0.0F, 0.0F, 0.0F, 0.4F);
			GL11.glLineWidth(2.0F);
			GL11.glDisable(3553);
			GL11.glDepthMask(false);
			float f6 = 0.002F;
			int i7 = this.world.getBlockId(hitResult.blockX, hitResult.blockY, hitResult.blockZ);
			if (i7 > 0) {
				Block.BLOCKS[i7].updateBoundingBox(this.world, hitResult.blockX, hitResult.blockY, hitResult.blockZ);
				double d = player.lastTickX + (player.x - player.lastTickX) * tickDelta;
				double e = player.lastTickY + (player.y - player.lastTickY) * tickDelta;
				double f10 = player.lastTickZ + (player.z - player.lastTickZ) * tickDelta;
				this.renderOutline(
					Block.BLOCKS[i7].getBoundingBox(this.world, hitResult.blockX, hitResult.blockY, hitResult.blockZ).expand(f6, f6, f6).offset(-d, -e, -f10)
				);
			}

			GL11.glDepthMask(true);
			GL11.glEnable(3553);
			GL11.glDisable(3042);
		}
	}

	private void renderOutline(Box box) {
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.start(3);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.maxZ);
		tessellator.vertex(box.minX, box.minY, box.maxZ);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.draw();
		tessellator.start(3);
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.draw();
		tessellator.start(1);
		tessellator.vertex(box.minX, box.minY, box.minZ);
		tessellator.vertex(box.minX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.minZ);
		tessellator.vertex(box.maxX, box.maxY, box.minZ);
		tessellator.vertex(box.maxX, box.minY, box.maxZ);
		tessellator.vertex(box.maxX, box.maxY, box.maxZ);
		tessellator.vertex(box.minX, box.minY, box.maxZ);
		tessellator.vertex(box.minX, box.maxY, box.maxZ);
		tessellator.draw();
	}

	public void markDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		int i = MathHelper.floorDiv(minX, 16);
		int j = MathHelper.floorDiv(minY, 16);
		int k = MathHelper.floorDiv(minZ, 16);
		int l = MathHelper.floorDiv(maxX, 16);
		int m = MathHelper.floorDiv(maxY, 16);
		int n = MathHelper.floorDiv(maxZ, 16);

		for (int o = i; o <= l; o++) {
			int p = o % this.chunkCountX;
			if (p < 0) {
				p += this.chunkCountX;
			}

			for (int q = j; q <= m; q++) {
				int r = q % this.chunkCountY;
				if (r < 0) {
					r += this.chunkCountY;
				}

				for (int s = k; s <= n; s++) {
					int t = s % this.chunkCountZ;
					if (t < 0) {
						t += this.chunkCountZ;
					}

					int u = (t * this.chunkCountY + r) * this.chunkCountX + p;
					ChunkBuilder chunkBuilder = this.chunks[u];
					if (!chunkBuilder.dirty) {
						this.dirtyChunks.add(chunkBuilder);
						chunkBuilder.invalidate();
					}
				}
			}
		}
	}

	@Override
	public void blockUpdate(int x, int y, int z) {
		this.markDirty(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1);
	}

	@Override
	public void setBlocksDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		this.markDirty(minX - 1, minY - 1, minZ - 1, maxX + 1, maxY + 1, maxZ + 1);
	}

	public void cullChunks(Culler culler, float tickDelta) {
		for (int i = 0; i < this.chunks.length; i++) {
			if (!this.chunks[i].hasNoGeometry() && (!this.chunks[i].inFrustum || (i + this.cullStep & 15) == 0)) {
				this.chunks[i].updateFrustum(culler);
			}
		}

		this.cullStep++;
	}

	@Override
	public void playStreaming(String stream, int x, int y, int z) {
		if (stream != null) {
			this.client.inGameHud.setRecordPlayingOverlay("C418 - " + stream);
		}

		this.client.soundManager.playStreaming(stream, x, y, z, 1.0F, 1.0F);
	}

	@Override
	public void playSound(String sound, double x, double y, double z, float volume, float pitch) {
		float f = 16.0F;
		if (volume > 1.0F) {
			f *= volume;
		}

		if (this.client.camera.getSquaredDistance(x, y, z) < f * f) {
			this.client.soundManager.playSound(sound, (float)x, (float)y, (float)z, volume, pitch);
		}
	}

	@Override
	public void addParticle(String particle, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
		if (this.client != null && this.client.camera != null && this.client.particleManager != null) {
			double d = this.client.camera.x - x;
			double e = this.client.camera.y - y;
			double f = this.client.camera.z - z;
			double g = 16.0;
			if (!(d * d + e * e + f * f > g * g)) {
				if (particle.equals("bubble")) {
					this.client.particleManager.addParticle(new WaterBubbleParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				} else if (particle.equals("smoke")) {
					this.client.particleManager.addParticle(new FireSmokeParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				} else if (particle.equals("note")) {
					this.client.particleManager.addParticle(new NoteParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				} else if (particle.equals("portal")) {
					this.client.particleManager.addParticle(new PortalParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				} else if (particle.equals("explode")) {
					this.client.particleManager.addParticle(new ExplosionParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				} else if (particle.equals("flame")) {
					this.client.particleManager.addParticle(new FlameParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				} else if (particle.equals("lava")) {
					this.client.particleManager.addParticle(new LavaEmberParticle(this.world, x, y, z));
				} else if (particle.equals("footstep")) {
					this.client.particleManager.addParticle(new FootstepParticle(this.textureManager, this.world, x, y, z));
				} else if (particle.equals("splash")) {
					this.client.particleManager.addParticle(new WaterSplashParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				} else if (particle.equals("largesmoke")) {
					this.client.particleManager.addParticle(new FireSmokeParticle(this.world, x, y, z, velocityX, velocityY, velocityZ, 2.5F));
				} else if (particle.equals("reddust")) {
					this.client.particleManager.addParticle(new RedDustParticle(this.world, x, y, z, (float)velocityX, (float)velocityY, (float)velocityZ));
				} else if (particle.equals("snowballpoof")) {
					this.client.particleManager.addParticle(new ItemParticle(this.world, x, y, z, Item.SNOWBALL));
				} else if (particle.equals("snowshovel")) {
					this.client.particleManager.addParticle(new SnowParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				} else if (particle.equals("slime")) {
					this.client.particleManager.addParticle(new ItemParticle(this.world, x, y, z, Item.SLIMEBALL));
				} else if (particle.equals("heart")) {
					this.client.particleManager.addParticle(new HeartParticle(this.world, x, y, z, velocityX, velocityY, velocityZ));
				}
			}
		}
	}

	@Override
	public void notifyEntityAdded(Entity entity) {
		entity.updateCapeUrl();
		if (entity.skinUrl != null) {
			this.textureManager.downloadImage(entity.skinUrl, new SkinImageProcessor());
		}

		if (entity.capeUrl != null) {
			this.textureManager.downloadImage(entity.capeUrl, new SkinImageProcessor());
		}
	}

	@Override
	public void notifyEntityRemoved(Entity entity) {
		if (entity.skinUrl != null) {
			this.textureManager.releaseImage(entity.skinUrl);
		}

		if (entity.capeUrl != null) {
			this.textureManager.releaseImage(entity.capeUrl);
		}
	}

	@Override
	public void notifyAmbientDarknessChanged() {
		for (int i = 0; i < this.chunks.length; i++) {
			if (this.chunks[i].hasSkyLight && !this.chunks[i].dirty) {
				this.dirtyChunks.add(this.chunks[i]);
				this.chunks[i].invalidate();
			}
		}
	}

	@Override
	public void updateBlockEntity(int x, int y, int z, BlockEntity blockEntity) {
	}

	public void releaseGlLists() {
		GlAllocationUtils.deleteDisplayLists(this.chunkGlList);
	}

	@Override
	public void worldEvent(PlayerEntity player, int event, int x, int y, int z, int data) {
		Random random = this.world.random;
		switch (event) {
			case 1000:
				this.world.playSound(x, y, z, "random.click", 1.0F, 1.0F);
				break;
			case 1001:
				this.world.playSound(x, y, z, "random.click", 1.0F, 1.2F);
				break;
			case 1002:
				this.world.playSound(x, y, z, "random.bow", 1.0F, 1.2F);
				break;
			case 1003:
				if (Math.random() < 0.5) {
					this.world.playSound(x + 0.5, y + 0.5, z + 0.5, "random.door_open", 1.0F, this.world.random.nextFloat() * 0.1F + 0.9F);
				} else {
					this.world.playSound(x + 0.5, y + 0.5, z + 0.5, "random.door_close", 1.0F, this.world.random.nextFloat() * 0.1F + 0.9F);
				}
				break;
			case 1004:
				this.world.playSound(x + 0.5F, y + 0.5F, z + 0.5F, "random.fizz", 0.5F, 2.6F + (random.nextFloat() - random.nextFloat()) * 0.8F);
				break;
			case 1005:
				if (Item.ITEMS[data] instanceof MusicDiscItem) {
					this.world.playStreaming(((MusicDiscItem)Item.ITEMS[data]).sound, x, y, z);
				} else {
					this.world.playStreaming(null, x, y, z);
				}
				break;
			case 2000:
				int i8 = data % 3 - 1;
				int j9 = data / 3 % 3 - 1;
				double d = x + i8 * 0.6 + 0.5;
				double e = y + 0.5;
				double f = z + j9 * 0.6 + 0.5;

				for (int k13 = 0; k13 < 10; k13++) {
					double g = random.nextDouble() * 0.2 + 0.01;
					double h = d + i8 * 0.01 + (random.nextDouble() - 0.5) * j9 * 0.5;
					double i18 = e + (random.nextDouble() - 0.5) * 0.5;
					double j19 = f + j9 * 0.01 + (random.nextDouble() - 0.5) * i8 * 0.5;
					double k20 = i8 * g + random.nextGaussian() * 0.01;
					double l21 = -0.03 + random.nextGaussian() * 0.01;
					double m = j9 * g + random.nextGaussian() * 0.01;
					this.addParticle("smoke", h, i18, j19, k20, l21, m);
				}
				break;
			case 2001:
				int l14 = data & 0xFF;
				if (l14 > 0) {
					Block block = Block.BLOCKS[l14];
					this.client
						.soundManager
						.playSound(
							block.soundGroup.getBreakSound(), x + 0.5F, y + 0.5F, z + 0.5F, (block.soundGroup.getVolume() + 1.0F) / 2.0F, block.soundGroup.getPitch() * 0.8F
						);
				}

				this.client.particleManager.addBlockBreakParticles(x, y, z, data & 0xFF, data >> 8 & 0xFF);
		}
	}
}
