package com.periut.retroapi.mixin.gamerule;

import com.periut.retroapi.gamerule.RetroGameRules;
import com.periut.retroapi.world.RandomTicks;
import net.minecraft.block.Block;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Constant;

import java.util.Random;
import java.util.Set;

/**
 * {@code randomTickSpeed}: how eagerly crops grow, grass spreads and leaves decay.
 *
 * <p>Beta random-ticks 80 blocks per chunk per tick; modern ticks 3 per section and calls that 3.
 * The rule therefore means the same thing in both games - "3 is normal, 6 is twice as fast, 0 is
 * off" - and is scaled onto beta's own number rather than replacing it, so a world that never
 * touches the rule behaves exactly as beta always did.
 *
 * <p>This is also where {@link RandomTicks#skipEmptySections} takes over vanilla's pick loop: both need
 * the loop's one constant, and only one injector can own it.
 */
@Mixin(World.class)
public abstract class RandomTickSpeedMixin implements RandomTicks.PerChunk {

	/** Beta's own count, which is what a {@code randomTickSpeed} of 3 has to keep meaning. */
	private static final int VANILLA_TICKS_PER_CHUNK = 80;
	private static final int VANILLA_SPEED = 3;

	@Shadow private Set<ChunkPos> activeChunks;
	@Shadow protected int lcgBlockSeed;
	@Shadow public Random random;

	@Shadow public abstract Chunk getChunk(int chunkX, int chunkZ);

	/** Read once per pass: the constant below is asked for once per chunk, and the rule is parsed from text. */
	@Unique private int retroapi$speed = VANILLA_SPEED;
	/** Also read once per pass, so vanilla's loop and ours never both run, or neither. */
	@Unique private boolean retroapi$sectionPicks;

	@Override
	public int retroapi$randomTicksPerChunk() {
		int speed = this.retroapi$speed;
		return speed == VANILLA_SPEED ? VANILLA_TICKS_PER_CHUNK : Math.max(0, VANILLA_TICKS_PER_CHUNK * speed / VANILLA_SPEED);
	}

	@Inject(method = "manageChunkUpdatesAndEvents", at = @At("HEAD"))
	private void retroapi$readRandomTickSpeed(CallbackInfo ci) {
		this.retroapi$speed = RetroGameRules.getInt(RetroGameRules.RANDOM_TICK_SPEED);
		this.retroapi$sectionPicks = RandomTicks.skipEmptySections.getAsBoolean();
	}

	@ModifyConstant(method = "manageChunkUpdatesAndEvents", constant = @Constant(intValue = VANILLA_TICKS_PER_CHUNK))
	private int retroapi$randomTickSpeed(int original) {
		if (this.retroapi$sectionPicks) {
			return 0; // picked in retroapi$sectionPicks instead
		}
		int speed = this.retroapi$speed;
		if (speed == VANILLA_SPEED) {
			return original;
		}
		return Math.max(0, original * speed / VANILLA_SPEED);
	}

	/**
	 * Vanilla's pick loop with the section skip: the same count per chunk, the same generator
	 * ({@code lcgBlockSeed}, advanced once per pick whether or not the pick is read), the same tick for a
	 * pick that lands on a random-ticking block. The picks run after the chunk loop's weather and sound
	 * work instead of interleaved with it, which changes nothing but the order.
	 */
	@Inject(method = "manageChunkUpdatesAndEvents", at = @At("TAIL"))
	private void retroapi$sectionPicks(CallbackInfo ci) {
		if (!this.retroapi$sectionPicks) {
			return;
		}
		int picks = this.retroapi$randomTicksPerChunk();
		World self = (World) (Object) this;
		boolean[] randomTick = Block.BLOCKS_RANDOM_TICK;
		Block[] blocks = Block.BLOCKS;
		for (ChunkPos pos : this.activeChunks) {
			Chunk chunk = this.getChunk(pos.x, pos.z);
			short[] sections = ((RandomTicks.Sections) chunk).retroapi$tickSections();
			int x0 = pos.x * 16, z0 = pos.z * 16;
			for (int s = 0; s < picks; s++) {
				this.lcgBlockSeed = this.lcgBlockSeed * 3 + 1013904223;
				int r = this.lcgBlockSeed >> 2;
				int y = r >> 16 & 127;
				if (sections[y >> 4] == 0) continue;
				int x = r & 15, z = r >> 8 & 15;
				int id = chunk.blocks[x << 11 | z << 7 | y] & 255;
				if (randomTick[id]) {
					blocks[id].onTick(self, x + x0, y, z + z0, this.random);
				}
			}
		}
	}
}
