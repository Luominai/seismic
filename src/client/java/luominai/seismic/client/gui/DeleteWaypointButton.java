package luominai.seismic.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

public class DeleteWaypointButton extends AbstractButton {
    public MapScreen screen;
    public DeleteWaypointButton(MapScreen screen) {
        super(0, 0, 40,20, Component.literal("Delete"));
        this.screen = screen;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        screen.map.landmarks.remove(screen.hoveredLandmark);
        screen.landmarkOptions.setVisible(false);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        extractDefaultSprite(graphics);
        extractDefaultLabel(graphics.textRenderer());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {

    }
}
