package luominai.seismic.network;

import io.netty.buffer.ByteBuf;
import luominai.seismic.Seismic;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.List;

public class ChunkScanC2SPacket implements CustomPacketPayload {
    public static final Identifier CHUNK_SCAN_C2S_PACKET = Identifier.fromNamespaceAndPath(Seismic.MOD_ID, "chunk_scan_c2s");
    public static final CustomPacketPayload.Type<ChunkScanC2SPacket> ID = new CustomPacketPayload.Type<>(CHUNK_SCAN_C2S_PACKET);
    public static final StreamCodec<ByteBuf, ChunkScanC2SPacket> STREAM_CODEC = StreamCodec.of(ChunkScanC2SPacket::encode, ChunkScanC2SPacket::decode);
    public List<Long> positions;
    public ResourceKey<Level> dim;

    public ChunkScanC2SPacket(List<Long> positions, ResourceKey<Level> dim) {
        this.positions = positions;
        this.dim = dim;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return ID; }
    public static void encode(ByteBuf buf, ChunkScanC2SPacket packet) {
        ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).encode(buf, packet.positions);
        ResourceKey.streamCodec(Registries.DIMENSION).encode(buf, packet.dim);
    }
    public static ChunkScanC2SPacket decode(ByteBuf buf) {
        return new ChunkScanC2SPacket(
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).decode(buf),
                ResourceKey.streamCodec(Registries.DIMENSION).decode(buf)
        );
    }
}
