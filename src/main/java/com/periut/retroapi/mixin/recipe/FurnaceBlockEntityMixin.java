package com.periut.retroapi.mixin.recipe;

import com.periut.retroapi.register.recipe.RetroRecipes;
import net.minecraft.block.Block;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Wires {@link RetroRecipes#addFuel(int, int)} and {@link com.periut.retroapi.event.FuelLookup} into the
 * furnace so registered fuels burn.
 * Active with and without StationAPI. StationAPI's station-recipes mixin also injects at HEAD of
 * {@code getFuelTime} and cancels unconditionally with its FuelRegistry answer, so this runs EARLIER
 * (priority below the default 1000) and only cancels when RetroAPI has a positive answer; otherwise
 * StationAPI (or vanilla) answers as before.
 */
@Mixin(value = FurnaceBlockEntity.class, priority = 500)
public class FurnaceBlockEntityMixin {
	@Inject(method = "getFuelTime(Lnet/minecraft/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
	private void retroapi$customFuelTime(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
		int time = RetroRecipes.getFuelTime(stack); // addFuel table, then FuelLookup listeners
		if (time > 0) {
			cir.setReturnValue(time); // else fall through to vanilla fuel logic
			return;
		}
		// Vanilla burns wooden BLOCKS only below id 256 ("i < 256 && material == WOOD"). OSL's items module,
		// which every player install has, widens that to any BlockItem, so a modded wooden block burns for
		// players; do the same here so a development run without osl-items agrees.
		if (stack != null && !RETROAPI$STATIONAPI && stack.getItem() instanceof BlockItem blockItem
				&& blockItem.blockId >= 256 && blockItem.blockId < Block.BLOCKS.length
				&& Block.BLOCKS[blockItem.blockId] != null && Block.BLOCKS[blockItem.blockId].material == Material.WOOD) {
			cir.setReturnValue(300);
		}
	}

	@org.spongepowered.asm.mixin.Unique
	private static final boolean RETROAPI$STATIONAPI = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("stationapi");
}
