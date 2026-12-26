package com.periut.retroapi.mixin.network.client;

import com.periut.retroapi.registry.StandInItem;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.login.LoginHelloPacket;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.InventoryS2CPacket;
import net.minecraft.network.packet.s2c.play.ItemEntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerSpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item numbers a server sends before its id table has arrived: see {@link StandInItem}. */
@Mixin(ClientNetworkHandler.class)
public class EarlyItemsMixin {
	@Inject(method = "onHello", at = @At("HEAD"))
	private void retroapi$otherNumbers(LoginHelloPacket packet, CallbackInfo ci) {
		StandInItem.clear();
	}

	@Inject(method = "onInventory", at = @At("HEAD"))
	private void retroapi$earlyInventory(InventoryS2CPacket packet, CallbackInfo ci) {
		for (ItemStack stack : packet.contents) {
			if (stack != null) StandInItem.hold(stack.itemId);
		}
	}

	@Inject(method = "onScreenHandlerSlotUpdate", at = @At("HEAD"))
	private void retroapi$earlySlot(ScreenHandlerSlotUpdateS2CPacket packet, CallbackInfo ci) {
		if (packet.stack != null) StandInItem.hold(packet.stack.itemId);
	}

	@Inject(method = "onItemEntitySpawn", at = @At("HEAD"))
	private void retroapi$earlyDrop(ItemEntitySpawnS2CPacket packet, CallbackInfo ci) {
		StandInItem.hold(packet.itemRawId);
	}

	/** What another player holds when this one is told of them, which is during the login. */
	@Inject(method = "onPlayerSpawn", at = @At("HEAD"))
	private void retroapi$earlyHeld(PlayerSpawnS2CPacket packet, CallbackInfo ci) {
		StandInItem.hold(packet.itemRawId);
	}

	@Inject(method = "onEntityEquipmentUpdate", at = @At("HEAD"))
	private void retroapi$earlyEquipment(EntityEquipmentUpdateS2CPacket packet, CallbackInfo ci) {
		StandInItem.hold(packet.itemRawId);
	}
}
