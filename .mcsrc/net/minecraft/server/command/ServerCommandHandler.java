package net.minecraft.server.command;

import java.util.Set;
import java.util.logging.Logger;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.world.ServerWorld;

@Environment(EnvType.SERVER)
public class ServerCommandHandler {
	private static Logger logger = Logger.getLogger("Minecraft");
	private MinecraftServer server;

	public ServerCommandHandler(MinecraftServer server) {
		this.server = server;
	}

	public void executeCommand(Command command) {
		String string2 = command.commandAndArgs;
		CommandOutput commandOutput = command.output;
		String string4 = commandOutput.getName();
		PlayerManager playerManager = this.server.playerManager;
		if (string2.toLowerCase().startsWith("help") || string2.toLowerCase().startsWith("?")) {
			this.displayHelp(commandOutput);
		} else if (string2.toLowerCase().startsWith("list")) {
			commandOutput.sendMessage("Connected players: " + playerManager.getPlayerList());
		} else if (string2.toLowerCase().startsWith("stop")) {
			this.logCommand(string4, "Stopping the server..");
			this.server.stop();
		} else if (string2.toLowerCase().startsWith("save-all")) {
			this.logCommand(string4, "Forcing save..");
			if (playerManager != null) {
				playerManager.savePlayers();
			}

			for (int i = 0; i < this.server.worlds.length; i++) {
				ServerWorld serverWorld20 = this.server.worlds[i];
				serverWorld20.saveWithLoadingDisplay(true, null);
			}

			this.logCommand(string4, "Save complete.");
		} else if (string2.toLowerCase().startsWith("save-off")) {
			this.logCommand(string4, "Disabling level saving..");

			for (int j = 0; j < this.server.worlds.length; j++) {
				ServerWorld serverWorld21 = this.server.worlds[j];
				serverWorld21.savingDisabled = true;
			}
		} else if (string2.toLowerCase().startsWith("save-on")) {
			this.logCommand(string4, "Enabling level saving..");

			for (int k = 0; k < this.server.worlds.length; k++) {
				ServerWorld serverWorld22 = this.server.worlds[k];
				serverWorld22.savingDisabled = false;
			}
		} else if (string2.toLowerCase().startsWith("op ")) {
			String string9 = string2.substring(string2.indexOf(" ")).trim();
			playerManager.addToOperators(string9);
			this.logCommand(string4, "Opping " + string9);
			playerManager.messagePlayer(string9, "§eYou are now op!");
		} else if (string2.toLowerCase().startsWith("deop ")) {
			String string10 = string2.substring(string2.indexOf(" ")).trim();
			playerManager.removeFromOperators(string10);
			playerManager.messagePlayer(string10, "§eYou are no longer op!");
			this.logCommand(string4, "De-opping " + string10);
		} else if (string2.toLowerCase().startsWith("ban-ip ")) {
			String string11 = string2.substring(string2.indexOf(" ")).trim();
			playerManager.banIp(string11);
			this.logCommand(string4, "Banning ip " + string11);
		} else if (string2.toLowerCase().startsWith("pardon-ip ")) {
			String string12 = string2.substring(string2.indexOf(" ")).trim();
			playerManager.unbanIp(string12);
			this.logCommand(string4, "Pardoning ip " + string12);
		} else if (string2.toLowerCase().startsWith("ban ")) {
			String string13 = string2.substring(string2.indexOf(" ")).trim();
			playerManager.banPlayer(string13);
			this.logCommand(string4, "Banning " + string13);
			ServerPlayerEntity serverPlayerEntity23 = playerManager.getPlayer(string13);
			if (serverPlayerEntity23 != null) {
				serverPlayerEntity23.networkHandler.disconnect("Banned by admin");
			}
		} else if (string2.toLowerCase().startsWith("pardon ")) {
			String string14 = string2.substring(string2.indexOf(" ")).trim();
			playerManager.unbanPlayer(string14);
			this.logCommand(string4, "Pardoning " + string14);
		} else if (string2.toLowerCase().startsWith("kick ")) {
			String string15 = string2.substring(string2.indexOf(" ")).trim();
			Object object = null;

			for (int l = 0; l < playerManager.players.size(); l++) {
				ServerPlayerEntity serverPlayerEntity34 = playerManager.players.get(l);
				if (serverPlayerEntity34.name.equalsIgnoreCase(string15)) {
					object = serverPlayerEntity34;
				}
			}

			if (object != null) {
				((ServerPlayerEntity)object).networkHandler.disconnect("Kicked by admin");
				this.logCommand(string4, "Kicking " + ((ServerPlayerEntity)object).name);
			} else {
				commandOutput.sendMessage("Can't find user " + string15 + ". No kick.");
			}
		} else if (string2.toLowerCase().startsWith("tp ")) {
			String[] strings16 = string2.split(" ");
			if (strings16.length == 3) {
				ServerPlayerEntity serverPlayerEntity26 = playerManager.getPlayer(strings16[1]);
				ServerPlayerEntity serverPlayerEntity30 = playerManager.getPlayer(strings16[2]);
				if (serverPlayerEntity26 == null) {
					commandOutput.sendMessage("Can't find user " + strings16[1] + ". No tp.");
				} else if (serverPlayerEntity30 == null) {
					commandOutput.sendMessage("Can't find user " + strings16[2] + ". No tp.");
				} else if (serverPlayerEntity26.dimensionId != serverPlayerEntity30.dimensionId) {
					commandOutput.sendMessage("User " + strings16[1] + " and " + strings16[2] + " are in different dimensions. No tp.");
				} else {
					serverPlayerEntity26.networkHandler
						.teleport(serverPlayerEntity30.x, serverPlayerEntity30.y, serverPlayerEntity30.z, serverPlayerEntity30.yaw, serverPlayerEntity30.pitch);
					this.logCommand(string4, "Teleporting " + strings16[1] + " to " + strings16[2] + ".");
				}
			} else {
				commandOutput.sendMessage("Syntax error, please provice a source and a target.");
			}
		} else if (string2.toLowerCase().startsWith("give ")) {
			String[] strings17 = string2.split(" ");
			if (strings17.length != 3 && strings17.length != 4) {
				return;
			}

			String string27 = strings17[1];
			ServerPlayerEntity serverPlayerEntity31 = playerManager.getPlayer(string27);
			if (serverPlayerEntity31 != null) {
				try {
					int n = Integer.parseInt(strings17[2]);
					if (Item.ITEMS[n] != null) {
						this.logCommand(string4, "Giving " + serverPlayerEntity31.name + " some " + n);
						int q = 1;
						if (strings17.length > 3) {
							q = this.parseInt(strings17[3], 1);
						}

						if (q < 1) {
							q = 1;
						}

						if (q > 64) {
							q = 64;
						}

						serverPlayerEntity31.dropItem(new ItemStack(n, q, 0));
					} else {
						commandOutput.sendMessage("There's no item with id " + n);
					}
				} catch (NumberFormatException numberFormatException36) {
					commandOutput.sendMessage("There's no item with id " + strings17[2]);
				}
			} else {
				commandOutput.sendMessage("Can't find user " + string27);
			}
		} else if (string2.toLowerCase().startsWith("time ")) {
			String[] strings18 = string2.split(" ");
			if (strings18.length != 3) {
				return;
			}

			String string28 = strings18[1];

			try {
				int m = Integer.parseInt(strings18[2]);
				if ("add".equalsIgnoreCase(string28)) {
					for (int o = 0; o < this.server.worlds.length; o++) {
						ServerWorld serverWorld40 = this.server.worlds[o];
						serverWorld40.synchronizeTimeAndUpdates(serverWorld40.getTime() + m);
					}

					this.logCommand(string4, "Added " + m + " to time");
				} else if ("set".equalsIgnoreCase(string28)) {
					for (int p = 0; p < this.server.worlds.length; p++) {
						ServerWorld serverWorld41 = this.server.worlds[p];
						serverWorld41.synchronizeTimeAndUpdates(m);
					}

					this.logCommand(string4, "Set time to " + m);
				} else {
					commandOutput.sendMessage("Unknown method, use either \"add\" or \"set\"");
				}
			} catch (NumberFormatException numberFormatException33) {
				commandOutput.sendMessage("Unable to convert time value, " + strings18[2]);
			}
		} else if (string2.toLowerCase().startsWith("say ")) {
			string2 = string2.substring(string2.indexOf(" ")).trim();
			logger.info("[" + string4 + "] " + string2);
			playerManager.sendToAll(new ChatMessagePacket("§d[Server] " + string2));
		} else if (string2.toLowerCase().startsWith("tell ")) {
			String[] strings19 = string2.split(" ");
			if (strings19.length >= 3) {
				string2 = string2.substring(string2.indexOf(" ")).trim();
				string2 = string2.substring(string2.indexOf(" ")).trim();
				logger.info("[" + string4 + "->" + strings19[1] + "] " + string2);
				string2 = "§7" + string4 + " whispers " + string2;
				logger.info(string2);
				if (!playerManager.sendPacket(strings19[1], new ChatMessagePacket(string2))) {
					commandOutput.sendMessage("There's no player by that name online.");
				}
			}
		} else if (string2.toLowerCase().startsWith("whitelist ")) {
			this.executeWhitelist(string4, string2, commandOutput);
		} else {
			logger.info("Unknown console command. Type \"help\" for help.");
		}
	}

