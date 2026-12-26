package artifacts.component.ability;

import artifacts.config.value.Value;
import artifacts.config.value.ValueTypes;
import artifacts.registry.ModTags;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record CureEffects(Value<Boolean> enabled, Value<Integer> maxEffectDuration)
        implements EquipmentAbility, TickingAbility {

    public static final Codec<CureEffects> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ValueTypes.enabledField().forGetter(CureEffects::enabled),
            ValueTypes.DURATION.codec().fieldOf("duration").forGetter(CureEffects::maxEffectDuration)
    ).apply(instance, CureEffects::new));

    public static final StreamCodec<ByteBuf, CureEffects> STREAM_CODEC = StreamCodec.composite(
            ValueTypes.BOOLEAN.streamCodec(),
            CureEffects::enabled,
            ValueTypes.DURATION.streamCodec(),
            CureEffects::maxEffectDuration,
            CureEffects::new
    );

    @Override
    public boolean isNonCosmetic() {
        return enabled().get();
    }

    @Override
    public void wornTick(LivingEntity entity, boolean isOnCooldown, boolean isDisabled) {
        if (entity.level().isClientSide() || isDisabled || !isNonCosmetic()) {
            return;
        }
        Map<Holder<MobEffect>, MobEffectInstance> activeEffects = entity.getActiveEffectsMap();
        if (activeEffects.isEmpty()) {
            return;
        }

        int maxEffectDuration = maxEffectDuration().get() * 20;
        List<MobEffectInstance> toClamp = null;
        for (Map.Entry<Holder<MobEffect>, MobEffectInstance> entry : activeEffects.entrySet()) {
            Holder<MobEffect> effect = entry.getKey();
            MobEffectInstance instance = entry.getValue();
            if (effect.is(ModTags.ANTIDOTE_VESSEL_CANCELLABLE)
                    && !instance.endsWithin(maxEffectDuration)
                    && !instance.isInfiniteDuration()) {
                if (toClamp == null) {
                    toClamp = new ArrayList<>(2);
                }
                toClamp.add(instance);
            }
        }

        if (toClamp != null) {
            for (MobEffectInstance instance : toClamp) {
                Holder<MobEffect> effect = instance.getEffect();
                entity.removeEffectNoUpdate(effect);
                if (maxEffectDuration > 0) {
                    entity.addEffect(new MobEffectInstance(effect, maxEffectDuration, instance.getAmplifier(), instance.isAmbient(), instance.isVisible(), instance.showIcon()));
                }
            }
        }
    }
}
