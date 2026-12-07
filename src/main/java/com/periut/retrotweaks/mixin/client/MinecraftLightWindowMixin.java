package com.periut.retrotweaks.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.options.ModOptions;
import com.periut.retrotweaks.feature.threading.ChunkLoadAhead;
import com.periut.retrotweaks.feature.threading.LightQueue;
import com.periut.retrotweaks.feature.threading.LightThread;

import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameOptions;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Frame pacing for singleplayer, where the client simulates the world inside its own frame loop.
 *
 * <p><b>Threaded Lighting.</b> The world is lent to {@link LightThread} for the buffer swap, which is
 * where a frame waits for vsync or a frame limiter and the main thread touches nothing in the world.
 *
 * <p><b>Offset World Tick.</b> At 60 fps one frame in three carries a whole tick and the other two carry
 * none. The half of the tick nothing on screen is interpolated from ({@code World.tick}: chunk and random
 * ticks, scheduled updates, spawning, weather, chunk loading, saving) is held back until that frame has
 * been shown, so its cost lands in the next one. Entities, block entities and particles are interpolated
 * between ticks and so stay together, in the frame the tick falls on. The order the game sees is
 * unchanged, world then entities then world: only where a frame is drawn between them moves.
 *
 * <p><b>Max Ticks Per Frame.</b> After a long frame vanilla runs up to ten ticks in the next one, which
 * turns one stutter into two. Capping that lets the game run slow for a moment instead.
 *
 * <p>The last two leave a multiplayer world alone: the server owns its time, and the client's
 * {@code World.tick} there is its packet pump.
 */
@Mixin(Minecraft.class)
public class MinecraftLightWindowMixin {

	@Shadow public World world;
	@Shadow public GameOptions options;

	/** The world whose {@code tick} is owed. Cleared before it runs; dropped if the world changed. */
	@Unique private World retrotweaks$owedTick;

	@WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;update()V", remap = false))
	private void retrotweaks$lightWhileSwapping(Operation<Void> original) {
		boolean lent = Config.SYSTEM.threadedLighting && this.world != null && LightThread.lend((LightQueue) this.world);
		try {
			original.call();
		} finally {
			if (lent) {
				LightThread.reclaim();
			}
		}
		this.retrotweaks$payOwedTick();
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;tick()V"))
	private void retrotweaks$offsetWorldTick(World world, Operation<Void> original) {
		if (Config.SYSTEM.offsetWorldTick && !world.isRemote) {
			this.retrotweaks$owedTick = world;
		} else {
			original.call(world);
		}
	}

	/** A second tick in the same frame, or anything else that reaches here first, finds the world caught up. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$catchUpBeforeTick(CallbackInfo ci) {
		this.retrotweaks$payOwedTick();
		ChunkLoadAhead.viewChunks = ModOptions.enabled(ModOptions.renderDistanceOption)
			? ModOptions.renderDistanceChunks() : (256 >> this.options.viewDistance) / 16;
	}

	@Unique
	private void retrotweaks$payOwedTick() {
		World owed = this.retrotweaks$owedTick;
		if (owed != null) {
			this.retrotweaks$owedTick = null;
			if (owed == this.world) {
				owed.tick();
			}
		}
	}

	@ModifyExpressionValue(method = "run", at = @At(value = "FIELD", target = "Lnet/minecraft/client/util/Timer;ticksThisFrame:I"))
	private int retrotweaks$capCatchUp(int ticks) {
		return this.world != null && !this.world.isRemote ? Math.min(ticks, Config.SYSTEM.maxTicksPerFrame) : ticks;
	}
}
