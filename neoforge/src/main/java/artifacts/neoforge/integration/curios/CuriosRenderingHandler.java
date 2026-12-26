package artifacts.neoforge.integration.curios;

import artifacts.client.item.renderer.ArtifactRenderer;
import artifacts.client.item.renderer.GloveArtifactRenderer;
import artifacts.equipment.client.EquipmentRenderingHandler;
import artifacts.item.WearableArtifactItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class CuriosRenderingHandler implements EquipmentRenderingHandler {

    private int cachedPlayerId = Integer.MIN_VALUE;
    private int cachedPlayerIdentity = 0;
    private int cachedTick = Integer.MIN_VALUE;
    private List<GloveEntry> cachedMainHand = List.of();
    private List<GloveEntry> cachedOffHand = List.of();

    @Override
    public void registerArtifactRenderer(Item item, Supplier<ArtifactRenderer> rendererSupplier) {
        CuriosRendererRegistry.register(item, () -> new ArtifactCurioRenderer(rendererSupplier.get()));
    }

    @Override
    public @Nullable ArtifactRenderer getArtifactRenderer(Item item) {
        Optional<ICurioRenderer> renderer = CuriosRendererRegistry.getRenderer(item);
        if (renderer.isPresent() && renderer.get() instanceof ArtifactCurioRenderer artifactTrinketRenderer) {
            return artifactTrinketRenderer.renderer();
        }
        return null;
    }

    @Override
    public void renderArm(PoseStack matrixStack, MultiBufferSource buffer, int light, AbstractClientPlayer player, HumanoidArm side) {
        int id = player.getId();
        int identity = System.identityHashCode(player);
        int tick = player.tickCount;
        if (id != cachedPlayerId || identity != cachedPlayerIdentity || tick != cachedTick) {
            refreshGloveCache(player);
            cachedPlayerId = id;
            cachedPlayerIdentity = identity;
            cachedTick = tick;
        }
        InteractionHand hand = side == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        List<GloveEntry> gloves = hand == InteractionHand.MAIN_HAND ? cachedMainHand : cachedOffHand;
        for (int i = 0; i < gloves.size(); i++) {
            GloveEntry entry = gloves.get(i);
            entry.renderer().renderFirstPersonArm(matrixStack, buffer, light, player, side, entry.hasFoil());
        }
    }

    private void refreshGloveCache(AbstractClientPlayer player) {
        List<GloveEntry> main = null;
        List<GloveEntry> off = null;
        var optHandler = CuriosApi.getCuriosInventory(player);
        if (optHandler.isPresent()) {
            for (ICurioStacksHandler stacksHandler : optHandler.get().getCurios().values()) {
                if (stacksHandler == null) {
                    continue;
                }
                IDynamicStackHandler stacks = stacksHandler.getStacks();
                IDynamicStackHandler cosmeticStacks = stacksHandler.getCosmeticStacks();
                NonNullList<Boolean> renders = stacksHandler.getRenders();
                int slotCount = stacks.getSlots();
                for (int slot = 0; slot < slotCount; slot++) {
                    ItemStack stack = cosmeticStacks.getStackInSlot(slot);
                    if (stack.isEmpty() && renders.size() > slot && Boolean.TRUE.equals(renders.get(slot))) {
                        stack = stacks.getStackInSlot(slot);
                    }
                    if (!stack.isEmpty() && stack.getItem() instanceof WearableArtifactItem) {
                        GloveArtifactRenderer renderer = GloveArtifactRenderer.getGloveRenderer(stack);
                        if (renderer != null) {
                            GloveEntry entry = new GloveEntry(renderer, stack.hasFoil());
                            if ((slot & 1) == 0) {
                                if (main == null) {
                                    main = new ArrayList<>(2);
                                }
                                main.add(entry);
                            } else {
                                if (off == null) {
                                    off = new ArrayList<>(2);
                                }
                                off.add(entry);
                            }
                        }
                    }
                }
            }
        }
        cachedMainHand = main == null ? List.of() : main;
        cachedOffHand = off == null ? List.of() : off;
    }

    private record GloveEntry(GloveArtifactRenderer renderer, boolean hasFoil) {
    }

    public record ArtifactCurioRenderer(ArtifactRenderer renderer) implements ICurioRenderer {

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slotContext, PoseStack poseStack, RenderLayerParent<T, M> renderLayerParent, MultiBufferSource multiBufferSource, int light, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            renderer.renderVisible(stack, slotContext.entity(), slotContext.index(), poseStack, multiBufferSource, light, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
        }
    }
}
