package dev.saturnclient.renderer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

public interface GuiGraphicsAccess {
    static GuiGraphicsAccess of(GuiGraphicsExtractor graphics) {
        return (GuiGraphicsAccess) (Object) graphics;
    }

    GuiRenderState saturn$renderState();

    ScreenRectangle saturn$scissorArea();

    void saturn$pushScissor(ScreenRectangle rectangle);
}
