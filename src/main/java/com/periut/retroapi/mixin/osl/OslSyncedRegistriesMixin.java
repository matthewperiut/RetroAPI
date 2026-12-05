package com.periut.retroapi.mixin.osl;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.registries.api.registry.Registry;
import net.ornithemc.osl.registries.api.registry.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * OSL marks its block and item registries as synced during its own bootstrap, and {@code Block}'s and
 * {@code Item}'s static initialisers throw ("registry minecraft:item is not synced!") if they run
 * before that. RetroAPI and its mods have always touched {@code Block} from {@code init}, which is
 * earlier - so a registry is marked on first use instead, and OSL's later call becomes a no-op.
 */
@Pseudo
@Mixin(targets = "net.ornithemc.osl.registries.impl.registry.SyncedRegistriesImpl", remap = false)
public class OslSyncedRegistriesMixin {
	@Shadow public static Registry<?> SYNCED_REGISTRIES;

	@Shadow
	public static void register(ResourceKey<? extends Registry<?>> registry) {}

	@Inject(method = "register", at = @At("HEAD"), cancellable = true)
	private static void retroapi$alreadySynced(ResourceKey<? extends Registry<?>> registry, CallbackInfo ci) {
		if (SYNCED_REGISTRIES.get(registry.identifier()) != null) ci.cancel();
	}

	@Inject(method = {"registerMapper", "registerFixer"}, at = @At("HEAD"))
	private static void retroapi$syncOnFirstUse(ResourceKey<? extends Registry<?>> registry, NamespacedIdentifier identifier,
		@org.spongepowered.asm.mixin.injection.Coerce Object mapperOrFixer, CallbackInfo ci) {
		register(registry);
	}
}
