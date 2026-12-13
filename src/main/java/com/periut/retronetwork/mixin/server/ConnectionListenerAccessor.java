package com.periut.retronetwork.mixin.server;

import net.minecraft.server.network.ConnectionListener;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.ArrayList;

@Mixin(ConnectionListener.class)
public interface ConnectionListenerAccessor {
	@Accessor("connections")
	ArrayList<ServerPlayNetworkHandler> retronetwork$getConnections();
}
