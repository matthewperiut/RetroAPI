package com.periut.retroapi.mixin.component;

import com.periut.retroapi.component.ComponentWire;

import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.DataInputStream;
import java.io.DataOutputStream;

/**
 * Syncs the components of a single-slot update (the packet the server sends when a held or
 * inventory item changes). The stack is the last field, so the blob appends cleanly.
 */
@Mixin(ScreenHandlerSlotUpdateS2CPacket.class)
public class SlotUpdateComponentMixin {

	@Shadow
	public ItemStack stack;

	/** Debug: log every slot update written ({@code -Dretroapi.debug.slotSync=true}), to count resends. */
	@org.spongepowered.asm.mixin.Unique
	private static final boolean retroapi$LOG = Boolean.getBoolean("retroapi.debug.slotSync");

	@Shadow
	public int slot;

	@Inject(method = "write", at = @At("TAIL"))
	private void retroapi$writeComponents(DataOutputStream out, CallbackInfo ci) {
		if (retroapi$LOG) {
			com.periut.retroapi.RetroAPI.LOGGER.info("[SLOTSYNC] slot {} stack {}", this.slot, this.stack);
		}
		if (com.periut.retroapi.network.RetroWire.writingVanilla()) return;
		ComponentWire.write(out, this.stack);
	}

	@Inject(method = "read", at = @At("TAIL"))
	private void retroapi$readComponents(DataInputStream in, CallbackInfo ci) {
		// A server without RetroAPI wrote the vanilla format: let vanilla read it (see RetroWire).
		if (!com.periut.retroapi.network.RetroWire.serverExtended()) return;
		ComponentWire.read(in, this.stack);
	}
}
