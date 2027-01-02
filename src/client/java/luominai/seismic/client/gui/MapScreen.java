package luominai.seismic.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.renderpearl.api.textures.GpuTexture;
import luominai.seismic.Seismic;
import luominai.seismic.client.SeismicClient;
import luominai.seismic.client.mapping.MapRenderer;
import luominai.seismic.client.mapping.TopographicMapRenderer;
import luominai.seismic.client.storage.MapChunk;
import luominai.seismic.storage.Floor;
import luominai.seismic.storage.Landmark;
import luominai.seismic.client.storage.MapStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * We establish a coordinate system using a translation on the map
 * The coordinate system has [0, 0] at the center of the screen. It emulates the Minecraft coordinate grid
 * We imagine a camera viewing this coordinate grid. It is defined by a position [x, z] and a resolution
 * We define a function that takes a world position and returns its position in the camera view
 * We also define that function's inverse
 */
public class MapScreen extends Screen {
    public static final int PLAYER_ROTATION_STEPS = 16;
    LocalPlayer player = Minecraft.getInstance().player;
    double blocksPerPixel = 2.25;
    double cameraWorldX = player.getX();
    double cameraWorldY = player.level().canSeeSky(player.blockPosition()) ? Integer.MAX_VALUE : player.getY() + 8;
    double cameraWorldZ = player.getZ();
    Landmark hoveredLandmark = null;
    ResourceKey<Level> dim = player.level().dimension();
    MapStorage map = SeismicClient.getMap(dim);
    double hoveredWorldX;
    double hoveredWorldZ;
    List<Double> resolutions = new ArrayList<>(List.of(
            0.1074d, 0.1342d, 0.1678d, 0.2097d, 0.2621d, 0.32768d, 0.4096d, 0.512d, 0.64d, 0.8d, 1d, 1.25d, 2.25d, 3.35d, 5.0625d, 6.3281d, 7.9910d, 9.8877d, 12.3596d, 15.4495d, 19.3119d, 24.1399d, 30.1749d, 37.7186d
    ));
    boolean cameraYChanged = false;
    public MapRenderer renderer = new TopographicMapRenderer();
    OptionInstance<Integer> cameraYSlider = new OptionInstance<>(
            "cameraY",
            OptionInstance.cachedConstantTooltip(Component.literal("changes the cameraY")),
            Options::genericValueLabel,
            new OptionInstance.IntRange(player.level().getMinY(), player.level().getMaxY()),
            player.level().getMaxY(),
            newValue -> {
                cameraYChanged = true;
                cameraWorldY = newValue;
                Seismic.LOGGER.info("y=%s".formatted(newValue));
            }
    );
    boolean isDragging = false;
    LandmarkOptionsWidget landmarkOptions = new LandmarkOptionsWidget(this, 0,0);

    public MapScreen() {
        super(Component.literal("Skyview Map"));
//        addRenderableWidget(new CloseButton(this));
    }

    @Override
    protected void init() {
        AbstractWidget slider = cameraYSlider.createButton(Minecraft.getInstance().options, 0, 0, 100);
        slider.setY(height - slider.getHeight());
        addRenderableWidget(slider);
        landmarkOptions.setVisible(false);
        addRenderableWidget(landmarkOptions);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics) {
        super.extractBackground(guiGraphics);
        guiGraphics.fillGradient(0, 0, width, height, ARGB.black(255), ARGB.black(255));
        drawMap(guiGraphics);
        drawPlayer(guiGraphics);
        drawLandmarks(guiGraphics);
        drawCoordinates(guiGraphics);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
    }

