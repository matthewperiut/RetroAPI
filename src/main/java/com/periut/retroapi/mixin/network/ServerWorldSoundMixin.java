package com.periut.retroapi.mixin.network;

import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.sound.api.RetroWorldSounds;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorldEventListener;
import net.minecraft.world.ServerWorld;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Server -> client world-sound sender. Beta 1.7.3's protocol has NO packet for arbitrary named
 * sounds - vanilla's {@code ServerWorldEventListener.playSound} body is EMPTY. A sound is sent only
 * inside a relay scope ({@link RetroWorldSounds#playFromServer} / {@code playToAll}, or the vanilla
 * paths RetroAPI scopes: a player's right click and footsteps). A plain {@code world.playSound} stays
 * silent on the server, as in vanilla, because the clients simulate it themselves; relaying it was
 * what made placed blocks and steps sound twice. Sent over OSL to every player of this world within
 * vanilla hearing range ({@code 16 * volume} for volume > 1, else 16) except the scope's excluded player.
 *
 * <p>Iterating {@code world.players} (this listener's own world) keys the send by dimension for
 * free - including RetroAPI's side-mapped modded dimensions, which register this same listener.
 */
@Mixin(ServerWorldEventListener.class)
public class ServerWorldSoundMixin {

	@Shadow private ServerWorld world;

	@Inject(method = "playSound", at = @At("HEAD"))
	private void retroapi$bridgeSound(String sound, double x, double y, double z, float volume, float pitch, CallbackInfo ci) {
		if (sound == null || sound.isEmpty() || !RetroWorldSounds.isRelaying()) return;
		PlayerEntity excluded = RetroWorldSounds.relayExcluded();
		double range = volume > 1.0F ? 16.0D * volume : 16.0D;
		double rangeSq = range * range;

		List<PlayerEntity> players = this.world.players;
		for (int i = 0; i < players.size(); i++) {
			PlayerEntity p = players.get(i);
			if (p == excluded || !(p instanceof ServerPlayerEntity sp)) continue;
			double dx = p.x - x, dy = p.y - y, dz = p.z - z;
			if (dx * dx + dy * dy + dz * dz > rangeSq) continue;
			ServerPlayNetworking.send(sp, RetroAPINetworking.PLAY_SOUND_CHANNEL, buf -> {
				buf.writeString(sound);
				buf.writeDouble(x);
				buf.writeDouble(y);
				buf.writeDouble(z);
				buf.writeFloat(volume);
				buf.writeFloat(pitch);
			});
		}
	}
}
