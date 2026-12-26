package artifacts.network;

import artifacts.Artifacts;
import artifacts.config.value.ConfigValue;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public record SyncItemConfigsPacket(List<UpdateItemConfigPacket> entries) implements CustomPacketPayload {

    public static final Type<SyncItemConfigsPacket> TYPE = new Type<>(Artifacts.id("sync_item_configs"));

    public static final StreamCodec<ByteBuf, SyncItemConfigsPacket> CODEC =
            UpdateItemConfigPacket.CODEC.apply(ByteBufCodecs.list())
                    .map(SyncItemConfigsPacket::new, SyncItemConfigsPacket::entries);

    public static SyncItemConfigsPacket fromCurrentConfig() {
        List<UpdateItemConfigPacket> list = Artifacts.CONFIG.items.getValues().values().stream()
                .map(UpdateItemConfigPacket::new)
                .toList();
        return new SyncItemConfigsPacket(list);
    }

    void apply(NetworkHandler.PayloadContext context) {
        context.queue(() -> {
            for (UpdateItemConfigPacket entry : entries) {
                applyEntry(entry.value().getId(), entry.value());
            }
            Artifacts.LOGGER.debug("Received {} updated item config values from server", entries.size());
        });
    }

    private <T> void applyEntry(String key, ConfigValue<T> value) {
        ConfigValue<T> target = Artifacts.CONFIG.items.getValues(value.type()).get(key);
        if (target != null) {
            target.set(value.get());
        }
    }

    @Override
    public Type<SyncItemConfigsPacket> type() {
        return TYPE;
    }
}
