package artifacts.equipment;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class EquipmentSlotManager {

    private static final Set<EquipmentSlotProvider> SLOT_PROVIDERS = new LinkedHashSet<>();

    public static void register(EquipmentSlotProvider integration) {
        SLOT_PROVIDERS.add(integration);
    }

    protected static <T> T reduceEquipment(LivingEntity entity, T init, BiFunction<ItemStack, T, T> f) {
        for (EquipmentSlotProvider integration : SLOT_PROVIDERS) {
            init = integration.reduceEquipment(entity, init, f);
        }
        return init;
    }

    protected static boolean anyMatchEquipment(LivingEntity entity, Predicate<ItemStack> predicate) {
        for (EquipmentSlotProvider integration : SLOT_PROVIDERS) {
            if (integration.anyMatchEquipment(entity, predicate)) {
                return true;
            }
        }
        return false;
    }

    protected static void forEachEquipment(LivingEntity entity, Consumer<ItemStack> consumer) {
        for (EquipmentSlotProvider integration : SLOT_PROVIDERS) {
            integration.forEachEquipment(entity, consumer);
        }
    }

    public static boolean tryEquipAccessory(LivingEntity entity, ItemStack stack) {
        for (EquipmentSlotProvider integration : SLOT_PROVIDERS) {
            if (integration.tryEquipItem(entity, stack)) {
                return true;
            }
        }
        return false;
    }
}
