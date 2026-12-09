package dev.saturnclient.compat;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Mouse helper using SDL-style 1-based button numbers (1 left, 2 middle, 3 right, 4 and 5 side) on top of GLFW. */
public final class Mouse {
    public static final int LEFT = 1, MIDDLE = 2, RIGHT = 3, X1 = 4, X2 = 5;

    private Mouse() {
    }

    public static int toGlfw(int sdlButton) {
        return switch (sdlButton) {
            case LEFT -> GLFW.GLFW_MOUSE_BUTTON_LEFT;
            case MIDDLE -> GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
            case RIGHT -> GLFW.GLFW_MOUSE_BUTTON_RIGHT;
            default -> sdlButton - 1;
        };
    }

    public static boolean isDown(int sdlButton) {
        long window = Minecraft.getInstance().getWindow().handle();
        return GLFW.glfwGetMouseButton(window, toGlfw(sdlButton)) == GLFW.GLFW_PRESS;
    }
}
