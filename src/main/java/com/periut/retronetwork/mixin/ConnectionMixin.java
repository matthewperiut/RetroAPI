package com.periut.retronetwork.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.debug.ApplyStats;
import com.periut.retronetwork.debug.NetTrace;
import com.periut.retronetwork.transport.LatencySim;
import com.periut.retronetwork.transport.NetConnection;
import com.periut.retronetwork.transport.OffThreadChannels;
import com.periut.retronetwork.transport.PacketArrival;
import com.periut.retronetwork.transport.ResponseTimes;
import com.periut.retronetwork.transport.ServerWake;
import com.periut.retronetwork.transport.SocketTap;

import net.minecraft.network.Connection;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.play.DisconnectPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.List;

/**
 * The transport fixes, all inside vanilla's {@link Connection}:
 *
 * <p><b>Instant Send.</b> Vanilla's writer thread loops {@code write-all; sleep(100); flush}. A queued packet
 * waits for the thread to wake (the next tick's {@code interrupt()}, up to 50 ms), is buffered, and is then
 * only flushed after the NEXT sleep ends (another tick, up to 100 ms). Here a queued packet interrupts the
 * sleeping writer at once, and the stream is flushed as soon as the queue is drained.
 *
 * <p>The wake flag avoids an interrupt per packet: it is cleared at the top of every {@code write()} call,
 * before the queues are looked at, so a packet queued after the clear always interrupts (and the next
 * {@code sleep} returns at once), and a packet queued before it is seen by that very call.
 *
 * <p>Also: the stage hooks for the timing log, the per-frame / between-ticks drain, and the simulated ping.
 */
@Mixin(Connection.class)
public abstract class ConnectionMixin implements NetConnection {

	@Shadow private List<Packet> readQueue;
	@Shadow private NetworkHandler networkHandler;
	@Shadow private int timeout;
	@Shadow private Thread writer;
	@Shadow private DataOutputStream outputStream;
	@Shadow private boolean closed;

	@Shadow public abstract void sendPacket(Packet packet);

	@Unique private volatile boolean retronetwork$wakePending;
	/** Traced packets written to the buffer but not yet to the socket; writer thread only. */
	@Unique private final List<String> retronetwork$unflushed = new ArrayList<>();
	/** Server side: how long applied packets waited for the main thread. */
	@Unique private final ResponseTimes retronetwork$response = new ResponseTimes();

	@Unique
	private boolean retronetwork$serverSide() {
		return this.networkHandler != null && this.networkHandler.isServerSide();
	}

	// ------------------------------------------------------------------ send side

	@Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
	private void retronetwork$queued(Packet packet, CallbackInfo ci) {
		if (LatencySim.RELEASING.get() || this.closed) return;
		boolean serverSide = this.retronetwork$serverSide();
		if (NetTrace.traced(packet)) NetTrace.stage("Q", serverSide, packet, this);
		int delay = LatencySim.oneWayMs(serverSide);
		// Not the quit packet: disconnect() marks the connection closed right after queueing it, so a held copy
		// would be dropped on release and the server would see a reset instead of "Quitting".
		if (delay > 0 && !(packet instanceof DisconnectPacket)) {
			LatencySim.schedule(() -> {
				LatencySim.RELEASING.set(true);
				try {
					this.sendPacket(packet);
				} finally {
					LatencySim.RELEASING.set(false);
				}
			}, delay);
			ci.cancel();
		}
	}

	@Inject(method = "sendPacket", at = @At("TAIL"))
	private void retronetwork$wakeWriter(Packet packet, CallbackInfo ci) {
		if (!NetConfig.TRANSPORT.instantSend || this.retronetwork$wakePending) return;
		this.retronetwork$wakePending = true;
		Thread thread = this.writer;
		if (thread != null) thread.interrupt();
	}

	@Inject(method = "write", at = @At("HEAD"))
	private void retronetwork$clearWake(CallbackInfoReturnable<Boolean> cir) {
		this.retronetwork$wakePending = false;
	}

