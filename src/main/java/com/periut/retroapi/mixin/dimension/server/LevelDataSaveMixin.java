package com.periut.retroapi.mixin.dimension.server;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every world writes the one level.dat, and the last one's clock and weather are what the next start loads. Vanilla's
 * last is the nether, which knows nothing of a slept night or a /time set, so the overworld writes it once more.
 *
 * <p>Apart from {@link MinecraftServerMixin} because that one is off under StationAPI; the priority puts this after
 * the modded worlds it saves.
 */
@Mixin(value = MinecraftServer.class, priority = 1100)
public class LevelDataSaveMixin {
	@Shadow public ServerWorld[] worlds;

	@Inject(method = "saveWorlds", at = @At("TAIL"))
	private void retroapi$saveOverworldLast(CallbackInfo ci) {
		ServerWorld overworld = this.worlds[0];
		if (!overworld.savingDisabled) {
			overworld.getWorldStorage().save(overworld.getProperties(), overworld.players);
		}
	}
}
