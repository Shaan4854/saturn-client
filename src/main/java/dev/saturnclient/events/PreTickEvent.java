package dev.saturnclient.events;

import net.minecraft.client.Minecraft;

public record PreTickEvent(Minecraft client) {
}
