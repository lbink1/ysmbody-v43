package com.example.ysmbody.data;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.entity.BodyEntity;
import com.example.ysmbody.entity.GoblinEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class WildBodySavedData extends SavedData {
    private static final String DATA_NAME = "ysmbody_wild_bodies_v1";

    public record WildBodyEntry(
            UUID entityUuid,
            String kind,
            String dimId,
            BlockPos pos,
            ItemStack bodyStack,
            @Nullable UUID ownerUuid,
            int poseVariant
    ) {}

    private final Map<UUID, WildBodyEntry> activeBodies = new LinkedHashMap<>();
    private final Set<UUID> consumedEntityUuids = new HashSet<>();

    public WildBodySavedData() {
    }

    public static WildBodySavedData get(ServerLevel level) {
        return get(level.getServer());
    }

    public static WildBodySavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(WildBodySavedData::new, WildBodySavedData::load, null),
                DATA_NAME
        );
    }

    public static WildBodySavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        WildBodySavedData data = new WildBodySavedData();
        ListTag entries = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag eTag = entries.getCompound(i);
            if (!eTag.hasUUID("EntityUuid") || !eTag.contains("BodyStack")) continue;
            UUID entityUuid = eTag.getUUID("EntityUuid");
            String kind = eTag.getString("Kind");
            if (kind.isEmpty()) kind = "E";
            String dimId = eTag.getString("Dim");
            if (dimId.isEmpty()) dimId = "minecraft:overworld";
            BlockPos pos = BlockPos.of(eTag.getLong("Pos"));
            ItemStack stack = ItemStack.parseOptional(provider, eTag.getCompound("BodyStack"));
            if (stack.isEmpty() || !stack.is(YsmBodyMod.BODY_SHELL.get())) continue;
            UUID ownerUuid = eTag.hasUUID("OwnerUuid") ? eTag.getUUID("OwnerUuid") : null;
            int poseVariant = eTag.getInt("PoseVariant");
            data.activeBodies.put(entityUuid, new WildBodyEntry(entityUuid, kind, dimId, pos, stack, ownerUuid, poseVariant));
        }
        ListTag consumed = tag.getList("ConsumedUuids", Tag.TAG_STRING);
        for (int i = 0; i < consumed.size(); i++) {
            try {
                data.consumedEntityUuids.add(UUID.fromString(consumed.getString(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag entries = new ListTag();
        for (WildBodyEntry entry : activeBodies.values()) {
            if (entry.bodyStack() == null || entry.bodyStack().isEmpty()) continue;
            CompoundTag eTag = new CompoundTag();
            eTag.putUUID("EntityUuid", entry.entityUuid());
            eTag.putString("Kind", entry.kind());
            eTag.putString("Dim", entry.dimId());
            eTag.putLong("Pos", entry.pos().asLong());
            eTag.put("BodyStack", entry.bodyStack().save(provider));
            if (entry.ownerUuid() != null) {
                eTag.putUUID("OwnerUuid", entry.ownerUuid());
            }
            eTag.putInt("PoseVariant", entry.poseVariant());
            entries.add(eTag);
        }
        tag.put("Entries", entries);

        ListTag consumed = new ListTag();
        for (UUID uuid : consumedEntityUuids) {
            consumed.add(StringTag.valueOf(uuid.toString()));
        }
        tag.put("ConsumedUuids", consumed);
        return tag;
    }

    public void trackBodyEntity(ServerLevel level, BodyEntity entity) {
        if (level == null || entity == null || entity.isRemoved()) return;
        UUID uuid = entity.getUUID();
        if (consumedEntityUuids.contains(uuid)) return;
        ItemStack stack = entity.getBodyStack();
        if (stack.isEmpty() || !stack.is(YsmBodyMod.BODY_SHELL.get())) {
            removeEntity(uuid);
            return;
        }
        BodyContents c = stack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (c != null && c.hollowBody()) {
            removeEntity(uuid);
            return;
        }
        String dimId = level.dimension().location().toString();
        activeBodies.put(uuid, new WildBodyEntry(
                uuid,
                "E",
                dimId,
                entity.blockPosition().immutable(),
                stack.copyWithCount(1),
                entity.getOwnerUUID(),
                entity.getPoseVariant()
        ));
        setDirty();
    }

    public void trackBodyItem(ServerLevel level, ItemEntity itemEntity) {
        if (level == null || itemEntity == null || itemEntity.isRemoved()) return;
        UUID uuid = itemEntity.getUUID();
        if (consumedEntityUuids.contains(uuid)) return;
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty() || !stack.is(YsmBodyMod.BODY_SHELL.get())) {
            removeEntity(uuid);
            return;
        }
        BodyContents c = stack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (c != null && c.hollowBody()) {
            removeEntity(uuid);
            return;
        }
        String dimId = level.dimension().location().toString();
        activeBodies.put(uuid, new WildBodyEntry(
                uuid,
                "I",
                dimId,
                itemEntity.blockPosition().immutable(),
                stack.copyWithCount(1),
                null,
                0
        ));
        setDirty();
    }

    public void trackGoblinBody(ServerLevel level, GoblinEntity goblin) {
        if (level == null || goblin == null || goblin.isRemoved()) return;
        UUID uuid = goblin.getUUID();
        ItemStack stack = goblin.getPossessedBodyStack();
        if (stack.isEmpty() || !stack.is(YsmBodyMod.BODY_SHELL.get())) {
            removeEntity(uuid);
            return;
        }
        BodyContents c = stack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (c != null && c.hollowBody()) {
            removeEntity(uuid);
            return;
        }
        String dimId = level.dimension().location().toString();
        activeBodies.put(uuid, new WildBodyEntry(
                uuid,
                "G",
                dimId,
                goblin.blockPosition().immutable(),
                stack.copyWithCount(1),
                goblin.getVictimPlayerUuid(),
                0
        ));
        setDirty();
    }

    public void removeEntity(UUID entityUuid) {
        if (entityUuid != null && activeBodies.remove(entityUuid) != null) {
            setDirty();
        }
    }

    public void markConsumedAndRemove(UUID entityUuid) {
        if (entityUuid == null) return;
        boolean changed = activeBodies.remove(entityUuid) != null;
        if (consumedEntityUuids.add(entityUuid)) {
            changed = true;
        }
        if (changed) {
            setDirty();
        }
    }

    public boolean isConsumed(UUID entityUuid) {
        return entityUuid != null && consumedEntityUuids.contains(entityUuid);
    }

    public void clearConsumed(UUID entityUuid) {
        if (entityUuid != null && consumedEntityUuids.remove(entityUuid)) {
            setDirty();
        }
    }

    @Nullable
    public WildBodyEntry getEntry(UUID entityUuid) {
        return entityUuid == null ? null : activeBodies.get(entityUuid);
    }

    public Collection<WildBodyEntry> getAllEntries() {
        return new ArrayList<>(activeBodies.values());
    }
}
