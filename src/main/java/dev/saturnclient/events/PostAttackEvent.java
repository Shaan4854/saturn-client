package dev.saturnclient.events;

import net.minecraft.client.Minecraft;

public record PostAttackEvent(Minecraft client) {
}
