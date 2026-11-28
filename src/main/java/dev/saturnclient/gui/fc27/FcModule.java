package dev.saturnclient.gui.fc27;

import dev.saturnclient.settings.BindSetting;
import dev.saturnclient.settings.Setting;
import dev.saturnclient.systems.modules.Module;

import java.util.ArrayList;
import java.util.List;

/** Live adapter over a registered Saturn Client module. */
final class FcModule {
    final Module module;
    final String id;
    final String name;
    final String description;

    FcModule(Module module) {
        this.module = module;
        id = module.getClass().getSimpleName();
        name = module.name();
        description = module.description() == null || module.description().isBlank()
                ? "No description has been provided for this module." : module.description();
    }

    boolean enabled() {
        return module.isEnabled();
    }

    void toggle() {
        module.toggle();
    }

    List<FcSetting> settings() {
        List<FcSetting> result = new ArrayList<>();
        for (Setting<?> setting : module.settings()) {
            if (setting.isVisible()) {
                result.add(new FcSetting(setting));
            }
        }
        return result;
    }

    void reset() {
        for (Setting<?> setting : module.settings()) {
            if (!(setting instanceof BindSetting)) {
                setting.reset();
            }
        }
    }
}
