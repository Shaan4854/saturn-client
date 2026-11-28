package dev.saturnclient.gui.fc27;

import dev.saturnclient.SaturnClient;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/** MC 26.3 pipelines for the adapted FC27 distance-field glyph atlas. */
final class FcPipelines {
    static final RenderPipeline GLYPH = create(false);
    static final RenderPipeline HAIRLINE = create(true);

    private FcPipelines() {
    }

    private static RenderPipeline create(boolean hairline) {
        var base = RenderPipelines.GUI_TEXTURED;
        var builder = RenderPipeline.builder()
                .withLocation(SaturnClient.id("pipeline/fc27_" + (hairline ? "glyphs_hairline" : "glyphs")))
                .withVertexShader(SaturnClient.id("fc27/core/scene"))
                .withFragmentShader(SaturnClient.id("fc27/core/glyph"))
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(false)
                .withDepthStencilState(Optional.ofNullable(base.getDepthStencilState()))
                .withColorTargetState(base.getColorTargetStates().getFirst());
        if (hairline) {
            builder.withShaderDefine("HAIRLINE", 1);
        }
        for (var layout : base.getBindGroupLayouts()) {
            builder.withBindGroupLayout(layout);
        }
        return builder.build();
    }
}
