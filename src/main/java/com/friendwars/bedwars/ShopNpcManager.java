package com.friendwars.bedwars;

import com.friendwars.map.MapLayout;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ShopNpcManager {
    public enum NpcKind {
        ITEM_SHOP,
        TEAM_UPGRADES
    }

    private final Map<UUID, NpcKind> npcs = new HashMap<>();

    public void spawnAll(ServerWorld world, MapLayout layout) {
        clear(world);
        for (MapLayout.TeamIslandLayout island : layout.getTeamIslands()) {
            spawnVillager(world, island.itemShopPos(), island.center(),
                    Text.literal("Eşya Mağazası").formatted(Formatting.AQUA, Formatting.BOLD),
                    NpcKind.ITEM_SHOP);
            spawnVillager(world, island.upgradeShopPos(), island.center(),
                    Text.literal("Takım Geliştirmeleri").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD),
                    NpcKind.TEAM_UPGRADES);
        }
    }

    private void spawnVillager(ServerWorld world, BlockPos pos, BlockPos lookAt, Text name, NpcKind kind) {
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        if (villager == null) return;
        double dx = lookAt.getX() - pos.getX();
        double dz = lookAt.getZ() - pos.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;

        villager.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
        villager.setHeadYaw(yaw);
        villager.setBodyYaw(yaw);
        villager.setAiDisabled(true);
        villager.setInvulnerable(true);
        villager.setSilent(true);
        villager.setCustomName(name);
        villager.setCustomNameVisible(true);
        villager.setPersistent();

        world.spawnEntity(villager);
        npcs.put(villager.getUuid(), kind);
    }

    public NpcKind getNpcKind(UUID entityUuid) {
        return npcs.get(entityUuid);
    }

    public void clear(ServerWorld world) {
        for (UUID id : npcs.keySet()) {
            var entity = world.getEntity(id);
            if (entity != null) {
                entity.discard();
            }
        }
        npcs.clear();
    }
}
