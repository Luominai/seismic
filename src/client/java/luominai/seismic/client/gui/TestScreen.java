package luominai.seismic.client.gui;

import luominai.seismic.Seismic;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class TestScreen extends Screen {
    public TestScreen() {
        super(Component.literal("test"));
    }

    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor graphics) {
        if (isDragging()) {
            Seismic.LOGGER.info("Blurred");
        }
        super.extractBlurredBackground(graphics);
    }

    @Override
    protected void extractMenuBackground(GuiGraphicsExtractor graphics) {
        if (isDragging()) {
            Seismic.LOGGER.info("MenuBack");
        }
        super.extractMenuBackground(graphics);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        if (isDragging()) {
            Seismic.LOGGER.info("Back");
        }
        super.extractBackground(graphics);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        if (isDragging()) {
            Seismic.LOGGER.info("Render");
        }
        super.extractRenderState(graphics);
    }
}
