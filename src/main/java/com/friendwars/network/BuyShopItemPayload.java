package com.friendwars.network;

import com.friendwars.FriendWarsMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record BuyShopItemPayload(String entryId) implements CustomPayload {
    public static final CustomPayload.Id<BuyShopItemPayload> ID =
            new CustomPayload.Id<>(Identifier.of(FriendWarsMod.MOD_ID, "buy_shop_item"));

    public static final PacketCodec<RegistryByteBuf, BuyShopItemPayload> CODEC =
            PacketCodec.of(
                    (payload, buf) -> buf.writeString(payload.entryId()),
                    buf -> new BuyShopItemPayload(buf.readString())
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
