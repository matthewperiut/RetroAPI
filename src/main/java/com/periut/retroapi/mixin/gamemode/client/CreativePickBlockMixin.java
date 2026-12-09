package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.compat.StationBridges;
import com.periut.retroapi.gamemode.GameModeNetworking;
import com.periut.retroapi.gamemode.PickedEntityItems;
import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import com.periut.retroapi.register.item.ObtainableItems;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Middle click as a block picker, which is what modern made it.
 *
 * <p>Beta's {@code handlePickBlock} can only SELECT a block already in the hotbar. This is modern's
 * {@code Inventory.setPickedItem}: in the hotbar, select it; elsewhere in the inventory, swap it into
 * the held slot; nowhere, make one - into the first empty hotbar slot, or the held one.
 *
 * <p>Survival keeps vanilla's behaviour; picking a block you do not have is creative-only, as in modern.
 */
@Mixin(Minecraft.class)
public class CreativePickBlockMixin {

	@org.spongepowered.asm.mixin.Unique
	private static final boolean STATIONAPI = FabricLoader.getInstance().isModLoaded("stationapi");

	@Shadow public ClientPlayerEntity player;
	@Shadow public World world;
	@Shadow public HitResult crosshairTarget;

	@Inject(method = "handlePickBlock", at = @At("HEAD"), cancellable = true)
	private void retroapi$creativePick(CallbackInfo ci) {
		if (player == null || world == null || RetroGameModes.get(player) != RetroGameMode.CREATIVE) {
			return;
		}

		// A multipart part (NyaLib microblocks) under the crosshair: that part's own item, not the block.
		if (STATIONAPI) {
			final ItemStack part = StationBridges.get().pickMultipartStack();
			if (part != null && part.getItem() != null) {
				retroapi$pick(player.inventory, part);
				ci.cancel();
				return;
			}
		}

		if (crosshairTarget == null) {
			return;
		}

		// An entity target carries no block position (0,0,0: bedrock). Modern picks the entity's item.
		if (crosshairTarget.type == HitResultType.ENTITY) {
			final ItemStack picked = PickedEntityItems.of(crosshairTarget.entity);
			if (picked != null) {
				retroapi$pick(player.inventory, picked);
			}
			ci.cancel();
			return;
		}

		// A StationAPI mod's block keeps its item at another id than the block's; StationAPI knows it.
		if (STATIONAPI) {
			final ItemStack picked = StationBridges.get().pickBlockStack(world,
				crosshairTarget.blockX, crosshairTarget.blockY, crosshairTarget.blockZ);
			if (picked != null && picked.getItem() != null) {
				retroapi$pick(player.inventory, picked);
				ci.cancel();
				return;
			}
		}

		final int targeted = world.getBlockId(crosshairTarget.blockX, crosshairTarget.blockY, crosshairTarget.blockZ);

		// A block that knows its own picked item (a pipe holds its pipe item in its block entity).
		if (targeted > 0 && targeted < net.minecraft.block.Block.BLOCKS.length
				&& net.minecraft.block.Block.BLOCKS[targeted] instanceof com.periut.retroapi.gamemode.PickableBlock pickable) {
			final ItemStack picked = pickable.getPickedStack(world,
				crosshairTarget.blockX, crosshairTarget.blockY, crosshairTarget.blockZ);
			if (picked != null && picked.getItem() != null) {
				retroapi$pick(player.inventory, picked);
				ci.cancel();
				return;
			}
		}

		// What that block is HELD as, which is not always the block itself: a lit furnace picks as a
		// furnace, a door block as its door item, a double slab as its slab. Same table the give command
		// filters with, so pickable and givable cannot drift apart. Grass and bedrock are NOT swapped
		// out: creative can hold them.
		final int id = ObtainableItems.pickedItemId(targeted);
		if (id <= 0 || id >= Item.ITEMS.length || Item.ITEMS[id] == null) {
			ci.cancel();
			return;
		}

		// Metadata only where the item has subtypes, so wool keeps its colour but a leaf's decay bits do
		// not become a damage value. A substituted item keeps the meta too (double slab -> its own slab).
		final int meta = Item.ITEMS[id].hasSubtypes()
			? world.getBlockMeta(crosshairTarget.blockX, crosshairTarget.blockY, crosshairTarget.blockZ)
			: 0;

		retroapi$pick(player.inventory, new ItemStack(id, 1, meta));
		ci.cancel();
	}

	/** Modern's {@code Inventory.setPickedItem}, with beta's arrays. */
	private static void retroapi$pick(PlayerInventory inventory, ItemStack stack) {
		final int found = retroapi$find(inventory, stack);

		if (found >= 0 && found < 9) {
			inventory.selectedSlot = found;
			return;
		}

		if (found >= 9) {
			// In the inventory but not to hand: swap it with whatever is held, as modern's pickSlot does.
			final ItemStack held = inventory.main[inventory.selectedSlot];
			inventory.main[inventory.selectedSlot] = inventory.main[found];
			inventory.main[found] = held;
			GameModeNetworking.setCreativeSlot(inventory.selectedSlot, inventory.main[inventory.selectedSlot]);
			GameModeNetworking.setCreativeSlot(found, inventory.main[found]);
			return;
		}

		// Nowhere: creative makes one, preferring an empty slot over throwing away what is held.
		int slot = inventory.selectedSlot;
		for (int candidate = 0; candidate < 9; candidate++) {
			if (inventory.main[candidate] == null) {
				slot = candidate;
				break;
			}
		}

		inventory.main[slot] = stack;
		inventory.selectedSlot = slot;
		GameModeNetworking.setCreativeSlot(slot, stack);
	}

	/** The first slot holding this exact item, or -1. */
	private static int retroapi$find(PlayerInventory inventory, ItemStack stack) {
		for (int slot = 0; slot < inventory.main.length; slot++) {
			final ItemStack candidate = inventory.main[slot];
			if (candidate != null && candidate.itemId == stack.itemId
				&& candidate.getDamage() == stack.getDamage()) {
				return slot;
			}
		}
		return -1;
	}
}
