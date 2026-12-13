package net.minecraft.server;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.network.packet.play.PlayerRespawnPacket;
import net.minecraft.network.packet.s2c.play.GameStateChangeS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.server.world.PlayerSaveHandler;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.dimension.PortalForcer;

@Environment(EnvType.SERVER)
public class PlayerManager {
	public static Logger LOGGER = Logger.getLogger("Minecraft");
	public List<ServerPlayerEntity> players = new ArrayList<>();
	private MinecraftServer server;
	private ChunkMap[] chunkMaps;
	private int maxPlayerCount;
	private Set<String> bannedPlayers = new HashSet<>();
	private Set<String> bannedIps = new HashSet<>();
	private Set<String> ops = new HashSet<>();
	private Set<String> whitelist = new HashSet<>();
	private File BANNED_PLAYERS_FILE;
	private File BANNED_IPS_FILE;
	private File OPERATORS_FILE;
	private File WHITELIST_FILE;
	private PlayerSaveHandler saveHandler;
	private boolean whitelistEnabled;

	public PlayerManager(MinecraftServer server) {
		this.chunkMaps = new ChunkMap[2];
		this.server = server;
		this.BANNED_PLAYERS_FILE = server.getFile("banned-players.txt");
		this.BANNED_IPS_FILE = server.getFile("banned-ips.txt");
		this.OPERATORS_FILE = server.getFile("ops.txt");
		this.WHITELIST_FILE = server.getFile("white-list.txt");
		int i = server.properties.getProperty("view-distance", 10);
		this.chunkMaps[0] = new ChunkMap(server, 0, i);
		this.chunkMaps[1] = new ChunkMap(server, -1, i);
		this.maxPlayerCount = server.properties.getProperty("max-players", 20);
		this.whitelistEnabled = server.properties.getProperty("white-list", false);
		this.loadBannedPlayers();
		this.loadBannedIps();
		this.loadOperators();
		this.loadWhitelist();
		this.saveBannedPlayers();
		this.saveBannedIps();
		this.saveOperators();
		this.saveWhitelist();
	}

	public void saveAllPlayers(ServerWorld[] world) {
		this.saveHandler = world[0].getWorldStorage().getPlayerSaveHandler();
	}

	public void updatePlayerAfterDimensionChange(ServerPlayerEntity player) {
		this.chunkMaps[0].removePlayer(player);
		this.chunkMaps[1].removePlayer(player);
		this.getChunkMap(player.dimensionId).addPlayer(player);
		ServerWorld serverWorld = this.server.getWorld(player.dimensionId);
		serverWorld.chunkCache.loadChunk((int)player.x >> 4, (int)player.z >> 4);
	}

	public int getBlockViewDistance() {
		return this.chunkMaps[0].getBlockViewDistance();
	}

	private ChunkMap getChunkMap(int dimensionId) {
		return dimensionId == -1 ? this.chunkMaps[1] : this.chunkMaps[0];
	}

	public void loadPlayerData(ServerPlayerEntity player) {
		this.saveHandler.loadPlayerData(player);
	}

	public void addPlayer(ServerPlayerEntity player) {
		this.players.add(player);
		ServerWorld serverWorld = this.server.getWorld(player.dimensionId);
		serverWorld.chunkCache.loadChunk((int)player.x >> 4, (int)player.z >> 4);

		while (serverWorld.getEntityCollisions(player, player.boundingBox).size() != 0) {
			player.setPosition(player.x, player.y + 1.0, player.z);
		}

		serverWorld.spawnEntity(player);
		this.getChunkMap(player.dimensionId).addPlayer(player);
	}

	public void updatePlayerChunks(ServerPlayerEntity player) {
		this.getChunkMap(player.dimensionId).updatePlayerChunks(player);
	}

	public void disconnect(ServerPlayerEntity player) {
		this.saveHandler.savePlayerData(player);
		this.server.getWorld(player.dimensionId).remove(player);
		this.players.remove(player);
		this.getChunkMap(player.dimensionId).removePlayer(player);
	}

	public ServerPlayerEntity connectPlayer(ServerLoginNetworkHandler loginNetworkHandler, String name) {
		if (this.bannedPlayers.contains(name.trim().toLowerCase())) {
			loginNetworkHandler.disconnect("You are banned from this server!");
			return null;
		}

		if (!this.isWhitelisted(name)) {
			loginNetworkHandler.disconnect("You are not white-listed on this server!");
			return null;
		}

		String string = loginNetworkHandler.connection.getAddress().toString();
		string = string.substring(string.indexOf("/") + 1);
		string = string.substring(0, string.indexOf(":"));
		if (this.bannedIps.contains(string)) {
			loginNetworkHandler.disconnect("Your IP address is banned from this server!");
			return null;
		}

		if (this.players.size() >= this.maxPlayerCount) {
			loginNetworkHandler.disconnect("The server is full!");
			return null;
		}

		for (int i = 0; i < this.players.size(); i++) {
			ServerPlayerEntity serverPlayerEntity = this.players.get(i);
			if (serverPlayerEntity.name.equalsIgnoreCase(name)) {
				serverPlayerEntity.networkHandler.disconnect("You logged in from another location");
			}
		}

		return new ServerPlayerEntity(this.server, this.server.getWorld(0), name, new ServerPlayerInteractionManager(this.server.getWorld(0)));
	}

