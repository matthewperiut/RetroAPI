package net.minecraft.client.render.block.entity;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.entity.PistonBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class BlockEntityRenderDispatcher {
	private Map<Class<? extends BlockEntity>, BlockEntityRenderer<? extends BlockEntity>> renderers = new HashMap<>();
	public static BlockEntityRenderDispatcher INSTANCE = new BlockEntityRenderDispatcher();
	private TextRenderer textRenderer;
	public static double offsetX;
	public static double offsetY;
	public static double offsetZ;
	public TextureManager textureManager;
	public World world;
	public LivingEntity camera;
	public float cameraYaw;
	public float cameraPitch;
	public double cameraX;
	public double cameraY;
	public double cameraZ;

	private BlockEntityRenderDispatcher() {
		this.renderers.put(SignBlockEntity.class, new SignBlockEntityRenderer());
		this.renderers.put(MobSpawnerBlockEntity.class, new MobSpawnerBlockEntityRenderer());
		this.renderers.put(PistonBlockEntity.class, new PistonBlockEntityRenderer());

		for (BlockEntityRenderer blockEntityRenderer : this.renderers.values()) {
			blockEntityRenderer.setDispatcher(this);
		}
	}

	public <T extends BlockEntity> BlockEntityRenderer<T> getRenderer(Class<? extends BlockEntity> type) {
		BlockEntityRenderer blockEntityRenderer = this.renderers.get(type);
		if (blockEntityRenderer == null && type != BlockEntity.class) {
			blockEntityRenderer = this.getRenderer(type.getSuperclass());
			this.renderers.put(type, blockEntityRenderer);
		}

		return blockEntityRenderer;
	}

	public boolean hasRenderer(BlockEntity blockEntity) {
		return this.getRenderer(blockEntity) != null;
	}

	public <T extends BlockEntity> BlockEntityRenderer<T> getRenderer(BlockEntity blockEntity) {
		return blockEntity == null ? null : this.getRenderer((Class<? extends BlockEntity>)blockEntity.getClass());
	}

	public void prepare(World world, TextureManager textureManager, TextRenderer textRenderer, LivingEntity camera, float tickDelta) {
		if (this.world != world) {
			this.setWorld(world);
		}

		this.textureManager = textureManager;
		this.camera = camera;
		this.textRenderer = textRenderer;
		this.cameraYaw = camera.prevYaw + (camera.yaw - camera.prevYaw) * tickDelta;
		this.cameraPitch = camera.prevPitch + (camera.pitch - camera.prevPitch) * tickDelta;
		this.cameraX = camera.lastTickX + (camera.x - camera.lastTickX) * tickDelta;
		this.cameraY = camera.lastTickY + (camera.y - camera.lastTickY) * tickDelta;
		this.cameraZ = camera.lastTickZ + (camera.z - camera.lastTickZ) * tickDelta;
	}

	public void render(BlockEntity blockEntity, float tickDelta) {
		if (blockEntity.distanceFrom(this.cameraX, this.cameraY, this.cameraZ) < 4096.0) {
			float f = this.world.getLuminance(blockEntity.x, blockEntity.y, blockEntity.z);
			GL11.glColor3f(f, f, f);
			this.render(blockEntity, blockEntity.x - offsetX, blockEntity.y - offsetY, blockEntity.z - offsetZ, tickDelta);
		}
	}

	public void render(BlockEntity blockEntity, double dx, double dy, double dz, float tickDelta) {
		BlockEntityRenderer blockEntityRenderer = this.getRenderer(blockEntity);
		if (blockEntityRenderer != null) {
			blockEntityRenderer.render(blockEntity, dx, dy, dz, tickDelta);
		}
	}

	public void setWorld(World world) {
		this.world = world;

		for (BlockEntityRenderer blockEntityRenderer : this.renderers.values()) {
			if (blockEntityRenderer != null) {
				blockEntityRenderer.setWorld(world);
			}
		}
	}

	public TextRenderer getTextRenderer() {
		return this.textRenderer;
	}
}
