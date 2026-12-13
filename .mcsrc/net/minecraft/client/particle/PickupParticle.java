package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class PickupParticle extends Particle {
	private Entity entity;
	private Entity collector;
	private int pickupAge = 0;
	private int lifetime = 0;
	private float offsetY;

	public PickupParticle(World world, Entity entity, Entity collector, float offsetY) {
		super(world, entity.x, entity.y, entity.z, entity.velocityX, entity.velocityY, entity.velocityZ);
		this.entity = entity;
		this.collector = collector;
		this.lifetime = 3;
		this.offsetY = offsetY;
	}

	@Override
	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		float f8 = (this.pickupAge + partialTicks) / this.lifetime;
		f8 *= f8;
		double d = this.entity.x;
		double e = this.entity.y;
		double f11 = this.entity.z;
		double g12 = this.collector.lastTickX + (this.collector.x - this.collector.lastTickX) * partialTicks;
		double h = this.collector.lastTickY + (this.collector.y - this.collector.lastTickY) * partialTicks + this.offsetY;
		double i14 = this.collector.lastTickZ + (this.collector.z - this.collector.lastTickZ) * partialTicks;
		double j15 = d + (g12 - d) * f8;
		double k16 = e + (h - e) * f8;
		double l = f11 + (i14 - f11) * f8;
		int i18 = MathHelper.floor(j15);
		int j19 = MathHelper.floor(k16 + this.standingEyeHeight / 2.0F);
		int k20 = MathHelper.floor(l);
		float g21 = this.world.getLuminance(i18, j19, k20);
		j15 -= xOffset;
		k16 -= yOffset;
		l -= zOffset;
		GL11.glColor4f(g21, g21, g21, 1.0F);
		EntityRenderDispatcher.INSTANCE.render(this.entity, (float)j15, (float)k16, (float)l, this.entity.yaw, partialTicks);
	}

	@Override
	public void tick() {
		this.pickupAge++;
		if (this.pickupAge == this.lifetime) {
			this.markDead();
		}
	}

	@Override
	public int getGroup() {
		return 3;
	}
}
