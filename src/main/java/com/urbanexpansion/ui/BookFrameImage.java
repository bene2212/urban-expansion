package com.urbanexpansion.ui;

import com.ldtteam.blockui.controls.Image;

/** Decorative foreground: preserves the torn alpha edge without intercepting map input. */
final class BookFrameImage extends Image {
    @Override
    public boolean isPointInPane(double mouseX, double mouseY) {
        return false;
    }
}
