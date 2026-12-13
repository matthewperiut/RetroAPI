package net.minecraft.server.network;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Connection;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.network.packet.play.DisconnectPacket;
import net.minecraft.network.packet.play.EntityAnimationPacket;
import net.minecraft.network.packet.play.KeepAlivePacket;
import net.minecraft.network.packet.play.PlayerMoveFullPacket;
import net.minecraft.network.packet.play.PlayerMovePacket;
import net.minecraft.network.packet.play.PlayerRespawnPacket;
import net.minecraft.network.packet.play.ScreenHandlerAcknowledgementPacket;
import net.minecraft.network.packet.play.UpdateSignPacket;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.CloseScreenS2CPacket;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.util.CharacterUtils;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.ServerWorld;

@Environment(EnvType.SERVER)
public class ServerPlayNetworkHandler extends NetworkHandler implements CommandOutput {
	public static Logger LOGGER = Logger.getLogger("Minecraft");
	public Connection connection;
	public boolean disconnected = false;
	private MinecraftServer server;
	private ServerPlayerEntity player;
	private int ticks;
	private int lastKeepAliveTime;
	private int floatingTime;
	private boolean moved;
	private double teleportTargetX;
	private double teleportTargetY;
	private double teleportTargetZ;
	private boolean teleported = true;
	private Map<Integer, Short> transactions = new HashMap<>();

	public ServerPlayNetworkHandler(MinecraftServer server, Connection connection, ServerPlayerEntity player) {
		this.server = server;
		this.connection = connection;
		connection.setNetworkHandler(this);
		this.player = player;
		player.networkHandler = this;
	}

	public void tick() {
		this.moved = false;
		this.connection.tick();
		if (this.ticks - this.lastKeepAliveTime > 20) {
			this.sendPacket(new KeepAlivePacket());
		}
	}

	public void disconnect(String reason) {
		this.player.onDisconnect();
		this.sendPacket(new DisconnectPacket(reason));
		this.connection.disconnect();
		this.server.playerManager.sendToAll(new ChatMessagePacket("§e" + this.player.name + " left the game."));
		this.server.playerManager.disconnect(this.player);
		this.disconnected = true;
	}

	@Override
	public void onPlayerInput(PlayerInputC2SPacket packet) {
		this.player.updateInput(packet.getSideways(), packet.getForward(), packet.isJumping(), packet.isSneaking(), packet.getPitch(), packet.getYaw());
	}

