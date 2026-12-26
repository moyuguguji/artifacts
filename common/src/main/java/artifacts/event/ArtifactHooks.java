package artifacts.event;

import artifacts.attribute.DynamicAttributeModifier;
import artifacts.component.SwimData;
import artifacts.component.ability.AttributeModifiers;
import artifacts.component.ability.PostDamageCooldown;
import artifacts.component.ability.TickingAbility;
import artifacts.component.ability.mobeffect.AttackEffects;
import artifacts.component.ability.mobeffect.EquipmentMobEffects;
import artifacts.component.ability.mobeffect.PostDamageEffects;
import artifacts.equipment.EquipmentHelper;
import artifacts.item.UmbrellaItem;
import artifacts.mixin.accessors.MobAccessor;
import artifacts.platform.PlatformServices;
import artifacts.registry.ModAttributes;
import artifacts.registry.ModDataComponents;
import artifacts.registry.ModTags;
import artifacts.util.DamageSourceHelper;
import be.florens.expandability.api.EventResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class ArtifactHooks {

    public static void livingUpdate(LivingEntity entity) {
        if (entity instanceof Player player) {
            if (player instanceof ServerPlayer serverPlayer) {
                DoubleJumpStateTracker.onServerTick(serverPlayer);
            }
            SwimData swimData = PlatformServices.getPlatformHelper().getSwimData(entity);
            if (swimData != null) {
                swimData.update(player);
            }
        }
        onItemTick(entity);
        DynamicAttributeModifier.tickModifiers(entity);
        if (!entity.onGround()) {
            UmbrellaItem.onLivingUpdate(entity);
        }
    }

    public static void onLivingDamaged(LivingEntity entity, DamageSource source, float amount) {
        absorbDamage(entity, source, amount);
        PostDamageEffects.onLivingDamaged(entity, source);

        PostDamageCooldown.onLivingDamaged(entity, source);
    }

    public static void onItemChanged(LivingEntity entity, ItemStack oldStack, ItemStack newStack) {
        if (onItemChangedWithoutRefresh(entity, oldStack, newStack)) {
            refreshTickingAbilities(entity);
        }
    }

    /**
     * Runs unequip cleanup for a changed item slot without refreshing the entity's ticking cache.
     * Returns true if the cache should be refreshed by the caller (allows batching across armor slots).
     */
    public static boolean onItemChangedWithoutRefresh(LivingEntity entity, ItemStack oldStack, ItemStack newStack) {
        if (entity.level().isClientSide() || ItemStack.matches(oldStack, newStack)) {
            return false;
        }

        boolean wasDisabled = oldStack.has(ModDataComponents.DISABLED_BY_TOGGLE.get());
        boolean isDisabled = newStack.has(ModDataComponents.DISABLED_BY_TOGGLE.get());
        boolean wasToggledOff = !wasDisabled && isDisabled;

        for (var type : ModDataComponents.TICKING_COMPONENTS) {
            TickingAbility oldAbility = oldStack.get(type.get());
            // Item was toggled off, does not have the ability, or the new ability is different
            if (oldAbility != null && oldAbility.isNonCosmetic()
                    && (wasToggledOff || !oldAbility.equals(newStack.get(type.get())))
            ) {
                if (oldAbility instanceof AttributeModifiers attrModifiers) {
                    for (AttributeModifiers.Entry entry : attrModifiers.entries()) {
                        if (entry.isNonCosmetic()
                                && !EquipmentHelper.hasActiveAttributeModifier(entity, entry.id(), oldStack)) {
                            entry.onUnequip(entity);
                        }
                    }
                } else if (oldAbility instanceof EquipmentMobEffects mobEffects) {
                    for (EquipmentMobEffects.Entry entry : mobEffects.entries()) {
                        if (entry.isNonCosmetic()
                                && !EquipmentHelper.hasActiveMobEffect(entity, entry.provider().mobEffect(), oldStack)) {
                            entry.onUnequip(entity);
                        }
                    }
                } else {
                    oldAbility.onUnequip(entity);
                }
            }
        }

        return true;
    }

    public static void refreshTickingAbilities(LivingEntity entity) {
        ArtifactTickCache.refreshTickingAbilities(entity);
    }

    public static void onItemTick(LivingEntity entity) {
        ArtifactTickCache.tickServerEntity(entity);
    }

    public static void onAttackBurningLivingHurt(LivingEntity entity, DamageSource damageSource) {
        LivingEntity attacker = DamageSourceHelper.getAttacker(damageSource);
        if (attacker != null && DamageSourceHelper.isMeleeAttack(damageSource) && !entity.fireImmune()) {
            int duration = (int) attacker.getAttributeValue(ModAttributes.ATTACK_BURNING_DURATION);
            if (duration > 0) {
                entity.igniteForSeconds(duration);
            }
        }
    }

    public static void doPostAttackEffects(LivingEntity entity, DamageSource damageSource) {
        EquipmentHelper.iterateAbilities(ModDataComponents.RETALIATION_EFFECTS.get(), entity, true, true,
                (ability, stack) -> ability.onLivingHurt(entity, stack, damageSource)
        );

        AttackEffects.onLivingHurt(entity, damageSource);
        onAttackBurningLivingHurt(entity, damageSource);
    }

    public static void onEntityAdded(Entity entity) {
        if (entity instanceof LivingEntity livingEntity) {
            refreshTickingAbilities(livingEntity);
        }
        if (entity instanceof PathfinderMob creeper && creeper.getType().is(ModTags.CREEPERS)) {
            Predicate<LivingEntity> predicate = target -> EquipmentHelper.hasAbilityActive(ModDataComponents.CREEPER_REPELLENT.get(), target, true);
            ((MobAccessor) creeper).getGoalSelector().addGoal(3,
                    new AvoidEntityGoal<>(creeper, Player.class, predicate, 6, 1, 1.3, EntitySelector.NO_CREATIVE_OR_SPECTATOR::test)
            );
        }
    }

    public static void onPlaySoundAtEntity(LivingEntity entity, float volume, float pitch) {
        EquipmentHelper.iterateComponents(ModDataComponents.HURT_SOUND.get(), entity, (stack, ability) -> {
            if (ability.enabled().get()) {
                entity.playSound(ability.soundEvent().value(), volume, pitch);
            }
        });
    }

    public static ItemStack applySmeltOresAbility(ItemStack original, @Nullable Entity entity, @Nullable BlockState state, Consumer<Integer> experienceConsumer) {
        if (state != null
                && entity instanceof LivingEntity livingEntity
                && state.is(ModTags.ORES)
                && original.is(ModTags.RAW_MATERIALS)
                && EquipmentHelper.hasAbilityActive(ModDataComponents.AUTO_SMELT.get(), livingEntity, true)
        ) {
            Optional<RecipeHolder<SmeltingRecipe>> recipe = livingEntity.level()
                    .getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(original), livingEntity.level());
            if (recipe.isPresent()) {
                ItemStack smeltingResult = recipe.get().value().getResultItem(livingEntity.level().registryAccess());
                if (!smeltingResult.isEmpty()) {
                    experienceConsumer.accept(getExperience(recipe.get().value().getExperience()));
                    return smeltingResult.copyWithCount(smeltingResult.getCount() * original.getCount());
                }
            }
        }
        return original;
    }

    private static int getExperience(float experience) {
        int amount = Mth.floor(experience);
        if (Math.random() < Mth.frac(experience)) {
            amount++;
        }
        return amount;
    }

    public static int modifyUseDuration(int originalDuration, ItemStack item, LivingEntity entity) {
        if (originalDuration <= 0) {
            return originalDuration;
        }
        if (item.getUseAnimation() == UseAnim.EAT) {
            return (int) Math.max(1, Math.round(originalDuration / entity.getAttributeValue(ModAttributes.EATING_SPEED)));
        } else if (item.getUseAnimation() == UseAnim.DRINK) {
            return (int) Math.max(1, Math.round(originalDuration / entity.getAttributeValue(ModAttributes.DRINKING_SPEED)));
        }
        return originalDuration;
    }

    public static int modifyExperience(int originalXp, LivingEntity entity, Player attacker) {
        if (attacker == null || entity instanceof Player || originalXp <= 0 || !attacker.getAttributes().hasAttribute(ModAttributes.ENTITY_EXPERIENCE)) {
            return originalXp;
        }

        double multiplier = attacker.getAttributeValue(ModAttributes.ENTITY_EXPERIENCE);
        int droppedXp = (int) Math.round(originalXp * multiplier);
        return Math.max(0, droppedXp);
    }

    public static void absorbDamage(LivingEntity entity, DamageSource damageSource, float amount) {
        LivingEntity attacker = DamageSourceHelper.getAttacker(damageSource);
        if (attacker != null && DamageSourceHelper.isMeleeAttack(damageSource)) {
            EquipmentHelper.iterateAbilities(ModDataComponents.DAMAGE_ABSORPTION.get(), attacker, true, true, (ability, stack) -> {
                double absorptionRatio = ability.absorptionRatio().get();
                double maxHealthAbsorbed = ability.maxDamageAbsorbed().get();

                float damageDealt = Math.min(amount, entity.getHealth());
                float damageAbsorbed = (float) Math.min(maxHealthAbsorbed, absorptionRatio * damageDealt);

                if (damageAbsorbed > 0 && ability.absorptionChance().get() > entity.getRandom().nextDouble()) {
                    attacker.heal(damageAbsorbed);
                }
            });
        }
    }

    @SuppressWarnings("deprecation")
    public static float getModifiedFriction(float friction, LivingEntity entity, Block block) {
        if (friction > 0.6F && block.builtInRegistryHolder().is(BlockTags.ICE)) {
            double slipperinessReduction = entity.getAttributeValue(ModAttributes.SLIP_RESISTANCE);
            if (slipperinessReduction != 0.0) {
                return Mth.lerp((float) slipperinessReduction, friction, 0.6F);
            }
        }
        return friction;
    }

    public static void applyBoneMealAfterEating(LivingEntity entity, FoodProperties properties) {
        if (!entity.level().isClientSide()
                && EquipmentHelper.hasAbilityActive(ModDataComponents.POST_EATING_PLANT_GROWTH.get(), entity, true)
                && properties.nutrition() > 0
                && !properties.canAlwaysEat()
                && entity.onGround()
                && entity.getBlockStateOn().is(ModTags.ROOTED_BOOTS_GRASS)
        ) {
            BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), entity.level(), entity.getOnPos());
        }
    }

    public static EventResult onPlayerSwim(Player player) {
        SwimData swimData = PlatformServices.getPlatformHelper().getSwimData(player);
        if (swimData != null) {
            if (swimData.isSwimming()) {
                return EventResult.SUCCESS;
            } else if (EquipmentHelper.hasAbilityActive(ModDataComponents.SINKING.get(), player, true)) {
                return EventResult.FAIL;
            }
        }
        return EventResult.PASS;
    }

    public static boolean onFluidCollision(LivingEntity entity, FluidState fluidState) {
        SwimData swimData = PlatformServices.getPlatformHelper().getSwimData(entity);
        if (swimData == null || swimData.isWet() || swimData.isSwimming()) {
            return false;
        }
        return EquipmentHelper.hasAbilityActive(ModDataComponents.FLUID_COLLISION.get(), entity, true, ability ->
                ability.matchesFluid(fluidState) && ability.condition().test(entity)
        );
    }
}
