package com.periut.retroapi.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retroapi.gamemode.RetroFlight;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Footsteps as Minecraft 1.0.0 plays them. Beta's {@code Entity.move} step block differs from 1.0's
 * in two places, and RetroAPI adds one rule of its own:
 *
 * <ol>
 * <li><b>The step counter.</b> Beta raises {@code nextStepSoundDistance} by one per step. Distance
 * walked keeps growing while nothing is underfoot (jumping, falling, flying, a ledge), so on landing
 * the counter is many steps behind and beta plays one step per tick until it catches up: the burst of
 * footsteps after a long fall or flight. 1.0 re-seats it from the distance
 * ({@code blocksWalkedOn = (int)walkDistance + 1}), so landing owes exactly one step.</li>
 * <li><b>The fence rule.</b> Beta takes the sound from a fence one block down even when there is a
 * block underfoot, so a floor laid on fences sounds like wood. 1.0 only looks down to the fence when
 * the block underfoot is air (standing on the fence's 1.5-high top).</li>
 * <li><b>No steps while RetroAPI flies the player.</b> 1.0 gets this for free (a flying player has
 * air underfoot and lands out of flight); creative flight here can skim a floor, so the step is
 * suppressed outright for the move that a flying player makes.</li>
 * <li><b>Plants are not floors.</b> Vanilla samples the block 0.2 under the feet even in mid-air, so
 * jumping (above all sprint-jumping, which covers several step lengths per jump) through tall grass,
 * flowers, saplings, crops, cane or any modded plant plays that plant's footstep while airborne. A
 * block with no collision box at that spot cannot be stood on, so it counts as air: no step until the
 * feet are back on something solid, whose sound then plays. Liquids are left to vanilla (silent
 * anyway), and the snow-layer-on-top rule is untouched, since it reads the block above a solid floor.</li>
 * </ol>
 *
 * Everything else is the same in both versions and left to vanilla: sneaking on the ground and riding
 * are silent, the sound comes from the block 0.2 below the feet, a snow layer on top of it wins, a
 * liquid is silent, volume is {@code group volume * 0.15} at the group's pitch, and
 * {@code onSteppedOn} fires with each step. Ladders make no steps in either (climbing covers no
 * horizontal distance). Remote players never run {@code move} on a client in either version, so
 * multiplayer is unchanged.
 *
 * <p>All three hooks live inside {@code Entity.move}, so an entity that overrides {@code move} without
 * calling super (paintings) is untouched, exactly as it never steps in vanilla.
 */
@Mixin(Entity.class)
public abstract class ReleaseStepSoundMixin {
	@Shadow public float horizontalSpeed;
	@Shadow private int nextStepSoundDistance;

	/** The block underfoot for the step being worked out this move; -1 while flying. */
	@Unique private int retroapi$stepBlock;

	/** The first {@code getBlockId} in {@code move} is the block 0.2 under the feet ({@code s}). */
	@ModifyExpressionValue(method = "move", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;getBlockId(III)I", ordinal = 0))
	private int retroapi$blockUnderfoot(int id) {
		if ((Object) this instanceof PlayerEntity player && RetroFlight.isFlying(player)) {
			retroapi$stepBlock = -1;
			return 0;
		}
		if (id > 0 && retroapi$notAFloor(id)) {
			id = 0;
		}
		retroapi$stepBlock = id;
		return id;
	}

	@Unique
	private boolean retroapi$notAFloor(int id) {
		Entity self = (Entity) (Object) this;
		Block block = Block.BLOCKS[id];
		if (block == null || block.material.isFluid()) {
			return false;
		}
		World world = self.world;
		// Same position vanilla just read (move has not changed x/y/z since).
		int x = MathHelper.floor(self.x);
		int y = MathHelper.floor(self.y - 0.2F - self.standingEyeHeight);
		int z = MathHelper.floor(self.z);
		return block.getCollisionShape(world, x, y, z) == null;
	}

	/**
	 * The second is the fence test one block down. Answering "not a fence" when something is already
	 * underfoot (or the player is flying) is 1.0's {@code s == 0 &&} in front of that test.
	 */
	@ModifyExpressionValue(method = "move", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;getBlockId(III)I", ordinal = 1))
	private int retroapi$fenceBelowOnlyOverAir(int id) {
		return retroapi$stepBlock == 0 ? id : 0;
	}

	/** Right after beta's {@code nextStepSoundDistance++}: re-seat it from the distance, as 1.0 does. */
	@Inject(method = "move", at = @At(value = "FIELD",
		target = "Lnet/minecraft/entity/Entity;nextStepSoundDistance:I",
		opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
	private void retroapi$reseatStepCounter(double dx, double dy, double dz, CallbackInfo ci) {
		nextStepSoundDistance = (int) horizontalSpeed + 1;
	}
}
