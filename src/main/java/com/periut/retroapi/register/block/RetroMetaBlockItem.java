package com.periut.retroapi.register.block;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;

/**
 * A BlockItem whose damage value carries the block metadata, with per-meta translation keys.
 * Mirrors vanilla {@code WoolBlockItem} (and StationAPI's {@code MetaNamedBlockItemProvider} item):
 * placing keeps the stack's damage as block meta, and the display name resolves
 * {@code <blockTranslationKey><meta>.name} (e.g. {@code tile.aether.holystone0.name}).
 *
 * <p>Register via {@link RetroBlockAccess#register(net.ornithemc.osl.core.api.util.NamespacedIdentifier, java.util.function.IntFunction)}:
 * <pre>
 * RetroBlockAccess.of(new Holystone()).register(id("holystone"), RetroMetaBlockItem::new);
 * </pre>
 */
public class RetroMetaBlockItem extends BlockItem {

	public RetroMetaBlockItem(int id) {
		super(id);
		this.setHasSubtypes(true);
		this.setMaxDamage(0);
	}

	@Override
	public int getPlacementMetadata(int damage) {
		// Only the low nibble fits in vanilla metadata. For a block with more than 16 states the rest of
		// the index is written back by BlockItemStateMixin right after placement, from this same damage
		// value - so wide states survive the break/place round trip instead of being truncated here.
		return damage & 15;
	}

	@Override
	public String getTranslationKey(ItemStack stack) {
		// Same as super.getTranslationKey() (BlockItem returns its block's key), but called on Block: the babric
		// conversion leaves `super.getTranslationKey()` (owner BlockItem) unmapped -> NoSuchMethodError under Babric.
		return Block.BLOCKS[this.blockId].getTranslationKey() + stack.getDamage();
	}
}
