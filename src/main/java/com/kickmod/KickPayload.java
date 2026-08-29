package com.kickmod;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Client -> server: "I pressed the kick key." Carries no data on purpose — the
 * server decides what (if anything) got kicked, so a modified client can't pick
 * its own target or reach.
 */
public record KickPayload() implements CustomPayload {
    public static final KickPayload INSTANCE = new KickPayload();

    public static final CustomPayload.Id<KickPayload> ID =
            new CustomPayload.Id<>(Identifier.of(KickMod.MOD_ID, "kick"));

    public static final PacketCodec<RegistryByteBuf, KickPayload> CODEC =
            PacketCodec.of((value, buf) -> {}, buf -> INSTANCE);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
