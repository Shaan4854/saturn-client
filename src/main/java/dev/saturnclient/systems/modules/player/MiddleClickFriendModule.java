package dev.saturnclient.systems.modules.player;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.Category;
import dev.saturnclient.systems.modules.Module;
import dev.saturnclient.systems.modules.render.DynamicIslandModule;
import dev.saturnclient.utils.player.Gameplay;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.sdl.SDLMouse;

public final class MiddleClickFriendModule extends Module {
    private boolean pressed;

    public MiddleClickFriendModule() {
        super("MiddleClickFriend", "Adds or removes friends by middle clicking their names.", Category.PLAYER);
    }

    @Override
    public void tick(Minecraft client) {
        boolean down = (SDLMouse.SDL_GetMouseState(null, null) & (1 << (SDLMouse.SDL_BUTTON_MIDDLE - 1))) != 0;
        boolean clicked = down && !pressed;
        pressed = down;
        if (!clicked || client.player == null || !Gameplay.focused(client)
                || !(client.crosshairPickEntity instanceof Player target) || target == client.player) return;
        boolean added = SaturnClient.FRIENDS.toggle(target);
        SaturnClient.MODULES.get(DynamicIslandModule.class).friend(target.getGameProfile().name(), added);
    }

    @Override
    protected void onEnable() {
        pressed = true;
    }
}