	@Override
	public void onPlayerMove(PlayerMovePacket packet) {
		ServerWorld serverWorld = this.server.getWorld(this.player.dimensionId);
		this.moved = true;
		if (!this.teleported) {
			double d = packet.y - this.teleportTargetY;
			if (packet.x == this.teleportTargetX && d * d < 0.01 && packet.z == this.teleportTargetZ) {
				this.teleported = true;
			}
		}

		if (this.teleported) {
			if (this.player.vehicle != null) {
				float f4 = this.player.yaw;
				float g6 = this.player.pitch;
				this.player.vehicle.updatePassengerPosition();
				double f7 = this.player.x;
				double h9 = this.player.y;
				double j11 = this.player.z;
				double l = 0.0;
				double m = 0.0;
				if (packet.changeLook) {
					f4 = packet.yaw;
					g6 = packet.pitch;
				}

				if (packet.changePosition && packet.y == -999.0 && packet.eyeHeight == -999.0) {
					l = packet.x;
					m = packet.z;
				}

				this.player.onGround = packet.onGround;
				this.player.playerTick(true);
				this.player.move(l, 0.0, m);
				this.player.setPositionAndAngles(f7, h9, j11, f4, g6);
				this.player.velocityX = l;
				this.player.velocityZ = m;
				if (this.player.vehicle != null) {
					serverWorld.tickVehicle(this.player.vehicle, true);
				}

				if (this.player.vehicle != null) {
					this.player.vehicle.updatePassengerPosition();
				}

				this.server.playerManager.updatePlayerChunks(this.player);
				this.teleportTargetX = this.player.x;
				this.teleportTargetY = this.player.y;
				this.teleportTargetZ = this.player.z;
				serverWorld.updateEntity(this.player);
				return;
			}

			if (this.player.isSleeping()) {
				this.player.playerTick(true);
				this.player.setPositionAndAngles(this.teleportTargetX, this.teleportTargetY, this.teleportTargetZ, this.player.yaw, this.player.pitch);
				serverWorld.updateEntity(this.player);
				return;
			}

			double e = this.player.y;
			this.teleportTargetX = this.player.x;
			this.teleportTargetY = this.player.y;
			this.teleportTargetZ = this.player.z;
			double g8 = this.player.x;
			double i10 = this.player.y;
			double k12 = this.player.z;
			float h14 = this.player.yaw;
			float i15 = this.player.pitch;
			if (packet.changePosition && packet.y == -999.0 && packet.eyeHeight == -999.0) {
				packet.changePosition = false;
			}

			if (packet.changePosition) {
				g8 = packet.x;
				i10 = packet.y;
				k12 = packet.z;
				double n = packet.eyeHeight - packet.y;
				if (!this.player.isSleeping() && (n > 1.65 || n < 0.1)) {
					this.disconnect("Illegal stance");
					LOGGER.warning(this.player.name + " had an illegal stance: " + n);
					return;
				}

				if (Math.abs(packet.x) > 3.2E7 || Math.abs(packet.z) > 3.2E7) {
					this.disconnect("Illegal position");
					return;
				}
			}

			if (packet.changeLook) {
				h14 = packet.yaw;
				i15 = packet.pitch;
			}

			this.player.playerTick(true);
			this.player.cameraOffset = 0.0F;
			this.player.setPositionAndAngles(this.teleportTargetX, this.teleportTargetY, this.teleportTargetZ, h14, i15);
			if (!this.teleported) {
				return;
			}

			double o = g8 - this.player.x;
			double p = i10 - this.player.y;
			double q = k12 - this.player.z;
			double r = o * o + p * p + q * q;
			if (r > 100.0) {
				LOGGER.warning(this.player.name + " moved too quickly!");
				this.disconnect("You moved too quickly :( (Hacking?)");
				return;
			}

			float j22 = 0.0625F;
			int i23 = serverWorld.getEntityCollisions(this.player, this.player.boundingBox.copy().contract(j22, j22, j22)).size() == 0 ? 1 : 0;
			this.player.move(o, p, q);
			o = g8 - this.player.x;
			p = i10 - this.player.y;
			if (p > -0.5 || p < 0.5) {
				p = 0.0;
			}

			q = k12 - this.player.z;
			r = o * o + p * p + q * q;
			int j24 = 0;
			if (r > 0.0625 && !this.player.isSleeping()) {
				j24 = 1;
				LOGGER.warning(this.player.name + " moved wrongly!");
				System.out.println("Got position " + g8 + ", " + i10 + ", " + k12);
				System.out.println("Expected " + this.player.x + ", " + this.player.y + ", " + this.player.z);
			}

			this.player.setPositionAndAngles(g8, i10, k12, h14, i15);
			int k25 = serverWorld.getEntityCollisions(this.player, this.player.boundingBox.copy().contract(j22, j22, j22)).size() == 0 ? 1 : 0;
			if (i23 != 0 && (j24 != 0 || k25 == 0) && !this.player.isSleeping()) {
				this.teleport(this.teleportTargetX, this.teleportTargetY, this.teleportTargetZ, h14, i15);
				return;
			}

			Box box = this.player.boundingBox.copy().expand(j22, j22, j22).stretch(0.0, -0.55, 0.0);
			if (this.server.flightEnabled || serverWorld.isAnyBlockInBox(box)) {
				this.floatingTime = 0;
			} else if (p >= -0.03125) {
				this.floatingTime++;
				if (this.floatingTime > 80) {
					LOGGER.warning(this.player.name + " was kicked for floating too long!");
					this.disconnect("Flying is not enabled on this server");
					return;
				}
			}

			this.player.onGround = packet.onGround;
			this.server.playerManager.updatePlayerChunks(this.player);
			this.player.handleFall(this.player.y - e, packet.onGround);
		}
	}

	public void teleport(double x, double y, double z, float yaw, float pitch) {
		this.teleported = false;
		this.teleportTargetX = x;
		this.teleportTargetY = y;
		this.teleportTargetZ = z;
		this.player.setPositionAndAngles(x, y, z, yaw, pitch);
		this.player.networkHandler.sendPacket(new PlayerMoveFullPacket(x, y + 1.62F, y, z, yaw, pitch, false));
	}