	/** {@code write()} returning false ends the writer's drain loop: flush now instead of after the sleep. */
	@Inject(method = "write", at = @At("RETURN"))
	private void retronetwork$flushWhenDrained(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || !NetConfig.TRANSPORT.instantSend) return;
		DataOutputStream out = this.outputStream;
		if (out == null) return;
		try {
			out.flush();
		} catch (IOException ignored) {
			// The writer thread's own flush right after its sleep fails the same way and disconnects.
		}
	}

	@WrapOperation(method = "write", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/network/packet/Packet;write(Lnet/minecraft/network/packet/Packet;Ljava/io/DataOutputStream;)V"))
	private void retronetwork$written(Packet packet, DataOutputStream stream, Operation<Void> original) {
		original.call(packet, stream);
		if (NetTrace.traced(packet)) {
			NetTrace.stage("W", this.retronetwork$serverSide(), packet, this);
			synchronized (this.retronetwork$unflushed) {
				this.retronetwork$unflushed.add(packet.getRawId() + " " + NetTrace.key(packet) + " c" + Integer.toHexString(System.identityHashCode(this)));
			}
		}
	}

	@ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/net/Socket;getOutputStream()Ljava/io/OutputStream;"))
	private OutputStream retronetwork$tapSocket(OutputStream socketStream) {
		return new SocketTap(socketStream, this::retronetwork$onSocketWrite);
	}

	/**
	 * "Buffered Reads". Vanilla reads packets straight off the socket stream, so every readInt/readShort of
	 * every packet is its own socket read (a syscall plus NioSocketImpl's lock and timed poll). Right after a
	 * join the server sends faster than that reader can parse: measured, the server had flushed block
	 * changes 1-1.8 s before the client's reader thread got to them. A buffer reads whatever has arrived in
	 * one call; {@code read} still returns as soon as any bytes are there, so nothing waits for it to fill.
	 */
	@ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/net/Socket;getInputStream()Ljava/io/InputStream;"))
	private InputStream retronetwork$bufferReads(InputStream socketStream) {
		return Boolean.FALSE.equals(NetConfig.TRANSPORT.bufferedReads) ? socketStream : new BufferedInputStream(socketStream, 65536);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void retronetwork$logSocket(Socket socket, String name, NetworkHandler handler, CallbackInfo ci) {
		if (!NetTrace.enabled) return;
		try {
			NetTrace.log("SOCK", handler != null && handler.isServerSide(), name.replace(' ', '_') + " nodelay=" + socket.getTcpNoDelay()
				+ " c" + Integer.toHexString(System.identityHashCode(this)));
		} catch (SocketException ignored) {
		}
	}

	@Unique
	private void retronetwork$onSocketWrite() {
		synchronized (this.retronetwork$unflushed) {
			if (this.retronetwork$unflushed.isEmpty()) return;
			boolean serverSide = this.retronetwork$serverSide();
			for (String what : this.retronetwork$unflushed) NetTrace.log("F", serverSide, what);
			this.retronetwork$unflushed.clear();
		}
	}

	// ------------------------------------------------------------------ receive side

	@WrapOperation(method = "read", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/network/packet/Packet;read(Ljava/io/DataInputStream;Z)Lnet/minecraft/network/packet/Packet;"))
	private Packet retronetwork$received(DataInputStream stream, boolean server, Operation<Packet> original) {
		Packet packet = original.call(stream, server);
		if (packet != null && NetTrace.traced(packet)) NetTrace.stage("R", this.retronetwork$serverSide(), packet, this);
		return packet;
	}

	/**
	 * Off-thread channels (pings) are applied right here on the reader thread; everything else is stamped with
	 * its arrival time and queued for the main thread, which on a server is woken for it ({@link ServerWake}).
	 */
	@WrapOperation(method = "read", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
	private boolean retronetwork$holdIncoming(List<Packet> queue, Object packet, Operation<Boolean> original) {
		boolean serverSide = this.retronetwork$serverSide();
		int delay = LatencySim.oneWayMs(serverSide);
		Runnable deliver;
		if (OffThreadChannels.offThread((Packet) packet)) {
			deliver = () -> this.retronetwork$applyOffThread((Packet) packet);
		} else {
			deliver = () -> {
				((PacketArrival) packet).retronetwork$setArrived(System.nanoTime());
				original.call(queue, packet);
				if (serverSide && Boolean.TRUE.equals(NetConfig.SERVER.wakeOnPacket)) ServerWake.packetQueued();
			};
		}
		if (delay <= 0) deliver.run();
		else LatencySim.schedule(deliver, delay);
		return true;
	}

	@Unique
	private void retronetwork$applyOffThread(Packet packet) {
		NetworkHandler handler = this.networkHandler;
		if (handler == null || this.closed) return;
		if (NetTrace.traced(packet)) NetTrace.stage("P", this.retronetwork$serverSide(), packet, this);
		try {
			packet.apply(handler);
		} catch (RuntimeException e) {
			// A listener that is not safe off-thread after all: drop this one packet, keep the connection.
			com.periut.retronetwork.RetroNetwork.LOGGER.warn("Off-thread packet handling failed: {}", e.toString(), e);
		}
	}

	@Unique
	private void retronetwork$recordResponse(Packet packet) {
		long arrived = ((PacketArrival) packet).retronetwork$arrived();
		if (arrived != 0L && this.retronetwork$serverSide()) this.retronetwork$response.record(System.nanoTime() - arrived);
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/network/packet/Packet;apply(Lnet/minecraft/network/NetworkHandler;)V"))
	private void retronetwork$applied(Packet packet, NetworkHandler handler, Operation<Void> original) {
		if (NetTrace.traced(packet)) NetTrace.stage("P", this.retronetwork$serverSide(), packet, this);
		this.retronetwork$recordResponse(packet);
		if (!NetTrace.enabled || this.retronetwork$serverSide()) {
			original.call(packet, handler);
			return;
		}
		long start = System.nanoTime();
		original.call(packet, handler);
		ApplyStats.add(packet.getRawId(), System.nanoTime() - start);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void retronetwork$applyStats(CallbackInfo ci) {
		if (NetTrace.enabled && !this.retronetwork$serverSide()) ApplyStats.after(this.readQueue.size());
	}

	@Override
	public ResponseTimes retronetwork$responseTimes() {
		return this.retronetwork$response;
	}

	@Override
	public int retronetwork$queued() {
		return this.readQueue.size();
	}

	@Override
	public int retronetwork$drain(int max) {
		return this.retronetwork$drainFor(max, 0L);
	}

	@Override
	public int retronetwork$drainFor(int min, long budgetNanos) {
		boolean stats = NetTrace.enabled && !this.retronetwork$serverSide();
		long start = System.nanoTime();
		int applied = 0;
		while (!this.readQueue.isEmpty()) {
			if (applied >= min && (budgetNanos <= 0L || System.nanoTime() - start >= budgetNanos)) break;
			if (com.periut.retronetwork.transport.TickOnlyPackets.tickOnly(this.readQueue.get(0))) break;
			Packet packet = this.readQueue.remove(0);
			if (NetTrace.traced(packet)) NetTrace.stage("P", this.retronetwork$serverSide(), packet, this);
			this.retronetwork$recordResponse(packet);
			if (stats) {
				long t = System.nanoTime();
				packet.apply(this.networkHandler);
				ApplyStats.add(packet.getRawId(), System.nanoTime() - t);
			} else {
				packet.apply(this.networkHandler);
			}
			applied++;
		}
		if (stats) ApplyStats.after(this.readQueue.size());
		// Vanilla counts ticks that found the queue empty towards its 60 s timeout; packets drained here
		// would otherwise look like silence.
		if (applied > 0) this.timeout = 0;
		return applied;
	}
}
