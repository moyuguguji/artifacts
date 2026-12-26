package artifacts.integration.minecraft;

import artifacts.equipment.EquipmentSlotProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class ArmorSlotProvider implements EquipmentSlotProvider {

    @Override
    public <T> T reduceEquipment(LivingEntity entity, T init, BiFunction<ItemStack, T, T> f) {
        for (ItemStack stack : entity.getArmorAndBodyArmorSlots()) {
            if (!stack.isEmpty()) {
                init = f.apply(stack, init);
            }
        }
        return init;
    }

    @Override
    public boolean anyMatchEquipment(LivingEntity entity, Predicate<ItemStack> predicate) {
        for (ItemStack stack : entity.getArmorAndBodyArmorSlots()) {
            if (!stack.isEmpty() && predicate.test(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void forEachEquipment(LivingEntity entity, Consumer<ItemStack> consumer) {
        for (ItemStack stack : entity.getArmorAndBodyArmorSlots()) {
            if (!stack.isEmpty()) {
                consumer.accept(stack);
            }
        }
    }

    @Override
    public boolean tryEquipItem(LivingEntity entity, ItemStack stack) {
        return false;
    }
}
