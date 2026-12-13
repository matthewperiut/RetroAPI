package net.minecraft.client.network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URL;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MultiplayerInteractionManager;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.client.particle.PickupParticle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MapItem;
import net.minecraft.network.Connection;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.handshake.HandshakePacket;
import net.minecraft.network.packet.login.LoginHelloPacket;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.network.packet.play.DisconnectPacket;
import net.minecraft.network.packet.play.EntityAnimationPacket;
import net.minecraft.network.packet.play.PlayerMovePacket;
import net.minecraft.network.packet.play.PlayerRespawnPacket;
import net.minecraft.network.packet.play.ScreenHandlerAcknowledgementPacket;
import net.minecraft.network.packet.play.UpdateSignPacket;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkStatusUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.CloseScreenS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityDestroyS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityTrackerUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVehicleSetS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.network.packet.s2c.play.GameStateChangeS2CPacket;
import net.minecraft.network.packet.s2c.play.GlobalEntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.IncreaseStatS2CPacket;
import net.minecraft.network.packet.s2c.play.InventoryS2CPacket;
import net.minecraft.network.packet.s2c.play.ItemEntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.ItemPickupAnimationS2CPacket;
import net.minecraft.network.packet.s2c.play.LivingEntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.MapUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import net.minecraft.network.packet.s2c.play.PaintingEntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayNoteSoundS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerSleepUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerSpawnPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerSpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.ScreenHandlerPropertyUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.ClientWorld;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.world.storage.PersistentStateManager;

@Environment(EnvType.CLIENT)
public class ClientNetworkHandler extends NetworkHandler {
	private boolean disconnected = false;
	private Connection connection;
	public String message;
	private Minecraft minecraft;
	private ClientWorld world;
	private boolean started = false;
	public PersistentStateManager clientPersistentStateManager = new PersistentStateManager(null);
	Random random = new Random();

	public ClientNetworkHandler(Minecraft minecraft, String address, int port) throws IOException {
		this.minecraft = minecraft;
		Socket socket = new Socket(InetAddress.getByName(address), port);
		this.connection = new Connection(socket, "Client", this);
	}

	public void tick() {
		if (!this.disconnected) {
			this.connection.tick();
		}

		this.connection.interrupt();
	}

	@Override
	public void onHello(LoginHelloPacket packet) {
		this.minecraft.interactionManager = new MultiplayerInteractionManager(this.minecraft, this);
		this.minecraft.stats.increment(Stats.JOIN_MULTIPLAYER, 1);
		this.world = new ClientWorld(this, packet.worldSeed, packet.dimensionId);
		this.world.isRemote = true;
		this.minecraft.setWorld(this.world);
		this.minecraft.player.dimensionId = packet.dimensionId;
		this.minecraft.setScreen(new DownloadingTerrainScreen(this));
		this.minecraft.player.id = packet.protocolVersion;
	}

	@Override
	public void onItemEntitySpawn(ItemEntitySpawnS2CPacket packet) {
		double d = packet.x / 32.0;
		double e = packet.y / 32.0;
		double f = packet.z / 32.0;
		ItemEntity itemEntity = new ItemEntity(this.world, d, e, f, new ItemStack(packet.itemRawId, packet.itemCount, packet.itemDamage));
		itemEntity.velocityX = packet.velocityX / 128.0;
		itemEntity.velocityY = packet.velocityY / 128.0;
		itemEntity.velocityZ = packet.velocityZ / 128.0;
		itemEntity.trackedPosX = packet.x;
		itemEntity.trackedPosY = packet.y;
		itemEntity.trackedPosZ = packet.z;
		this.world.forceEntity(packet.id, itemEntity);
	}

