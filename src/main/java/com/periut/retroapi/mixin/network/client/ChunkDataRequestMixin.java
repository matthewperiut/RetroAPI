package com.periut.retroapi.mixin.network.client;

import com.periut.retroapi.register.blockentity.BlockEntitySyncRequest;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Asks the server what is inside a chunk that just arrived.
 *
 * <p>The server volunteering block-entity state as it sends each chunk cannot be relied on by itself:
 * at join those sends happen before the client's channels are registered (OSL discards them), and
 * later they can land before the chunk they describe. So the client asks once the chunk is in its
 * world. One small request per chunk, answered only for chunks that hold a synced block entity.
 */
@Mixin(ClientNetworkHandler.class)
public class ChunkDataRequestMixin {

	@Inject(method = "handleChunkData", at = @At("TAIL"))
	private void retroapi$askWhatIsInside(ChunkDataS2CPacket packet, CallbackInfo ci) {
		// Whole chunks only. A region update (10+ changed blocks in a tick, often only a lamp's light) rewrites
		// block arrays and leaves the client's block entities as they were; the server sends the ones that
		// changed after it. Asking again for each one made the server resend every synced block entity in the
		// chunk, in full, each time (a timer-driven lamp next to a wire mat: 2000+ packets a second).
		if (packet.sizeX < 16 || packet.sizeZ < 16 || packet.sizeY < 128) {
			return;
		}
		BlockEntitySyncRequest.request(packet.x >> 4, packet.z >> 4);
	}
}
