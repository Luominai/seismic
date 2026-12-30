package luominai.seismic.network;

import io.netty.buffer.ByteBuf;
import luominai.seismic.Seismic;
import luominai.seismic.storage.ChunkScan;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public class ChunkScanS2CPacket implements CustomPacketPayload {
    public static final Identifier CHUNK_SCAN_S2C_PAYLOAD_ID = Identifier.fromNamespaceAndPath(Seismic.MOD_ID, "chunk_scan_s2c");
    public static final CustomPacketPayload.Type<ChunkScanS2CPacket> ID = new CustomPacketPayload.Type<>(CHUNK_SCAN_S2C_PAYLOAD_ID);
    public static final StreamCodec<RegistryFriendlyByteBuf, ChunkScanS2CPacket> STREAM_CODEC = StreamCodec.of(ChunkScanS2CPacket::encode, ChunkScanS2CPacket::decode);
    public ChunkScan scan;
    public ResourceKey<Level> dim;

    public ChunkScanS2CPacket(ChunkScan scan, ResourceKey<Level> dim) {
        this.scan = scan;
        this.dim = dim;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return ID; }
    public static void encode(RegistryFriendlyByteBuf buf, ChunkScanS2CPacket packet) {
        ChunkScan.encode(buf, packet.scan);
        ResourceKey.streamCodec(Registries.DIMENSION).encode(buf, packet.dim);
    }
    public static ChunkScanS2CPacket decode(RegistryFriendlyByteBuf buf) {
        return new ChunkScanS2CPacket(
                ChunkScan.decode(buf),
                ResourceKey.streamCodec(Registries.DIMENSION).decode(buf)
        );
    }
}
