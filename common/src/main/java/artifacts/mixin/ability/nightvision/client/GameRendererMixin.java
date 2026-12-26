package artifacts.mixin.ability.nightvision.client;

import artifacts.equipment.EquipmentHelper;
import artifacts.registry.ModDataComponents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Unique
    private static int artifacts$cachedNvEntityId = Integer.MIN_VALUE;

    @Unique
    private static int artifacts$cachedNvIdentity = 0;

    @Unique
    private static int artifacts$cachedNvTick = Integer.MIN_VALUE;

    @Unique
    private static double artifacts$cachedNvScale = 0.0;

    @ModifyReturnValue(method = "getNightVisionScale", at = @At("RETURN"))
    private static float getNightVisionScale(float original, LivingEntity entity, float f) {
        MobEffectInstance effect = entity.getEffect(MobEffects.NIGHT_VISION);
        if (effect == null || !effect.endsWithin(12 * 20)) {
            return original;
        }
        int id = entity.getId();
        int identity = System.identityHashCode(entity);
        int tick = entity.tickCount;
        double scale;
        if (id == artifacts$cachedNvEntityId && identity == artifacts$cachedNvIdentity && tick == artifacts$cachedNvTick) {
            scale = artifacts$cachedNvScale;
        } else {
            scale = EquipmentHelper.reduceComponents(ModDataComponents.REDUCED_NIGHT_VISION.get(), entity, 0D,
                    (prefix, stack, component) -> stack.has(ModDataComponents.DISABLED_BY_TOGGLE.get())
                            ? prefix
                            : Math.max(component.get(), prefix)
            );
            artifacts$cachedNvEntityId = id;
            artifacts$cachedNvIdentity = identity;
            artifacts$cachedNvTick = tick;
            artifacts$cachedNvScale = scale;
        }
        if (scale == 0) {
            return original;
        }
        return Mth.lerp(Math.max(0, effect.getDuration() - f - 11 * 20) / (12 * 20 - 11 * 20), (float) scale, original);
    }
}
