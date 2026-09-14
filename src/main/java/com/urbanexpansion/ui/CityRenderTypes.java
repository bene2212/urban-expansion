package com.urbanexpansion.ui;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/** Vanilla translucent block pipeline without Fabulous' redirect to the player-world target. */
final class CityRenderTypes extends RenderType {
    static final RenderType TRANSLUCENT = create("urbanexpansion_city_translucent", DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS, 2 * 1024 * 1024, true, true,
            CompositeState.builder().setShaderState(RENDERTYPE_TRANSLUCENT_SHADER)
                    .setTextureState(BLOCK_SHEET_MIPPED).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(LIGHTMAP).setOutputState(MAIN_TARGET).createCompositeState(false));

    private CityRenderTypes() {
        super("unused", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {});
    }
}
