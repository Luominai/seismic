package luominai.seismic.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuTexture;
import luominai.seismic.Seismic;
import luominai.seismic.client.gui.MapScreen;
import luominai.seismic.client.mapping.MapRenderer;
import luominai.seismic.client.mapping.TopographicMapRenderer;
import luominai.seismic.network.ChunkScanC2SPacket;
import luominai.seismic.storage.ChunkScan;
import luominai.seismic.client.storage.MapChunk;
import luominai.seismic.client.storage.MapRegion;
import luominai.seismic.client.storage.MapStorage;
import luominai.seismic.network.ChunkScanS2CPacket;
import luominai.seismic.storage.Floor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class SeismicClient implements ClientModInitializer {
    public static final KeyMapping OPEN_MAP = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyview.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, KeyMapping.Category.MISC));
    public static final HashMap<ResourceKey<Level>, MapStorage> MAPS = new HashMap<>();
    public static Path saveFolderRoot = null;
    public static Minecraft server;

	@Override
	public void onInitializeClient() {
		// This entrypoint is suitable for setting up client-specific logic, such as rendering.
        ClientPlayNetworking.registerGlobalReceiver(ChunkScanS2CPacket.ID, SeismicClient::handle);
        ClientTickEvents.END_CLIENT_TICK.register(SeismicClient::openMap);
        ClientTickEvents.END_CLIENT_TICK.register(SeismicClient::exploreNearbyAsync);
        ClientChunkEvents.CHUNK_LOAD.register(SeismicClient::onChunkLoad);
        ClientPlayConnectionEvents.JOIN.register(SeismicClient::onJoin);
        ClientPlayConnectionEvents.DISCONNECT.register(SeismicClient::onDisconnect);
	}

    private static void exploreNearbyAsync(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || minecraft.player.tickCount % 10 != 0) {
            return;
        }
        CompletableFuture.runAsync(() -> exploreNearby(minecraft));
    }

    private static void exploreNearby(Minecraft minecraft) {
//        BlockPos playerPos = minecraft.player.getOnPos();
        Vec3 playerEyePos = minecraft.player.getEyePosition();
        ResourceKey<Level> dim = minecraft.player.level().dimension();
        MapStorage map = getMap(dim);
        double height = playerEyePos.y;
        int radius = 256;
        for (int x = (int) playerEyePos.x - radius; x < (int) playerEyePos.x + radius; x++) {
            for (int z = (int) playerEyePos.z - radius; z < (int) playerEyePos.z + radius; z++) {
                ChunkPos chunkPos = new ChunkPos(x >> 4, z >> 4);
                int relativeX = Math.floorMod(x, 16);
                int relativeZ = Math.floorMod(z, 16);
                MapChunk chunk = map.getChunk(chunkPos);

                if (chunk != null) {
                    ChunkScan scan = map.getChunk(chunkPos) == null ? null : map.getChunk(chunkPos).scan;

                    if (scan != null) {
                        Floor floor = scan.getFloor(relativeX, (int) playerEyePos.y, relativeZ);
                        if (floor != null && !floor.isDiscovered) {
                            for (int dy = 0; dy < 4; dy++) {
                                Vec3 blockPos = new Vec3(x, floor.height + dy, z);
                                if (!minecraft.level.getBlockState(BlockPos.containing(blockPos)).isAir()) {
                                    continue;
                                }
                                BlockHitResult hit = minecraft.level.clip(new ClipContext(playerEyePos, blockPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, minecraft.player));
                                if (hit.getType() == HitResult.Type.MISS) {
                                    floor.isDiscovered = true;
                                    chunk.isDirty = true;
                                    Seismic.LOGGER.info("discovered %s %s %s".formatted(x, floor.height, z));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void onDisconnect(ClientPacketListener clientPacketListener, Minecraft minecraft) {
        // save chunk data to disk
        MAPS.forEach((dim, map) -> {
            Path dimSubfolder = minecraft.isLocalServer() ?
                    saveFolderRoot.resolve(Seismic.MOD_ID).resolve("client").resolve(dim.identifier().getPath()) :
                    saveFolderRoot.resolve(Seismic.MOD_ID).resolve("client").resolve(minecraft.getCurrentServer().ip).resolve(dim.identifier().getPath());

            CompletableFuture.runAsync(() -> {
                MapStorage.saveToFolder(map, dimSubfolder);
                map.clear();
                Seismic.LOGGER.info("Saved chunks successfully for %s".formatted(dim.identifier().getPath()));
            });
        });
    }

    public static void onJoin(ClientPacketListener clientPacketListener, PacketSender packetSender, Minecraft minecraft) {
        SeismicClient.server = minecraft;
        // get the root folder. for integrated servers, we get the path to the world instance instead
        saveFolderRoot = minecraft.isLocalServer() ?
                minecraft.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize() :
                minecraft.gameDirectory.toPath();

        try {
            Path seismicDir = saveFolderRoot.resolve(Seismic.MOD_ID).resolve("client");
            Files.createDirectories(seismicDir);
            for (Path dimDir : Files.list(seismicDir).toList()) {
                String dimDirName = dimDir.getFileName().toString();
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, Identifier.parse(dimDirName));

                MapStorage map = MapStorage.loadFromFolder(dimDir);
                MAPS.put(dim, map);
                Seismic.LOGGER.info("Finished loading all stored chunks");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void onChunkLoad(ClientLevel level, LevelChunk chunk) {
        ChunkPos pos = chunk.getPos();
        MapStorage map = getMap(level.dimension());
        // ask the server for info only if we don't already have it client side
        if (!map.containsChunk(pos)) {
            ClientPlayNetworking.send(new ChunkScanC2SPacket(new ArrayList<>(List.of(pos.pack())), level.dimension()));
            Seismic.LOGGER.info("requesting %s".formatted(chunk.getPos()));
        }
    }

    private static void handle(ChunkScanS2CPacket packet, ClientPlayNetworking.Context context) {
        MapStorage map = getMap(packet.dim);
        ChunkPos regionPos = new ChunkPos(packet.scan.pos.getRegionX(), packet.scan.pos.getRegionZ());
        MapRegion region = map.computeIfAbsent(regionPos, MapRegion::new);
        MapChunk chunk = region.computeIfAbsent(packet.scan.pos, MapChunk::new);
        chunk.scan = packet.scan;
        Seismic.LOGGER.info("stored %s".formatted(chunk.pos));
    }

    public static BufferedImage toBufferedImage(NativeImage image) {
        BufferedImage buffered = new BufferedImage(image.getWidth(), image.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < image.getWidth(); x++) {
            for (int z = 0; z < image.getHeight(); z++) {
                int argb = image.getPixel(x, z);
                buffered.setRGB(x, z, argb);
            }
        }
        return buffered;
    }

    public static MapStorage getMap(ResourceKey<Level> dim) {
        return MAPS.computeIfAbsent(dim, key -> new MapStorage());
    }

    public static void openMap(Minecraft mc) {
        while (OPEN_MAP.consumeClick()) {
            mc.setScreenAndShow(new MapScreen());
        }
    }
}