package dev.saturnclient.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenInvoker {
    @Invoker("getHoveredSlot")
    Slot saturn$getHoveredSlot(double mouseX, double mouseY);

    @Accessor("leftPos")
    int saturn$leftPos();

    @Accessor("topPos")
    int saturn$topPos();
}
