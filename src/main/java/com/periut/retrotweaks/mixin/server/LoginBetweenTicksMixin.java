package com.periut.retrotweaks.mixin.server;

import com.periut.retronetwork.transport.NetConnection;
import com.periut.retrotweaks.config.Config;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectionListener;
import net.minecraft.server.network.ServerLoginNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

/**
 * "Fast Login": vanilla handles a connecting client's packets only inside the tick, so the handshake and
 * the login packet each wait for the next tick (up to 50 ms apiece, more on a loaded server) before the
 * player is even created. The run loop wakes every millisecond; at each wake-up this applies whatever a
 * logging-in client has sent, on the main thread, as the tick would. Only connections with something
 * queued are touched, so vanilla's login timeout (counted per tick) is unchanged; the tick still does
 * everything else (online-mode verification, removal of finished logins).
 */
@Mixin(MinecraftServer.class)
public class LoginBetweenTicksMixin {
	@Shadow public ConnectionListener connections;

	@Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/ServerWorld;canSkipNight()Z"))
	private void retrotweaks$loginBetweenTicks(CallbackInfo ci) {
		if (this.connections == null || !Boolean.TRUE.equals(Config.SYSTEM.fastLogin)) {
			return;
		}
		ArrayList<ServerLoginNetworkHandler> pending = ((ConnectionListenerLoginAccessor) this.connections).retrotweaks$getPendingConnections();
		for (int i = 0; i < pending.size(); i++) {
			ServerLoginNetworkHandler handler = pending.get(i);
			if (handler == null || handler.closed) {
				continue;
			}
			NetConnection connection = (NetConnection) handler.connection;
			if (connection.retronetwork$queued() == 0) {
				continue;
			}
			try {
				connection.retronetwork$drain(10);
			} catch (Exception e) {
				// What ConnectionListener.tick does with a login handler that throws.
				handler.disconnect("Internal server error");
			}
			handler.connection.interrupt();
		}
	}
}
