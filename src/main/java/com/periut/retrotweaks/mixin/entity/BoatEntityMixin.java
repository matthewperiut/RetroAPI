package com.periut.retrotweaks.mixin.entity;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.config.Enums;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.item.Item;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.World;

/**
 * Boat behaviour: what a broken boat drops, what happens when one hits a wall, boat elevators, and
 * the dismount fix. From AnnoyanceFix, BetaTweaks and UniTweaks.
 *
 * <p>"Boats drop themselves" swaps vanilla's three planks and two sticks for the boat item. The
 * collision option is Vanilla (break into planks), Drop Boat (break, but drop the boat) or
 * Invincible (do not break at all).
 *
 * <p>Skipped entirely by {@code RetroTweaksMixinPlugin} when UniTweaks is installed, whose own
 * mixins patch the same spots; that is why the {@code @ModifyConstant}s need no {@code require = 0}.
 */
@Mixin(BoatEntity.class)
public abstract class BoatEntityMixin extends Entity {

	protected BoatEntityMixin(World world) {
		super(world);
	}

	// ------------------------------------------------------------ broken by a player

	@ModifyConstant(method = "damage", constant = @Constant(intValue = 3))
	private int retrotweaks$noPlanksFromDamage(int vanilla) {
		return Config.MOBS.boatDropFixes ? 0 : vanilla;
	}

	@ModifyConstant(method = "damage", constant = @Constant(intValue = 2))
	private int retrotweaks$noSticksFromDamage(int vanilla) {
		return Config.MOBS.boatDropFixes ? 0 : vanilla;
	}

	@Inject(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/vehicle/BoatEntity;markDead()V"))
	private void retrotweaks$dropBoatOnDamage(Entity attacker, int damage, CallbackInfoReturnable<Boolean> cir) {
		if (Config.MOBS.boatDropFixes) dropItem(Item.BOAT.id, 1, 0);
	}

	// ------------------------------------------------------------ broken by a wall

	@ModifyConstant(method = "tick", constant = @Constant(intValue = 3))
	private int retrotweaks$noPlanksFromCrash(int vanilla) {
		return retrotweaks$crashDropsBoat() ? 0 : vanilla;
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/entity/vehicle/BoatEntity;dropItem(IIF)Lnet/minecraft/entity/ItemEntity;", ordinal = 1))
	private ItemEntity retrotweaks$noSticksFromCrash(BoatEntity boat, int id, int count, float spread, Operation<ItemEntity> original) {
		return retrotweaks$crashDropsBoat() ? null : original.call(boat, id, count, spread);
	}

	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/vehicle/BoatEntity;markDead()V"))
	private void retrotweaks$dropBoatOnCrash(CallbackInfo ci) {
		if (retrotweaks$crashDropsBoat()) dropItem(Item.BOAT.id, 1, 0);
	}

	@WrapOperation(method = "tick", at = @At(value = "FIELD",
		target = "Lnet/minecraft/entity/vehicle/BoatEntity;horizontalCollision:Z", opcode = Opcodes.GETFIELD))
	private boolean retrotweaks$invincibleBoat(BoatEntity boat, Operation<Boolean> original) {
		if (Config.MOBS.boatCollisionBehavior == Enums.BoatCollision.INVINCIBLE) return false;
		return original.call(boat);
	}

	private static boolean retrotweaks$crashDropsBoat() {
		return Config.MOBS.boatCollisionBehavior != Enums.BoatCollision.VANILLA;
	}

	// ------------------------------------------------------------ misc

	@Inject(method = "interact", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/entity/player/PlayerEntity;setVehicle(Lnet/minecraft/entity/Entity;)V", shift = At.Shift.AFTER))
	private void retrotweaks$dismountFix(PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
		if (!Config.BUGFIXES.boatDismountFix) return;
		// Null vehicle = the interact was a dismount; the nudge keeps rounding from dropping the
		// player back through the hull.
		if (player.vehicle == null) player.setPosition(player.x, player.y + 0.01, player.z);
	}

	@ModifyConstant(method = "tick", constant = @Constant(doubleValue = 1.0, ordinal = 1))
	private double retrotweaks$elevatorBoats(double vanilla) {
		return Config.GAMEPLAY.oldFeatures.elevatorBoats ? Double.MAX_VALUE : vanilla;
	}
}
