package net.minecraft.network.packet;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.handshake.HandshakePacket;
import net.minecraft.network.packet.login.LoginHelloPacket;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.network.packet.play.DisconnectPacket;
import net.minecraft.network.packet.play.EntityAnimationPacket;
import net.minecraft.network.packet.play.KeepAlivePacket;
import net.minecraft.network.packet.play.PlayerMoveFullPacket;
import net.minecraft.network.packet.play.PlayerMoveLookAndOnGroundPacket;
import net.minecraft.network.packet.play.PlayerMovePacket;
import net.minecraft.network.packet.play.PlayerMovePositionAndOnGroundPacket;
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
import net.minecraft.network.packet.s2c.play.EntityMoveRelativeS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityRotateAndMoveRelativeS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityRotateS2CPacket;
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

public abstract class Packet {
	private static Map<Integer, Class<? extends Packet>> ID_TO_TYPE = new HashMap<>();
	private static Map<Class<? extends Packet>, Integer> TYPE_TO_ID = new HashMap<>();
	private static Set<Integer> S2C = new HashSet<>();
	private static Set<Integer> C2S = new HashSet<>();
	public final long creationTime = System.currentTimeMillis();
	public boolean worldPacket = false;
	private static HashMap<Integer, PacketTracker> trackers = new HashMap<>();
	private static int incomingCount = 0;

	static void register(int rawId, boolean clientBound, boolean serverBound, Class<? extends Packet> type) {
		if (ID_TO_TYPE.containsKey(rawId)) {
			throw new IllegalArgumentException("Duplicate packet id:" + rawId);
		}

		if (TYPE_TO_ID.containsKey(type)) {
			throw new IllegalArgumentException("Duplicate packet class:" + type);
		}

		ID_TO_TYPE.put(rawId, type);
		TYPE_TO_ID.put(type, rawId);
		if (clientBound) {
			S2C.add(rawId);
		}

		if (serverBound) {
			C2S.add(rawId);
		}
	}

	public static Packet create(int rawId) {
		try {
			Class class = ID_TO_TYPE.get(rawId);
			return class == null ? null : (Packet)class.newInstance();
		} catch (Exception exception) {
			exception.printStackTrace();
			System.out.println("Skipping packet with id " + rawId);
			return null;
		}
	}

	public final int getRawId() {
		return TYPE_TO_ID.get(this.getClass());
	}

	public static Packet read(DataInputStream stream, boolean server) throws IOException {
		int i = 0;
		Object object = null;

		try {
			i = stream.read();
			if (i == -1) {
				return null;
			}

			if (server && !C2S.contains(i) || !server && !S2C.contains(i)) {
				throw new IOException("Bad packet id " + i);
			}

			object = create(i);
			if (object == null) {
				throw new IOException("Bad packet id " + i);
			}

			((Packet)object).read(stream);
		} catch (EOFException eOFException) {
			System.out.println("Reached end of stream");
			return null;
		}

		PacketTracker packetTracker = trackers.get(i);
		if (packetTracker == null) {
			packetTracker = new PacketTracker(null);
			trackers.put(i, packetTracker);
		}

		packetTracker.update(((Packet)object).size());
		incomingCount++;
		if (incomingCount % 1000 == 0) {
		}

		return (Packet)object;
	}

	public static void write(Packet packet, DataOutputStream stream) throws IOException {
		stream.write(packet.getRawId());
		packet.write(stream);
	}

	public static void writeString(String string, DataOutputStream stream) throws IOException {
		if (string.length() > 32767) {
			throw new IOException("String too big");
		}

		stream.writeShort(string.length());
		stream.writeChars(string);
	}

	public static String readString(DataInputStream stream, int maxLength) throws IOException {
		int i = stream.readShort();
		if (i > maxLength) {
			throw new IOException("Received string length longer than maximum allowed (" + i + " > " + maxLength + ")");
		}

		if (i < 0) {
			throw new IOException("Received string length is less than zero! Weird string!");
		}

		StringBuilder stringBuilder = new StringBuilder();

		for (int j = 0; j < i; j++) {
			stringBuilder.append(stream.readChar());
		}

		return stringBuilder.toString();
	}