	public ServerPlayerEntity respawnPlayer(ServerPlayerEntity player, int dimensionId) {
		this.server.getEntityTracker(player.dimensionId).removeListener(player);
		this.server.getEntityTracker(player.dimensionId).onEntityRemoved(player);
		this.getChunkMap(player.dimensionId).removePlayer(player);
		this.players.remove(player);
		this.server.getWorld(player.dimensionId).serverRemove(player);
		Vec3i vec3i3 = player.getSpawnPos();
		player.dimensionId = dimensionId;
		ServerPlayerEntity serverPlayerEntity = new ServerPlayerEntity(
			this.server, this.server.getWorld(player.dimensionId), player.name, new ServerPlayerInteractionManager(this.server.getWorld(player.dimensionId))
		);
		serverPlayerEntity.id = player.id;
		serverPlayerEntity.networkHandler = player.networkHandler;
		ServerWorld serverWorld = this.server.getWorld(player.dimensionId);
		if (vec3i3 != null) {
			Vec3i vec3i6 = PlayerEntity.findRespawnPosition(this.server.getWorld(player.dimensionId), vec3i3);
			if (vec3i6 != null) {
				serverPlayerEntity.setPositionAndAnglesKeepPrevAngles(vec3i6.x + 0.5F, vec3i6.y + 0.1F, vec3i6.z + 0.5F, 0.0F, 0.0F);
				serverPlayerEntity.setSpawnPos(vec3i3);
			} else {
				serverPlayerEntity.networkHandler.sendPacket(new GameStateChangeS2CPacket(0));
			}
		}

		serverWorld.chunkCache.loadChunk((int)serverPlayerEntity.x >> 4, (int)serverPlayerEntity.z >> 4);

		while (serverWorld.getEntityCollisions(serverPlayerEntity, serverPlayerEntity.boundingBox).size() != 0) {
			serverPlayerEntity.setPosition(serverPlayerEntity.x, serverPlayerEntity.y + 1.0, serverPlayerEntity.z);
		}

		serverPlayerEntity.networkHandler.sendPacket(new PlayerRespawnPacket((byte)serverPlayerEntity.dimensionId));
		serverPlayerEntity.networkHandler
			.teleport(serverPlayerEntity.x, serverPlayerEntity.y, serverPlayerEntity.z, serverPlayerEntity.yaw, serverPlayerEntity.pitch);
		this.sendWorldInfo(serverPlayerEntity, serverWorld);
		this.getChunkMap(serverPlayerEntity.dimensionId).addPlayer(serverPlayerEntity);
		serverWorld.spawnEntity(serverPlayerEntity);
		this.players.add(serverPlayerEntity);
		serverPlayerEntity.initScreenHandler();
		serverPlayerEntity.m_41544513();
		return serverPlayerEntity;
	}

	public void changePlayerDimension(ServerPlayerEntity player) {
		ServerWorld serverWorld2 = this.server.getWorld(player.dimensionId);
		int i = 0;
		byte var11;
		if (player.dimensionId == -1) {
			var11 = 0;
		} else {
			var11 = -1;
		}

		player.dimensionId = var11;
		ServerWorld serverWorld4 = this.server.getWorld(player.dimensionId);
		player.networkHandler.sendPacket(new PlayerRespawnPacket((byte)player.dimensionId));
		serverWorld2.serverRemove(player);
		player.dead = false;
		double d = player.x;
		double e = player.z;
		double f = 8.0;
		if (player.dimensionId == -1) {
			d /= f;
			e /= f;
			player.setPositionAndAnglesKeepPrevAngles(d, player.y, e, player.yaw, player.pitch);
			if (player.isAlive()) {
				serverWorld2.updateEntity(player, false);
			}
		} else {
			d *= f;
			e *= f;
			player.setPositionAndAnglesKeepPrevAngles(d, player.y, e, player.yaw, player.pitch);
			if (player.isAlive()) {
				serverWorld2.updateEntity(player, false);
			}
		}

		if (player.isAlive()) {
			serverWorld4.spawnEntity(player);
			player.setPositionAndAnglesKeepPrevAngles(d, player.y, e, player.yaw, player.pitch);
			serverWorld4.updateEntity(player, false);
			serverWorld4.chunkCache.forceLoad = true;
			new PortalForcer().moveToPortal(serverWorld4, player);
			serverWorld4.chunkCache.forceLoad = false;
		}

		this.updatePlayerAfterDimensionChange(player);
		player.networkHandler.teleport(player.x, player.y, player.z, player.yaw, player.pitch);
		player.setWorld(serverWorld4);
		this.sendWorldInfo(player, serverWorld4);
		this.sendPlayerStatus(player);
	}

