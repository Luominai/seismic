package luominai.seismic.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import luominai.seismic.Seismic;
import luominai.seismic.client.gui.MapScreen;
import luominai.seismic.network.ChunkScanC2SPacket;
import luominai.seismic.storage.ChunkScan;
import luominai.seismic.client.storage.MapChunk;
import luominai.seismic.client.storage.MapRegion;
import luominai.seismic.client.storage.MapStorage;
import luominai.seismic.network.ChunkScanS2CPacket;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class SeismicClient implements ClientModInitializer {
    public static final KeyMapping OPEN_MAP = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyview.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, KeyMapping.Category.MISC));
    public static final HashMap<ResourceKey<Level>, MapStorage> MAPS = new HashMap<>();
    public static Path saveFolderRoot = null;
    public static int numColors = 16;

	@Override
	public void onInitializeClient() {
		// This entrypoint is suitable for setting up client-specific logic, such as rendering.
        ClientPlayNetworking.registerGlobalReceiver(ChunkScanS2CPacket.ID, SeismicClient::handle);
        ClientTickEvents.END_CLIENT_TICK.register(SeismicClient::openMap);
        ClientChunkEvents.CHUNK_LOAD.register(SeismicClient::onChunkLoad);
        ClientPlayConnectionEvents.JOIN.register(SeismicClient::onJoin);
	}

    public static void onJoin(ClientPacketListener clientPacketListener, PacketSender packetSender, Minecraft minecraft) {
        // get the root folder. for integrated servers, we get the path to the world instance instead
        saveFolderRoot = minecraft.isLocalServer() ?
                minecraft.getSingleplayerServer().getWorldPath(LevelResource.ROOT) :
                minecraft.gameDirectory.toPath();

        try {
            Path skyviewDir = saveFolderRoot.resolve(Seismic.MOD_ID);
            Files.createDirectories(skyviewDir);
            for (Path dimDir : Files.list(skyviewDir).toList()) {
                String dimDirName = dimDir.getFileName().toString();
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, Identifier.parse(dimDirName));

                // iterate over the .dat files inside
                MapStorage map = MapStorage.loadFromFolder(dimDir);
                MAPS.put(dim, map);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void onChunkLoad(ClientLevel level, LevelChunk chunk) {
        ChunkPos pos = chunk.getPos();
        MapStorage map = getMap(level.dimension());
        // ask the server for info only if we don't already have it client side
        if (!map.containsChunkPos(pos.x(), pos.z())) {
            ClientPlayNetworking.send(new ChunkScanC2SPacket(new ArrayList<>(List.of(pos.pack())), level.dimension()));
        }
    }

    private static void handle(ChunkScanS2CPacket packet, ClientPlayNetworking.Context context) {
        MapStorage map = getMap(packet.dim);
        ChunkPos regionPos = new ChunkPos(packet.scan.pos.getRegionX(), packet.scan.pos.getRegionZ());
        MapRegion region = map.computeIfAbsent(regionPos, MapRegion::new);
        MapChunk chunk = region.computeIfAbsent(packet.scan.pos, MapChunk::new);
        chunk.scan = packet.scan;
        bake(region.textureResources.texture(), packet.scan);
    }

    public static int getColorFromHeight(int height, int minY, int maxY, int numColors) {
        int blocksPerBand = ((maxY - minY) / numColors);
        int band = (height - minY) / blocksPerBand;
        int value = (255 / numColors) * band;
        return ARGB.color(255, value, value, value);
    }

    public static void bake(GpuTexture atlus, ChunkScan scan) {
        NativeImage pixels = new NativeImage(16, 16, true);

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int y = scan.getHeightAtColumn(x, z);
                if (y == Integer.MIN_VALUE) {
                    continue;
                }
                BlockState block = scan.getBlockState(x, y, z);
                int color = getColorFromHeight(y, scan.minY, scan.maxY, numColors);
                pixels.setPixel(x, z, color);
            }
        }
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(
                atlus, pixels.getPixelBytes(),
                0, 0,
                scan.pos.getRegionLocalX() << 4, scan.pos.getRegionLocalZ() << 4,
                16, 16
        );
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