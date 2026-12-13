package net.minecraft.server.world;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.event.listener.GameEventListener;

@Environment(EnvType.SERVER)
public class ServerWorldEventListener implements GameEventListener {
	private MinecraftServer server;
	private ServerWorld world;

	public ServerWorldEventListener(MinecraftServer server, ServerWorld world) {
		this.server = server;
		this.world = world;
	}

	@Override
	public void addParticle(String particle, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
	}

	@Override
	public void notifyEntityAdded(Entity entity) {
		this.server.getEntityTracker(this.world.dimension.id).onEntityAdded(entity);
	}

	@Override
	public void notifyEntityRemoved(Entity entity) {
		this.server.getEntityTracker(this.world.dimension.id).onEntityRemoved(entity);
	}

	@Override
	public void playSound(String sound, double x, double y, double z, float volume, float pitch) {
	}

	@Override
	public void setBlocksDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	}

	@Override
	public void notifyAmbientDarknessChanged() {
	}

	@Override
	public void blockUpdate(int x, int y, int z) {
		this.server.playerManager.markDirty(x, y, z, this.world.dimension.id);
	}

	@Override
	public void playStreaming(String stream, int x, int y, int z) {
	}

	@Override
	public void updateBlockEntity(int x, int y, int z, BlockEntity blockEntity) {
		this.server.playerManager.updateBlockEntity(x, y, z, blockEntity);
	}

	@Override
	public void worldEvent(PlayerEntity player, int event, int x, int y, int z, int data) {
		this.server.playerManager.sendToAround(player, x, y, z, 64.0, this.world.dimension.id, new WorldEventS2CPacket(event, x, y, z, data));
	}
}