	private void executeWhitelist(String commandUser, String message, CommandOutput output) {
		String[] strings = message.split(" ");
		if (strings.length >= 2) {
			String string5 = strings[1].toLowerCase();
			if ("on".equals(string5)) {
				this.logCommand(commandUser, "Turned on white-listing");
				this.server.properties.setProperty("white-list", true);
			} else if ("off".equals(string5)) {
				this.logCommand(commandUser, "Turned off white-listing");
				this.server.properties.setProperty("white-list", false);
			} else if ("list".equals(string5)) {
				Set set = this.server.playerManager.getWhitelist();
				String string9 = "";

				for (String string11 : set) {
					string9 = string9 + string11 + " ";
				}

				output.sendMessage("White-listed players: " + string9);
			} else if ("add".equals(string5) && strings.length == 3) {
				String string7 = strings[2].toLowerCase();
				this.server.playerManager.addToWhitelist(string7);
				this.logCommand(commandUser, "Added " + string7 + " to white-list");
			} else if ("remove".equals(string5) && strings.length == 3) {
				String string8 = strings[2].toLowerCase();
				this.server.playerManager.removeFromWhitelist(string8);
				this.logCommand(commandUser, "Removed " + string8 + " from white-list");
			} else if ("reload".equals(string5)) {
				this.server.playerManager.reloadWhitelist();
				this.logCommand(commandUser, "Reloaded white-list from file");
			}
		}
	}

