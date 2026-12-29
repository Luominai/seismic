package luominai.seismic.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuTexture;
import luominai.seismic.Seismic;
import luominai.seismic.client.gui.MapScreen;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class SeismicClient implements ClientModInitializer {
    public static final KeyMapping OPEN_MAP = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyview.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, KeyMapping.Category.MISC));
    public static final HashMap<ResourceKey<Level>, MapStorage> MAPS = new HashMap<>();
    public static Path saveFolderRoot = null;
    public static int numColors = 24;
    public static int blocksPerBand = 16;
    public static int valueFloor = 32;
    public static int valueCeil = 223;
    public static Minecraft server;

	@Override
	public void onInitializeClient() {
		// This entrypoint is suitable for setting up client-specific logic, such as rendering.
        ClientPlayNetworking.registerGlobalReceiver(ChunkScanS2CPacket.ID, SeismicClient::handle);
        ClientTickEvents.END_CLIENT_TICK.register(SeismicClient::openMap);
        ClientChunkEvents.CHUNK_LOAD.register(SeismicClient::onChunkLoad);
        ClientPlayConnectionEvents.JOIN.register(SeismicClient::onJoin);
        ClientPlayConnectionEvents.DISCONNECT.register(SeismicClient::onDisconnect);
	}

    private static void onDisconnect(ClientPacketListener clientPacketListener, Minecraft minecraft) {
        // save chunk data to disk
        MAPS.forEach((dim, map) -> {
            Path dimSubfolder = minecraft.isLocalServer() ?
                    saveFolderRoot.resolve(Seismic.MOD_ID).resolve(dim.identifier().getPath()) :
                    saveFolderRoot.resolve(Seismic.MOD_ID).resolve(minecraft.getCurrentServer().ip).resolve(dim.identifier().getPath());

            CompletableFuture.runAsync(() -> {
                MapStorage.saveToFolder(map, dimSubfolder);
                map.clear();
                Seismic.LOGGER.info("Saved chunks successfully for %s".formatted(dim.identifier().getPath()));
            });
            // clear map data so it doesn't carry over between worlds
            // note: we don't clear SkyviewClient.MAPS. This means there are still entries in the map for each dimension
            // but the MapStorage objects in those classes have empty data and texture hashmaps
            // keeping those empty entries means we don't need to allocate new Hashmaps when switching worlds
        });
    }

    public static void onJoin(ClientPacketListener clientPacketListener, PacketSender packetSender, Minecraft minecraft) {
        SeismicClient.server = minecraft;
        // get the root folder. for integrated servers, we get the path to the world instance instead
        saveFolderRoot = minecraft.isLocalServer() ?
                minecraft.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize() :
                minecraft.gameDirectory.toPath();

        try {
            Path seismicDir = saveFolderRoot.resolve(Seismic.MOD_ID);
            Files.createDirectories(seismicDir);
            for (Path dimDir : Files.list(seismicDir).toList()) {
                String dimDirName = dimDir.getFileName().toString();
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, Identifier.parse(dimDirName));

                MapStorage map = MapStorage.loadFromFolder(dimDir);
                MAPS.put(dim, map);
                map.forEach((rPos, mapRegion) -> {
                    mapRegion.forEach(((cPos, mapChunk) -> {
                        bake(mapRegion.textureResources.texture(), mapChunk, dim);
                    }));
                });
                Seismic.LOGGER.info("Finished baking all stored chunks");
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
        bake(region.textureResources.texture(), chunk, packet.dim);
        Seismic.LOGGER.info("processed %s".formatted(chunk.pos));
    }

    public static int getValueFromHeightAndBlock(int height, BlockState block, int minY, int maxY) {
//        int blocksPerBand = ((maxY - minY) / numColors);
        int band = (height - minY) / blocksPerBand + 4;
        int numColors = (maxY - minY) / blocksPerBand;
        int value = (255 / numColors) * band;
        int baseColor = block.getBlock().defaultMapColor().col;
        int colorWithHeight = ARGB.scaleRGB(baseColor, value);
        int colorWithAlpha = colorWithHeight | 0xff000000;
        return colorWithAlpha;
    }

    public static int getValueFromHeight(int height, BlockState block, int minY, int maxY, int refHeight) {
//        int blocksPerBand = ((maxY - minY) / numColors);
        int refBand = (refHeight - minY) / blocksPerBand + 4;
        int band = (height - minY) / blocksPerBand + 4;
        int numColors = (maxY - minY) / blocksPerBand;
        int value = valueFloor + ((valueCeil - valueFloor) / numColors * band);
        int alpha = Math.abs(refBand - band) > 1 ? 96 : 255;
        if (block == Blocks.WATER.defaultBlockState()) {
            return ARGB.color(alpha, value / 2, value / 2, value);
        }
        if (block == Blocks.LAVA.defaultBlockState()) {
            return ARGB.color(alpha, value, value / 2, value / 2);
        }
        return ARGB.color(alpha, value, value, value);
    }
    public static void bake(GpuTexture atlus, MapChunk chunk, ResourceKey<Level> dim) {
        bake(atlus, chunk, dim, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }
    public static void bake(GpuTexture atlus, MapChunk chunk, ResourceKey<Level> dim, int maxY, int refHeight) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                Floor floor = chunk.scan.getFloor(x, maxY, z);
                if (floor == null) {
                    chunk.pixels.setPixel(x, z, ARGB.color(0, 0,0 ,0));
                    continue;
                }
                int height = floor.height;
                BlockState block = floor.block;
//                int color = getValueFromHeightAndBlock(y, block, chunk.scan.minY, chunk.scan.maxY);
                int color = getValueFromHeight(height, block, chunk.scan.minY, chunk.scan.maxY, refHeight);
                chunk.pixels.setPixel(x, z, color);
            }
        }
        MapChunk.calculateBounds(chunk, maxY);