    public void drawMap(GuiGraphicsExtractor guiGraphics) {
        guiGraphics.pose().pushMatrix();
        // translate map so that [0,0] lies at the center. this aligns the map to the same coordinate system as the "camera"
        guiGraphics.pose().translate((float) (width / 2.0), (float) (height / 2.0));
        // we simulate camera movement by inverting the movement and applying it to the map. this is a world grid translation
        guiGraphics.pose().translate((float) (-cameraWorldX / blocksPerPixel), (float) (-cameraWorldZ / blocksPerPixel));
        // we scale the map inversely according to our resolution. scale affects the world grid so this must be applied before any world grid translations
        guiGraphics.pose().scale((float) (1 / blocksPerPixel), (float) (1 / blocksPerPixel));
        // draw texture
        map.forEach((rPos, region) -> {
            // when a chunk is baked, it stores an upper and lower bound. if the cameraY moves outside of these bounds,
            // the chunk must be rebaked.
            // The upper / lower bounds are Integer.MAX_VALUE / Integer.MIN_VALUE by default,
            // so if they've never been baked, this will bake them
            region.values().forEach(chunk -> {
                int cameraY = (int) cameraWorldY;
                if (chunk.isDirty || cameraY > chunk.upper || cameraY < chunk.lower) {
                    bake(region.textureResources.texture(), chunk);
                }
            });
            guiGraphics.blit(
                    GuiPipeline.TEXTURED,
                    region.textureLocation,
                    rPos.x() << 9, rPos.z() << 9,
                    0, 0,
                    512, 512,
                    512, 512
            );
        });
        guiGraphics.pose().popMatrix();
    }
    public void drawPlayer(GuiGraphicsExtractor guiGraphics) {
        // rotation snaps to the nearest step
        float playerRotation = (player.getYRot() / 360f * PLAYER_ROTATION_STEPS) / PLAYER_ROTATION_STEPS * 360f;
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((float) (width / 2.0), (float) (height / 2.0));
        // unlike with the map, we don't want the player icon texture to scale in size. so we apply the scaling to the translation only
        guiGraphics.pose().translate((float) (-cameraWorldX / blocksPerPixel), (float) (-cameraWorldZ / blocksPerPixel));
        guiGraphics.pose().translate((float) (player.getX() / blocksPerPixel), (float) (player.getZ() / blocksPerPixel));
        // rotate player
        guiGraphics.pose().rotate((float) Math.toRadians(180 + playerRotation));
        // center the player icon. i assume blit / drawTexture has its origin at the top left
        guiGraphics.pose().translate(-2.5f, -4);
        // copied these numbers from Hoofprint
        guiGraphics.blit(
                GuiPipeline.TEXTURED,
                Identifier.parse("textures/map/decorations/player.png"),
                0, 0,
                2, 0,
                5, 8,
                8, 8
        );
        guiGraphics.pose().popMatrix();
    }
    public void drawLandmarks(GuiGraphicsExtractor guiGraphics) {
        map.landmarks.forEach((landmark -> {
            drawLandmark(guiGraphics, landmark);
        }));
    }
    public void drawLandmark(GuiGraphicsExtractor guiGraphics, Landmark landmark) {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((float) (width / 2.0), (float) (height / 2.0));
        guiGraphics.pose().translate((float) (-cameraWorldX / blocksPerPixel), (float) (-cameraWorldZ / blocksPerPixel));
        guiGraphics.pose().translate((float) (landmark.worldX / blocksPerPixel), (float) (landmark.worldZ / blocksPerPixel));
        guiGraphics.pose().scale(0.75f, 0.75f);
        guiGraphics.pose().translate((float) (-landmark.width / 2.0), (float) (-landmark.height / 2.0));
        guiGraphics.blit(
                GuiPipeline.TEXTURED,
                landmark.texture,
                0, 0,
                0, 0,
                landmark.width, landmark.height,
                landmark.width, landmark.height
        );
        guiGraphics.pose().popMatrix();
    }
    public void drawCoordinates(GuiGraphicsExtractor guiGraphics) {
        // don't update hovered coords while dragging to prevent flickering
        if (!isDragging) {
            hoveredWorldX = (int) screenXToWorldX(guiGraphics.mouseX());
            hoveredWorldZ = (int) screenZToWorldZ(guiGraphics.mouseY());
        }
        BlockPos blockPos = new BlockPos((int) hoveredWorldX, (int) cameraWorldY, (int) hoveredWorldZ);
        ChunkPos chunkPos = ChunkPos.containing(blockPos);
        ChunkPos regionPos = new ChunkPos(chunkPos.getRegionX(), chunkPos.getRegionZ());
        Floor floor = map.getFloor(blockPos);
        int worldY = floor == null ? Integer.MIN_VALUE : floor.height;
        String blockName = floor == null ? "" : String.valueOf(BuiltInRegistries.BLOCK.getKey(map.getBlock(blockPos).getBlock()));
        String biomeName = floor == null ? "" : floor.biome.getRegisteredName();
        String isCarved = floor == null ? "" : floor.isCarved ? "carved" : "terrain";
        String isDiscovered = floor == null ? "" : floor.isDiscovered ? "discovered" : "undiscovered";

        guiGraphics.pose().pushMatrix();
        guiGraphics.centeredText(Minecraft.getInstance().font, "[%s, %s, %s]".formatted(blockPos.getX(), worldY == Integer.MIN_VALUE ? "?" : worldY , blockPos.getZ()), width / 2, 0, 0xFFFFFFFF);
        guiGraphics.centeredText(Minecraft.getInstance().font, chunkPos.toString(), width / 2, 12, 0xFFFFFFFF);
        guiGraphics.centeredText(Minecraft.getInstance().font, regionPos.toString(), width / 2, 24, 0xFFFFFFFF);
        guiGraphics.centeredText(Minecraft.getInstance().font, blockName, width / 2, 36, 0xFFFFFFFF);
        guiGraphics.centeredText(Minecraft.getInstance().font, biomeName, width / 2, 48, 0xFFFFFFFF);
        guiGraphics.centeredText(Minecraft.getInstance().font, isCarved, width / 2, 60, 0xFFFFFFFF);
        guiGraphics.centeredText(Minecraft.getInstance().font, isDiscovered, width / 2, 72, 0xFFFFFFFF);
        guiGraphics.pose().popMatrix();
    }
    public void bake(GpuTexture atlus, MapChunk chunk) {
        chunk.pixels = renderer.getTexture(chunk.scan, (int) cameraWorldY);
        MapChunk.calculateBounds(chunk, (int) cameraWorldY);
        MapChunk.uploadImage(chunk, atlus);
    }
    // get the world distance between pos and our camera. convert to pixel distance, then align to coordinate grid
    public double worldXToScreenX(double worldX) { return ((worldX - cameraWorldX) / blocksPerPixel) + width / 2.0; }
    public double worldZToScreenZ(double worldZ) { return ((worldZ - cameraWorldZ) / blocksPerPixel) + height / 2.0; }
    public double screenXToWorldX(double screenX) { return ((screenX - width / 2.0) * blocksPerPixel) + cameraWorldX; }
    public double screenZToWorldZ(double screenZ) { return ((screenZ - height / 2.0) * blocksPerPixel) + cameraWorldZ; }
    public void increaseBlocksPerPixel() { blocksPerPixel = resolutions.get(Math.min(resolutions.indexOf(blocksPerPixel) + 1, resolutions.size() - 1)) ; }
    public void decreaseBlocksPerPixel() { blocksPerPixel = resolutions.get(Math.max(resolutions.indexOf(blocksPerPixel) - 1, 0)) ; }