	@Override
	public void onEntitySpawn(EntitySpawnS2CPacket packet) {
		double d = packet.x / 32.0;
		double e = packet.y / 32.0;
		double f = packet.z / 32.0;
		Object object = null;
		if (packet.entityType == 10) {
			object = new MinecartEntity(this.world, d, e, f, 0);
		}

		if (packet.entityType == 11) {
			object = new MinecartEntity(this.world, d, e, f, 1);
		}

		if (packet.entityType == 12) {
			object = new MinecartEntity(this.world, d, e, f, 2);
		}

		if (packet.entityType == 90) {
			object = new FishingBobberEntity(this.world, d, e, f);
		}

		if (packet.entityType == 60) {
			object = new ArrowEntity(this.world, d, e, f);
		}

		if (packet.entityType == 61) {
			object = new SnowballEntity(this.world, d, e, f);
		}

		if (packet.entityType == 63) {
			object = new FireballEntity(this.world, d, e, f, packet.velocityX / 8000.0, packet.velocityY / 8000.0, packet.velocityZ / 8000.0);
			packet.entityData = 0;
		}

		if (packet.entityType == 62) {
			object = new EggEntity(this.world, d, e, f);
		}

		if (packet.entityType == 1) {
			object = new BoatEntity(this.world, d, e, f);
		}

		if (packet.entityType == 50) {
			object = new TntEntity(this.world, d, e, f);
		}

		if (packet.entityType == 70) {
			object = new FallingBlockEntity(this.world, d, e, f, Block.SAND.id);
		}

		if (packet.entityType == 71) {
			object = new FallingBlockEntity(this.world, d, e, f, Block.GRAVEL.id);
		}

		if (object != null) {
			((Entity)object).trackedPosX = packet.x;
			((Entity)object).trackedPosY = packet.y;
			((Entity)object).trackedPosZ = packet.z;
			((Entity)object).yaw = 0.0F;
			((Entity)object).pitch = 0.0F;
			((Entity)object).id = packet.id;
			this.world.forceEntity(packet.id, (Entity)object);
			if (packet.entityData > 0) {
				if (packet.entityType == 60) {
					Entity entity10 = this.getEntity(packet.entityData);
					if (entity10 instanceof LivingEntity) {
						((ArrowEntity)object).owner = (LivingEntity)entity10;
					}
				}

				((Entity)object).setVelocityClient(packet.velocityX / 8000.0, packet.velocityY / 8000.0, packet.velocityZ / 8000.0);
			}
		}
	}

	@Override
	public void onLightningEntitySpawn(GlobalEntitySpawnS2CPacket packet) {
		double d = packet.x / 32.0;
		double e = packet.y / 32.0;
		double f = packet.z / 32.0;
		Object object = null;
		if (packet.type == 1) {
			object = new LightningEntity(this.world, d, e, f);
		}

		if (object != null) {
			((Entity)object).trackedPosX = packet.x;
			((Entity)object).trackedPosY = packet.y;
			((Entity)object).trackedPosZ = packet.z;
			((Entity)object).yaw = 0.0F;
			((Entity)object).pitch = 0.0F;
			((Entity)object).id = packet.id;
			this.world.spawnGlobalEntity((Entity)object);
		}
	}

	@Override
	public void onPaintingEntitySpawn(PaintingEntitySpawnS2CPacket packet) {
		PaintingEntity paintingEntity = new PaintingEntity(this.world, packet.x, packet.y, packet.z, packet.facing, packet.variant);
		this.world.forceEntity(packet.id, paintingEntity);
	}

	@Override
	public void onEntityVelocityUpdate(EntityVelocityUpdateS2CPacket packet) {
		Entity entity = this.getEntity(packet.id);
		if (entity != null) {
			entity.setVelocityClient(packet.velocityX / 8000.0, packet.velocityY / 8000.0, packet.velocityZ / 8000.0);
		}
	}

	@Override
	public void onEntityTrackerUpdate(EntityTrackerUpdateS2CPacket packet) {
		Entity entity = this.getEntity(packet.id);
		if (entity != null && packet.getTrackedValues() != null) {
			entity.getDataTracker().writeUpdatedEntries(packet.getTrackedValues());
		}
	}

