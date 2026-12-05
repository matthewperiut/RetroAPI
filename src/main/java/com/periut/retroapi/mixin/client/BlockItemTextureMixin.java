package com.periut.retroapi.mixin.client;

import com.periut.retroapi.register.block.RetroTextures;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Live GUI/sprite texture lookup for extended-range block items.
 * <p>
 * Vanilla {@code BlockItem} snapshots {@code block.getTexture(2)} once in its constructor, but
 * RetroAPI mods typically assign block textures AFTER {@code register()} constructs the BlockItem,
 * so flat-rendered blocks (torch/cross render types) would draw terrain atlas entry 0 as items.
 * Querying the block live also follows StationAPI atlas re-resolution and ID remaps. Vanilla blocks
 * (id &lt; 256) keep the snapshot behavior.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemTextureMixin extends Item {

	@Shadow private int blockId;

	private BlockItemTextureMixin(int i) {
		super(i);
	}

	@Override
	public int getTextureId(int damage) {
		// An item given its own sprite (RetroTextures.setItemSprite) keeps it; otherwise setTextureId
		// on a modded block item would be silently ignored.
		if (RetroTextures.hasOwnItemSprite(this.id)) {
			return super.getTextureId(damage);
		}
		if (blockId >= 256 && blockId < Block.BLOCKS.length) {
			Block block = Block.BLOCKS[blockId];
			if (block != null) {
				return block.getTexture(2, damage);
			}
		}
		return super.getTextureId(damage);
	}
}
