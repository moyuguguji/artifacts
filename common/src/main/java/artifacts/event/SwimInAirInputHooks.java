package artifacts.event;

import artifacts.component.SwimData;
import artifacts.component.ability.SwimInAir;
import artifacts.platform.PlatformServices;
import artifacts.registry.ModKeyMappings;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

public class SwimInAirInputHooks {

    private static boolean wasSwimKeyDown;
    private static boolean wasDedicatedKeyDown;

    public static void onClientTick(Minecraft instance) {
        LocalPlayer player = instance.player;
        // noinspection ConstantValue
        if (player != null && player.input != null) {
            handleSwimInAirInput(player);
        }
    }

    private static void handleSwimInAirInput(Player player) {
        SwimData swimData = PlatformServices.getPlatformHelper().getSwimData(player);
        if (swimData == null) {
            return;
        }

        KeyMapping activeKey = ModKeyMappings.getHeliumFlamingoKey();
        boolean isSwimKeyDown = activeKey.isDown();
        boolean isSwimKeyPressed = isSwimKeyDown && !wasSwimKeyDown;
        wasSwimKeyDown = isSwimKeyDown;

        KeyMapping dedicatedKey = ModKeyMappings.getDedicatedHeliumFlamingoKey();
        if (dedicatedKey != null) {
            boolean dedicatedDown = dedicatedKey.isDown();
            if (dedicatedDown && !wasDedicatedKeyDown) {
                isSwimKeyPressed = true;
            }
            wasDedicatedKeyDown = dedicatedDown;

            if (dedicatedKey != Minecraft.getInstance().options.keySprint) {
                while (dedicatedKey.consumeClick()) {
                    isSwimKeyPressed = true;
                }
            }
        }

        if (isSwimKeyPressed) {
            if (swimData.isSwimming() ? player.isSwimming() : SwimInAir.canSwim(player)) {
                swimData.toggleSwimming(player);
                swimData.syncSwimming(player);
            }
        }
    }
}
