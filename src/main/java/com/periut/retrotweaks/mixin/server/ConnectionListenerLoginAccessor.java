package com.periut.retrotweaks.mixin.server;

import net.minecraft.server.network.ConnectionListener;
import net.minecraft.server.network.ServerLoginNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.ArrayList;

/** Logins still in progress, for "Fast Login". */
@Mixin(ConnectionListener.class)
public interface ConnectionListenerLoginAccessor {
	@Accessor("pendingConnections")
	ArrayList<ServerLoginNetworkHandler> retrotweaks$getPendingConnections();
}