	@Override
	public void handlePlayerAction(PlayerActionC2SPacket packet) {
		ServerWorld serverWorld = this.server.getWorld(this.player.dimensionId);
		if (packet.action == 4) {
			this.player.dropSelectedItem();
		} else {
			int i3 = serverWorld.bypassSpawnProtection = (boolean)(serverWorld.dimension.id == 0 && !this.server.playerManager.isOperator(this.player.name) ? 0 : 1);
			int j4 = 0;
			if (packet.action == 0) {
				j4 = 1;
			}

			if (packet.action == 2) {
				j4 = 1;
			}

			int k5 = packet.x;
			int l = packet.y;
			int m = packet.z;
			if (j4 != 0) {
				double d = this.player.x - (k5 + 0.5);
				double e = this.player.y - (l + 0.5);
				double g = this.player.z - (m + 0.5);
				double i16 = d * d + e * e + g * g;
				if (i16 > 36.0) {
					return;
				}
			}

			Vec3i vec3i = serverWorld.getSpawnPos();
			int n = (int)MathHelper.abs(k5 - vec3i.x);
			int o = (int)MathHelper.abs(m - vec3i.z);
			if (n > o) {
				o = n;
			}

			if (packet.action == 0) {
				if (o <= 16 && i3 == 0) {
					this.player.networkHandler.sendPacket(new BlockUpdateS2CPacket(k5, l, m, serverWorld));
				} else {
					this.player.interactionManager.onBlockBreakingAction(k5, l, m, packet.direction);
				}
			} else if (packet.action == 2) {
				this.player.interactionManager.continueMining(k5, l, m);
				if (serverWorld.getBlockId(k5, l, m) != 0) {
					this.player.networkHandler.sendPacket(new BlockUpdateS2CPacket(k5, l, m, serverWorld));
				}
			} else if (packet.action == 3) {
				double f = this.player.x - (k5 + 0.5);
				double h = this.player.y - (l + 0.5);
				double j17 = this.player.z - (m + 0.5);
				double k18 = f * f + h * h + j17 * j17;
				if (k18 < 256.0) {
					this.player.networkHandler.sendPacket(new BlockUpdateS2CPacket(k5, l, m, serverWorld));
				}
			}

			serverWorld.bypassSpawnProtection = false;
		}
	}

	@Override
	public void onPlayerInteractBlock(PlayerInteractBlockC2SPacket packet) {
		ServerWorld serverWorld = this.server.getWorld(this.player.dimensionId);
		ItemStack itemStack = this.player.inventory.getSelectedItem();
		int i = serverWorld.bypassSpawnProtection = (boolean)(serverWorld.dimension.id == 0 && !this.server.playerManager.isOperator(this.player.name) ? 0 : 1);
		if (packet.side == 255) {
			if (itemStack == null) {
				return;
			}

			this.player.interactionManager.interactItem(this.player, serverWorld, itemStack);
		} else {
			int j = packet.x;
			int k = packet.y;
			int l = packet.z;
			int m = packet.side;
			Vec3i vec3i = serverWorld.getSpawnPos();
			int n = (int)MathHelper.abs(j - vec3i.x);
			int o = (int)MathHelper.abs(l - vec3i.z);
			if (n > o) {
				o = n;
			}

			if (this.teleported && this.player.getSquaredDistance(j + 0.5, k + 0.5, l + 0.5) < 64.0 && (o > 16 || i != 0)) {
				this.player.interactionManager.interactBlock(this.player, serverWorld, itemStack, j, k, l, m);
			}

			this.player.networkHandler.sendPacket(new BlockUpdateS2CPacket(j, k, l, serverWorld));
			if (m == 0) {
				k--;
			}

			if (m == 1) {
				k++;
			}

			if (m == 2) {
				l--;
			}

			if (m == 3) {
				l++;
			}

			if (m == 4) {
				j--;
			}

			if (m == 5) {
				j++;
			}

			this.player.networkHandler.sendPacket(new BlockUpdateS2CPacket(j, k, l, serverWorld));
		}

		itemStack = this.player.inventory.getSelectedItem();
		if (itemStack != null && itemStack.count == 0) {
			this.player.inventory.main[this.player.inventory.selectedSlot] = null;
		}

		this.player.skipPacketSlotUpdates = true;
		this.player.inventory.main[this.player.inventory.selectedSlot] = ItemStack.clone(this.player.inventory.main[this.player.inventory.selectedSlot]);
		Slot slot = this.player.currentScreenHandler.getSlot(this.player.inventory, this.player.inventory.selectedSlot);
		this.player.currentScreenHandler.sendContentUpdates();
		this.player.skipPacketSlotUpdates = false;
		if (!ItemStack.areEqual(this.player.inventory.getSelectedItem(), packet.stack)) {
			this.sendPacket(new ScreenHandlerSlotUpdateS2CPacket(this.player.currentScreenHandler.syncId, slot.id, this.player.inventory.getSelectedItem()));
		}

		serverWorld.bypassSpawnProtection = false;
	}

