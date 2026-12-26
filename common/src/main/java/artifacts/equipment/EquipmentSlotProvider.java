package artifacts.equipment;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;

public interface EquipmentSlotProvider {

    <T> T reduceEquipment(LivingEntity entity, T init, BiFunction<ItemStack, T, T> f);

    default boolean anyMatchEquipment(LivingEntity entity, Predicate<ItemStack> predicate) {
        return reduceEquipment(entity, Boolean.FALSE, (stack, matched) ->
                matched || (!stack.isEmpty() && predicate.test(stack))
        );
    }

    default void forEachEquipment(LivingEntity entity, Consumer<ItemStack> consumer) {
        reduceEquipment(entity, null, (stack, ignored) -> {
            if (!stack.isEmpty()) {
                consumer.accept(stack);
            }
            return null;
        });
    }

    boolean tryEquipItem(LivingEntity entity, ItemStack stack);

}
