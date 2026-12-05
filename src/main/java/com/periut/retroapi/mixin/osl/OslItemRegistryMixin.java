package com.periut.retroapi.mixin.osl;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.compat.OslRegistration;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.registries.api.registry.Registry;
import net.ornithemc.osl.registries.api.registry.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** See {@link OslRegistration}. */
@Pseudo
@Mixin(targets = "net.ornithemc.osl.items.impl.ItemRegistryImpl", remap = false)
public class OslItemRegistryMixin {
	/** OSL fires its register events from {@code Block.<clinit>}; RetroAPI fires them later instead. */
	@WrapWithCondition(method = {"registerItems", "registerBlockItems"}, at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V"))
	private static boolean retroapi$firedByRetroApi(Runnable event) {
		return false;
	}

	@WrapOperation(method = "register*", at = @At(value = "INVOKE",
		target = "Lnet/ornithemc/osl/registries/api/registry/Registry;register(Lnet/ornithemc/osl/registries/api/registry/Registry;ILnet/ornithemc/osl/core/api/util/NamespacedIdentifier;Ljava/lang/Object;)Ljava/lang/Object;"))
	private static Object retroapi$register(Registry<?> registry, int id, NamespacedIdentifier identifier, Object value,
		Operation<Object> original) {
		OslRegistration.item(identifier, value);
		return original.call(registry, id, identifier, value);
	}

	@WrapOperation(method = "register*", at = @At(value = "INVOKE",
		target = "Lnet/ornithemc/osl/registries/api/registry/Registry;register(Lnet/ornithemc/osl/registries/api/registry/Registry;ILnet/ornithemc/osl/registries/api/registry/ResourceKey;Ljava/lang/Object;)Ljava/lang/Object;"))
	private static Object retroapi$registerKey(Registry<?> registry, int id, ResourceKey<?> key, Object value,
		Operation<Object> original) {
		OslRegistration.item(key.identifier(), value);
		return original.call(registry, id, key, value);
	}
}
