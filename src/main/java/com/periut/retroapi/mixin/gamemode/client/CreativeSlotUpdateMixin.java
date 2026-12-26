package com.periut.retroapi.mixin.gamemode.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A server slot update for the player's own handler (sync id 0) goes to that handler while the creative
 * screen, or a screen opened ahead of the server's answer, is up, never to that screen's container.
 *
 * <p>The creative container is client-only and keeps the default sync id, 0, the player handler's. Vanilla
 * routes a sync-id-0 update for slots 36..44 to the player handler and every other slot to whatever
 * container is open, by that container's numbering. The server numbers slots the
 * {@code PlayerScreenHandler} way (9..35 main, 36..44 hotbar, then any slots mods append), the creative
 * inventory tab its own way (4 armour, then main), so the echo of a creative move landed five slots on (an
 * item put in main row 2 column 8 also showed up in row 3 column 4), an appended slot past the creative
 * container's end threw, and on the item tabs the echo overwrote picker slots. A container RetroNetwork opened
 * early has sync id 0 too, until the server's window id arrives.
 */
@Mixin(ClientNetworkHandler.class)
public class CreativeSlotUpdateMixin {

	@Shadow
	private Minecraft minecraft;

	@Inject(method = "onScreenHandlerSlotUpdate", at = @At("HEAD"), cancellable = true)
	private void retroapi$playerSlotsWhileCreative(ScreenHandlerSlotUpdateS2CPacket packet, CallbackInfo ci) {
		PlayerEntity player = this.minecraft.player;
		if (packet.syncId != 0 || player == null) {
			return;
		}
		ScreenHandler own = player.playerScreenHandler;
		if (player.currentScreenHandler == own || player.currentScreenHandler.syncId != 0) {
			return;
		}
		if (packet.slot >= 0 && packet.slot < own.slots.size()) {
			own.setStackInSlot(packet.slot, packet.stack);
		}
		ci.cancel();
	}
}
