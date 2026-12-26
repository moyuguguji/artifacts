package artifacts.neoforge.event;

import artifacts.component.ability.ToolTierUpgrade;
import artifacts.equipment.EquipmentHelper;
import artifacts.event.ArtifactAttributeReconciler;
import artifacts.event.ArtifactHooks;
import artifacts.event.ArtifactTickCache;
import artifacts.event.DoubleJumpStateTracker;
import artifacts.loot.EntityEquipmentLootCache;
import artifacts.registry.ModDataComponents;
import artifacts.registry.ModTags;
import artifacts.util.TooltipHelper;
import be.florens.expandability.api.EventResult;
import be.florens.expandability.api.forge.LivingFluidCollisionEvent;
import be.florens.expandability.api.forge.PlayerSwimEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.AddAttributeTooltipsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.apache.commons.lang3.mutable.MutableInt;

import java.util.List;

public class ArtifactHooksNeoForge {

    public static void register() {
        if (ModList.get().isLoaded("expandability")) {
            NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onPlayerSwim);
            NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onAquaDashersFluidCollision);
        }
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ArtifactHooksNeoForge::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onEntityAdded);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onEntityRemoved);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onLivingEquipmentChange);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onPlayerChangedDimension);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onLivingUpdate);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onDrinkingHatItemUse);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onGoldenHookExperienceDrop);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onKittySlippersChangeTarget);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onDiggingClawsHarvestCheck);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::onBlockDrops);
        NeoForge.EVENT_BUS.addListener(ArtifactHooksNeoForge::addAttributeTooltips);
    }

    private static void onEntityAdded(EntityJoinLevelEvent event) {
        ArtifactHooks.onEntityAdded(event.getEntity());
    }

    private static void onEntityRemoved(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity living) {
            ArtifactTickCache.remove(living);
            DoubleJumpStateTracker.remove(living.getUUID());
        }
    }

    private static void onLivingEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide() && event.getSlot().isArmor()) {
            ArtifactTickCache.invalidate(entity);
        }
    }

    private static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ArtifactTickCache.invalidate(player);
            ArtifactAttributeReconciler.reconcilePlayerAttributes(player);
        }
    }

    private static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ArtifactTickCache.invalidate(player);
            ArtifactAttributeReconciler.reconcilePlayerAttributes(player);
        }
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        EntityEquipmentLootCache.clearPresenceCache();
        if (event.getPlayer() != null) {
            ArtifactTickCache.invalidate(event.getPlayer());
        } else {
            ArtifactTickCache.invalidateAll();
        }
    }

    private static void onLivingDamage(LivingDamageEvent.Pre event) {
        ArtifactHooks.onLivingDamaged(event.getEntity(), event.getSource(), event.getNewDamage());
    }

    private static void onLivingUpdate(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity entity) {
            onKittySlippersLivingUpdate(entity);
            ArtifactHooks.livingUpdate(entity);
        }
    }

    private static void onDrinkingHatItemUse(LivingEntityUseItemEvent.Start event) {
        event.setDuration(ArtifactHooks.modifyUseDuration(event.getDuration(), event.getItem(), event.getEntity()));
    }

    private static void onGoldenHookExperienceDrop(LivingExperienceDropEvent event) {
        int droppedXp = event.getDroppedExperience();
        int modifiedXp = ArtifactHooks.modifyExperience(droppedXp, event.getEntity(), event.getAttackingPlayer());
        event.setDroppedExperience(modifiedXp);
    }

    private static void onKittySlippersChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (event.getEntity().getType().is(ModTags.CREEPERS)
                && EquipmentHelper.hasAbilityActive(ModDataComponents.CREEPER_REPELLENT.get(), target, true)
        ) {
            event.setCanceled(true);
        }
    }

    private static void onKittySlippersLivingUpdate(LivingEntity entity) {
        if (!entity.level().isClientSide()
                && entity.getLastHurtByMob() != null
                && entity.getType().is(ModTags.CREEPERS)
                && EquipmentHelper.hasAbilityActive(ModDataComponents.CREEPER_REPELLENT.get(), entity.getLastHurtByMob(), true)
        ) {
            entity.setLastHurtByMob(null);
        }
    }

    private static void onDiggingClawsHarvestCheck(PlayerEvent.HarvestCheck event) {
        event.setCanHarvest(event.canHarvest() || ToolTierUpgrade.canHarvestWithTier(event.getEntity(), event.getTargetBlock()));
    }

    private static void onBlockDrops(BlockDropsEvent event) {
        List<ItemEntity> drops = event.getDrops();
        if (drops.isEmpty() || event.getBreaker() == null || !event.getState().is(ModTags.ORES)) {
            return;
        }
        MutableInt experience = new MutableInt(0);
        drops.forEach(itemEntity -> itemEntity.setItem(ArtifactHooks.applySmeltOresAbility(
                itemEntity.getItem(),
                event.getBreaker(),
                event.getState(),
                experience::add
        )));
        event.setDroppedExperience(event.getDroppedExperience() + experience.getValue());
    }

    private static void addAttributeTooltips(AddAttributeTooltipsEvent event) {
        if (!TooltipHelper.hasAnyAttributeTooltipComponent(event.getStack())) {
            return;
        }
        TooltipHelper.addAttributeTooltips(event::addTooltipLines, event.getStack(), event.getContext());
    }

    public static void onPlayerSwim(PlayerSwimEvent event) {
        if (event.getResult() == EventResult.PASS) {
            event.setResult(ArtifactHooks.onPlayerSwim(event.getEntity()));
        }
    }

    private static void onAquaDashersFluidCollision(LivingFluidCollisionEvent event) {
        if (ArtifactHooks.onFluidCollision(event.getEntity(), event.getFluidState())) {
            event.setColliding(true);
        }
    }
}
