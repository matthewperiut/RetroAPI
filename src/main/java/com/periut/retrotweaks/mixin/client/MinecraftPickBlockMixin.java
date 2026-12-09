/*
 * Ported from AnnoyanceFix's mixin.MinecraftMixin (pick-block table, boat/minecart/painting
 * handling) and UniTweaks' pickblockfix (id packing). Vanilla's local already carries its
 * grass->dirt, double-slab->slab and bedrock->stone substitutions when this runs.
 *
 * <p>Block hits are packed as (itemId << 4) | (meta & 0xF), which PlayerInventoryPickBlockMixin
 * unpacks.
 */
package com.periut.retrotweaks.mixin.client;

import java.util.HashMap;
import java.util.Map;

import com.periut.retrotweaks.config.Config;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.Item;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.world.World;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Environment(EnvType.CLIENT)
@Mixin(Minecraft.class)
public class MinecraftPickBlockMixin {

	@Shadow public HitResult crosshairTarget;
	@Shadow public World world;

	@Unique
	private static final Map<Integer, Integer> retrotweaks$pickBlockLookupMap = new HashMap<>();

	static {
		retrotweaks$pickBlockLookupMap.put(Block.REDSTONE_WIRE.id, Item.REDSTONE.id);
		retrotweaks$pickBlockLookupMap.put(Block.REPEATER.id, Item.REPEATER.id);
		retrotweaks$pickBlockLookupMap.put(Block.POWERED_REPEATER.id, Item.REPEATER.id);
		retrotweaks$pickBlockLookupMap.put(Block.DOOR.id, Item.WOODEN_DOOR.id);
		retrotweaks$pickBlockLookupMap.put(Block.IRON_DOOR.id, Item.IRON_DOOR.id);
		retrotweaks$pickBlockLookupMap.put(Block.SIGN.id, Item.SIGN.id);
		retrotweaks$pickBlockLookupMap.put(Block.WALL_SIGN.id, Item.SIGN.id);
		retrotweaks$pickBlockLookupMap.put(Block.WHEAT.id, Item.SEEDS.id);
		retrotweaks$pickBlockLookupMap.put(Block.BED.id, Item.BED.id);
		retrotweaks$pickBlockLookupMap.put(Block.CAKE.id, Item.CAKE.id);
	}

	/**
	 * Picks blocks that are not in the hotbar, plus boats, minecarts and paintings. Injected where
	 * vanilla reads {@code this.player} to call {@code setHeldItem}, to swap the id it passes.
	 */
	@ModifyVariable(
			method = "handlePickBlock",
			at = @At(
					value = "FIELD",
					target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/entity/player/ClientPlayerEntity;",
					opcode = Opcodes.GETFIELD
			),
			index = 1
	)
	private int retrotweaks$pickBlock(int vanillaItemId) {
		if (!Config.GAMEPLAY.pickBlockFixes) {
			return vanillaItemId;
		}

		if (this.crosshairTarget.type == HitResultType.ENTITY) {
			int itemId = retrotweaks$getItemIdFromEntity(this.crosshairTarget.entity);
			return itemId == 0 ? vanillaItemId : itemId;
		}

		if (this.crosshairTarget.type == HitResultType.BLOCK) {
			int tileMeta = this.world.getBlockMeta(this.crosshairTarget.blockX, this.crosshairTarget.blockY, this.crosshairTarget.blockZ);
			int tileId = this.world.getBlockId(this.crosshairTarget.blockX, this.crosshairTarget.blockY, this.crosshairTarget.blockZ);
			int itemId = retrotweaks$getItemIdFromTileId(vanillaItemId, tileId, tileMeta);
			return (itemId << 4) | (tileMeta & 0xF);
		}

		return vanillaItemId;
	}

	/** Item id for a tile (e.g. crops -> seeds); {@code vanillaItemId} when nothing special applies. */
	@Unique
	private int retrotweaks$getItemIdFromTileId(int vanillaItemId, int tileId, int tileMeta) {
		if (tileId == Block.PISTON_HEAD.id) {
			// meta 0-5 = normal piston, 8-13 = sticky piston
			return tileMeta < 8 ? Block.PISTON.id : Block.STICKY_PISTON.id;
		}

		Integer mapped = retrotweaks$pickBlockLookupMap.get(tileId);
		if (mapped != null) {
			return mapped;
		}

		if (Config.GAMEPLAY.pickBlockBehavior.ordinal() > 1 && tileId == Block.GRASS_BLOCK.id) {
			return Item.ITEMS[Block.GRASS_BLOCK.id].id;
		} else if (Config.GAMEPLAY.pickBlockBehavior.ordinal() > 1 && tileId == Block.BEDROCK.id) {
			return Item.ITEMS[Block.BEDROCK.id].id;
		} else if (tileId == Block.LIT_FURNACE.id) {
			return Item.ITEMS[Block.FURNACE.id].id;
		} else if (tileId == Block.REDSTONE_TORCH.id) {
			return Item.ITEMS[Block.LIT_REDSTONE_TORCH.id].id;
		} else {
			return vanillaItemId;
		}
	}

	/** Item id for an entity (e.g. boat -> boat item); 0 when it has no pickable item. */
	@Unique
	private int retrotweaks$getItemIdFromEntity(Entity entity) {
		if (entity instanceof com.periut.retroapi.gamemode.PickableEntity pickable) {
			net.minecraft.item.ItemStack picked = pickable.getPickedStack();
			return picked == null ? 0 : picked.itemId;
		}

		if (entity instanceof PaintingEntity) {
			return Item.PAINTING.id;
		}

		if (entity instanceof BoatEntity) {
			return Item.BOAT.id;
		}

		if (entity instanceof MinecartEntity minecart) {
			return switch (minecart.type) {
				case 1 -> Item.CHEST_MINECART.id;
				case 2 -> Item.FURNACE_MINECART.id;
				default -> Item.MINECART.id;
			};
		}

		return 0;
	}
}
