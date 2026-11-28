package dev.saturnclient.gui.fc27;

import dev.saturnclient.settings.ActionSetting;
import dev.saturnclient.settings.BindSetting;
import dev.saturnclient.settings.BooleanSetting;
import dev.saturnclient.settings.ChoiceSetting;
import dev.saturnclient.settings.ColorSetting;
import dev.saturnclient.settings.IntSetting;
import dev.saturnclient.settings.Setting;

import java.util.List;

/** Live adapter over a real Saturn Client setting. */
final class FcSetting {
    enum Kind {
        BOOLEAN, NUMBER, CHOICE, COLOR, BIND, ACTION, TEXT
    }

    final Setting<?> setting;
    final Kind kind;

    FcSetting(Setting<?> setting) {
        this.setting = setting;
        kind = setting instanceof BooleanSetting ? Kind.BOOLEAN
                : setting instanceof IntSetting ? Kind.NUMBER
                : setting instanceof ColorSetting ? Kind.COLOR
                : setting instanceof BindSetting ? Kind.BIND
                : setting instanceof ActionSetting ? Kind.ACTION
                : setting instanceof ChoiceSetting ? Kind.CHOICE
                : Kind.TEXT;
    }

    String name() {
        return setting.name();
    }

    String displayValue() {
        return setting.displayValue();
    }

    String formatted(float fraction) {
        return setting instanceof IntSetting number ? number.displayValue(fraction) : displayValue();
    }

    float fraction() {
        if (setting instanceof IntSetting number) {
            return number.fraction();
        }
        if (setting instanceof ColorSetting color) {
            return color.hue();
        }
        return 0;
    }

    List<String> choices() {
        return setting instanceof ChoiceSetting choice ? choice.choices() : List.of();
    }

    int selectedIndex() {
        if (!(setting instanceof ChoiceSetting choice)) {
            return 0;
        }
        return Math.max(0, choice.choices().indexOf(choice.selectedChoice()));
    }

    void toggleBoolean() {
        if (setting instanceof BooleanSetting flag) {
            flag.setValue(!flag.get());
        }
    }

    void cycleChoice(int direction) {
        if (setting instanceof ChoiceSetting choice && !choice.choices().isEmpty()) {
            int index = Math.floorMod(choice.choices().indexOf(choice.selectedChoice()) + direction, choice.choices().size());
            choice.selectChoice(choice.choices().get(index));
        }
    }

    void selectChoice(String choiceName) {
        if (setting instanceof ChoiceSetting choice) {
            choice.selectChoice(choiceName);
        }
    }

    void setFraction(float fraction) {
        float clamped = Math.clamp(fraction, 0, 1);
        if (setting instanceof IntSetting number) {
            number.setFraction(clamped);
        } else if (setting instanceof ColorSetting color) {
            color.select(clamped, color.saturation(), color.brightness());
        }
    }

    void bindKey(int key) {
        if (setting instanceof BindSetting bind) {
            bind.bind(key);
        }
    }

    void bindMouse(int button) {
        if (setting instanceof BindSetting bind) {
            bind.bindMouse(button);
        }
    }

    void run() {
        setting.cycle();
    }
}
