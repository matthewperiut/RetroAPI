package net.minecraft.network;

import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.packet.Packet;

public class Connection {
	public static final Object LOCK = new Object();
	public static int READ_THREAD_COUNTER;
	public static int WRITE_THREAD_COUNTER;
	private Object lock = new Object();
	private Socket socket;
	private final SocketAddress address;
	private DataInputStream inputStream;
	private DataOutputStream outputStream;
	private boolean open = true;
	private List<Packet> readQueue = Collections.synchronizedList(new ArrayList<>());
	private List<Packet> sendQueue = Collections.synchronizedList(new ArrayList<>());
	private List<Packet> delayedSendQueue = Collections.synchronizedList(new ArrayList<>());
	private NetworkHandler networkHandler;
	private boolean closed = false;
	private Thread writer;
	private Thread reader;
	private boolean disconnected = false;
	private String disconnectReason = "";
	private Object[] disconnectReasonArgs;
	private int timeout = 0;
	private int sendQueueSize = 0;
	public static int[] TOTAL_READ_SIZE = new int[256];
	public static int[] TOTAL_SEND_SIZE = new int[256];
	public int lag = 0;
	private int delay = 50;

	public Connection(Socket socket, String name, NetworkHandler networkHandler) throws IOException {
		this.socket = socket;
		this.address = socket.getRemoteSocketAddress();
		this.networkHandler = networkHandler;

		try {
			socket.setSoTimeout(30000);
			socket.setTrafficClass(24);
		} catch (SocketException socketException) {
			System.err.println(socketException.getMessage());
		}

		this.inputStream = new DataInputStream(socket.getInputStream());
		this.outputStream = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), 5120));
		this.reader = new Thread(name + " read thread") {
			@Override
			public void run() {
				synchronized (Connection.LOCK) {
					Connection.READ_THREAD_COUNTER++;
				}

				try {
					while (Connection.this.open && !Connection.this.closed) {
						while (Connection.this.read()) {
						}

						try {
							sleep(100L);
						} catch (InterruptedException interruptedException) {
						}
					}
				} finally {
					synchronized (Connection.LOCK) {
						Connection.READ_THREAD_COUNTER--;
					}
				}
			}
		};
		this.writer = new Thread(name + " write thread") {
			@Override
			public void run() {
				synchronized (Connection.LOCK) {
					Connection.WRITE_THREAD_COUNTER++;
				}

				try {
					while (Connection.this.open) {
						while (Connection.this.write()) {
						}

						try {
							sleep(100L);
						} catch (InterruptedException var14) {
						}

						try {
							if (Connection.this.outputStream != null) {
								Connection.this.outputStream.flush();
							}
						} catch (IOException iOException) {
							if (!Connection.this.disconnected) {
								Connection.this.disconnect(iOException);
							}

							iOException.printStackTrace();
						}
					}
				} finally {
					synchronized (Connection.LOCK) {
						Connection.WRITE_THREAD_COUNTER--;
					}
				}
			}
		};
		this.reader.start();
		this.writer.start();
	}

	@Environment(EnvType.SERVER)
	public void setNetworkHandler(NetworkHandler networkHandler) {
		this.networkHandler = networkHandler;
	}

	public void sendPacket(Packet packet) {
		if (!this.closed) {
			synchronized (this.lock) {
				this.sendQueueSize = this.sendQueueSize + packet.size() + 1;
				if (packet.worldPacket) {
					this.delayedSendQueue.add(packet);
				} else {
					this.sendQueue.add(packet);
				}
			}
		}
	}

	private boolean write() {
		int i = 0;

		try {
			if (!this.sendQueue.isEmpty() && (this.lag == 0 || System.currentTimeMillis() - this.sendQueue.get(0).creationTime >= this.lag)) {
				Packet packet2;
				synchronized (this.lock) {
					packet2 = this.sendQueue.remove(0);
					this.sendQueueSize = this.sendQueueSize - (packet2.size() + 1);
				}

				Packet.write(packet2, this.outputStream);
				TOTAL_SEND_SIZE[packet2.getRawId()] += packet2.size() + 1;
				i = 1;
			}

			if (this.delay-- <= 0
				&& !this.delayedSendQueue.isEmpty()
				&& (this.lag == 0 || System.currentTimeMillis() - this.delayedSendQueue.get(0).creationTime >= this.lag)) {
				Packet packet4;
				synchronized (this.lock) {
					packet4 = this.delayedSendQueue.remove(0);
					this.sendQueueSize = this.sendQueueSize - (packet4.size() + 1);
				}

				Packet.write(packet4, this.outputStream);
				TOTAL_SEND_SIZE[packet4.getRawId()] += packet4.size() + 1;
				this.delay = 0;
				i = 1;
			}

			return (boolean)i;
		} catch (Exception exception) {
			if (!this.disconnected) {
				this.disconnect(exception);
			}

			return false;
		}
	}

	public void interrupt() {
		this.reader.interrupt();
		this.writer.interrupt();
	}

	private boolean read() {
		int i = 0;

		try {
			Packet packet2 = Packet.read(this.inputStream, this.networkHandler.isServerSide());
			if (packet2 != null) {
				TOTAL_READ_SIZE[packet2.getRawId()] += packet2.size() + 1;
				this.readQueue.add(packet2);
				i = 1;
			} else {
				this.disconnect("disconnect.endOfStream");
			}

			return (boolean)i;
		} catch (Exception exception) {
			if (!this.disconnected) {
				this.disconnect(exception);
			}

			return false;
		}
	}

	private void disconnect(Exception exception) {
		exception.printStackTrace();
		this.disconnect("disconnect.genericReason", "Internal exception: " + exception.toString());
	}

	public void disconnect(String reason, Object... args) {
		if (this.open) {
			this.disconnected = true;
			this.disconnectReason = reason;
			this.disconnectReasonArgs = args;
			(new Thread() {
				@Override
				public void run() {
					try {
						Thread.sleep(5000L);
						if (Connection.this.reader.isAlive()) {
							try {
								Connection.this.reader.stop();
							} catch (Throwable var3) {
							}
						}

						if (Connection.this.writer.isAlive()) {
							try {
								Connection.this.writer.stop();
							} catch (Throwable var2) {
							}
						}
					} catch (InterruptedException interruptedException) {
						interruptedException.printStackTrace();
					}
				}
			}).start();
			this.open = false;

			try {
				this.inputStream.close();
				this.inputStream = null;
			} catch (Throwable var6) {
			}

			try {
				this.outputStream.close();
				this.outputStream = null;
			} catch (Throwable var5) {
			}

			try {
				this.socket.close();
				this.socket = null;
			} catch (Throwable var4) {
			}
		}
	}

	public void tick() {
		if (this.sendQueueSize > 1048576) {
			this.disconnect("disconnect.overflow");
		}

		if (this.readQueue.isEmpty()) {
			if (this.timeout++ == 1200) {
				this.disconnect("disconnect.timeout");
			}
		} else {
			this.timeout = 0;
		}

		int i = 100;

		while (!this.readQueue.isEmpty() && i-- >= 0) {
			Packet packet = this.readQueue.remove(0);
			packet.apply(this.networkHandler);
		}

		this.interrupt();
		if (this.disconnected && this.readQueue.isEmpty()) {
			this.networkHandler.onDisconnected(this.disconnectReason, this.disconnectReasonArgs);
		}
	}

	@Environment(EnvType.SERVER)
	public SocketAddress getAddress() {
		return this.address;
	}

	public void disconnect() {
		this.interrupt();
		this.closed = true;
		this.reader.interrupt();
		(new Thread() {
			@Override
			public void run() {
				try {
					Thread.sleep(2000L);
					if (Connection.this.open) {
						Connection.this.writer.interrupt();
						Connection.this.disconnect("disconnect.closed");
					}
				} catch (Exception exception) {
					exception.printStackTrace();
				}
			}
		}).start();
	}

	@Environment(EnvType.SERVER)
	public int getDelayedSendQueueSize() {
		return this.delayedSendQueue.size();
	}
}
