package net.minecraft.client.render.entity;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.ChickenEntityModel;
import net.minecraft.client.render.entity.model.CowEntityModel;
import net.minecraft.client.render.entity.model.PigEntityModel;
import net.minecraft.client.render.entity.model.SheepEntityModel;
import net.minecraft.client.render.entity.model.SheepWoolEntityModel;
import net.minecraft.client.render.entity.model.SkeletonEntityModel;
import net.minecraft.client.render.entity.model.SlimeEntityModel;
import net.minecraft.client.render.entity.model.SquidEntityModel;
import net.minecraft.client.render.entity.model.WolfEntityModel;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.GiantEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.SquidEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.Item;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class EntityRenderDispatcher {
	private Map<Class<? extends Entity>, EntityRenderer<? extends Entity>> renderers = new HashMap<>();
	public static EntityRenderDispatcher INSTANCE = new EntityRenderDispatcher();
	private TextRenderer textRenderer;
	public static double offsetX;
	public static double offsetY;
	public static double offsetZ;
	public TextureManager textureManager;
	public HeldItemRenderer heldItemRenderer;
	public World world;
	public LivingEntity cameraEntity;
	public float yaw;
	public float pitch;
	public GameOptions options;
	public double x;
	public double y;
	public double z;

	private EntityRenderDispatcher() {
		this.renderers.put(SpiderEntity.class, new SpiderEntityRenderer());
		this.renderers.put(PigEntity.class, new PigEntityRenderer(new PigEntityModel(), new PigEntityModel(0.5F), 0.7F));
		this.renderers.put(SheepEntity.class, new SheepEntityRenderer(new SheepEntityModel(), new SheepWoolEntityModel(), 0.7F));
		this.renderers.put(CowEntity.class, new CowEntityRenderer(new CowEntityModel(), 0.7F));
		this.renderers.put(WolfEntity.class, new WolfEntityRenderer(new WolfEntityModel(), 0.5F));
		this.renderers.put(ChickenEntity.class, new ChickenEntityRenderer(new ChickenEntityModel(), 0.3F));
		this.renderers.put(CreeperEntity.class, new CreeperEntityRenderer());
		this.renderers.put(SkeletonEntity.class, new UndeadEntityRenderer(new SkeletonEntityModel(), 0.5F));
		this.renderers.put(ZombieEntity.class, new UndeadEntityRenderer(new ZombieEntityModel(), 0.5F));
		this.renderers.put(SlimeEntity.class, new SlimeEntityRenderer(new SlimeEntityModel(16), new SlimeEntityModel(0), 0.25F));
		this.renderers.put(PlayerEntity.class, new PlayerEntityRenderer());
		this.renderers.put(GiantEntity.class, new GiantEntityRenderer(new ZombieEntityModel(), 0.5F, 6.0F));
		this.renderers.put(GhastEntity.class, new GhastEntityRenderer());
		this.renderers.put(SquidEntity.class, new SquidEntityRenderer(new SquidEntityModel(), 0.7F));
		this.renderers.put(LivingEntity.class, new LivingEntityRenderer(new BipedEntityModel(), 0.5F));
		this.renderers.put(Entity.class, new BoxEntityRenderer());
		this.renderers.put(PaintingEntity.class, new PaintingEntityRenderer());
		this.renderers.put(ArrowEntity.class, new ArrowEntityRenderer());
		this.renderers.put(SnowballEntity.class, new ProjectileEntityRenderer(Item.SNOWBALL.getTextureId(0)));
		this.renderers.put(EggEntity.class, new ProjectileEntityRenderer(Item.EGG.getTextureId(0)));
		this.renderers.put(FireballEntity.class, new FireballEntityRenderer());
		this.renderers.put(ItemEntity.class, new ItemRenderer());
		this.renderers.put(TntEntity.class, new TntEntityRenderer());
		this.renderers.put(FallingBlockEntity.class, new FallingBlockEntityRenderer());
		this.renderers.put(MinecartEntity.class, new MinecartEntityRenderer());
		this.renderers.put(BoatEntity.class, new BoatEntityRenderer());
		this.renderers.put(FishingBobberEntity.class, new FishingBobberEntityRenderer());
		this.renderers.put(LightningEntity.class, new LightningEntityRenderer());

		for (EntityRenderer entityRenderer : this.renderers.values()) {
			entityRenderer.setDispatcher(this);
		}
	}

	public <T extends Entity> EntityRenderer<T> get(Class<? extends Entity> entityClass) {
		EntityRenderer entityRenderer = this.renderers.get(entityClass);
		if (entityRenderer == null && entityClass != Entity.class) {
			entityRenderer = this.get(entityClass.getSuperclass());
			this.renderers.put(entityClass, entityRenderer);
		}

		return entityRenderer;
	}

	public <T extends Entity> EntityRenderer<T> get(Entity entity) {
		return this.get((Class<? extends Entity>)entity.getClass());
	}

	public void init(World world, TextureManager textureManager, TextRenderer textRenderer, LivingEntity livingEntity, GameOptions options, float scale) {
		this.world = world;
		this.textureManager = textureManager;
		this.options = options;
		this.cameraEntity = livingEntity;
		this.textRenderer = textRenderer;
		if (livingEntity.isSleeping()) {
			int i = world.getBlockId(MathHelper.floor(livingEntity.x), MathHelper.floor(livingEntity.y), MathHelper.floor(livingEntity.z));
			if (i == Block.BED.id) {
				int j = world.getBlockMeta(MathHelper.floor(livingEntity.x), MathHelper.floor(livingEntity.y), MathHelper.floor(livingEntity.z));
				int k = j & 3;
				this.yaw = k * 90 + 180;
				this.pitch = 0.0F;
			}
		} else {
			this.yaw = livingEntity.prevYaw + (livingEntity.yaw - livingEntity.prevYaw) * scale;
			this.pitch = livingEntity.prevPitch + (livingEntity.pitch - livingEntity.prevPitch) * scale;
		}

		this.x = livingEntity.lastTickX + (livingEntity.x - livingEntity.lastTickX) * scale;
		this.y = livingEntity.lastTickY + (livingEntity.y - livingEntity.lastTickY) * scale;
		this.z = livingEntity.lastTickZ + (livingEntity.z - livingEntity.lastTickZ) * scale;
	}

	public void render(Entity entity, float scale) {
		double d = entity.lastTickX + (entity.x - entity.lastTickX) * scale;
		double e = entity.lastTickY + (entity.y - entity.lastTickY) * scale;
		double f5 = entity.lastTickZ + (entity.z - entity.lastTickZ) * scale;
		float f6 = entity.prevYaw + (entity.yaw - entity.prevYaw) * scale;
		float g = entity.getBrightnessAtEyes(scale);
		GL11.glColor3f(g, g, g);
		this.render(entity, d - offsetX, e - offsetY, f5 - offsetZ, f6, scale);
	}

	public void render(Entity entity, double x, double y, double z, float yaw, float pitch) {
		EntityRenderer entityRenderer = this.get(entity);
		if (entityRenderer != null) {
			entityRenderer.render(entity, x, y, z, yaw, pitch);
			entityRenderer.postRender(entity, x, y, z, yaw, pitch);
		}
	}

	public void setWorld(World world) {
		this.world = world;
	}

	public double squaredDistanceTo(double x, double y, double z) {
		double d = x - this.x;
		double e = y - this.y;
		double f = z - this.z;
		return d * d + e * e + f * f;
	}

	public TextRenderer getTextRenderer() {
		return this.textRenderer;
	}
}
