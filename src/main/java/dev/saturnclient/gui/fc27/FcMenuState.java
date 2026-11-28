package dev.saturnclient.gui.fc27;

import dev.saturnclient.systems.modules.Category;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Selection and filtering are identity-based so filtering cannot retarget edits. */
final class FcMenuState {
    enum Filter {
        ALL, ENABLED, FAVORITES
    }

    final FcCatalog catalog;
    private final Map<String, String> selections = new HashMap<>();
    private final Set<String> favorites = new HashSet<>();
    private int category;
    private Filter filter = Filter.ALL;
    private String query = "";
    private FcModule selected;

    FcMenuState(FcCatalog catalog) {
        this.catalog = catalog;
        category = Math.max(0, catalog.categories.indexOf(Category.COMBAT));
        selected = catalog.in(catalog.categories.get(category)).stream().findFirst().orElse(null);
        reconcile();
    }

    int categoryIndex() {
        return category;
    }

    Category category() {
        return catalog.categories.get(category);
    }

    FcModule selected() {
        return selected;
    }

    Filter filter() {
        return filter;
    }

    String query() {
        return query;
    }

    boolean favorite(FcModule module) {
        return favorites.contains(module.id);
    }

    void favoriteToggle(FcModule module) {
        if (!favorites.remove(module.id)) {
            favorites.add(module.id);
        }
    }

    void category(int index) {
        category = Math.floorMod(index, catalog.categories.size());
        filter = Filter.ALL;
        query = "";
        selected = catalog.in(category()).stream()
                .filter(module -> module.id.equals(selections.get(category().name())))
                .findFirst().orElse(null);
        reconcile();
    }

    List<FcModule> visible() {
        String search = query.toLowerCase(Locale.ROOT);
        List<FcModule> result = new ArrayList<>();
        for (FcModule module : catalog.in(category())) {
            if (filter == Filter.ENABLED && !module.enabled()) continue;
            if (filter == Filter.FAVORITES && !favorite(module)) continue;
            if (!module.name.toLowerCase(Locale.ROOT).contains(search)
                    && !module.description.toLowerCase(Locale.ROOT).contains(search)) continue;
            result.add(module);
        }
        return result;
    }

    void filter(Filter next) {
        filter = next;
        reconcile();
    }

    void query(String next) {
        query = next;
        reconcile();
    }

    void select(FcModule module) {
        if (!visible().contains(module)) {
            return;
        }
        selected = module;
        selections.put(category().name(), module.id);
    }

    void step(int amount) {
        List<FcModule> list = visible();
        if (list.isEmpty()) {
            return;
        }
        int index = Math.clamp(list.indexOf(selected) + amount, 0, list.size() - 1);
        select(list.get(index));
    }

    void toggle() {
        if (selected != null) {
            selected.toggle();
        }
    }

    void reset() {
        if (selected != null) {
            selected.reset();
        }
    }

    long active() {
        return catalog.active();
    }

    void reconcile() {
        List<FcModule> list = visible();
        if (!list.contains(selected)) {
            selected = list.isEmpty() ? null : list.getFirst();
        }
        if (selected != null) {
            selections.put(category().name(), selected.id);
        }
    }

    /** Re-resolve the selection after the live registry has finished loading. */
    void refresh() {
        reconcile();
    }

    static float approach(float value, float target, double rate, double dt) {
        return (float) (target + (value - target) * Math.exp(-rate * Math.clamp(dt, 0, 0.1)));
    }
}
