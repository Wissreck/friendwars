package com.friendwars.network;

import com.friendwars.FriendWarsMod;
import com.friendwars.game.TeamColor;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SelectTeamPayload(TeamColor color) implements CustomPayload {
    public static final CustomPayload.Id<SelectTeamPayload> ID =
            new CustomPayload.Id<>(Identifier.of(FriendWarsMod.MOD_ID, "select_team"));

    public static final PacketCodec<RegistryByteBuf, SelectTeamPayload> CODEC =
            PacketCodec.of(
                    (payload, buf) -> buf.writeEnumConstant(payload.color()),
                    buf -> new SelectTeamPayload(buf.readEnumConstant(TeamColor.class))
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
