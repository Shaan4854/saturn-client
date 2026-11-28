package dev.saturnclient.mixin;

import net.minecraft.client.gui.navigation.ScreenRectangle;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "net.minecraft.client.gui.GuiGraphicsExtractor$ScissorStack")
public interface ScissorStackInvoker {
    @Invoker("peek")
    ScreenRectangle saturn$peek();

    @Invoker("push")
    void saturn$push(ScreenRectangle rectangle);
}
