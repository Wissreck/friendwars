package com.friendwars.network;

import com.friendwars.FriendWarsMod;
import com.friendwars.game.MatchConfig;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record UpdateMatchConfigPayload(MatchConfig config, boolean startImmediately) implements CustomPayload {
    public static final CustomPayload.Id<UpdateMatchConfigPayload> ID =
            new CustomPayload.Id<>(Identifier.of(FriendWarsMod.MOD_ID, "update_match_config"));

    public static final PacketCodec<RegistryByteBuf, UpdateMatchConfigPayload> CODEC =
            PacketCodec.of(
                    (payload, buf) -> {
                        payload.config().writeBuf(buf);
                        buf.writeBoolean(payload.startImmediately());
                    },
                    buf -> new UpdateMatchConfigPayload(MatchConfig.readBuf(buf), buf.readBoolean())
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
