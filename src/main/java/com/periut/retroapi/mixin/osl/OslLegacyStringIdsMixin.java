package com.periut.retroapi.mixin.osl;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * OSL turns vanilla's string ids for block entities and entities into identifiers, expecting
 * {@code Namespace.PascalCase}. RetroAPI has always saved them as {@code namespace:path}, which OSL
 * rejects for the colon - and worlds already contain those strings - so they are read as what they are.
 */
@Pseudo
@Mixin(targets = "net.ornithemc.osl.registries.api.registry.LegacyStringIds", remap = false)
public class OslLegacyStringIdsMixin {
	@Inject(method = "toIdentifier", at = @At("HEAD"), cancellable = true)
	private static void retroapi$alreadyAnIdentifier(String id, CallbackInfoReturnable<NamespacedIdentifier> cir) {
		int colon = id.indexOf(':');
		if (colon > 0) cir.setReturnValue(NamespacedIdentifiers.from(id.substring(0, colon), id.substring(colon + 1)));
	}
}
