package com.urbanexpansion.ui;

import com.ldtteam.blockui.BOGuiGraphics;
import com.ldtteam.blockui.Pane;
import net.minecraft.network.chat.Component;

/** Book/fullscreen host for the same 3D scene and camera. */
final class CityMap3DPane extends Pane implements AutoCloseable {
    private final CityMapCamera camera;
    private final CitySceneRenderer scene = new CitySceneRenderer();
    CityMap3DPane(CityMapCamera camera) { this.camera = camera; }

    @Override public void drawSelf(BOGuiGraphics graphics, double mx, double my) {
        if (mc.level == null) return;
        graphics.flush();
        camera.viewport(getWidth(), getHeight());
        scene.prepare(camera);
        // The cached target is an ordinary textured rectangle, so no world geometry can escape
        // this viewport. In book mode the torn foreground is drawn afterwards.
        graphics.blit(scene.texture(), getX(), getY(), getWidth(), getHeight(),
                0, (float) scene.height(), scene.width(), -scene.height(), scene.width(), scene.height());
        if (scene.loading()) graphics.drawString(mc.font, Component.translatable("urbanexpansion.ui.map.loading"), getX() + 8, getY() + 8, 0xFFFFFF, true);
    }

    @Override public boolean onMouseDrag(double mx, double my, int button, double dx, double dy) {
        if (button != 0 || !isPointInPane(mx, my)) return false;
        double scale = getWindow().getScreen().getVanillaGuiScale() / getWindow().getScreen().getRenderScale();
        camera.pan(dx * scale, dy * scale); return true;
    }
    @Override public boolean scrollInput(double horizontal, double vertical, double mx, double my) {
        if (!isPointInPane(mx, my)) return false;
        camera.scroll(vertical, mx - getX(), my - getY()); return true;
    }
    @Override public void close() { scene.close(); }
}
