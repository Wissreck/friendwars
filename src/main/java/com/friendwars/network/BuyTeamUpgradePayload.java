package com.friendwars.network;

import com.friendwars.FriendWarsMod;
import com.friendwars.bedwars.ShopCatalog;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record BuyTeamUpgradePayload(ShopCatalog.TeamUpgradeId upgradeId) implements CustomPayload {
    public static final CustomPayload.Id<BuyTeamUpgradePayload> ID =
            new CustomPayload.Id<>(Identifier.of(FriendWarsMod.MOD_ID, "buy_team_upgrade"));

    public static final PacketCodec<RegistryByteBuf, BuyTeamUpgradePayload> CODEC =
            PacketCodec.of(
                    (payload, buf) -> buf.writeEnumConstant(payload.upgradeId()),
                    buf -> new BuyTeamUpgradePayload(buf.readEnumConstant(ShopCatalog.TeamUpgradeId.class))
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
