package net.minecraft.server.network;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.server.MinecraftServer;

@Environment(EnvType.SERVER)
public class ConnectionListener {
	public static Logger LOGGER = Logger.getLogger("Minecraft");
	private ServerSocket socket;
	private Thread thread;
	public volatile boolean open = false;
	private int connectionCounter = 0;
	private ArrayList<ServerLoginNetworkHandler> pendingConnections = new ArrayList<>();
	private ArrayList<ServerPlayNetworkHandler> connections = new ArrayList<>();
	public MinecraftServer server;

	public ConnectionListener(MinecraftServer server, InetAddress address, int port) throws IOException {
		this.server = server;
		this.socket = new ServerSocket(port, 0, address);
		this.socket.setPerformancePreferences(0, 2, 1);
		this.open = true;
		this.thread = new Thread("Listen thread") {
			@Override
			public void run() {
				HashMap hashMap = new HashMap();

				while (ConnectionListener.this.open) {
					try {
						Socket socket = ConnectionListener.this.socket.accept();
						if (socket != null) {
							InetAddress inetAddress = socket.getInetAddress();
							if (hashMap.containsKey(inetAddress)
								&& !"127.0.0.1".equals(inetAddress.getHostAddress())
								&& System.currentTimeMillis() - (Long)hashMap.get(inetAddress) < 5000L) {
								hashMap.put(inetAddress, System.currentTimeMillis());
								socket.close();
							} else {
								hashMap.put(inetAddress, System.currentTimeMillis());
								ServerLoginNetworkHandler serverLoginNetworkHandler = new ServerLoginNetworkHandler(
									server, socket, "Connection #" + ConnectionListener.this.connectionCounter++
								);
								ConnectionListener.this.addPendingConnection(serverLoginNetworkHandler);
							}
						}
					} catch (IOException iOException) {
						iOException.printStackTrace();
					}
				}
			}
		};
		this.thread.start();
	}

	public void addConnection(ServerPlayNetworkHandler connection) {
		this.connections.add(connection);
	}

	private void addPendingConnection(ServerLoginNetworkHandler connection) {
		if (connection == null) {
			throw new IllegalArgumentException("Got null pendingconnection!");
		}

		this.pendingConnections.add(connection);
	}

	public void tick() {
		for (int i = 0; i < this.pendingConnections.size(); i++) {
			ServerLoginNetworkHandler serverLoginNetworkHandler = this.pendingConnections.get(i);

			try {
				serverLoginNetworkHandler.tick();
			} catch (Exception exception4) {
				serverLoginNetworkHandler.disconnect("Internal server error");
				LOGGER.log(Level.WARNING, "Failed to handle packet: " + exception4, exception4);
			}

			if (serverLoginNetworkHandler.closed) {
				this.pendingConnections.remove(i--);
			}

			serverLoginNetworkHandler.connection.interrupt();
		}

		for (int var6 = 0; var6 < this.connections.size(); var6++) {
			ServerPlayNetworkHandler serverPlayNetworkHandler = this.connections.get(var6);

			try {
				serverPlayNetworkHandler.tick();
			} catch (Exception exception5) {
				LOGGER.log(Level.WARNING, "Failed to handle packet: " + exception5, exception5);
				serverPlayNetworkHandler.disconnect("Internal server error");
			}

			if (serverPlayNetworkHandler.disconnected) {
				this.connections.remove(var6--);
			}

			serverPlayNetworkHandler.connection.interrupt();
		}
	}
}
