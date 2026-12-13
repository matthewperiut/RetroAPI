package com.periut.retronetwork.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.client.CursorLinkedList;

import net.minecraft.world.ClientWorld;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.LinkedList;

/** "Fast Block Resets": see {@link CursorLinkedList}. Same list type and contents, O(n) instead of O(n^2) scans. */
@Mixin(ClientWorld.class)
public class ClientWorldResetsMixin {

	@ModifyExpressionValue(method = "<init>", at = @At(value = "NEW", target = "java/util/LinkedList"))
	private LinkedList<?> retronetwork$cursorList(LinkedList<?> original) {
		return Boolean.FALSE.equals(NetConfig.TRANSPORT.fastBlockResets) ? original : new CursorLinkedList<>();
	}
}