	private void displayHelp(CommandOutput output) {
		output.sendMessage("To run the server without a gui, start it like this:");
		output.sendMessage("   java -Xmx1024M -Xms1024M -jar minecraft_server.jar nogui");
		output.sendMessage("Console commands:");
		output.sendMessage("   help  or  ?               shows this message");
		output.sendMessage("   kick <player>             removes a player from the server");
		output.sendMessage("   ban <player>              bans a player from the server");
		output.sendMessage("   pardon <player>           pardons a banned player so that they can connect again");
		output.sendMessage("   ban-ip <ip>               bans an IP address from the server");
		output.sendMessage("   pardon-ip <ip>            pardons a banned IP address so that they can connect again");
		output.sendMessage("   op <player>               turns a player into an op");
		output.sendMessage("   deop <player>             removes op status from a player");
		output.sendMessage("   tp <player1> <player2>    moves one player to the same location as another player");
		output.sendMessage("   give <player> <id> [num]  gives a player a resource");
		output.sendMessage("   tell <player> <message>   sends a private message to a player");
		output.sendMessage("   stop                      gracefully stops the server");
		output.sendMessage("   save-all                  forces a server-wide level save");
		output.sendMessage("   save-off                  disables terrain saving (useful for backup scripts)");
		output.sendMessage("   save-on                   re-enables terrain saving");
		output.sendMessage("   list                      lists all currently connected players");
		output.sendMessage("   say <message>             broadcasts a message to all players");
		output.sendMessage("   time <add|set> <amount>   adds to or sets the world time (0-24000)");
	}

	private void logCommand(String commandUser, String message) {
		String string = commandUser + ": " + message;
		this.server.playerManager.broadcast("§7(" + string + ")");
		logger.info(string);
	}

	private int parseInt(String string, int fallback) {
		try {
			return Integer.parseInt(string);
		} catch (NumberFormatException numberFormatException) {
			return fallback;
		}
	}
}
