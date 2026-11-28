package dev.saturnclient.gui.fc27;

import dev.saturnclient.systems.modules.Category;
import dev.saturnclient.systems.modules.Module;
import dev.saturnclient.systems.modules.ModuleManager;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The menu catalog is derived from Saturn Client's real module registry. It must stay live because the
 * ClickGUI module is constructed while the registry is still being populated.
 */
final class FcCatalog {
    final List<Category> categories = List.of(Category.values());
    private final ModuleManager manager;
    private final Map<Module, FcModule> adapters = new IdentityHashMap<>();

    FcCatalog(ModuleManager manager) {
        this.manager = manager;
    }

    List<FcModule> modules() {
        List<FcModule> result = new ArrayList<>();
        for (Module module : manager.modules()) {
            result.add(adapters.computeIfAbsent(module, FcModule::new));
        }
        return result;
    }

    List<FcModule> in(Category category) {
        return modules().stream().filter(module -> module.module.category() == category).toList();
    }

    long active() {
        return modules().stream().filter(FcModule::enabled).count();
    }

    int size() {
        return modules().size();
    }
}