	@Override
	public void onPlayerSpawn(PlayerSpawnS2CPacket packet) {
		double d = packet.x / 32.0;
		double e = packet.y / 32.0;
		double f4 = packet.z / 32.0;
		float f5 = packet.yaw * 360 / 256.0F;
		float g = packet.pitch * 360 / 256.0F;
		OtherPlayerEntity otherPlayerEntity = new OtherPlayerEntity(this.minecraft.world, packet.name);
		otherPlayerEntity.prevX = otherPlayerEntity.lastTickX = otherPlayerEntity.trackedPosX = packet.x;
		otherPlayerEntity.prevY = otherPlayerEntity.lastTickY = otherPlayerEntity.trackedPosY = packet.y;
		otherPlayerEntity.prevZ = otherPlayerEntity.lastTickZ = otherPlayerEntity.trackedPosZ = packet.z;
		int i = packet.itemRawId;
		if (i == 0) {
			otherPlayerEntity.inventory.main[otherPlayerEntity.inventory.selectedSlot] = null;
		} else {
			otherPlayerEntity.inventory.main[otherPlayerEntity.inventory.selectedSlot] = new ItemStack(i, 1, 0);
		}

		otherPlayerEntity.setPositionAndAngles(d, e, f4, f5, g);
		this.world.forceEntity(packet.id, otherPlayerEntity);
	}

	@Override
	public void onEntityPosition(EntityPositionS2CPacket packet) {
		Entity entity = this.getEntity(packet.id);
		if (entity != null) {
			entity.trackedPosX = packet.x;
			entity.trackedPosY = packet.y;
			entity.trackedPosZ = packet.z;
			double d = entity.trackedPosX / 32.0;
			double e = entity.trackedPosY / 32.0 + 0.015625;
			double f5 = entity.trackedPosZ / 32.0;
			float f6 = packet.yaw * 360 / 256.0F;
			float g = packet.pitch * 360 / 256.0F;
			entity.setPositionAndAnglesAvoidEntities(d, e, f5, f6, g, 3);
		}
	}

	@Override
	public void onEntity(EntityS2CPacket packet) {
		Entity entity = this.getEntity(packet.id);
		if (entity != null) {
			entity.trackedPosX = entity.trackedPosX + packet.deltaX;
			entity.trackedPosY = entity.trackedPosY + packet.deltaY;
			entity.trackedPosZ = entity.trackedPosZ + packet.deltaZ;
			double d = entity.trackedPosX / 32.0;
			double e = entity.trackedPosY / 32.0;
			double f5 = entity.trackedPosZ / 32.0;
			float f6 = packet.rotate ? packet.yaw * 360 / 256.0F : entity.yaw;
			float g = packet.rotate ? packet.pitch * 360 / 256.0F : entity.pitch;
			entity.setPositionAndAnglesAvoidEntities(d, e, f5, f6, g, 3);
		}
	}

	@Override
	public void onEntityDestroy(EntityDestroyS2CPacket packet) {
		this.world.removeEntity(packet.id);
	}

	@Override
	public void onPlayerMove(PlayerMovePacket packet) {
		ClientPlayerEntity clientPlayerEntity = this.minecraft.player;
		double d = clientPlayerEntity.x;
		double e = clientPlayerEntity.y;
		double f5 = clientPlayerEntity.z;
		float f6 = clientPlayerEntity.yaw;
		float g = clientPlayerEntity.pitch;
		if (packet.changePosition) {
			d = packet.x;
			e = packet.y;
			f5 = packet.z;
		}

		if (packet.changeLook) {
			f6 = packet.yaw;
			g = packet.pitch;
		}

		clientPlayerEntity.cameraOffset = 0.0F;
		clientPlayerEntity.velocityX = clientPlayerEntity.velocityY = clientPlayerEntity.velocityZ = 0.0;
		clientPlayerEntity.setPositionAndAngles(d, e, f5, f6, g);
		packet.x = clientPlayerEntity.x;
		packet.y = clientPlayerEntity.boundingBox.minY;
		packet.z = clientPlayerEntity.z;
		packet.eyeHeight = clientPlayerEntity.y;
		this.connection.sendPacket(packet);
		if (!this.started) {
			this.minecraft.player.prevX = this.minecraft.player.x;
			this.minecraft.player.prevY = this.minecraft.player.y;
			this.minecraft.player.prevZ = this.minecraft.player.z;
			this.started = true;
			this.minecraft.setScreen(null);
		}
	}

