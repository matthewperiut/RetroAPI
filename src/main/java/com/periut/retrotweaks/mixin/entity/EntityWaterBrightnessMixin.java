package com.periut.retrotweaks.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.util.EntityRenderScope;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * "Improve Entity Darkening in Water". Beta samples an entity's light inside the water block, where
 * water's light opacity has dimmed it, so a mob merely paddling at the surface turns dark. With the
 * option on, an entity whose body reaches the topmost water layer of its column is lit from the
 * block above the water, as if out of it; deeper than that it darkens as vanilla.
 *
 * <p>Only while an entity is being drawn ({@link EntityRenderScope}): the player's own
 * {@code getBrightnessAtEyes} also tints the first-person hand, held item and underwater overlay,
 * and mobs read it for daylight burning and hostility, none of which this option is about.
 */
@Mixin(Entity.class)
public abstract class EntityWaterBrightnessMixin {
	@Shadow
	public World world;

	@ModifyExpressionValue(method = "getBrightnessAtEyes",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getLuminance(III)F"))
	private float retrotweaks$improveWaterDarkening(float luminance, float tickDelta) {
		if (!Config.MOBS.improveEntityWaterDarkening || !EntityRenderScope.active()) {
			return luminance;
		}
		Entity self = (Entity) (Object) this;
		int x = MathHelper.floor(self.x);
		int z = MathHelper.floor(self.z);
		double d = (self.boundingBox.maxY - self.boundingBox.minY) * 0.66;
		int y = MathHelper.floor(self.y - self.standingEyeHeight + d);
		if (this.world.getMaterial(x, y, z) != Material.WATER) {
			return luminance;
		}
		int top = y;
		while (top < 127 && top - y < 16 && this.world.getMaterial(x, top + 1, z) == Material.WATER) {
			top++;
		}
		// Deeper than the first water layer: the body does not reach the topmost water block.
		if (MathHelper.floor(self.boundingBox.maxY) < top) {
			return luminance;
		}
		return Math.max(luminance, this.world.getLuminance(x, Math.min(127, top + 1), z));
	}
}
