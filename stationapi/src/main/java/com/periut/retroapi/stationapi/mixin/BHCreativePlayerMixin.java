package com.periut.retroapi.stationapi.mixin;

import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import paulevs.bhcreative.interfaces.CreativePlayer;

/**
 * BHCreative's {@link CreativePlayer} on every player, answered from RetroAPI's game modes, so a mod
 * written for BHCreative that asks a player whether it is in creative or flying gets RetroAPI's answer.
 * The method names are the interface's, so they cannot carry the usual prefix.
 */
@Mixin(PlayerEntity.class)
public abstract class BHCreativePlayerMixin implements CreativePlayer {
	@Override
	public boolean creative_isCreative() {
		return RetroGameModes.get((PlayerEntity) (Object) this) == RetroGameMode.CREATIVE;
	}

	@Override
	public void creative_setCreative(boolean creative) {
		RetroGameModes.set(((PlayerEntity) (Object) this).name, creative ? RetroGameMode.CREATIVE : RetroGameMode.SURVIVAL);
	}

	@Override
	public boolean creative_isFlying() {
		return RetroGameModes.isFlying(((PlayerEntity) (Object) this).name);
	}

	@Override
	public void creative_setFlying(boolean flying) {
		RetroGameModes.setFlying(((PlayerEntity) (Object) this).name, flying);
	}
}
