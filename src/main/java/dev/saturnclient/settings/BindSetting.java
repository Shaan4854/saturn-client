package dev.saturnclient.settings;

import com.mojang.blaze3d.platform.InputConstants;

import dev.saturnclient.compat.Mouse;
import net.minecraft.client.Minecraft;

public class BindSetting extends Setting<Integer> {
    public BindSetting() {
        this("Bind");
    }

    public BindSetting(String name) {
        super(name, -1);
    }

    public void bind(int key) {
        set(key);
    }

    public void bindMouse(int button) {
        if (button < 1 || button > 32) {
            return;
        }

        set(-button - 1);
    }

    public boolean isDown() {
        int keyCode = get();
        if (keyCode == -1) {
            return false;
        }
        if (keyCode >= 0) {
            return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), keyCode);
        }
        return Mouse.isDown(-get() - 1);
    }

    @Override
    public void cycle() {
    }

    @Override
    public String displayValue() {
        if (get() == -1) {
            return "None";
        }
        if (get() < -1) {
            int button = -get() - 1;
            return switch (button) {
                case Mouse.LEFT -> "LMB";
                case Mouse.MIDDLE -> "MMB";
                case Mouse.RIGHT -> "RMB";
                case Mouse.X1 -> "MB4";
                case Mouse.X2 -> "MB5";
                default -> "Mouse " + button;
            };
        }
        return shorten(InputConstants.Type.KEYSYM.getOrCreate(get()).getDisplayName().getString());
    }

    private static String shorten(String name) {
        String side = name.startsWith("Left ") ? "L" : name.startsWith("Right ") ? "R" : null;
        if (side == null) return name;
        String key = name.substring(name.indexOf(' ') + 1);
        return switch (key) {
            case "Shift", "Alt", "Win", "Super", "Cmd" -> side + key;
            case "Control" -> side + "Ctrl";
            default -> name;
        };
    }
}
