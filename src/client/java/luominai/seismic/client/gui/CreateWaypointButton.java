package luominai.seismic.client.gui;

import luominai.seismic.storage.Landmark;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class CreateWaypointButton extends AbstractButton {
    public MapScreen screen;
    public CreateWaypointButton(MapScreen screen) {
        super(0, 0, 40,20, Component.literal("New"));
        this.screen = screen;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        screen.map.landmarks.add(new Landmark(
                screen.screenXToWorldX(getX()),
                screen.screenZToWorldZ(getY()),
                Identifier.parse("textures/item/cookie.png"),
                16, 16
        ));
        screen.landmarkOptions.setVisible(false);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        extractDefaultSprite(graphics);
        extractDefaultLabel(graphics.textRenderer());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {

    }
}