	public abstract void read(DataInputStream stream) throws IOException;

	public abstract void write(DataOutputStream stream) throws IOException;

	public abstract void apply(NetworkHandler networkHandler);

	public abstract int size();

	static {
		register(0, true, true, KeepAlivePacket.class);
		register(1, true, true, LoginHelloPacket.class);
		register(2, true, true, HandshakePacket.class);
		register(3, true, true, ChatMessagePacket.class);
		register(4, true, false, WorldTimeUpdateS2CPacket.class);
		register(5, true, false, EntityEquipmentUpdateS2CPacket.class);
		register(6, true, false, PlayerSpawnPositionS2CPacket.class);
		register(7, false, true, PlayerInteractEntityC2SPacket.class);
		register(8, true, false, HealthUpdateS2CPacket.class);
		register(9, true, true, PlayerRespawnPacket.class);
		register(10, true, true, PlayerMovePacket.class);
		register(11, true, true, PlayerMovePositionAndOnGroundPacket.class);
		register(12, true, true, PlayerMoveLookAndOnGroundPacket.class);
		register(13, true, true, PlayerMoveFullPacket.class);
		register(14, false, true, PlayerActionC2SPacket.class);
		register(15, false, true, PlayerInteractBlockC2SPacket.class);
		register(16, false, true, UpdateSelectedSlotC2SPacket.class);
		register(17, true, false, PlayerSleepUpdateS2CPacket.class);
		register(18, true, true, EntityAnimationPacket.class);
		register(19, false, true, ClientCommandC2SPacket.class);
		register(20, true, false, PlayerSpawnS2CPacket.class);
		register(21, true, false, ItemEntitySpawnS2CPacket.class);
		register(22, true, false, ItemPickupAnimationS2CPacket.class);
		register(23, true, false, EntitySpawnS2CPacket.class);
		register(24, true, false, LivingEntitySpawnS2CPacket.class);
		register(25, true, false, PaintingEntitySpawnS2CPacket.class);
		register(27, false, true, PlayerInputC2SPacket.class);
		register(28, true, false, EntityVelocityUpdateS2CPacket.class);
		register(29, true, false, EntityDestroyS2CPacket.class);
		register(30, true, false, EntityS2CPacket.class);
		register(31, true, false, EntityMoveRelativeS2CPacket.class);
		register(32, true, false, EntityRotateS2CPacket.class);
		register(33, true, false, EntityRotateAndMoveRelativeS2CPacket.class);
		register(34, true, false, EntityPositionS2CPacket.class);
		register(38, true, false, EntityStatusS2CPacket.class);
		register(39, true, false, EntityVehicleSetS2CPacket.class);
		register(40, true, false, EntityTrackerUpdateS2CPacket.class);
		register(50, true, false, ChunkStatusUpdateS2CPacket.class);
		register(51, true, false, ChunkDataS2CPacket.class);
		register(52, true, false, ChunkDeltaUpdateS2CPacket.class);
		register(53, true, false, BlockUpdateS2CPacket.class);
		register(54, true, false, PlayNoteSoundS2CPacket.class);
		register(60, true, false, ExplosionS2CPacket.class);
		register(61, true, false, WorldEventS2CPacket.class);
		register(70, true, false, GameStateChangeS2CPacket.class);
		register(71, true, false, GlobalEntitySpawnS2CPacket.class);
		register(100, true, false, OpenScreenS2CPacket.class);
		register(101, true, true, CloseScreenS2CPacket.class);
		register(102, false, true, ClickSlotC2SPacket.class);
		register(103, true, false, ScreenHandlerSlotUpdateS2CPacket.class);
		register(104, true, false, InventoryS2CPacket.class);
		register(105, true, false, ScreenHandlerPropertyUpdateS2CPacket.class);
		register(106, true, true, ScreenHandlerAcknowledgementPacket.class);
		register(130, true, true, UpdateSignPacket.class);
		register(131, true, false, MapUpdateS2CPacket.class);
		register(200, true, false, IncreaseStatS2CPacket.class);
		register(255, true, true, DisconnectPacket.class);
	}
}
