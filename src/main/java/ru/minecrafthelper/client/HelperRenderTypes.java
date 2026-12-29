package ru.minecrafthelper.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

import java.util.OptionalDouble;

/** Line render type that deliberately ignores world depth for helper overlays. */
public final class HelperRenderTypes extends RenderType {
    // Subclassing RenderType gives access to its protected render-state shards.
    private HelperRenderTypes() {
        super("minecrafthelper_render_type_access", DefaultVertexFormat.POSITION_COLOR_NORMAL,
                VertexFormat.Mode.LINES, 256, false, false, () -> {}, () -> {});
    }

    private static final RenderType LINES_NO_DEPTH = RenderType.create(
            "minecrafthelper_lines_no_depth",
            DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.empty()))
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setOutputState(MAIN_TARGET)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .createCompositeState(false)
    );

    public static RenderType linesNoDepth() {
        return LINES_NO_DEPTH;
    }
}
