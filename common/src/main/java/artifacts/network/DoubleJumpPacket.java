package artifacts.network;

import artifacts.Artifacts;
import artifacts.component.ability.DoubleJump;
import artifacts.equipment.EquipmentHelper;
import artifacts.event.DoubleJumpStateTracker;
import artifacts.registry.ModDataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public record DoubleJumpPacket() implements CustomPacketPayload {

    public static final Type<DoubleJumpPacket> TYPE = new Type<>(Artifacts.id("double_jump"));

    public static final StreamCodec<FriendlyByteBuf, DoubleJumpPacket> CODEC = StreamCodec.unit(new DoubleJumpPacket());

    void apply(NetworkHandler.PayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            context.queue(() -> {
                if (EquipmentHelper.hasAbilityActive(ModDataComponents.DOUBLE_JUMP.get(), player, true)
                        && DoubleJumpStateTracker.tryConsumeAirJump(player)) {
                    DoubleJump.jump(player);
                    ParticleOptions particleType = player.isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.POOF;
                    player.serverLevel().sendParticles(
                            particleType,
                            player.getX(),
                            player.getY(),
                            player.getZ(),
                            20,
                            0.25,
                            0.1,
                            0.25,
                            0.15
                    );
                }
            });
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
