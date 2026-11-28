package dev.saturnclient.mixin;

import dev.saturnclient.renderer.GuiGraphicsAccess;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin implements GuiGraphicsAccess {
    @Shadow
    @Final
    private GuiRenderState guiRenderState;

    @Unique
    private ScissorStackInvoker saturn$scissors;

    @ModifyExpressionValue(method = "<init>", at = @At(value = "NEW",
            target = "net/minecraft/client/gui/GuiGraphicsExtractor$ScissorStack"))
    private @Coerce Object saturn$captureScissors(@Coerce Object scissors) {
        saturn$scissors = (ScissorStackInvoker) scissors;
        return scissors;
    }

    @Override
    public GuiRenderState saturn$renderState() {
        return guiRenderState;
    }

    @Override
    public ScreenRectangle saturn$scissorArea() {
        return saturn$scissors.saturn$peek();
    }

    @Override
    public void saturn$pushScissor(ScreenRectangle rectangle) {
        saturn$scissors.saturn$push(rectangle);
    }
}
