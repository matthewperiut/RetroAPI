package com.periut.retronetwork.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.debug.NetTrace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.ClientPlayerEntity;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Per-Frame Input". Vanilla reads mouse clicks and the drop key only in {@code Minecraft.tick}, so a press
 * made just after a tick sits in LWJGL's event queue for up to 50 ms before an attack, a dig start, a use or
 * a drop is even looked at, and the packet is sent after that. This notices the press on the frame it happens
 * (LWJGL polls in {@code Display.update}, so the button state is current right before the frame renders) and
 * performs the same action then, on a multiplayer client only.
 *
 * <p>Exactly once: each early action leaves a marker, and the tick that later finds the very same event in
 * the queue skips that one action (the {@code lastClickTicks} bookkeeping around it still runs). Markers are
 * dropped at the end of every tick, so one that was never matched (the event was too old, a screen opened)
 * cannot swallow a later press. Everything else stays tick-based: dig progress ({@code handleMouseDown}),
 * held-button repeats, the attack cooldown.
 *
 * <p>Not done early while a hotbar key was pressed since the last tick, since the tick would have changed
 * the slot first (the scroll wheel cannot be told without consuming events).
 *
 * <p>The drop goes through {@code dropSelectedItem}, where the prediction's DropPredictions hook sits, so
 * prediction and this agree; it only sees the call happen a little before the tick (see the report notes).
 */
@Mixin(Minecraft.class)
public abstract class PerFrameInputMixin {

	@Shadow public net.minecraft.world.World world;
	@Shadow public Screen currentScreen;
	@Shadow public boolean focused;
	@Shadow public volatile boolean paused;
	@Shadow public ClientPlayerEntity player;
	@Shadow public net.minecraft.client.option.GameOptions options;

	@Shadow private void handleMouseClick(int button) { throw new AssertionError(); }

	@Unique private final boolean[] retronetwork$mouseDown = new boolean[2];
	@Unique private boolean retronetwork$dropDown;
	/** Early actions whose queued event the next tick must skip: left click, right click, drop. */
	@Unique private final int[] retronetwork$early = new int[3];
	@Unique private boolean retronetwork$slotKeyPending;
	@Unique private final boolean[] retronetwork$slotKeyDown = new boolean[9];

	@Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;onFrameUpdate(F)V"))
	private void retronetwork$frameInput(CallbackInfo ci) {
		if (!Keyboard.isCreated() || !Mouse.isCreated()) return;
		boolean left = Mouse.isButtonDown(0), right = Mouse.isButtonDown(1);
		boolean drop = this.options != null && Keyboard.isKeyDown(this.options.dropKey.code);
		for (int i = 0; i < 9; i++) {
			boolean down = Keyboard.isKeyDown(2 + i);
			if (down && !this.retronetwork$slotKeyDown[i]) this.retronetwork$slotKeyPending = true;
			this.retronetwork$slotKeyDown[i] = down;
		}
		boolean pressLeft = left && !this.retronetwork$mouseDown[0];
		boolean pressRight = right && !this.retronetwork$mouseDown[1];
		boolean pressDrop = drop && !this.retronetwork$dropDown;
		this.retronetwork$mouseDown[0] = left;
		this.retronetwork$mouseDown[1] = right;
		this.retronetwork$dropDown = drop;
		if (!(pressLeft || pressRight || pressDrop) || !NetConfig.TRANSPORT.perFrameInput) return;
		if (this.world == null || !this.world.isRemote || this.player == null || this.paused) return;
		if (this.currentScreen != null || !this.focused || this.retronetwork$slotKeyPending) return;
		if (pressLeft) {
			this.retronetwork$early[0]++;
			if (NetTrace.enabled) NetTrace.log("IN", false, "click0");
			this.handleMouseClick(0);
		}
		if (pressRight) {
			this.retronetwork$early[1]++;
			if (NetTrace.enabled) NetTrace.log("IN", false, "click1");
			this.handleMouseClick(1);
		}
		if (pressDrop) {
			this.retronetwork$early[2]++;
			if (NetTrace.enabled) NetTrace.log("IN", false, "drop");
			this.player.dropSelectedItem();
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void retronetwork$endTick(CallbackInfo ci) {
		this.retronetwork$early[0] = this.retronetwork$early[1] = this.retronetwork$early[2] = 0;
		this.retronetwork$slotKeyPending = false;
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;handleMouseClick(I)V", ordinal = 0))
	private void retronetwork$skipEarlyLeft(Minecraft self, int button, Operation<Void> original) {
		if (this.retronetwork$early[0] > 0) this.retronetwork$early[0]--;
		else original.call(self, button);
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;handleMouseClick(I)V", ordinal = 1))
	private void retronetwork$skipEarlyRight(Minecraft self, int button, Operation<Void> original) {
		if (this.retronetwork$early[1] > 0) this.retronetwork$early[1]--;
		else original.call(self, button);
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/ClientPlayerEntity;dropSelectedItem()V"))
	private void retronetwork$skipEarlyDrop(ClientPlayerEntity player, Operation<Void> original) {
		if (this.retronetwork$early[2] > 0) this.retronetwork$early[2]--;
		else original.call(player);
	}
}