	public void updateAllChunks() {
		for (int i = 0; i < this.chunkMaps.length; i++) {
			this.chunkMaps[i].updateChunks();
		}
	}

	public void markDirty(int x, int y, int z, int dimensionId) {
		this.getChunkMap(dimensionId).markBlockForUpdate(x, y, z);
	}

	public void sendToAll(Packet packet) {
		for (int i = 0; i < this.players.size(); i++) {
			ServerPlayerEntity serverPlayerEntity = this.players.get(i);
			serverPlayerEntity.networkHandler.sendPacket(packet);
		}
	}

	public void sendToDimension(Packet packet, int dimensionId) {
		for (int i = 0; i < this.players.size(); i++) {
			ServerPlayerEntity serverPlayerEntity = this.players.get(i);
			if (serverPlayerEntity.dimensionId == dimensionId) {
				serverPlayerEntity.networkHandler.sendPacket(packet);
			}
		}
	}

	public String getPlayerList() {
		String string = "";

		for (int i = 0; i < this.players.size(); i++) {
			if (i > 0) {
				string = string + ", ";
			}

			string = string + this.players.get(i).name;
		}

		return string;
	}

	public void banPlayer(String name) {
		this.bannedPlayers.add(name.toLowerCase());
		this.saveBannedPlayers();
	}

	public void unbanPlayer(String name) {
		this.bannedPlayers.remove(name.toLowerCase());
		this.saveBannedPlayers();
	}

	private void loadBannedPlayers() {
		try {
			this.bannedPlayers.clear();
			BufferedReader bufferedReader = new BufferedReader(new FileReader(this.BANNED_PLAYERS_FILE));
			String string = "";

			while ((string = bufferedReader.readLine()) != null) {
				this.bannedPlayers.add(string.trim().toLowerCase());
			}

			bufferedReader.close();
		} catch (Exception exception) {
			LOGGER.warning("Failed to load ban list: " + exception);
		}
	}

	private void saveBannedPlayers() {
		try {
			PrintWriter printWriter = new PrintWriter(new FileWriter(this.BANNED_PLAYERS_FILE, false));

			for (String string : this.bannedPlayers) {
				printWriter.println(string);
			}

			printWriter.close();
		} catch (Exception exception) {
			LOGGER.warning("Failed to save ban list: " + exception);
		}
	}

	public void banIp(String ip) {
		this.bannedIps.add(ip.toLowerCase());
		this.saveBannedIps();
	}

	public void unbanIp(String ip) {
		this.bannedIps.remove(ip.toLowerCase());
		this.saveBannedIps();
	}

	private void loadBannedIps() {
		try {
			this.bannedIps.clear();
			BufferedReader bufferedReader = new BufferedReader(new FileReader(this.BANNED_IPS_FILE));
			String string = "";

			while ((string = bufferedReader.readLine()) != null) {
				this.bannedIps.add(string.trim().toLowerCase());
			}

			bufferedReader.close();
		} catch (Exception exception) {
			LOGGER.warning("Failed to load ip ban list: " + exception);
		}
	}

	private void saveBannedIps() {
		try {
			PrintWriter printWriter = new PrintWriter(new FileWriter(this.BANNED_IPS_FILE, false));

			for (String string : this.bannedIps) {
				printWriter.println(string);
			}

			printWriter.close();
		} catch (Exception exception) {
			LOGGER.warning("Failed to save ip ban list: " + exception);
		}
	}

	public void addToOperators(String name) {
		this.ops.add(name.toLowerCase());
		this.saveOperators();
	}

	public void removeFromOperators(String name) {
		this.ops.remove(name.toLowerCase());
		this.saveOperators();
	}

	private void loadOperators() {
		try {
			this.ops.clear();
			BufferedReader bufferedReader = new BufferedReader(new FileReader(this.OPERATORS_FILE));
			String string = "";

			while ((string = bufferedReader.readLine()) != null) {
				this.ops.add(string.trim().toLowerCase());
			}

			bufferedReader.close();
		} catch (Exception exception) {
			LOGGER.warning("Failed to load ip ban list: " + exception);
		}
	}