	@Override
	public void onChunkStatusUpdate(ChunkStatusUpdateS2CPacket packet) {
		this.world.updateChunk(packet.x, packet.z, packet.load);
	}

	@Override
	public void onChunkDeltaUpdate(ChunkDeltaUpdateS2CPacket packet) {
		Chunk chunk = this.world.getChunk(packet.x, packet.z);
		int i = packet.x * 16;
		int j = packet.z * 16;

		for (int k = 0; k < packet.size; k++) {
			int l = packet.positions[k];
			int m = packet.blockRawIds[k] & 255;
			int n = packet.blockMetadata[k];
			int o = l >> 12 & 15;
			int p = l >> 8 & 15;
			int q = l & 0xFF;
			chunk.setBlock(o, q, p, m, n);
			this.world.clearBlockResets(o + i, q, p + j, o + i, q, p + j);
			this.world.setBlocksDirty(o + i, q, p + j, o + i, q, p + j);
		}
	}

	@Override
	public void handleChunkData(ChunkDataS2CPacket packet) {
		this.world.clearBlockResets(packet.x, packet.y, packet.z, packet.x + packet.sizeX - 1, packet.y + packet.sizeY - 1, packet.z + packet.sizeZ - 1);
		this.world.handleChunkDataUpdate(packet.x, packet.y, packet.z, packet.sizeX, packet.sizeY, packet.sizeZ, packet.chunkData);
	}

	@Override
	public void onBlockUpdate(BlockUpdateS2CPacket packet) {
		this.world.setBlockWithMetaFromPacket(packet.x, packet.y, packet.z, packet.blockRawId, packet.blockMetadata);
	}

	@Override
	public void onDisconnect(DisconnectPacket packet) {
		this.connection.disconnect("disconnect.kicked");
		this.disconnected = true;
		this.minecraft.setWorld(null);
		this.minecraft.setScreen(new DisconnectedScreen("disconnect.disconnected", "disconnect.genericReason", packet.reason));
	}

	@Override
	public void onDisconnected(String reason, Object[] objects) {
		if (!this.disconnected) {
			this.disconnected = true;
			this.minecraft.setWorld(null);
			this.minecraft.setScreen(new DisconnectedScreen("disconnect.lost", reason, objects));
		}
	}

	public void sendPacketAndDisconnect(Packet packet) {
		if (!this.disconnected) {
			this.connection.sendPacket(packet);
			this.connection.disconnect();
		}
	}

	public void sendPacket(Packet packet) {
		if (!this.disconnected) {
			this.connection.sendPacket(packet);
		}
	}

