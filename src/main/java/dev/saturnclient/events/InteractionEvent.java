package dev.saturnclient.events;

import net.minecraft.client.Minecraft;

public record InteractionEvent(Minecraft client) {
}
