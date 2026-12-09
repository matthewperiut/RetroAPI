package com.periut.retrotweaks.mixin.world;

import com.periut.retroapi.gamerule.RetroGameRules;
import com.periut.retrotweaks.config.Config;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Enable Sprinting/Swimming in New Worlds": seeds a brand-new world's {@code sprinting} and
 * {@code swimming} game rules (RetroAPI keeps those per world, in the world's RetroData) from the
 * config. Only a world with no level.dat yet counts ({@code newWorld}); an existing one keeps its saved
 * rules.
 */
@Mixin(World.class)
public class NewWorldMovementRulesMixin {

	@Inject(method = "<init>(Lnet/minecraft/world/storage/WorldStorage;Ljava/lang/String;JLnet/minecraft/world/dimension/Dimension;)V",
		at = @At("TAIL"))
	private void retrotweaks$seedMovementRules(CallbackInfo ci) {
		if (!((World) (Object) this).newWorld) return;
		if (Config.GAMEPLAY.sprintingInNewWorlds) retrotweaks$enable(RetroGameRules.SPRINTING.getKey());
		if (Config.GAMEPLAY.swimmingInNewWorlds) retrotweaks$enable(RetroGameRules.SWIMMING.getKey());
	}

	@Unique
	private static void retrotweaks$enable(String key) {
		RetroGameRules.set(key, "true");
	}
}
