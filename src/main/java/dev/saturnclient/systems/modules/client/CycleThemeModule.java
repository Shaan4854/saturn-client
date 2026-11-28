package dev.saturnclient.systems.modules.client;

import dev.saturnclient.systems.modules.Category;
import dev.saturnclient.systems.modules.Module;
import dev.saturnclient.systems.modules.ModuleManager;

import com.mojang.blaze3d.platform.InputConstants;

public final class CycleThemeModule extends Module {
    private final ModuleManager manager;

    public CycleThemeModule(ModuleManager manager) {
        super("CycleTheme", "Cycles the active Saturn Client theme and accent colors.", Category.CLIENT);
        this.manager = manager;
        bind().bind(InputConstants.KEY_T);
    }

    @Override
    protected boolean announcesToggle() {
        return false;
    }

    @Override
    protected void onEnable() {
        setEnabled(false);
        manager.get(ClickGuiModule.class).cycleTheme();
    }
}
