package com.awesomeshot5051.singlebiome.Utilities.network;

import io.netty.buffer.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.*;
import net.minecraft.resources.*;
import org.jspecify.annotations.*;

public record ToggleChallengePayload(String dimension, String requirement,
                                     boolean state) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ToggleChallengePayload> TYPE = new CustomPacketPayload.Type<>(Identifier.parse("singlebiomechallenge:toggle_challenge"));

    public static final StreamCodec<ByteBuf, ToggleChallengePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ToggleChallengePayload::dimension,
            ByteBufCodecs.STRING_UTF8, ToggleChallengePayload::requirement,
            ByteBufCodecs.BOOL, ToggleChallengePayload::state,
            ToggleChallengePayload::new
    );

    @Override
    public @NonNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}