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
		BlockEntitySyncRequest.request(packet.x >> 4, packet.z >> 4);
	}
}
