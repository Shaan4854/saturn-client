package dev.saturnclient.events;

import dev.saturnclient.systems.modules.Module;

public record ModuleToggleEvent(Module module, boolean enabled) {
}
