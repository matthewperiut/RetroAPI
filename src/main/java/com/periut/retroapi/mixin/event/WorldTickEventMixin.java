package com.periut.retroapi.mixin.event;

import com.periut.retroapi.event.EventFactory;
import com.periut.retroapi.event.ServerTick;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires {@link ServerTick} after each authoritative world tick. {@code World.tick()} is called once
 * per tick per dimension by {@code MinecraftServer.tick()} on a dedicated server ({@code ServerWorld}
 * does not override it) and by {@code Minecraft.tick()} for the singleplayer world. A multiplayer
 * client's {@code ClientWorld} overrides tick() and is remote; the guard excludes it either way.
 */
@Mixin(World.class)
public class WorldTickEventMixin {
	@Inject(method = "tick()V", at = @At("TAIL"))
	private void retroapi$fireServerTick(CallbackInfo ci) {
		World world = (World) (Object) this;
		if (!world.isRemote) {
			EventFactory.freeze();
			ServerTick.EVENT.invoker().onWorldTick(world);
		}
	}
}
