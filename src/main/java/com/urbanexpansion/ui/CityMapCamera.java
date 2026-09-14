package com.urbanexpansion.ui;

/** Orthographic city camera. Zoom is GUI pixels per world block, independent of the player. */
final class CityMapCamera {
    double x, y, z;
    double rotation = Math.PI / 4;
    double pitch = Math.toRadians(55);
    double zoom = 2;
    double minZoom = 0.1, maxZoom = 16;
    int width = 335, height = 310;
    Bounds bounds;
    long revision;

    record Bounds(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) { }

    void viewport(int width, int height) {
        if (this.width != width || this.height != height) {
            this.width = Math.max(1, width);
            this.height = Math.max(1, height);
            revision++;
        }
    }

    void fitCityToView() {
        if (bounds == null) return;
        x = (bounds.minX + bounds.maxX) / 2;
        y = (bounds.minY + bounds.maxY) / 2;
        z = (bounds.minZ + bounds.maxZ) / 2;
        double dx = bounds.maxX - bounds.minX, dz = bounds.maxZ - bounds.minZ;
        double projectedWidth = Math.abs(Math.cos(rotation)) * dx + Math.abs(Math.sin(rotation)) * dz;
        double projectedHeight = Math.sin(pitch) * (Math.abs(Math.sin(rotation)) * dx + Math.abs(Math.cos(rotation)) * dz)
                + Math.cos(pitch) * (bounds.maxY - bounds.minY);
        zoom = clamp(0.85 * Math.min(width / Math.max(1, projectedWidth), height / Math.max(1, projectedHeight)));
        revision++;
    }

    void pan(double dx, double dy) {
        double horizontal = dx / zoom, depth = dy / (zoom * Math.sin(pitch));
        x -= Math.cos(rotation) * horizontal + Math.sin(rotation) * depth;
        z -= -Math.sin(rotation) * horizontal + Math.cos(rotation) * depth;
        revision++;
    }

    void scroll(double amount, double mouseX, double mouseY) {
        double dx = mouseX - width / 2.0, dy = mouseY - height / 2.0;
        pan(-dx, -dy);
        zoom = clamp(zoom * Math.pow(1.15, amount));
        pan(dx, dy);
    }

    private double clamp(double value) { return Math.max(minZoom, Math.min(maxZoom, value)); }
}