//        List<MapChunk> dirtyNeighborChunks = drawBorders(atlus, chunk.scan, dim);
//        for (MapChunk neighbor : dirtyNeighborChunks) {
//            neighbor.uploadImage(atlus);
//        }
        MapChunk.uploadImage(chunk, atlus);
    }

    // tears are happening in the border between regions
    public static List<MapChunk> drawBorders(GpuTexture atlus, ChunkScan scan, ResourceKey<Level> dim) {
        int x = scan.pos.x();
        int z = scan.pos.z();
        MapStorage map = getMap(dim);
        MapChunk north = map.getChunk(new ChunkPos(x, z - 1)),
                east = map.getChunk(new ChunkPos(x + 1, z)),
                south = map.getChunk(new ChunkPos(x, z + 1)),
                west = map.getChunk(new ChunkPos(x - 1, z));
        MapChunk center = map.getChunk(new ChunkPos(x, z));
        int borderColor = ARGB.color(255, 255, 255, 255);
        int fallbackColor = ARGB.color(255, 255, 0 ,0);
        for (x = 0; x < 16; x++) {
            for (z = 0; z < 16; z++) {
                int col = getPixelWithNeighbors(x, z, fallbackColor, center, north, east, south, west);
                int northCol = getPixelWithNeighbors(x, z - 1, fallbackColor, center, north, east, south, west);
                if (col == fallbackColor || northCol == fallbackColor) { continue; }
                if (col == borderColor || northCol == borderColor) { continue; }
                if (ARGB.alpha(col) == 0 || ARGB.alpha(northCol) == 0) { continue; }
                // if both colors are gray, then they're both land blocks
                if (
                        ARGB.red(col) == ARGB.blue(col) &&
                        ARGB.red(col) == ARGB.green(col) &&
                        ARGB.red(northCol) == ARGB.blue(northCol) &&
                        ARGB.red(northCol) == ARGB.green(northCol)
                ) {
                    // height transition: low -> high
                    if (ARGB.blue(col) > ARGB.blue(northCol)) {
                        setPixelWithNeighbors(x, z - 1, borderColor, center, north, east, south, west);
                    }
                    // height transition: high -> low
                    if (ARGB.blue(col) < ARGB.blue(northCol)) {
                        setPixelWithNeighbors(x, z, borderColor, center, north, east, south, west);
                    }
                }
                // water transition: non-water -> water
                if (ARGB.blue(col) == ARGB.blue(northCol) && ARGB.red(col) < ARGB.red(northCol)) {
                    setPixelWithNeighbors(x, z - 1, borderColor, center, north, east, south, west);
                }
                // water transition: water -> non-water
                if (ARGB.blue(col) == ARGB.blue(northCol) && ARGB.red(col) > ARGB.red(northCol)) {
                    setPixelWithNeighbors(x, z, borderColor, center, north, east, south, west);
                }
                // lava transition: non-lava -> lava
                if (ARGB.red(col) == ARGB.red(northCol) && ARGB.blue(col) < ARGB.blue(northCol)) {
                    setPixelWithNeighbors(x, z - 1, borderColor, center, north, east, south, west);
                }
                // water transition: lava -> non-lava
                if (ARGB.red(col) == ARGB.red(northCol) && ARGB.blue(col) > ARGB.blue(northCol)) {
                    setPixelWithNeighbors(x, z, borderColor, center, north, east, south, west);
                }
            }
        }
        for (z = 0; z < 16; z++) {
            for (x = 0; x < 16; x++) {
                int col = getPixelWithNeighbors(x, z, fallbackColor, center, north, east, south, west);
                int westCol = getPixelWithNeighbors(x - 1, z, fallbackColor, center, north, east, south, west);
                if (col == fallbackColor || westCol == fallbackColor) { continue; }
                if (col == borderColor || westCol == borderColor) { continue; }
                if (ARGB.alpha(col) == 0 || ARGB.alpha(westCol) == 0) { continue; }
                // if both colors are gray, then they're both land blocks
                if (
                        ARGB.red(col) == ARGB.blue(col) &&
                        ARGB.red(col) == ARGB.green(col) &&
                        ARGB.red(westCol) == ARGB.blue(westCol) &&
                        ARGB.red(westCol) == ARGB.green(westCol)
                ) {
                    // height transition: low -> high
                    if (ARGB.blue(col) > ARGB.blue(westCol)) {
                        setPixelWithNeighbors(x - 1, z, borderColor, center, north, east, south, west);
                    }
                    // height transition: high -> low
                    if (ARGB.blue(col) < ARGB.blue(westCol)) {
                        setPixelWithNeighbors(x, z, borderColor, center, north, east, south, west);
                    }
                }
                // water transition: non-water -> water
                if (ARGB.blue(col) == ARGB.blue(westCol) && ARGB.red(col) < ARGB.red(westCol)) {
                    setPixelWithNeighbors(x - 1, z, borderColor, center, north, east, south, west);
                }
                // water transition: water -> non-water
                if (ARGB.blue(col) == ARGB.blue(westCol) && ARGB.red(col) > ARGB.red(westCol)) {
                    setPixelWithNeighbors(x, z, borderColor, center, north, east, south, west);
                }
                // lava transition: non-lava -> lava
                if (ARGB.red(col) == ARGB.red(westCol) && ARGB.blue(col) < ARGB.blue(westCol)) {
                    setPixelWithNeighbors(x - 1, z, borderColor, center, north, east, south, west);
                }
                // water transition: lava -> non-lava
                if (ARGB.red(col) == ARGB.red(westCol) && ARGB.blue(col) > ARGB.blue(westCol)) {
                    setPixelWithNeighbors(x, z, borderColor, center, north, east, south, west);
                }
            }
        }
        List<MapChunk> dirty = new ArrayList<>();
        if (north != null && north.isDirty) { dirty.add(north); }
        if (east != null && east.isDirty) { dirty.add(east); }
        if (south != null && south.isDirty) { dirty.add(south); }
        if (west != null && west.isDirty) { dirty.add(west); }
        return dirty;
    }

    public static int getPixelWithNeighbors(int x, int z, int fallbackColor, MapChunk center, MapChunk north, MapChunk east, MapChunk south, MapChunk west) {
        if (x < 0) {
            if (west == null) { return fallbackColor; }
            return west.pixels.getPixel(16 + x, z);
        }
        if (x > 15) {
            if (east == null) { return fallbackColor; }
            return east.pixels.getPixel(x - 16, z);
        }
        if (z < 0) {
            if (north == null) { return fallbackColor; }
            return north.pixels.getPixel(x, 16 + z);
        }
        if (z > 15) {
            if (south == null) { return fallbackColor; }
            return south.pixels.getPixel(x, z - 16);
        }
        return center.pixels.getPixel(x, z);
    }

    public static void setPixelWithNeighbors(int x, int z, int color, MapChunk center, MapChunk north, MapChunk east, MapChunk south, MapChunk west) {
        if (x < 0) {
            if (west == null) { return; }
            west.pixels.setPixel(16 + x, z, color);
            west.isDirty = true;
        }
        else if (x > 15) {
            if (east == null) { return; }
            east.pixels.setPixel(x - 16, z, color);
            east.isDirty = true;
        }
        else if (z < 0) {
            if (north == null) { return; }
            north.pixels.setPixel(x, 16 + z, color);
            north.isDirty = true;
        }
        else if (z > 15) {
            if (south == null) { return; }
            south.pixels.setPixel(x, z - 16, color);
            south.isDirty = true;
        }
        else { center.pixels.setPixel(x, z, color); }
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
//            mc.setScreenAndShow(new TestScreen());
        }
    }
}