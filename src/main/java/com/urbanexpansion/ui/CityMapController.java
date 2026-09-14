package com.urbanexpansion.ui;

import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.PaneBuilders;
import com.ldtteam.blockui.controls.ButtonImage;
import com.ldtteam.blockui.controls.Gradient;
import com.ldtteam.blockui.views.BOWindow;
import com.ldtteam.blockui.views.View;
import com.ldtteam.blockui.views.ZoomDragView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import java.util.IdentityHashMap;
import java.util.Map;

/** One viewport host for BOOK/FULLSCREEN, preserving the existing 2D view and the 3D camera. */
final class CityMapController implements AutoCloseable {
    private final WindowPlotsPage window;
    private final ZoomDragView twoD;
    private final CityMap3DPane threeD;
    private final CityMapState state;
    private final View controls = new View();
    private final Gradient backdrop = new Gradient();
    private final Map<Pane, Boolean> bookVisibility = new IdentityHashMap<>();
    private ButtonImage twoButton, threeButton, fullButton;
    private boolean fullscreen;

    CityMapController(WindowPlotsPage window, ZoomDragView twoD, CityMapState state) {
        this.window = window; this.twoD = twoD; this.state = state;
        for (Pane child : window.getChildren()) if (child != twoD) bookVisibility.put(child, child.isVisible());
        backdrop.setGradientStart(23, 22, 19, 255); backdrop.setGradientEnd(23, 22, 19, 255);
        window.addChild(backdrop, 0);
        threeD = new CityMap3DPane(state.camera);
        window.addChild(threeD, 1);
        controls.setSize(128, 22);
        window.addChild(controls);
        twoButton = button("2D", 0, 26, () -> mode(CityMapState.MapMode.TWO_D));
        threeButton = button("3D", 29, 26, () -> {
            if (state.mode == CityMapState.MapMode.THREE_D) state.camera.fitCityToView();
            mode(CityMapState.MapMode.THREE_D);
        });
        fullButton = button("", 58, 70, () -> {
            state.display = fullscreen ? CityMapState.DisplayMode.BOOK : CityMapState.DisplayMode.FULLSCREEN;
            layout();
        });
        PaneBuilders.singleLineTooltip(Component.translatable("urbanexpansion.ui.map.cameraHelp"), threeButton);
        layout();
    }

    private ButtonImage button(String label, int x, int width, Runnable handler) {
        Gradient surface = new Gradient();
        surface.setPosition(x, 0); surface.setSize(width, 22);
        surface.setGradientStart(106, 72, 37, 255); surface.setGradientEnd(49, 31, 18, 255);
        controls.addChild(surface);
        ResourceLocation clear = ResourceLocation.fromNamespaceAndPath("urbanexpansion", "textures/gui/transparent.png");
        ResourceLocation hover = ResourceLocation.fromNamespaceAndPath("urbanexpansion", "textures/gui/hover_highlight.png");
        ButtonImage button = new ButtonImage();
        button.setPosition(x + 1, 1); button.setSize(width - 2, 20);
        button.setTextures(new WidgetSprites(clear, clear, hover, clear));
        button.setText(Component.literal(label)); button.setTextColor(0xF5DEAB);
        button.setHandler(ignored -> handler.run()); controls.addChild(button);
        return button;
    }

    private void mode(CityMapState.MapMode mode) { state.mode = mode; updateVisibility(); }

    private void updateVisibility() {
        twoD.setVisible(state.mode == CityMapState.MapMode.TWO_D);
        threeD.setVisible(state.mode == CityMapState.MapMode.THREE_D);
        twoButton.setTextColor(state.mode == CityMapState.MapMode.TWO_D ? 0xFFD34D : 0xC5B18B);
        threeButton.setTextColor(state.mode == CityMapState.MapMode.THREE_D ? 0xFFD34D : 0xC5B18B);
        fullButton.setText(Component.translatable(fullscreen ? "urbanexpansion.ui.map.back" : "urbanexpansion.ui.map.fullscreen"));
    }

    private void layout() {
        double centerX = (twoD.getScrollX() + twoD.getWidth() / 2.0) / twoD.getScale();
        double centerY = (twoD.getScrollY() + twoD.getHeight() / 2.0) / twoD.getScale();
        fullscreen = state.display == CityMapState.DisplayMode.FULLSCREEN;
        var screen = Minecraft.getInstance().getWindow();
        int width = fullscreen ? Math.max(480, screen.getGuiScaledWidth()) : 808;
        int height = fullscreen ? (int) Math.round(width * screen.getHeight() / (double) screen.getWidth()) : 487;
        window.setSize(width, height);
        window.mapFullscreenRendering(fullscreen);
        bookVisibility.forEach((pane, visible) -> pane.setVisible(!fullscreen && visible));
        backdrop.setSize(width, height); backdrop.setVisible(fullscreen);
        int x = fullscreen ? 8 : 65, y = fullscreen ? 8 : 92;
        int w = fullscreen ? width - 16 : 335, h = fullscreen ? height - 16 : 310;
        twoD.setPosition(x, y); twoD.setSize(w, h);
        threeD.setPosition(x, y); threeD.setSize(w, h);
        state.camera.viewport(w, h);
        double min = Math.max(1, PlotMapTransform.coverScale(w, h, twoD.getContentWidth(), twoD.getContentHeight()));
        twoD.setMinScale(min); twoD.setMaxScale(Math.max(4, min)); twoD.setScaleRaw(twoD.getScale());
        twoD.setScrollX(centerX * twoD.getScale() - w / 2.0);
        twoD.setScrollY(centerY * twoD.getScale() - h / 2.0);
        controls.setPosition(x + w - 145, y + h - 43);
        updateVisibility();
    }

    void update() {
        var screen = Minecraft.getInstance().getWindow();
        int width = Math.max(480, screen.getGuiScaledWidth());
        int height = (int) Math.round(width * screen.getHeight() / (double) screen.getWidth());
        if (fullscreen && (width != window.getWidth() || height != window.getHeight())) layout();
    }

    boolean key(int key) {
        if (key == GLFW.GLFW_KEY_ESCAPE && fullscreen) {
            state.display = CityMapState.DisplayMode.BOOK; layout(); return true;
        }
        if (state.mode == CityMapState.MapMode.THREE_D) {
            if (key == GLFW.GLFW_KEY_F) { state.camera.fitCityToView(); return true; }
            if (key == GLFW.GLFW_KEY_Q || key == GLFW.GLFW_KEY_E) {
                state.camera.rotation += key == GLFW.GLFW_KEY_Q ? -Math.PI / 8 : Math.PI / 8;
                state.camera.revision++; return true;
            }
        }
        return false;
    }

    @Override public void close() { threeD.close(); }
}
