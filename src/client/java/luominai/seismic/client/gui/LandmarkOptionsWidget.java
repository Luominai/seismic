package luominai.seismic.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class LandmarkOptionsWidget extends AbstractContainerWidget {
    public List<AbstractWidget> widgets = new ArrayList<>();
    public MapScreen screen;

    public LandmarkOptionsWidget(MapScreen screen, int x, int y) {
        super(x, y, 40, 80, Component.literal("Container"));
        this.screen = screen;
        widgets.add(new CreateWaypointButton(screen));
        widgets.add(new DeleteWaypointButton(screen));
        this.setX(x);
        this.setY(y);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        for (int i = 0; i < widgets.size(); i++) {
            AbstractWidget widget = widgets.get(i);
            widget.setX(getX());
            widget.setY(getY() + 20 * i);
            widget.extractRenderState(graphics);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {

    }

    @Override
    public List<? extends GuiEventListener> children() {
        return this.widgets;
    }

    @Override
    protected int contentHeight() {
        return this.height;
    }
}
