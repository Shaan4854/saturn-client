package dev.saturnclient.systems.modules.player;

import dev.saturnclient.settings.BooleanSetting;
import dev.saturnclient.settings.IntSetting;
import dev.saturnclient.systems.modules.Category;
import dev.saturnclient.systems.modules.Module;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;

public final class FastPlaceModule extends Module {
    private final IntSetting delay = addSetting(new IntSetting("Delay", 1, 1, 3) {
        @Override
        protected String formatValue(int value) {
            return value == 1 ? "1 tick" : value + " ticks";
        }
    });
    private final BooleanSetting blocksOnly = addSetting(new BooleanSetting("Blocks only", true));

    public FastPlaceModule() {
        super("FastPlace", "Reduces the delay between consecutive block placements.", Category.PLAYER);
    }

    public int delay(LocalPlayer player, int vanilla) {
        if (!isEnabled() || player == null) return vanilla;
        if (blocksOnly.get() && !holdingBlock(player)) return vanilla;
        return Math.min(vanilla, delay.get());
    }

    private static boolean holdingBlock(LocalPlayer player) {
        for (var hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof BlockItem) return true;
        }
        return false;
    }
}
