package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.esp.EspModule;
import dev.saturnclient.systems.modules.render.esp.mode.GlowEsp;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererEspMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;ENTITY_OUTLINE_POST_CHAIN_ID:Lnet/minecraft/resources/Identifier;"))
    private Identifier saturn$espGlow(Identifier original) {
        return SaturnClient.MODULES.get(EspModule.class).glowActive() ? GlowEsp.POST_EFFECT : original;
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/Identifier;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"))
    private PostChain saturn$espUniforms(ShaderManager manager, Identifier id, Set<Identifier> targets, Operation<PostChain> original) {
        PostChain chain = original.call(manager, id, targets);
        if (GlowEsp.POST_EFFECT.equals(id)) {
            SaturnClient.MODULES.get(EspModule.class).glow().configure(chain);
        }
        return chain;
    }
}