	@Override
	public void onItemPickupAnimation(ItemPickupAnimationS2CPacket packet) {
		Entity entity = this.getEntity(packet.entityId);
		LivingEntity livingEntity = (LivingEntity)this.getEntity(packet.collectorEntityId);
		if (livingEntity == null) {
			livingEntity = this.minecraft.player;
		}

		if (entity != null) {
			this.world.playSound(entity, "random.pop", 0.2F, ((this.random.nextFloat() - this.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
			this.minecraft.particleManager.addParticle(new PickupParticle(this.minecraft.world, entity, livingEntity, -0.5F));
			this.world.removeEntity(packet.entityId);
		}
	}

	@Override
	public void onChatMessage(ChatMessagePacket packet) {
		this.minecraft.inGameHud.addChatMessage(packet.chatMessage);
	}

	@Override
	public void onEntityAnimation(EntityAnimationPacket packet) {
		Entity entity = this.getEntity(packet.id);
		if (entity != null) {
			if (packet.animationId == 1) {
				PlayerEntity playerEntity3 = (PlayerEntity)entity;
				playerEntity3.swingHand();
			} else if (packet.animationId == 2) {
				entity.animateHurt();
			} else if (packet.animationId == 3) {
				PlayerEntity playerEntity4 = (PlayerEntity)entity;
				playerEntity4.wakeUp(false, false, false);
			} else if (packet.animationId == 4) {
				PlayerEntity playerEntity5 = (PlayerEntity)entity;
				playerEntity5.spawn();
			}
		}
	}

	@Override
	public void onPlayerSleepUpdate(PlayerSleepUpdateS2CPacket packet) {
		Entity entity = this.getEntity(packet.id);
		if (entity != null) {
			if (packet.status == 0) {
				PlayerEntity playerEntity = (PlayerEntity)entity;
				playerEntity.trySleep(packet.x, packet.y, packet.z);
			}
		}
	}

	@Override
	public void onHandshake(HandshakePacket packet) {
		if (packet.name.equals("-")) {
			this.sendPacket(new LoginHelloPacket(this.minecraft.session.username, 14));
		} else {
			try {
				URL uRL = new URL(
					"http://www.minecraft.net/game/joinserver.jsp?user="
						+ this.minecraft.session.username
						+ "&sessionId="
						+ this.minecraft.session.sessionId
						+ "&serverId="
						+ packet.name
				);
				BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(uRL.openStream()));
				String string = bufferedReader.readLine();
				bufferedReader.close();
				if (string.equalsIgnoreCase("ok")) {
					this.sendPacket(new LoginHelloPacket(this.minecraft.session.username, 14));
				} else {
					this.connection.disconnect("disconnect.loginFailedInfo", string);
				}
			} catch (Exception exception) {
				exception.printStackTrace();
				this.connection.disconnect("disconnect.genericReason", "Internal client error: " + exception.toString());
			}
		}
	}

	public void disconnect() {
		this.disconnected = true;
		this.connection.interrupt();
		this.connection.disconnect("disconnect.closed");
	}

	@Override
	public void onLivingEntitySpawn(LivingEntitySpawnS2CPacket packet) {
		double d = packet.x / 32.0;
		double e = packet.y / 32.0;
		double f4 = packet.z / 32.0;
		float f5 = packet.yaw * 360 / 256.0F;
		float g = packet.pitch * 360 / 256.0F;
		LivingEntity livingEntity = (LivingEntity)EntityRegistry.create(packet.entityType, this.minecraft.world);
		livingEntity.trackedPosX = packet.x;
		livingEntity.trackedPosY = packet.y;
		livingEntity.trackedPosZ = packet.z;
		livingEntity.id = packet.id;
		livingEntity.setPositionAndAngles(d, e, f4, f5, g);
		livingEntity.interpolateOnly = true;
		this.world.forceEntity(packet.id, livingEntity);
		List list = packet.getTrackedValues();
		if (list != null) {
			livingEntity.getDataTracker().writeUpdatedEntries(list);
		}
	}

	@Override
	public void onWorldTimeUpdate(WorldTimeUpdateS2CPacket packet) {
		this.minecraft.world.setTime(packet.time);
	}

	@Override
	public void onPlayerSpawnPosition(PlayerSpawnPositionS2CPacket packet) {
		this.minecraft.player.setSpawnPos(new Vec3i(packet.x, packet.y, packet.z));
		this.minecraft.world.getProperties().setSpawn(packet.x, packet.y, packet.z);
	}

	@Override
	public void onEntityVehicleSet(EntityVehicleSetS2CPacket packet) {
		Entity entity2 = this.getEntity(packet.id);
		Entity entity3 = this.getEntity(packet.vehicleId);
		if (packet.id == this.minecraft.player.id) {
			entity2 = this.minecraft.player;
		}

		if (entity2 != null) {
			entity2.setVehicle(entity3);
		}
	}

	@Override
	public void onEntityStatus(EntityStatusS2CPacket packet) {
		Entity entity = this.getEntity(packet.id);
		if (entity != null) {
			entity.processServerEntityStatus(packet.status);
		}
	}

	private Entity getEntity(int id) {
		return id == this.minecraft.player.id ? this.minecraft.player : this.world.getEntity(id);
	}

	@Override
	public void onHealthUpdate(HealthUpdateS2CPacket packet) {
		this.minecraft.player.damageTo(packet.health);
	}

	@Override
	public void onPlayerRespawn(PlayerRespawnPacket packet) {
		if (packet.dimensionRawId != this.minecraft.player.dimensionId) {
			this.started = false;
			this.world = new ClientWorld(this, this.world.getProperties().getSeed(), packet.dimensionRawId);
			this.world.isRemote = true;
			this.minecraft.setWorld(this.world);
			this.minecraft.player.dimensionId = packet.dimensionRawId;
			this.minecraft.setScreen(new DownloadingTerrainScreen(this));
		}

		this.minecraft.respawnPlayer(true, packet.dimensionRawId);
	}

	@Override
	public void onExplosion(ExplosionS2CPacket packet) {
		Explosion explosion = new Explosion(this.minecraft.world, null, packet.x, packet.y, packet.z, packet.radius);
		explosion.damagedBlocks = packet.affectedBlocks;
		explosion.playExplosionSound(true);
	}

	@Override
	public void onOpenScreen(OpenScreenS2CPacket packet) {
		if (packet.screenHandlerId == 0) {
			SimpleInventory simpleInventory = new SimpleInventory(packet.name, packet.size);
			this.minecraft.player.openChestScreen(simpleInventory);
			this.minecraft.player.currentScreenHandler.syncId = packet.syncId;
		} else if (packet.screenHandlerId == 2) {
			FurnaceBlockEntity furnaceBlockEntity = new FurnaceBlockEntity();
			this.minecraft.player.openFurnaceScreen(furnaceBlockEntity);
			this.minecraft.player.currentScreenHandler.syncId = packet.syncId;
		} else if (packet.screenHandlerId == 3) {
			DispenserBlockEntity dispenserBlockEntity = new DispenserBlockEntity();
			this.minecraft.player.openDispenserScreen(dispenserBlockEntity);
			this.minecraft.player.currentScreenHandler.syncId = packet.syncId;
		} else if (packet.screenHandlerId == 1) {
			ClientPlayerEntity clientPlayerEntity = this.minecraft.player;
			this.minecraft
				.player
				.openCraftingScreen(MathHelper.floor(clientPlayerEntity.x), MathHelper.floor(clientPlayerEntity.y), MathHelper.floor(clientPlayerEntity.z));
			this.minecraft.player.currentScreenHandler.syncId = packet.syncId;
		}
	}

	@Override
	public void onScreenHandlerSlotUpdate(ScreenHandlerSlotUpdateS2CPacket packet) {
		if (packet.syncId == -1) {
			this.minecraft.player.inventory.setCursorStack(packet.stack);
		} else if (packet.syncId == 0 && packet.slot >= 36 && packet.slot < 45) {
			ItemStack itemStack = this.minecraft.player.playerScreenHandler.getSlot(packet.slot).getStack();
			if (packet.stack != null && (itemStack == null || itemStack.count < packet.stack.count)) {
				packet.stack.bobbingAnimationTime = 5;
			}

			this.minecraft.player.playerScreenHandler.setStackInSlot(packet.slot, packet.stack);
		} else if (packet.syncId == this.minecraft.player.currentScreenHandler.syncId) {
			this.minecraft.player.currentScreenHandler.setStackInSlot(packet.slot, packet.stack);
		}
	}

	@Override
	public void onScreenHandlerAcknowledgement(ScreenHandlerAcknowledgementPacket packet) {
		Object object2 = null;
		if (packet.syncId == 0) {
			object2 = this.minecraft.player.playerScreenHandler;
		} else if (packet.syncId == this.minecraft.player.currentScreenHandler.syncId) {
			object2 = this.minecraft.player.currentScreenHandler;
		}

		if (object2 != null) {
			if (packet.accepted) {
				((ScreenHandler)object2).onAcknowledgementAccepted(packet.actionType);
			} else {
				((ScreenHandler)object2).onAcknowledgementDenied(packet.actionType);
				this.sendPacket(new ScreenHandlerAcknowledgementPacket(packet.syncId, packet.actionType, true));
			}
		}
	}

	@Override
	public void onInventory(InventoryS2CPacket packet) {
		if (packet.syncId == 0) {
			this.minecraft.player.playerScreenHandler.updateSlotStacks(packet.contents);
		} else if (packet.syncId == this.minecraft.player.currentScreenHandler.syncId) {
			this.minecraft.player.currentScreenHandler.updateSlotStacks(packet.contents);
		}
	}

	@Override
	public void handleUpdateSign(UpdateSignPacket packet) {
		if (this.minecraft.world.isPosLoaded(packet.x, packet.y, packet.z)) {
			BlockEntity blockEntity = this.minecraft.world.getBlockEntity(packet.x, packet.y, packet.z);
			if (blockEntity instanceof SignBlockEntity) {
				SignBlockEntity signBlockEntity = (SignBlockEntity)blockEntity;

				for (int i = 0; i < 4; i++) {
					signBlockEntity.texts[i] = packet.text[i];
				}

				signBlockEntity.markDirty();
			}
		}
	}

	@Override
	public void onScreenHandlerPropertyUpdate(ScreenHandlerPropertyUpdateS2CPacket packet) {
		this.handle(packet);
		if (this.minecraft.player.currentScreenHandler != null && this.minecraft.player.currentScreenHandler.syncId == packet.syncId) {
			this.minecraft.player.currentScreenHandler.setProperty(packet.propertyId, packet.value);
		}
	}

	@Override
	public void onEntityEquipmentUpdate(EntityEquipmentUpdateS2CPacket packet) {
		Entity entity = this.getEntity(packet.id);
		if (entity != null) {
			entity.setEquipmentStack(packet.slot, packet.itemRawId, packet.itemDamage);
		}
	}

	@Override
	public void onCloseScreen(CloseScreenS2CPacket packet) {
		this.minecraft.player.closeHandledScreen();
	}

	@Override
	public void onPlayNoteSound(PlayNoteSoundS2CPacket packet) {
		this.minecraft.world.playNoteBlockActionAt(packet.x, packet.y, packet.z, packet.instrument, packet.pitch);
	}

	@Override
	public void onGameStateChange(GameStateChangeS2CPacket packet) {
		int i = packet.reason;
		if (i >= 0 && i < GameStateChangeS2CPacket.REASONS.length && GameStateChangeS2CPacket.REASONS[i] != null) {
			this.minecraft.player.sendMessage(GameStateChangeS2CPacket.REASONS[i]);
		}

		if (i == 1) {
			this.world.getProperties().setRaining(true);
			this.world.setRainGradient(1.0F);
		} else if (i == 2) {
			this.world.getProperties().setRaining(false);
			this.world.setRainGradient(0.0F);
		}
	}

	@Override
	public void onMapUpdate(MapUpdateS2CPacket packet) {
		if (packet.itemRawId == Item.MAP.id) {
			MapItem.getMapState(packet.id, this.minecraft.world).readUpdateData(packet.updateData);
		} else {
			System.out.println("Unknown itemid: " + packet.id);
		}
	}

	@Override
	public void onWorldEvent(WorldEventS2CPacket packet) {
		this.minecraft.world.worldEvent(packet.eventId, packet.x, packet.y, packet.z, packet.data);
	}

	@Override
	public void onIncreaseStat(IncreaseStatS2CPacket packet) {
		((MultiplayerClientPlayerEntity)this.minecraft.player).handleIncreaseStat(Stats.getStatById(packet.statId), packet.amount);
	}

	@Override
	public boolean isServerSide() {
		return false;
	}
}
