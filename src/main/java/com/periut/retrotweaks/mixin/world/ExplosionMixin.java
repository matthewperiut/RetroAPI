package com.periut.retrotweaks.mixin.world;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.util.PendingExplosionSource;

import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Controls what explosions destroy and how much they drop. From MiscTweaks.
 *
 * <p>The cause is tracked per explosion, never in shared counters (two explosions in one tick would
 * swap causes). {@code Explosion.source} identifies creepers, but TNT and ghast fireballs call
 * {@code World.createExplosion(null, ...)}; {@code retrotweaks$cause} fills that gap via
 * {@link PendingExplosionSource}.
 */
@Mixin(Explosion.class)
public class ExplosionMixin {

	@Shadow private World world;
	@Shadow public double x;
	@Shadow public double y;
	@Shadow public double z;
	@Shadow public Entity source;

	/** {@link #source}, falling back to {@link PendingExplosionSource} when vanilla left it null. */
	@Unique private Entity retrotweaks$cause;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void retrotweaks$captureCause(CallbackInfo ci) {
		this.retrotweaks$cause = this.source != null ? this.source : PendingExplosionSource.takeAndClear();
	}

	@Inject(method = "playExplosionSound", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$maybeSpareBlocks(boolean addParticles, CallbackInfo ci) {
		if (!retrotweaks$shouldSpareBlocks()) return;

		// Replays vanilla's sound and particles; only the block destruction loop is skipped.
		if (Config.SOUNDS.explosionSoundWithoutBlocks) {
			this.world.playSound(this.x, this.y, this.z, "random.explode", 4.0F,
				(1.0F + (this.world.random.nextFloat() - this.world.random.nextFloat()) * 0.2F) * 0.7F);
		}
		if (addParticles) {
			this.world.addParticle("explode", this.x, this.y, this.z, 0, 1, 0);
			this.world.addParticle("smoke", this.x, this.y, this.z, 0, 1, 0);
		}
		ci.cancel();
	}

	private boolean retrotweaks$shouldSpareBlocks() {
		Config.Explosions explosions = Config.WORLD.explosions;
		if (explosions.disableAllBlockBreaking) return true;
		if (this.retrotweaks$cause instanceof CreeperEntity) return explosions.disableCreeperBlockBreaking;
		if (this.retrotweaks$cause instanceof FireballEntity) return explosions.disableGhastBlockBreaking;
		if (this.retrotweaks$cause instanceof TntEntity) return explosions.disableTntBlockBreaking;
		return false;
	}

	/**
	 * The chance each destroyed block drops itself. Vanilla hard-codes 30%.
	 *
	 * <p>{@code ordinal = 1} matters: the earlier 0.3F in the method scales debris particle velocity.
	 */
	@ModifyConstant(method = "playExplosionSound", constant = @Constant(floatValue = 0.3F, ordinal = 1), require = 0)
	private float retrotweaks$blockDropChance(float vanilla) {
		float chance = Config.WORLD.explosions.blockDropChance;
		// dropStacks compares against a random float, so a negative luck value drops nothing at all.
		return chance > 0.0F ? chance : -1.0F;
	}
}
