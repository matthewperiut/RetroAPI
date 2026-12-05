package com.periut.retroapi.mixin.osl;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RetroAPI owns block and item numeric ids (per-world id map, sidecar storage, its own login sync).
 * OSL's remap for those two registries rebuilds {@code Block.BLOCKS} / {@code Item.ITEMS} from its own
 * registry on every world load, which drops everything registered through RetroAPI - so it is switched
 * off for them. OSL's other synced registries are untouched.
 */
@Pseudo
@Mixin(targets = "net.ornithemc.osl.registries.impl.registry.SyncedRegistry", remap = false)
public abstract class OslSyncedRegistryMixin {
	@Shadow public abstract NamespacedIdentifier identifier();

	@Inject(method = "runMappersAndFixers", at = @At("HEAD"), cancellable = true)
	private void retroapi$ownsBlockAndItemIds(boolean apply, CallbackInfo ci) {
		String registry = identifier().identifier();
		if (registry.equals("block") || registry.equals("item")) ci.cancel();
	}
}
