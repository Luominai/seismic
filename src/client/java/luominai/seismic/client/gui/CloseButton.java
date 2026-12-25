package luominai.seismic.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

public class CloseButton extends AbstractButton {
    public MapScreen screen;
    public CloseButton(MapScreen screen) {
        super(0, 0, 40,20,Component.literal("Button"));
        this.screen = screen;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {

    }

    @Override
    public void onPress(InputWithModifiers input) {
        screen.onClose();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        extractDefaultSprite(graphics);
        extractDefaultLabel(graphics.textRenderer());
    }
}
