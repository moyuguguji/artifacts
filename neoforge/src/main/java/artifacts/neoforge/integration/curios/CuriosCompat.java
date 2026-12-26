package artifacts.neoforge.integration.curios;

import artifacts.equipment.EquipmentSlotManager;
import artifacts.event.ArtifactHooks;
import artifacts.event.ArtifactTickCache;
import artifacts.integration.ModCompat;
import artifacts.item.WearableArtifactItem;
import artifacts.platform.PlatformServices;
import net.neoforged.neoforge.common.NeoForge;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

public class CuriosCompat {

    public static void setup() {
        if (!ModCompat.CCLAYER.isLoaded()) {
            EquipmentSlotManager.register(new CuriosSlotProvider());
        }
        PlatformServices.getPlatformHelper().addItemRegistryCallback(item -> {
            if (item instanceof WearableArtifactItem wearableArtifactItem) {
                CuriosApi.registerCurio(wearableArtifactItem, new WearableArtifactCurio(wearableArtifactItem));
            }
        });

        NeoForge.EVENT_BUS.addListener((CurioChangeEvent event) -> {
            if (event.getEntity() != null && !event.getEntity().level().isClientSide()) {
                ArtifactTickCache.invalidate(event.getEntity());
            }
            ArtifactHooks.onItemChanged(event.getEntity(), event.getFrom(), event.getTo());
        });
    }
}
