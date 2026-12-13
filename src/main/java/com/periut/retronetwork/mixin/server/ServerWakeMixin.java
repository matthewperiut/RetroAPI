package com.periut.retronetwork.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.RetroNetwork;
import com.periut.retronetwork.transport.ServerWake;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * "Wake On Packet" ({@link ServerWake}): the run loop's {@code Thread.sleep(1)} becomes a park that a reader
 * thread cuts short when it queues a player packet, so {@code ServerPacketDrainMixin} applies it at once.
 *
 * <p>This must be the innermost wrapper of that sleep: RetroTweaks' {@code ServerLightWindowMixin} wraps the
 * same call to lend the worlds to the light thread for exactly the sleep's duration. Mixins apply in priority
 * order and a later {@code @WrapOperation} wraps the earlier ones, so the low priority puts this one inside.
 * The first call checks that from the stack and, if it ever ends up outside, keeps the plain sleep.
 */
@Mixin(value = MinecraftServer.class, priority = 500)
public abstract class ServerWakeMixin {

	@Unique private static int retronetwork$inner = -1;

	@WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V", remap = false))
	private void retronetwork$parkUntilPacket(long millis, Operation<Void> original) {
		if (retronetwork$inner < 0) retronetwork$inner = retronetwork$checkInner() ? 1 : 0;
		if (retronetwork$inner == 1 && Boolean.TRUE.equals(NetConfig.SERVER.wakeOnPacket) && Boolean.TRUE.equals(NetConfig.SERVER.handleBetweenTicks)) {
			ServerWake.await(millis);
		} else {
			original.call(millis);
		}
	}

	/** True when RetroTweaks' light-lending wrapper is on the stack between the run loop and this handler. */
	@Unique
	private static boolean retronetwork$checkInner() {
		StringBuilder path = new StringBuilder();
		for (StackTraceElement e : new Throwable().getStackTrace()) {
			String m = e.getMethodName();
			path.append(' ').append(m);
			if (m.contains("lightWhileSleeping")) {
				RetroNetwork.LOGGER.info("Wake On Packet: active, inside the light window");
				return true;
			}
			if (m.equals("run")) break;
		}
		RetroNetwork.LOGGER.warn("Wake On Packet: not inside the light window wrapper, keeping the plain sleep ({})", path);
		return false;
	}
}