	@Override
	public void onDisconnected(String reason, Object[] objects) {
		LOGGER.info(this.player.name + " lost connection: " + reason);
		this.server.playerManager.sendToAll(new ChatMessagePacket("§e" + this.player.name + " left the game."));
		this.server.playerManager.disconnect(this.player);
		this.disconnected = true;
	}

	@Override
	public void handle(Packet packet) {
		LOGGER.warning(this.getClass() + " wasn't prepared to deal with a " + packet.getClass());
		this.disconnect("Protocol error, unexpected packet");
	}

	public void sendPacket(Packet packet) {
		this.connection.sendPacket(packet);
		this.lastKeepAliveTime = this.ticks;
	}

	@Override
	public void onUpdateSelectedSlot(UpdateSelectedSlotC2SPacket packet) {
		if (packet.selectedSlot >= 0 && packet.selectedSlot <= PlayerInventory.getHotbarSize()) {
			this.player.inventory.selectedSlot = packet.selectedSlot;
		} else {
			LOGGER.warning(this.player.name + " tried to set an invalid carried item");
		}
	}

	@Override
	public void onChatMessage(ChatMessagePacket packet) {
		String string = packet.chatMessage;
		if (string.length() > 100) {
			this.disconnect("Chat message too long");
		} else {
			string = string.trim();

			for (int i = 0; i < string.length(); i++) {
				if (CharacterUtils.VALID_CHARACTERS.indexOf(string.charAt(i)) < 0) {
					this.disconnect("Illegal characters in chat");
					return;
				}
			}

			if (string.startsWith("/")) {
				this.handleCommand(string);
			} else {
				string = "<" + this.player.name + "> " + string;
				LOGGER.info(string);
				this.server.playerManager.sendToAll(new ChatMessagePacket(string));
			}
		}
	}

	private void handleCommand(String message) {
		if (message.toLowerCase().startsWith("/me ")) {
			message = "* " + this.player.name + " " + message.substring(message.indexOf(" ")).trim();
			LOGGER.info(message);
			this.server.playerManager.sendToAll(new ChatMessagePacket(message));
		} else if (message.toLowerCase().startsWith("/kill")) {
			this.player.damage(null, 1000);
		} else if (message.toLowerCase().startsWith("/tell ")) {
			String[] strings = message.split(" ");
			if (strings.length >= 3) {
				message = message.substring(message.indexOf(" ")).trim();
				message = message.substring(message.indexOf(" ")).trim();
				message = "§7" + this.player.name + " whispers " + message;
				LOGGER.info(message + " to " + strings[1]);
				if (!this.server.playerManager.sendPacket(strings[1], new ChatMessagePacket(message))) {
					this.sendPacket(new ChatMessagePacket("§cThere's no player by that name online."));
				}
			}
		} else if (this.server.playerManager.isOperator(this.player.name)) {
			String string3 = message.substring(1);
			LOGGER.info(this.player.name + " issued server command: " + string3);
			this.server.queueCommands(string3, this);
		} else {
			String string4 = message.substring(1);
			LOGGER.info(this.player.name + " tried command: " + string4);
		}
	}

	@Override
	public void onEntityAnimation(EntityAnimationPacket packet) {
		if (packet.animationId == 1) {
			this.player.swingHand();
		}
	}

	@Override
	public void handleClientCommand(ClientCommandC2SPacket packet) {
		if (packet.mode == 1) {
			this.player.setSneaking(true);
		} else if (packet.mode == 2) {
			this.player.setSneaking(false);
		} else if (packet.mode == 3) {
			this.player.wakeUp(false, true, true);
			this.teleported = false;
		}
	}

	@Override
	public void onDisconnect(DisconnectPacket packet) {
		this.connection.disconnect("disconnect.quitting");
	}

	public int getBlockDataSendQueueSize() {
		return this.connection.getDelayedSendQueueSize();
	}

	@Override
	public void sendMessage(String message) {
		this.sendPacket(new ChatMessagePacket("§7" + message));
	}

	@Override
	public String getName() {
		return this.player.name;
	}

