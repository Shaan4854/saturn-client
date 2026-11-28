package dev.saturnclient.gui.screens;

import dev.saturnclient.renderer.SpringAnimation;
import dev.saturnclient.systems.modules.Category;

final class Panel {
    final Category category;
    float x;
    float y;
    float scroll;
    float targetScroll;
    float targetX;
    float targetY;
    float amount = 1;
    final SpringAnimation scrollMotion = new SpringAnimation();
    final SpringAnimation amountMotion = new SpringAnimation(1);
    boolean open = true;

    Panel(Category category, float x, float y) {
        this.category = category;
        this.x = this.targetX = x;
        this.y = this.targetY = y;
    }
}
