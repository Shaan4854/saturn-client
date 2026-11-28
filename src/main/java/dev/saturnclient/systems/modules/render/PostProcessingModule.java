package dev.saturnclient.systems.modules.render;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.Category;
import dev.saturnclient.systems.modules.Module;

public final class PostProcessingModule extends Module {
    public PostProcessingModule() {
        super("PostProcessing", "Blur and fade effects on HUD and GUI", Category.RENDER);
        setEnabled(true);
    }

    public static boolean active() {
        var module = SaturnClient.MODULES.get(PostProcessingModule.class);
        return module == null || module.isEnabled();
    }
}
