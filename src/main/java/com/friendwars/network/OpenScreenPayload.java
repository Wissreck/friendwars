package com.friendwars.network;

import com.friendwars.FriendWarsMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record OpenScreenPayload(ScreenKind kind) implements CustomPayload {
    public enum ScreenKind {
        ITEM_SHOP,
        TEAM_UPGRADES,
        MATCH_CONFIG
    }

    public static final CustomPayload.Id<OpenScreenPayload> ID =
            new CustomPayload.Id<>(Identifier.of(FriendWarsMod.MOD_ID, "open_screen"));

    public static final PacketCodec<RegistryByteBuf, OpenScreenPayload> CODEC =
            PacketCodec.of(
                    (payload, buf) -> buf.writeEnumConstant(payload.kind()),
                    buf -> new OpenScreenPayload(buf.readEnumConstant(ScreenKind.class))
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
