package luominai.seismic;

import luominai.seismic.commands.ScanChunkCommand;
import luominai.seismic.network.ChunkScanC2SPacket;
import luominai.seismic.network.ChunkScanS2CPacket;
import luominai.seismic.storage.ChunkScan;
import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class Seismic implements ModInitializer {
	public static final String MOD_ID = "seismic";
    public static final Map<ResourceKey<Level>, ChunkScanner> SCANNERS = new HashMap<>();
    public static MinecraftServer server = null;
    public static HashMap<ChunkPos, ChunkScan> TERRAIN_SCANS = new HashMap<>();
    public static HashMap<ChunkPos, ChunkScan> FULL_SCANS = new HashMap<>();

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("Hello Fabric world!");
        CommandRegistrationCallback.EVENT.register(ScanChunkCommand::register);
        PayloadTypeRegistry.clientboundPlay().register(ChunkScanS2CPacket.ID, ChunkScanS2CPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ChunkScanC2SPacket.ID, ChunkScanC2SPacket.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ChunkScanC2SPacket.ID, Seismic::handle);
        ServerLifecycleEvents.SERVER_STARTED.register(Seismic::onServerStart);
        ServerLifecycleEvents.SERVER_STOPPED.register(Seismic::onServerStop);
        ServerLevelEvents.LOAD.register(Seismic::onLevelLoad);
	}

    public static ChunkScanner getScanner(ResourceKey<Level> dim) {
        return SCANNERS.computeIfAbsent(dim, key -> new ChunkScanner(server.getLevel(dim)));
    }
    private static void handle(ChunkScanC2SPacket packet, ServerPlayNetworking.Context context) {
        for (Long packedChunkPos : packet.positions) {
            ChunkPos pos = ChunkPos.unpack(packedChunkPos);
            // I tried this with computeIfAbsent, but it sometimes gave ConcurrentModificationException
            // my guess is that as while the mapping function is computed, it's possible for new chunks to be
            // added by the mixin, since chunk generation occurs asynchronously
            ChunkScan scan = TERRAIN_SCANS.containsKey(pos) ?
                    TERRAIN_SCANS.get(pos) :
                    getScanner(packet.dim).scanChunk(pos.x(), pos.z());
            ChunkScanS2CPacket response = new ChunkScanS2CPacket(scan, packet.dim);
            ServerPlayNetworking.send(context.player(), response);
        }
    }
    private static void onServerStart(MinecraftServer minecraftServer) { server = minecraftServer; }
    private static void onServerStop(MinecraftServer minecraftServer) {
        server = null;
        TERRAIN_SCANS.clear();
    }
    private static void onLevelLoad(MinecraftServer minecraftServer, ServerLevel level) {
        SCANNERS.computeIfAbsent(level.dimension(), key -> new ChunkScanner(level));
    }
	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
