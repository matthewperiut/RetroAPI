package com.periut.retroapi.mixin;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinErrorHandler;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * OSL patches a few vanilla methods that StationAPI replaces outright, and Mixin treats an injector
 * that lands on another mod's replacement as fatal. The patch is for the vanilla body StationAPI threw
 * away, so skipping it is the correct outcome: this turns exactly that failure into a log line.
 * Registered by {@link RetroAPIMixinPlugin} only when both mods are present.
 */
public class OslStationApiClash implements IMixinErrorHandler {
	@Override
	public ErrorAction onPrepareError(IMixinConfig config, Throwable th, IMixinInfo mixin, ErrorAction action) {
		return action;
	}

	@Override
	public ErrorAction onApplyError(String targetClassName, Throwable th, IMixinInfo mixin, ErrorAction action) {
		if (!mixin.getConfig().getName().startsWith("osl.")) return action;
		for (Throwable cause = th; cause != null; cause = cause.getCause()) {
			String message = cause.getMessage();
			if (message != null && message.contains("merged by net.modificationstation.stationapi.")) {
				LogManager.getLogger("RetroAPI").log(Level.INFO,
					"Skipping OSL patch {} on {}: StationAPI replaces that method", mixin.getName(), targetClassName);
				return ErrorAction.NONE;
			}
		}
		return action;
	}
}
