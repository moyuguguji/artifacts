package artifacts;

import artifacts.component.ability.EntityCondition;
import artifacts.component.ability.mobeffect.MobEffectProvider;
import artifacts.config.value.Value;
import artifacts.event.ArtifactTickCache;
import artifacts.event.DoubleJumpStateTracker;
import artifacts.loot.EntityEquipmentLootCache;
import artifacts.mixin.accessors.AttributeMapAccessor;
import artifacts.mixin.accessors.ItemCooldownsAccessor;
import artifacts.registry.ModItems;
import artifacts.util.TooltipHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ArtifactsForkVerificationTest {

    @Test
    void entityEquipmentLootCacheReturnsSameKeyInstance() {
        var first = EntityEquipmentLootCache.getLootTableKey(EntityType.ZOMBIE);
        var second = EntityEquipmentLootCache.getLootTableKey(EntityType.ZOMBIE);
        assertSame(first, second);
    }

    @Test
    void tooltipFastGuardMatchesExpectedItems() {
        assertFalse(TooltipHelper.hasAnyAttributeTooltipComponent(new ItemStack(Items.STONE)));
        assertTrue(TooltipHelper.hasAnyAttributeTooltipComponent(new ItemStack(ModItems.POWER_GLOVE.value())));
    }

    @Test
    void itemCooldownsAccessorReadsEmptyMap() {
        ItemCooldowns cooldowns = new ItemCooldowns();
        assertTrue(((ItemCooldownsAccessor) cooldowns).artifacts$getCooldowns().isEmpty());
    }

    @Test
    void attributeMapAccessorIncludesNonSyncableAttributes() {
        AttributeSupplier supplier = AttributeSupplier.builder()
                .add(Attributes.MAX_HEALTH)
                .add(Attributes.ATTACK_DAMAGE)
                .add(Attributes.KNOCKBACK_RESISTANCE)
                .build();
        AttributeMap map = new AttributeMap(supplier);
        map.getInstance(Attributes.MAX_HEALTH);
        map.getInstance(Attributes.ATTACK_DAMAGE);
        map.getInstance(Attributes.KNOCKBACK_RESISTANCE);

        var attributes = ((AttributeMapAccessor) map).artifacts$getAttributes();
        assertTrue(attributes.containsKey(Attributes.MAX_HEALTH));
        assertTrue(attributes.containsKey(Attributes.ATTACK_DAMAGE));
        assertTrue(attributes.containsKey(Attributes.KNOCKBACK_RESISTANCE));
    }

    @Test
    void mobEffectProviderDurationIsInTicks() {
        MobEffectProvider provider = new MobEffectProvider(
                MobEffects.NIGHT_VISION,
                Value.of(1),
                Value.of(10),
                Value.of(false),
                Value.of(false),
                EntityCondition.ALWAYS
        );
        assertEquals(10 * 20 + 19, provider.getDuration(1));
    }

    @Test
    void cachesAndTrackersClearCleanly() {
        UUID id = UUID.randomUUID();
        assertDoesNotThrow(() -> {
            DoubleJumpStateTracker.remove(id);
            DoubleJumpStateTracker.clearAll();
            ArtifactTickCache.clearAll();
            EntityEquipmentLootCache.clear();
        });
    }
}
