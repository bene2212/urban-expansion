package com.urbanexpansion.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** Applies the same city-camera transform to Minecraft's chunk-local fluid vertices. */
record CityFluidVertices(VertexConsumer delegate, PoseStack.Pose pose) implements VertexConsumer {
    @Override public VertexConsumer addVertex(float x, float y, float z) { delegate.addVertex(pose, x, y, z); return this; }
    @Override public VertexConsumer setNormal(float x, float y, float z) { delegate.setNormal(pose, x, y, z); return this; }
    @Override public VertexConsumer setColor(int r, int g, int b, int a) { delegate.setColor(r, g, b, a); return this; }
    @Override public VertexConsumer setUv(float u, float v) { delegate.setUv(u, v); return this; }
    @Override public VertexConsumer setUv1(int u, int v) { delegate.setUv1(u, v); return this; }
    @Override public VertexConsumer setUv2(int u, int v) { delegate.setUv2(u, v); return this; }
}