	private void saveOperators() {
		try {
			PrintWriter printWriter = new PrintWriter(new FileWriter(this.OPERATORS_FILE, false));

			for (String string : this.ops) {
				printWriter.println(string);
			}

			printWriter.close();
		} catch (Exception exception) {
			LOGGER.warning("Failed to save ip ban list: " + exception);
		}
	}

	private void loadWhitelist() {
		try {
			this.whitelist.clear();
			BufferedReader bufferedReader = new BufferedReader(new FileReader(this.WHITELIST_FILE));
			String string = "";

			while ((string = bufferedReader.readLine()) != null) {
				this.whitelist.add(string.trim().toLowerCase());
			}

			bufferedReader.close();
		} catch (Exception exception) {
			LOGGER.warning("Failed to load white-list: " + exception);
		}
	}

	private void saveWhitelist() {
		try {
			PrintWriter printWriter = new PrintWriter(new FileWriter(this.WHITELIST_FILE, false));

			for (String string : this.whitelist) {
				printWriter.println(string);
			}

			printWriter.close();
		} catch (Exception exception) {
			LOGGER.warning("Failed to save white-list: " + exception);
		}
	}

	public boolean isWhitelisted(String name) {
		name = name.trim().toLowerCase();
		return !this.whitelistEnabled || this.ops.contains(name) || this.whitelist.contains(name);
	}

	public boolean isOperator(String name) {
		return this.ops.contains(name.trim().toLowerCase());
	}

	public ServerPlayerEntity getPlayer(String name) {
		for (int i = 0; i < this.players.size(); i++) {
			ServerPlayerEntity serverPlayerEntity = this.players.get(i);
			if (serverPlayerEntity.name.equalsIgnoreCase(name)) {
				return serverPlayerEntity;
			}
		}

		return null;
	}

	public void messagePlayer(String name, String message) {
		ServerPlayerEntity serverPlayerEntity = this.getPlayer(name);
		if (serverPlayerEntity != null) {
			serverPlayerEntity.networkHandler.sendPacket(new ChatMessagePacket(message));
		}
	}

	public void sendToAround(double x, double y, double z, double range, int dimensionId, Packet packet) {
		this.sendToAround(null, x, y, z, range, dimensionId, packet);
	}

	public void sendToAround(PlayerEntity player, double x, double y, double z, double range, int dimensionId, Packet packet) {
		for (int i = 0; i < this.players.size(); i++) {
			ServerPlayerEntity serverPlayerEntity = this.players.get(i);
			if (serverPlayerEntity != player && serverPlayerEntity.dimensionId == dimensionId) {
				double d = x - serverPlayerEntity.x;
				double e = y - serverPlayerEntity.y;
				double f = z - serverPlayerEntity.z;
				if (d * d + e * e + f * f < range * range) {
					serverPlayerEntity.networkHandler.sendPacket(packet);
				}
			}
		}
	}

	public void broadcast(String message) {
		ChatMessagePacket chatMessagePacket = new ChatMessagePacket(message);

		for (int i = 0; i < this.players.size(); i++) {
			ServerPlayerEntity serverPlayerEntity = this.players.get(i);
			if (this.isOperator(serverPlayerEntity.name)) {
				serverPlayerEntity.networkHandler.sendPacket(chatMessagePacket);
			}
		}
	}

	public boolean sendPacket(String player, Packet packet) {
		ServerPlayerEntity serverPlayerEntity = this.getPlayer(player);
		if (serverPlayerEntity != null) {
			serverPlayerEntity.networkHandler.sendPacket(packet);
			return true;
		} else {
			return false;
		}
	}

	public void savePlayers() {
		for (int i = 0; i < this.players.size(); i++) {
			this.saveHandler.savePlayerData(this.players.get(i));
		}
	}

	public void updateBlockEntity(int x, int y, int z, BlockEntity blockentity) {
	}

	public void addToWhitelist(String name) {
		this.whitelist.add(name);
		this.saveWhitelist();
	}

	public void removeFromWhitelist(String name) {
		this.whitelist.remove(name);
		this.saveWhitelist();
	}

	public Set<String> getWhitelist() {
		return this.whitelist;
	}

	public void reloadWhitelist() {
		this.loadWhitelist();
	}

	public void sendWorldInfo(ServerPlayerEntity player, ServerWorld world) {
		player.networkHandler.sendPacket(new WorldTimeUpdateS2CPacket(world.getTime()));
		if (world.isRaining()) {
			player.networkHandler.sendPacket(new GameStateChangeS2CPacket(1));
		}
	}

	public void sendPlayerStatus(ServerPlayerEntity player) {
		player.onContentsUpdate(player.playerScreenHandler);
		player.markHealthDirty();
	}
}
