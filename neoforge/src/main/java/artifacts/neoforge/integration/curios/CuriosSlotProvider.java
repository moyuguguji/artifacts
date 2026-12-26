package artifacts.neoforge.integration.curios;

import artifacts.equipment.EquipmentSlotProvider;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class CuriosSlotProvider implements EquipmentSlotProvider {

    private static boolean isSlotActive(NonNullList<Boolean> activeStates, int index) {
        return activeStates.size() <= index || Boolean.TRUE.equals(activeStates.get(index));
    }

    @Override
    public <T> T reduceEquipment(LivingEntity entity, T init, BiFunction<ItemStack, T, T> f) {
        Optional<ICuriosItemHandler> itemHandler = CuriosApi.getCuriosInventory(entity);
        if (itemHandler.isPresent()) {
            for (ICurioStacksHandler stacksHandler : itemHandler.get().getCurios().values()) {
                IDynamicStackHandler stacks = stacksHandler.getStacks();
                NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();
                int slotCount = stacks.getSlots();
                for (int i = 0; i < slotCount; i++) {
                    if (!isSlotActive(activeStates, i)) {
                        continue;
                    }
                    ItemStack item = stacks.getStackInSlot(i);
                    if (!item.isEmpty()) {
                        init = f.apply(item, init);
                    }
                }
            }
        }
        return init;
    }

    @Override
    public boolean anyMatchEquipment(LivingEntity entity, Predicate<ItemStack> predicate) {
        Optional<ICuriosItemHandler> itemHandler = CuriosApi.getCuriosInventory(entity);
        if (itemHandler.isPresent()) {
            for (ICurioStacksHandler stacksHandler : itemHandler.get().getCurios().values()) {
                IDynamicStackHandler stacks = stacksHandler.getStacks();
                NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();
                int slotCount = stacks.getSlots();
                for (int i = 0; i < slotCount; i++) {
                    if (!isSlotActive(activeStates, i)) {
                        continue;
                    }
                    ItemStack item = stacks.getStackInSlot(i);
                    if (!item.isEmpty() && predicate.test(item)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public void forEachEquipment(LivingEntity entity, Consumer<ItemStack> consumer) {
        Optional<ICuriosItemHandler> itemHandler = CuriosApi.getCuriosInventory(entity);
        if (itemHandler.isPresent()) {
            for (ICurioStacksHandler stacksHandler : itemHandler.get().getCurios().values()) {
                IDynamicStackHandler stacks = stacksHandler.getStacks();
                NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();
                int slotCount = stacks.getSlots();
                for (int i = 0; i < slotCount; i++) {
                    if (!isSlotActive(activeStates, i)) {
                        continue;
                    }
                    ItemStack item = stacks.getStackInSlot(i);
                    if (!item.isEmpty()) {
                        consumer.accept(item);
                    }
                }
            }
        }
    }

    @Override
    public boolean tryEquipItem(LivingEntity entity, ItemStack stack) {
        Optional<ICuriosItemHandler> optional = CuriosApi.getCuriosInventory(entity);
        if (optional.isPresent()) {
            ICuriosItemHandler handler = optional.get();
            for (Map.Entry<String, ICurioStacksHandler> entry : handler.getCurios().entrySet()) {
                ICurioStacksHandler stacksHandler = entry.getValue();
                IDynamicStackHandler stacks = stacksHandler.getStacks();
                NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();
                int slotCount = stacks.getSlots();
                for (int i = 0; i < slotCount; i++) {
                    if (!isSlotActive(activeStates, i)) {
                        continue;
                    }
                    SlotContext slotContext = new SlotContext(entry.getKey(), entity, i, false, true);
                    //noinspection ConstantConditions
                    if (CuriosApi.isStackValid(slotContext, stack) && stacks.getStackInSlot(i).isEmpty()) {
                        stacks.setStackInSlot(i, stack);
                        return true;
                    }
                }
            }
        }
        return false;
    }

}
