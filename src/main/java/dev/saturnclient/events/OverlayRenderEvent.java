package dev.saturnclient.events;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public record OverlayRenderEvent(Minecraft client, GuiGraphics graphics) {
}
