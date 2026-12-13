package net.minecraft.world.event.listener;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

public interface GameEventListener {
	void blockUpdate(int x, int y, int z);

	void setBlocksDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ);

	void playSound(String sound, double x, double y, double z, float volume, float pitch);

	void addParticle(String particle, double x, double y, double z, double velocityX, double velocityY, double velocityZ);

	void notifyEntityAdded(Entity entity);

	void notifyEntityRemoved(Entity entity);

	void notifyAmbientDarknessChanged();

	void playStreaming(String stream, int x, int y, int z);

	void updateBlockEntity(int x, int y, int z, BlockEntity blockEntity);

	void worldEvent(PlayerEntity player, int event, int x, int y, int z, int data);
}
