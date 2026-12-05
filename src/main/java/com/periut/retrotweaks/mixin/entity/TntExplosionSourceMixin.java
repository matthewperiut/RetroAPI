package com.periut.retrotweaks.mixin.entity;

import com.periut.retrotweaks.util.PendingExplosionSource;

import net.minecraft.entity.TntEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Marks a TNT entity as the source of the explosion it is about to make: {@code explode()}
 * immediately calls {@code World.createExplosion(null, ...)}, so this is the only place that still
 * knows the blast was TNT. {@code ExplosionMixin}'s "Disable TNT Block Breaking" reads the marker;
 * see {@link PendingExplosionSource}.
 *
 * <p>Must stay separate from {@link TntEntityMixin}, which is skipped wholesale when UniTweaks is
 * installed; TNT protection needs this marker regardless. A plain {@code @Inject} at HEAD does not
 * collide with UniTweaks' TNT mixin, so this class is deliberately NOT in
 * {@code UNITWEAKS_SUPERSEDED_MIXINS}.
 */
@Mixin(TntEntity.class)
public abstract class TntExplosionSourceMixin {

	@Inject(method = "explode", at = @At("HEAD"))
	private void retrotweaks$markExplosionSource(CallbackInfo ci) {
		PendingExplosionSource.set((TntEntity) (Object) this);
	}
}
