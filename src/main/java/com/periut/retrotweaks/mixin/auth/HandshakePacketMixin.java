package com.periut.retrotweaks.mixin.auth;

import net.minecraft.network.packet.handshake.HandshakePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Widens the handshake string-length cap. Vanilla b1.7.3 reads the handshake
 * string with a small max ({@code readString(stream, 32)}); modern
 * auth/companion mods can carry a longer payload through the handshake, which
 * otherwise trips {@code "Received string length longer than maximum allowed"}.
 *
 * <p>Deliberately {@code @ModifyArg} on the {@code readString} call, not
 * {@code @ModifyConstant} on the {@code 32}: mixin allows only one redirect per
 * constant and glass-networking ships its own widener there, so the second mod to
 * apply would fail. {@code @ModifyArg} is not exclusive (RetroAuth does the same).
 */
@Mixin(HandshakePacket.class)
public abstract class HandshakePacketMixin {

    @ModifyArg(
            method = "read",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/packet/handshake/HandshakePacket;readString(Ljava/io/DataInputStream;I)Ljava/lang/String;"
            ),
            index = 1
    )
    private int retrotweaks$widenHandshakeLimit(int originalMax) {
        // Never narrow: another widener may already have raised this past 512.
        return Math.max(originalMax, 512);
    }
}
