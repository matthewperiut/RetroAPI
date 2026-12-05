package com.periut.retrotweaks.mixin.blockentity;

import com.periut.retrotweaks.config.Config;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Companion to the dye-a-sign action in {@code ItemUseMixin}: vanilla {@code readNbt} clamps every
 * sign line to 15 characters, which would cut the last 2 characters off a full line once the
 * 2-character colour-code prefix is added. Widens the clamp by 2 for lines carrying a colour code.
 * From MiscTweaks.
 */
@Mixin(SignBlockEntity.class)
public class SignBlockEntityMixin extends BlockEntity {

	@WrapOperation(
		method = "readNbt",
		at = @At(
			value = "INVOKE",
			target = "Ljava/lang/String;substring(II)Ljava/lang/String;"
		)
	)
	private String retrotweaks$readIdentifyingDataSubstring(String instance, int beginIndex, int endIndex, Operation<String> original) {
		if (!Config.BLOCKS.colorSignsWithDye) {
			return original.call(instance, beginIndex, endIndex);
		}

		return original.call(instance, beginIndex, instance.contains("§") ? 17 : 15);
	}
}
