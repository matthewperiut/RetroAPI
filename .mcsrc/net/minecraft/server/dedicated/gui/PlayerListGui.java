package net.minecraft.server.dedicated.gui;

import java.util.Vector;
import javax.swing.JList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Tickable;

@Environment(EnvType.SERVER)
public class PlayerListGui extends JList<String> implements Tickable {
	private MinecraftServer server;
	private int tick = 0;

	public PlayerListGui(MinecraftServer server) {
		this.server = server;
		server.addTickable(this);
	}

	@Override
	public void tick() {
		if (this.tick++ % 20 == 0) {
			Vector vector = new Vector();

			for (int i = 0; i < this.server.playerManager.players.size(); i++) {
				vector.add(this.server.playerManager.players.get(i).name);
			}

			this.setListData(vector);
		}
	}
}
