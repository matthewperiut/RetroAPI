package com.periut.retroapi.mixin.network;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.net.SocketAddress;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * A closed connection still has an address. OSL networking reads it from the live socket, which
 * {@code Connection.close} nulls; a login handler that disconnects an already closed connection
 * (a vanilla client refused at login) then throws from its "Disconnecting ..." log line before it
 * marks itself closed, and repeats that every tick. Fall back to the address vanilla saved at accept.
 */
@Mixin(Connection.class)
public abstract class ConnectionAddressMixin {
	@Shadow @Final private SocketAddress address;

	@WrapMethod(method = "getAddress")
	private SocketAddress retroapi$addressAfterClose(Operation<SocketAddress> original) {
		try {
			return original.call();
		} catch (NullPointerException e) {
			return this.address;
		}
	}
}
