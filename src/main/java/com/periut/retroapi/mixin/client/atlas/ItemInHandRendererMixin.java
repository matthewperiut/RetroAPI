package com.periut.retroapi.mixin.client.atlas;

import com.periut.retroapi.register.block.RetroTextures;
import com.periut.retroapi.client.texture.AtlasExpander;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Tessellator;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
@Environment(EnvType.CLIENT)
public class ItemInHandRendererMixin {

	@Unique
	private int retroapi$atlasSize = 256;

	@Unique
	private int retroapi$currentItemId = 0;

	// --- render(): b1.6-b1.8 takes (MobEntity, ItemStack) ---

	@Inject(
		method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V",
		at = @At("HEAD")
	)
	private void retroapi$captureItemId(LivingEntity mob, ItemStack itemInHand, CallbackInfo ci) {
		retroapi$currentItemId = itemInHand != null ? itemInHand.itemId : 0;
	}

	@Inject(
		method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getItemStackTextureId(Lnet/minecraft/item/ItemStack;)I")
	)
	private void retroapi$setAtlasSizeForRender(LivingEntity mob, ItemStack itemInHand, CallbackInfo ci) {
		retroapi$atlasSize = RetroTextures.drawsFromTerrainAtlas(itemInHand.itemId) ? AtlasExpander.terrainAtlasSize : AtlasExpander.itemAtlasSize;
	}

	@ModifyConstant(
		method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V",
		constant = @Constant(intValue = 256)
	)
	private int retroapi$fixBlockCheck(int original) {
		if (RetroTextures.drawsFromTerrainAtlas(retroapi$currentItemId)) {
			return retroapi$currentItemId + 1;
		}
		// A block item with its own item-atlas sprite (setItemSprite) is drawn like an item even when its
		// block id is below 256: vanilla's "id < 256" read it as a block and bound terrain.png.
		if (RetroTextures.hasOwnItemSprite(retroapi$currentItemId)) {
			return Integer.MIN_VALUE;
		}
		return original;
	}

	// osl-items' own "id < 256" ModifyConstant can win over the one above: settle own sprites at the path.
	@ModifyArg(
		method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/texture/TextureManager;getTextureId(Ljava/lang/String;)I")
	)
	private String retroapi$ownSpriteAtlas(String path) {
		return RetroTextures.ownSpriteAtlas(retroapi$currentItemId, path);
	}

	@ModifyConstant(
		method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V",
		constant = @Constant(floatValue = 256.0F)
	)
	private float retroapi$fixRenderDivisor(float original) {
		return (float) retroapi$atlasSize;
	}

	@ModifyConstant(
		method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V",
		constant = @Constant(floatValue = 0.001953125F)
	)
	private float retroapi$fixEdgeBias(float original) {
		return 0.5F / retroapi$atlasSize;
	}

	// --- renderInWallEffect: always terrain atlas ---

	@org.spongepowered.asm.mixin.Shadow private Minecraft minecraft;

	@Unique
	private int retroapi$wallSprite;

	@Inject(method = "renderTexturedOverlay", at = @At("HEAD"))
	private void retroapi$setTerrainAtlasForWall(float tickDelta, int sprite, CallbackInfo ci) {
		retroapi$atlasSize = AtlasExpander.terrainAtlasSize;
		retroapi$wallSprite = sprite;
	}

	// Vanilla's UV is slot % 16 / 256 (a 256px, 16-column atlas). The expanded atlas keeps its sprite
	// size, so the quad's UVs are recomputed from the slot and the sprite's real position in it.
	@WrapOperation(method = "renderTexturedOverlay",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Tessellator;vertex(DDDDD)V"))
	private void retroapi$wallUv(Tessellator t, double x, double y, double z, double u, double v, Operation<Void> original) {
		int size = AtlasExpander.terrainSpriteSize;
		double atlas = AtlasExpander.terrainAtlasSize;
		double bias = 0.5 / atlas;
		double u0 = (retroapi$wallSprite % 16) * size / atlas + bias;
		double u1 = ((retroapi$wallSprite % 16) * size + size * 0.999) / atlas - bias;
		double v0 = (retroapi$wallSprite / 16) * size / atlas + bias;
		double v1 = ((retroapi$wallSprite / 16) * size + size * 0.999) / atlas - bias;
		original.call(t, x, y, z, x < 0 ? u1 : u0, y < 0 ? v1 : v0);
	}

	// The overlay shows the block's texture for its actual metadata (side 2), not meta 0.
	@WrapOperation(method = "renderScreenOverlays",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getTexture(I)I"))
	private int retroapi$wallTextureForMeta(Block block, int side, Operation<Integer> original) {
		Minecraft mc = this.minecraft;
		int x = MathHelper.floor(mc.player.x), y = MathHelper.floor(mc.player.y), z = MathHelper.floor(mc.player.z);
		for (int p = -1; p < 8; p++) {
			int cx = x, cy = y, cz = z;
			if (p >= 0) {
				cx = MathHelper.floor(x + ((p >> 0) % 2 - 0.5F) * mc.player.width * 0.9F);
				cy = MathHelper.floor(y + ((p >> 1) % 2 - 0.5F) * mc.player.height * 0.2F);
				cz = MathHelper.floor(z + ((p >> 2) % 2 - 0.5F) * mc.player.width * 0.9F);
			}
			if (mc.world.getBlockId(cx, cy, cz) == block.id && mc.world.shouldSuffocate(cx, cy, cz)) {
				return block.getTexture(side, mc.world.getBlockMeta(cx, cy, cz));
			}
		}
		return original.call(block, side);
	}

	// --- renderOnFireEffect: always terrain atlas ---

	@Inject(method = "renderFireOverlay", at = @At("HEAD"))
	private void retroapi$setTerrainAtlasForFire(float tickDelta, CallbackInfo ci) {
		retroapi$atlasSize = AtlasExpander.terrainAtlasSize;
	}

	@ModifyConstant(
		method = "renderFireOverlay",
		constant = @Constant(intValue = 240)
	)
	private int retroapi$fixFireRowMask(int original) {
		return -16;
	}

	@ModifyConstant(
		method = "renderFireOverlay",
		constant = @Constant(floatValue = 256.0F)
	)
	private float retroapi$fixFireEffectDivisor(float original) {
		return (float) retroapi$atlasSize;
	}
}