	@Override
	public void handleInteractEntity(PlayerInteractEntityC2SPacket packet) {
		ServerWorld serverWorld = this.server.getWorld(this.player.dimensionId);
		Entity entity = serverWorld.getEntity(packet.entityId);
		if (entity != null && this.player.canSee(entity) && this.player.getSquaredDistance(entity) < 36.0) {
			if (packet.isLeftClick == 0) {
				this.player.interact(entity);
			} else if (packet.isLeftClick == 1) {
				this.player.attack(entity);
			}
		}
	}

	@Override
	public void onPlayerRespawn(PlayerRespawnPacket packet) {
		if (this.player.health <= 0) {
			this.player = this.server.playerManager.respawnPlayer(this.player, 0);
		}
	}

	@Override
	public void onCloseScreen(CloseScreenS2CPacket packet) {
		this.player.onHandledScreenClosed();
	}

	@Override
	public void onClickSlot(ClickSlotC2SPacket packet) {
		if (this.player.currentScreenHandler.syncId == packet.syncId && this.player.currentScreenHandler.canOpen(this.player)) {
			ItemStack itemStack = this.player.currentScreenHandler.onSlotClick(packet.slot, packet.button, packet.holdingShift, this.player);
			if (ItemStack.areEqual(packet.stack, itemStack)) {
				this.player.networkHandler.sendPacket(new ScreenHandlerAcknowledgementPacket(packet.syncId, packet.actionType, true));
				this.player.skipPacketSlotUpdates = true;
				this.player.currentScreenHandler.sendContentUpdates();
				this.player.updateCursorStack();
				this.player.skipPacketSlotUpdates = false;
			} else {
				this.transactions.put(this.player.currentScreenHandler.syncId, packet.actionType);
				this.player.networkHandler.sendPacket(new ScreenHandlerAcknowledgementPacket(packet.syncId, packet.actionType, false));
				this.player.currentScreenHandler.updatePlayerList(this.player, false);
				ArrayList arrayList = new ArrayList();

				for (int i = 0; i < this.player.currentScreenHandler.slots.size(); i++) {
					arrayList.add(this.player.currentScreenHandler.slots.get(i).getStack());
				}

				this.player.onContentsUpdate(this.player.currentScreenHandler, arrayList);
			}
		}
	}

	@Override
	public void onScreenHandlerAcknowledgement(ScreenHandlerAcknowledgementPacket packet) {
		Short short = this.transactions.get(this.player.currentScreenHandler.syncId);
		if (short != null
			&& packet.actionType == short
			&& this.player.currentScreenHandler.syncId == packet.syncId
			&& !this.player.currentScreenHandler.canOpen(this.player)) {
			this.player.currentScreenHandler.updatePlayerList(this.player, true);
		}
	}

	@Override
	public void handleUpdateSign(UpdateSignPacket packet) {
		ServerWorld serverWorld = this.server.getWorld(this.player.dimensionId);
		if (serverWorld.isPosLoaded(packet.x, packet.y, packet.z)) {
			BlockEntity blockEntity = serverWorld.getBlockEntity(packet.x, packet.y, packet.z);
			if (blockEntity instanceof SignBlockEntity) {
				SignBlockEntity signBlockEntity4 = (SignBlockEntity)blockEntity;
				if (!signBlockEntity4.isEditable()) {
					this.server.warn("Player " + this.player.name + " just tried to change non-editable sign");
					return;
				}
			}

			for (int i = 0; i < 4; i++) {
				int j = 1;
				if (packet.text[i].length() > 15) {
					j = 0;
				} else {
					for (int l = 0; l < packet.text[i].length(); l++) {
						if (CharacterUtils.VALID_CHARACTERS.indexOf(packet.text[i].charAt(l)) < 0) {
							j = 0;
						}
					}
				}

				if (j == 0) {
					packet.text[i] = "!?";
				}
			}

			if (blockEntity instanceof SignBlockEntity) {
				int var10 = packet.x;
				int k = packet.y;
				int m = packet.z;
				SignBlockEntity signBlockEntity10 = (SignBlockEntity)blockEntity;

				for (int n = 0; n < 4; n++) {
					signBlockEntity10.texts[n] = packet.text[n];
				}

				signBlockEntity10.setEditable(false);
				signBlockEntity10.markDirty();
				serverWorld.blockUpdateEvent(var10, k, m);
			}
		}
	}

	@Override
	public boolean isServerSide() {
		return true;
	}
}
