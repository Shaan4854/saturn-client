package dev.saturnclient.systems.modules.movement;

import dev.saturnclient.systems.modules.Category;
import dev.saturnclient.systems.modules.Module;

public final class NoWebModule extends Module {
    public NoWebModule() {
        super("NoWeb", "Removes the movement penalty from cobwebs.", Category.MOVEMENT);
    }

    public boolean stuck() {
        return isEnabled();
    }
}
