package net.minecraft.client.particle;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ParticleManager {
	protected World world;
	private List<Particle>[] particles = new List[4];
	private TextureManager textureManager;
	private Random random = new Random();

	public ParticleManager(World world, TextureManager textureManager) {
		if (world != null) {
			this.world = world;
		}

		this.textureManager = textureManager;

		for (int i = 0; i < 4; i++) {
			this.particles[i] = new ArrayList<>();
		}
	}

	public void addParticle(Particle particle) {
		int i = particle.getGroup();
		if (this.particles[i].size() >= 4000) {
			this.particles[i].remove(0);
		}

		this.particles[i].add(particle);
	}

	public void removeDeadParticles() {
		for (int i = 0; i < 4; i++) {
			for (int j = 0; j < this.particles[i].size(); j++) {
				Particle particle = this.particles[i].get(j);
				particle.tick();
				if (particle.dead) {
					this.particles[i].remove(j--);
				}
			}
		}
	}

	public void render(Entity entity, float partialTicks) {
		float f = MathHelper.cos(entity.yaw * (float) Math.PI / 180.0F);
		float g = MathHelper.sin(entity.yaw * (float) Math.PI / 180.0F);
		float h = -g * MathHelper.sin(entity.pitch * (float) Math.PI / 180.0F);
		float i6 = f * MathHelper.sin(entity.pitch * (float) Math.PI / 180.0F);
		float j7 = MathHelper.cos(entity.pitch * (float) Math.PI / 180.0F);
		Particle.xOffset = entity.lastTickX + (entity.x - entity.lastTickX) * partialTicks;
		Particle.yOffset = entity.lastTickY + (entity.y - entity.lastTickY) * partialTicks;
		Particle.zOffset = entity.lastTickZ + (entity.z - entity.lastTickZ) * partialTicks;

		for (int i8 = 0; i8 < 3; i8++) {
			if (this.particles[i8].size() != 0) {
				int j9 = 0;
				if (i8 == 0) {
					j9 = this.textureManager.getTextureId("/particles.png");
				}

				if (i8 == 1) {
					j9 = this.textureManager.getTextureId("/terrain.png");
				}

				if (i8 == 2) {
					j9 = this.textureManager.getTextureId("/gui/items.png");
				}

				GL11.glBindTexture(3553, j9);
				Tessellator tessellator = Tessellator.INSTANCE;
				tessellator.startQuads();

				for (int k = 0; k < this.particles[i8].size(); k++) {
					Particle particle = this.particles[i8].get(k);
					particle.render(tessellator, partialTicks, f, j7, g, h, i6);
				}

				tessellator.draw();
			}
		}
	}

	public void renderLit(Entity entity, float partialTicks) {
		int i = 3;
		if (this.particles[i].size() != 0) {
			Tessellator tessellator = Tessellator.INSTANCE;

			for (int j = 0; j < this.particles[i].size(); j++) {
				Particle particle = this.particles[i].get(j);
				particle.render(tessellator, partialTicks, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
			}
		}
	}

	public void setWorld(World world) {
		this.world = world;

		for (int i = 0; i < 4; i++) {
			this.particles[i].clear();
		}
	}

	public void addBlockBreakParticles(int x, int y, int z, int blockId, int blockMeta) {
		if (blockId != 0) {
			Block block = Block.BLOCKS[blockId];
			int i = 4;

			for (int j = 0; j < i; j++) {
				for (int k = 0; k < i; k++) {
					for (int l = 0; l < i; l++) {
						double d = x + (j + 0.5) / i;
						double e = y + (k + 0.5) / i;
						double f = z + (l + 0.5) / i;
						int m = this.random.nextInt(6);
						this.addParticle(new BlockParticle(this.world, d, e, f, d - x - 0.5, e - y - 0.5, f - z - 0.5, block, m, blockMeta).color(x, y, z));
					}
				}
			}
		}
	}

	public void addBlockBreakingParticles(int x, int y, int z, int side) {
		int i = this.world.getBlockId(x, y, z);
		if (i != 0) {
			Block block = Block.BLOCKS[i];
			float f7 = 0.1F;
			double d = x + this.random.nextDouble() * (block.maxX - block.minX - f7 * 2.0F) + f7 + block.minX;
			double e = y + this.random.nextDouble() * (block.maxY - block.minY - f7 * 2.0F) + f7 + block.minY;
			double f10 = z + this.random.nextDouble() * (block.maxZ - block.minZ - f7 * 2.0F) + f7 + block.minZ;
			if (side == 0) {
				e = y + block.minY - f7;
			}

			if (side == 1) {
				e = y + block.maxY + f7;
			}

			if (side == 2) {
				f10 = z + block.minZ - f7;
			}

			if (side == 3) {
				f10 = z + block.maxZ + f7;
			}

			if (side == 4) {
				d = x + block.minX - f7;
			}

			if (side == 5) {
				d = x + block.maxX + f7;
			}

			this.addParticle(
				new BlockParticle(this.world, d, e, f10, 0.0, 0.0, 0.0, block, side, this.world.getBlockMeta(x, y, z)).color(x, y, z).multiplyVelocity(0.2F).setScale(0.6F)
			);
		}
	}

	@Override
	public String toString() {
		return "" + (this.particles[0].size() + this.particles[1].size() + this.particles[2].size());
	}
}
