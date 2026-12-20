package com.reggarf.mods.orevision.scanner;

//? if <26.1 {
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

import java.util.Map;
import java.util.OptionalDouble;
import java.util.concurrent.ConcurrentHashMap;

public final class EspRenderTypes extends RenderStateShard {

    private static final RenderType QUADS_XRAY = createQuads("orevision_quads_xray", true);
    private static final RenderType QUADS_DEPTH = createQuads("orevision_quads_depth", false);

    private static final Map<Integer, RenderType> LINES_CACHE = new ConcurrentHashMap<>();

    private EspRenderTypes(String name, Runnable setup, Runnable clear) {
        super(name, setup, clear);
    }

    public static RenderType quads(boolean throughWalls) {
        return throughWalls ? QUADS_XRAY : QUADS_DEPTH;
    }

    public static RenderType lines(boolean throughWalls, float width) {
        int halfSteps = Math.max(2, Math.min(12, Math.round(width * 2.0f)));
        int key = (throughWalls ? 100 : 0) + halfSteps;
        return LINES_CACHE.computeIfAbsent(key, k -> createLines(
                "orevision_lines_" + (throughWalls ? "xray_" : "depth_") + halfSteps,
                throughWalls,
                halfSteps / 2.0
        ));
    }

    private static RenderType createQuads(String name, boolean throughWalls) {
        return RenderType.create(
                name,
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS,
                4096,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(throughWalls ? NO_DEPTH_TEST : LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(MAIN_TARGET)
                        .createCompositeState(false)
        );
    }

    private static RenderType createLines(String name, boolean throughWalls, double width) {
        return RenderType.create(
                name,
                DefaultVertexFormat.POSITION_COLOR_NORMAL,
                VertexFormat.Mode.LINES,
                4096,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_LINES_SHADER)
                        .setLineState(new LineStateShard(OptionalDouble.of(width)))
                        .setLayeringState(throughWalls ? NO_LAYERING : VIEW_OFFSET_Z_LAYERING)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(throughWalls ? NO_DEPTH_TEST : LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(MAIN_TARGET)
                        .createCompositeState(false)
        );
    }
}
//?}
