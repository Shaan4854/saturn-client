package dev.saturnclient.systems.modules.client;

import dev.saturnclient.systems.modules.Category;
import dev.saturnclient.systems.modules.Module;
import dev.saturnclient.systems.modules.ModuleManager;

import com.mojang.blaze3d.platform.InputConstants;

public final class MenuStyleModule extends Module {
    private final ModuleManager manager;

    public MenuStyleModule(ModuleManager manager) {
        super("MenuStyle", "Switches between the OG Saturn Client and Modern Saturn Client menus.", Category.CLIENT);
        this.manager = manager;
        bind().bind(InputConstants.KEY_M);
    }

    @Override
    protected boolean announcesToggle() {
        return false;
    }

    @Override
    protected void onEnable() {
        setEnabled(false);
        manager.get(ClickGuiModule.class).cycleMenuStyle();
    }
}
