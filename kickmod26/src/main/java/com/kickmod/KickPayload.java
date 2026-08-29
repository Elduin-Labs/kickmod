package com.kickmod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client -> server: "I pressed the kick key." Carries no data on purpose — the
 * server decides what (if anything) got kicked, so a modified client can't pick
 * its own target or reach.
 */
public record KickPayload() implements CustomPacketPayload {
    public static final KickPayload INSTANCE = new KickPayload();

    public static final CustomPacketPayload.Type<KickPayload> ID =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(KickMod.MOD_ID, "kick"));

    // StreamEncoder takes (buffer, value) — the reverse of yarn's PacketCodec.of.
    public static final StreamCodec<RegistryFriendlyByteBuf, KickPayload> CODEC =
            StreamCodec.of((buf, value) -> {}, buf -> INSTANCE);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
