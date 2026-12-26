package artifacts.loot;

import artifacts.Artifacts;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches EntityType -> entity equipment LootTable ResourceKey and whether that table is non-empty
 * for the current server reload. Eliminates per-spawn string/ResourceLocation allocations and
 * loot table registry lookups for the majority of mob types without equipment tables.
 */
public final class EntityEquipmentLootCache {
    private static final ConcurrentHashMap<EntityType<?>, ResourceKey<LootTable>> KEY_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<EntityType<?>, Boolean> HAS_TABLE_CACHE = new ConcurrentHashMap<>();

    private EntityEquipmentLootCache() {
    }

    public static ResourceKey<LootTable> getLootTableKey(EntityType<?> entityType) {
        return KEY_CACHE.computeIfAbsent(entityType, type -> {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            String path = id.toShortLanguageKey().replace('.', '/');
            return ResourceKey.create(Registries.LOOT_TABLE, Artifacts.id("entity_equipment/" + path));
        });
    }

    public static @Nullable LootTable getNonEmptyLootTable(MinecraftServer server, EntityType<?> entityType) {
        if (Artifacts.CONFIG != null && Artifacts.CONFIG.general.entityEquipmentChance.get() <= 0.0) {
            return null;
        }
        Boolean hasTable = HAS_TABLE_CACHE.get(entityType);
        if (Boolean.FALSE.equals(hasTable)) {
            return null;
        }
        ResourceKey<LootTable> key = getLootTableKey(entityType);
        LootTable table = server.reloadableRegistries().getLootTable(key);
        boolean nonEmpty = !table.equals(LootTable.EMPTY);
        if (hasTable == null) {
            HAS_TABLE_CACHE.put(entityType, nonEmpty);
        }
        return nonEmpty ? table : null;
    }

    public static void clear() {
        KEY_CACHE.clear();
        HAS_TABLE_CACHE.clear();
    }

    public static void clearPresenceCache() {
        HAS_TABLE_CACHE.clear();
    }
}
