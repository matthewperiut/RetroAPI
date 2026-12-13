package com.periut.retronetwork.mixin.server;

import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.RetroNetwork;
import com.periut.retronetwork.debug.NetTrace;
import com.periut.retronetwork.transport.NetConnection;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ConnectionListener;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

/**
 * "Handle Packets Between Ticks". Vanilla only applies a player's packets inside the tick
 * ({@code ConnectionListener.tick}), so a dig or a drop that arrives just after a tick waits up to 50 ms
 * before the server even looks at it. The server's run loop already wakes every millisecond to see whether
 * a tick is due; this applies whatever has arrived at each of those wake-ups, on the main thread, before
 * the tick check, then sends the block changes they caused (vanilla batches those until the end of the tick).
 * The tick itself still applies anything left, so vanilla ordering inside a tick holds.
 *
 * <p>Runs outside the {@code sleep}, so the RetroTweaks light thread (which borrows the worlds only for
 * the duration of that sleep) never overlaps it. Login connections are left to the tick.
 */
@Mixin(MinecraftServer.class)
public abstract class ServerPacketDrainMixin {

	@Shadow public ConnectionListener connections;
	@Shadow public PlayerManager playerManager;

	@Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/ServerWorld;canSkipNight()Z"))
	private void retronetwork$drainBetweenTicks(CallbackInfo ci) {
		if (!NetConfig.SERVER.handleBetweenTicks || this.connections == null) return;
		ArrayList<ServerPlayNetworkHandler> handlers = ((ConnectionListenerAccessor) this.connections).retronetwork$getConnections();
		NetTrace.applySite = "between-ticks";
		int applied = 0;
		try {
			for (int i = 0; i < handlers.size(); i++) {
				ServerPlayNetworkHandler handler = handlers.get(i);
				if (handler.disconnected) continue;
				try {
					applied += ((NetConnection) handler.connection).retronetwork$drain(100);
				} catch (Exception e) {
					// Same answer as ConnectionListener.tick gives a handler that throws.
					RetroNetwork.LOGGER.warn("Failed to handle packet: {}", e.toString(), e);
					handler.disconnect("Internal server error");
				}
			}
			// Block changes those packets caused (a dig, a placement seen by others) are batched per chunk
			// until the tick's updateAllChunks; send them now instead of up to 50 ms later.
			if (applied > 0 && this.playerManager != null) this.playerManager.updateAllChunks();
		} finally {
			NetTrace.applySite = "tick";
		}
	}
}