    public void updateHover(double mouseX, double mouseY) {
        Landmark closest = null;
        double closestScreenDistance = Double.MAX_VALUE;
        for (Landmark landmark : map.landmarks) {
            double screenDistance = Math.hypot(worldXToScreenX(landmark.worldX) - mouseX, worldZToScreenZ(landmark.worldZ) - mouseY);
            if (screenDistance < closestScreenDistance) {
                closestScreenDistance = screenDistance;
                closest = landmark;
            }
        }
        if (closestScreenDistance < 6) {
            hoveredLandmark = closest;
        }
        else {
            hoveredLandmark = null;
        }
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        updateHover(mouseX, mouseY);
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        // we're tracking the mouse drag manually, so this is needed
        if (!isDragging) {
            return super.mouseDragged(event, dragX, dragY);
        }
        cameraWorldX -= dragX * blocksPerPixel;
        cameraWorldZ -= dragY * blocksPerPixel;
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        // get the world pos of the mouse before scale change. we want the mouse to point to this same position after scale change
        double worldX = screenXToWorldX(mouseX);
        double worldZ = screenZToWorldZ(mouseY);
        if (scrollY < 0) { increaseBlocksPerPixel(); }
        if (scrollY > 0) { decreaseBlocksPerPixel(); }
        // from the stored world position, figure out the corresponding screen position under the new scale
        double screenX = worldXToScreenX(worldX);
        double screenZ = worldZToScreenZ(worldZ);
        // move the camera so that the stored world position stays at the same screen position post scale change
        cameraWorldX += (screenX - mouseX) * blocksPerPixel;
        cameraWorldZ += (screenZ - mouseY) * blocksPerPixel;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.getChildAt(event.x(), event.y()).isEmpty()) {
            isDragging = true;
            landmarkOptions.setVisible(false);
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            if (hoveredLandmark != null) {
                landmarkOptions.setX((int) event.x());
                landmarkOptions.setY((int) event.y());
                landmarkOptions.setVisible(true);
            }
            else {
                map.landmarks.add(new Landmark(
                        screenXToWorldX(event.x()),
                        screenZToWorldZ(event.y()),
                        Identifier.parse("textures/item/cookie.png"),
                        16, 16
                ));
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        isDragging = false;
        return super.mouseReleased(event);
    }
}
