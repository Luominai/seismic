package luominai.seismic.client;

import com.mojang.blaze3d.platform.InputConstants;
import luominai.seismic.Seismic;
import luominai.seismic.network.ChunkScanC2SPacket;
import luominai.seismic.network.ChunkScanS2CPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.nio.file.Path;
import java.util.HashMap;

public class SeismicClient implements ClientModInitializer {
    public static final KeyMapping OPEN_MAP = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyview.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, KeyMapping.Category.MISC));
    public static final HashMap<ResourceKey<Level>, MapStorage> MAPS = new HashMap<>();
    public static Path saveFolder = null;
    public static int NUM_COLORS = 16;
	@Override
	public void onInitializeClient() {
		// This entrypoint is suitable for setting up client-specific logic, such as rendering.
        ServerPlayNetworking.registerGlobalReceiver(ChunkScanS2CPacket.ID, SeismicClient::handle);
	}

    private static void handle(ChunkScanS2CPacket packet, ServerPlayNetworking.Context context) {

    }
}