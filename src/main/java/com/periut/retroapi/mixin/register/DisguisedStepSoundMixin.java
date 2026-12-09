package com.periut.retroapi.mixin.register;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.register.block.RetroDisguises;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Makes a disguised block sound like what it is wearing when you walk on it. See
 * {@link com.periut.retroapi.register.block.RetroBlockDisguise}.
 *
 * <p>Beta has no hook that is given both the step sound and the place it came from, so the step sound call
 * is wrapped and the position recomputed from the entity with vanilla's own arithmetic (including the fence
 * rule). Recomputing avoids capturing vanilla's unnamed locals, whose slots are a compiler detail.
 *
 * <p>{@code Entity.move} calls {@code World.playSound} three times: the snow-layer step (ordinal 0), the
 * ordinary step (ordinal 1) and the fire-extinguish fizz (ordinal 2). Only the ordinary step is wrapped:
 * a snow layer on top still sounds like snow, and the fizz stays a fizz.
 */
@Mixin(Entity.class)
public class DisguisedStepSoundMixin {

	@WrapOperation(method = "move",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;playSound(Lnet/minecraft/entity/Entity;Ljava/lang/String;FF)V",
			ordinal = 1),
		require = 1)
	private void retroapi$disguisedStepSound(World world, Entity entity, String sound, float volume, float pitch,
			Operation<Void> original) {
		BlockSoundGroup worn = retroapi$disguisedGroupUnderfoot(world, entity);
		if (worn == null) {
			original.call(world, entity, sound, volume, pitch);
			return;
		}
		// Vanilla scales a step sound to 0.15 of the group's volume; keep that relationship rather than
		// carrying the old group's number over to a group that may be louder or quieter.
		original.call(world, entity, worn.getSound(), worn.getVolume() * 0.15F, worn.getPitch());
	}

	@Unique
	private BlockSoundGroup retroapi$disguisedGroupUnderfoot(World world, Entity entity) {
		if (world == null || entity == null) {
			return null;
		}
		int x = MathHelper.floor(entity.x);
		int y = MathHelper.floor(entity.y - 0.2F - entity.standingEyeHeight);
		int z = MathHelper.floor(entity.z);
		// The fence rule as 1.0 has it (see ReleaseStepSoundMixin): only with nothing to stand on underfoot,
		// standing on a fence's raised top, does the sound come from the fence below. ReleaseStepSoundMixin
		// counts a block without collision (a plant) as nothing, so the same is done here.
		if (retroapi$nothingUnderfoot(world, x, y, z) && world.getBlockId(x, y - 1, z) == Block.FENCE.id) {
			y--;
		}
		Block worn = RetroDisguises.at(world, x, y, z);
		return worn == null ? null : worn.soundGroup;
	}

	@Unique
	private static boolean retroapi$nothingUnderfoot(World world, int x, int y, int z) {
		int id = world.getBlockId(x, y, z);
		if (id == 0) {
			return true;
		}
		Block block = Block.BLOCKS[id];
		return block != null && !block.material.isFluid() && block.getCollisionShape(world, x, y, z) == null;
	}
}
