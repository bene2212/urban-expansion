package com.urbanexpansion.ui;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.UUID;

/** Cached orthographic rendering of actual loaded world block models, never the player camera.
 * Sampling is incremental; entities, particles and block-entity renderers are intentionally omitted.
 * Only the exposed upper 32 blocks of each column are inspected in this first surface renderer.
 *
 * <p>GEFUNDENER BUG (Nutzer-Meldung: "ein Cache System... weil immer wenn ich ziehe und zoome
 * laggt es"): the block geometry used to be rebuilt from scratch — a full
 * {@code getBlockModel}/{@code renderBatched} dispatch over every sampled block — on every single
 * camera revision, because the camera's pan/zoom/rotate was baked directly into each vertex's
 * position at BUILD time via the {@code PoseStack} passed to the block renderer. Panning or
 * zooming changes nothing about WHICH blocks are visible or how they're shaped, only how the
 * already-built geometry should be transformed on screen — so redoing the CPU build for that was
 * pure waste, and the dominant cause of the reported lag.
 *
 * <p>Fixed by splitting the two concerns: {@link #rebuildGeometry()} builds vertex positions
 * relative to a FIXED anchor (not the camera) into persistent GPU {@link VertexBuffer}s, and runs
 * only when the sampled block set actually changes (still batched via
 * {@link #BLOCK_REFRESH_STEP}, unrelated to the camera). {@link #draw(CityMapCamera)} runs every
 * frame the camera changes and just redraws those same cached buffers with a fresh model-view
 * matrix — cheap GPU work, no CPU geometry rebuild, so pan/zoom/rotate can be perfectly smooth. */
final class CitySceneRenderer implements AutoCloseable {
    private static final int MAX_BLOCKS = 120_000;
    /** Minimum number of newly-sampled blocks before a still-loading scene rebuilds its geometry
     * again. Without this, every incremental batch of columns (see {@link #sampleColumns})
     * re-triggered a full rebuild of the entire accumulated block list — up to MAX_BLOCKS blocks,
     * redone from scratch for the whole loading window, i.e. close to O(n^2) total work in the
     * final block count. Batching rebuilds into steps of this size turns that into a handful of
     * full rebuilds instead of dozens of increasingly expensive ones. */
    private static final int BLOCK_REFRESH_STEP = 4000;
    /** The fixed set of render types vanilla itself uses for block/chunk geometry (see
     * {@code RenderType#chunkBufferLayers}) — {@code translucent()} is swapped for
     * {@link CityRenderTypes#TRANSLUCENT} throughout, for the same reason the old per-frame
     * renderer did (avoids the "Fabulous" shader's redirect to the player-world target). Each gets
     * its own small persistent {@link ByteBufferBuilder} so building one layer's geometry never
     * flushes another mid-build (see {@link #rebuildGeometry()}). */
    private static final List<RenderType> LAYER_TYPES =
            List.of(RenderType.solid(), RenderType.cutoutMipped(), RenderType.cutout(), RenderType.tripwire(), CityRenderTypes.TRANSLUCENT);
    private final Minecraft mc = Minecraft.getInstance();
    private final ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("urbanexpansion", "dynamic/city_" + UUID.randomUUID());
    private final List<Block> blocks = new ArrayList<>();
    private final SequencedMap<RenderType, ByteBufferBuilder> layerStorage = new LinkedHashMap<>();
    /** One persistent GPU buffer per render type actually present in the current geometry — built
     * once by {@link #rebuildGeometry()}, redrawn every frame by {@link #draw(CityMapCamera)}
     * without ever touching the CPU-side block models again. */
    private final Map<RenderType, VertexBuffer> cachedBuffers = new HashMap<>();
    private TextureTarget target;
    private int startX, startZ, span, column;
    /** Column offsets within the [0,span)x[0,span) sampling square, sorted nearest-to-farthest
     * from its center. Built once per sampling session (see {@link #buildSamplingOrder}) — each
     * offset packs {@code dz * span + dx} into the low bits, keyed by squared distance in the high
     * bits, so a single {@code long[]} sort (no boxing) produces the traversal order directly.
     * Sampling nearest-first means that hitting {@link #MAX_BLOCKS} in dense terrain (forests,
     * water, buildings all add several exposed blocks per column) fades out at the edge of a disc
     * centered on the camera, instead of leaving an arbitrary straight-line cutoff. */
    private long[] order = new long[0];
    private double sampledX = Double.NaN, sampledZ, sampledRadius;
    /** World-space point that {@link #rebuildGeometry()} treats as the coordinate origin when
     * building vertices — fixed for the lifetime of one cached geometry set (only changes when
     * geometry is rebuilt), independent of the camera. Recentring the whole cache on the camera's
     * position at rebuild time keeps vertex coordinates small (better float precision) without
     * needing to touch them again as the camera subsequently moves. */
    private double anchorX, anchorY, anchorZ;
    private long lastRebuild, lastRefresh;
    private long geometryRevision, drawnGeometryRevision = -1;
    private long drawnCameraRevision = -1;
    private int renderedBlocks = -1, lastRenderedBlockCount = -1;
    private boolean closed;

    private record Block(BlockPos position, BlockState state) { }

    CitySceneRenderer() {
        for (RenderType type : LAYER_TYPES) {
            layerStorage.put(type, new ByteBufferBuilder(256 * 1024));
        }
    }

    ResourceLocation texture() { return texture; }
    int width() { return target.width; }
    int height() { return target.height; }
    boolean loading() { return column < order.length && blocks.size() < MAX_BLOCKS; }
    /** Sampling was cut short by {@link #MAX_BLOCKS} before every column got a turn, as opposed to
     * having genuinely finished. Distinguishing the two matters for the periodic refresh below: a
     * capped-out session would just hit the exact same cap again, so retrying it on a timer only
     * produces an endless reload loop for no benefit. */
    private boolean cappedOut() { return column < order.length && blocks.size() >= MAX_BLOCKS; }

    /** Sorts every column offset in the [0,span)x[0,span) square by squared distance from its
     * center, ascending — see {@link #order}'s doc for why. */
    private static long[] buildSamplingOrder(int span) {
        int center = span / 2;
        long[] order = new long[span * span];
        int i = 0;
        for (int dz = 0; dz < span; dz++) {
            for (int dx = 0; dx < span; dx++) {
                long ddx = dx - center, ddz = dz - center;
                long distanceSquared = ddx * ddx + ddz * ddz;
                order[i++] = (distanceSquared << 32) | ((long) (dz * span + dx) & 0xFFFFFFFFL);
            }
        }
        Arrays.sort(order);
        return order;
    }

    void prepare(CityMapCamera camera) {
        if (closed || mc.level == null) return;
        long now = System.currentTimeMillis();
        double radius = Math.min(160, Math.max(32, Math.hypot(camera.width, camera.height) / camera.zoom));
        // GEFUNDENER BUG ("bricht bei der Hälfte ab und fängt von vorne an" + "wenn ich hineinzoome
        // fängt er wieder an alles zu laden"): the previous condition resampled whenever camera
        // position OR radius drifted by more than 16 blocks in EITHER direction. Zooming in shrinks
        // the needed radius, which the existing (larger) sample already fully covers — restarting
        // for that is pure waste, and it happened on every single zoom step. Separately, the
        // periodic "!loading() for 5s" refresh fired even when loading had only stopped because it
        // hit MAX_BLOCKS (not because it actually finished) — resampling a MAX_BLOCKS-dense area
        // just hits the same cap again, forever, which is the "restarts at the same halfway point"
        // loop. Fixed by (a) only resampling when the newly-needed view box actually extends beyond
        // what is already sampled (a strict superset never needs a redo, whichever way zoom moved),
        // and (b) excluding capped-out sessions from the periodic refresh.
        boolean needsMoreArea = Double.isNaN(sampledX)
                || camera.x - radius < sampledX - sampledRadius || camera.x + radius > sampledX + sampledRadius
                || camera.z - radius < sampledZ - sampledRadius || camera.z + radius > sampledZ + sampledRadius;
        boolean staleIdleRefresh = !loading() && !cappedOut() && now - lastRefresh > 5000;
        if (needsMoreArea || staleIdleRefresh) {
            sampledX = camera.x; sampledZ = camera.z; sampledRadius = radius;
            startX = (int) Math.floor(camera.x - radius); startZ = (int) Math.floor(camera.z - radius);
            span = (int) Math.ceil(radius * 2); column = 0; blocks.clear(); lastRefresh = now;
            order = buildSamplingOrder(span);
            // Otherwise a resample after a big camera jump would inherit the previous session's
            // (possibly close-to-MAX_BLOCKS) high-water mark, delaying or even skipping every
            // mid-load geometry rebuild of the new session until it finishes loading entirely.
            lastRenderedBlockCount = 0;
        }
        sampleColumns();
        double resolution = Math.min(2, 1024.0 / Math.max(camera.width, camera.height));
        int w = Math.max(1, (int) Math.round(camera.width * resolution));
        int h = Math.max(1, (int) Math.round(camera.height * resolution));
        if (target == null) {
            target = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            mc.getTextureManager().register(texture, new AbstractTexture() {
                @Override public int getId() { return target.getColorTextureId(); }
                @Override public void load(ResourceManager manager) { drawnCameraRevision = -1; }
                @Override public void releaseId() { /* owned by the RenderTarget */ }
            });
        } else if (target.width != w || target.height != h) {
            target.resize(w, h, Minecraft.ON_OSX); drawnCameraRevision = -1;
        }
        // Rebuilding geometry is still the expensive, CPU-bound step, so it stays batched exactly
        // as before and is now driven ONLY by the block set changing — camera movement no longer
        // triggers it at all (see class doc).
        boolean blocksChanged = renderedBlocks != blocks.size();
        boolean bigEnoughBatch = blocks.size() - lastRenderedBlockCount >= BLOCK_REFRESH_STEP;
        boolean finishedLoading = blocksChanged && !loading();
        if (blocksChanged && (bigEnoughBatch || finishedLoading) && now - lastRebuild >= 100) {
            rebuildGeometry();
            renderedBlocks = blocks.size(); lastRenderedBlockCount = blocks.size();
            lastRebuild = now; geometryRevision++;
        }
        // Drawing the cached buffers is cheap GPU work now, so it simply runs whenever the camera
        // or the geometry actually changed — no throttle needed, which is what makes pan/zoom/
        // rotate smooth instead of capped at the old 100ms rebuild cadence.
        if (drawnCameraRevision != camera.revision || drawnGeometryRevision != geometryRevision) {
            draw(camera);
            drawnCameraRevision = camera.revision; drawnGeometryRevision = geometryRevision;
        }
    }

    private void sampleColumns() {
        if (mc.level == null) return;
        int end = Math.min(order.length, column + 128);
        for (; column < end && blocks.size() < MAX_BLOCKS; column++) {
            int packed = (int) (order[column] & 0xFFFFFFFFL);
            int x = startX + packed % span, z = startZ + packed / span;
            int chunkX = x >> 4, chunkZ = z >> 4;
            var chunk = mc.level.getChunkSource().getChunk(chunkX, chunkZ, false);
            if (chunk == null) continue;
            int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
            for (int y = surface; y >= Math.max(mc.level.getMinBuildHeight(), surface - 32); y--) {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = chunk.getBlockState(pos);
                if (state.getRenderShape() != RenderShape.MODEL && state.getFluidState().isEmpty()) continue;
                boolean exposed = !state.isSolidRender(mc.level, pos);
                for (Direction side : Direction.values()) {
                    if (exposed) break;
                    BlockPos neighbor = pos.relative(side);
                    exposed = !stateAt(chunk, chunkX, chunkZ, neighbor).isSolidRender(mc.level, neighbor);
                }
                if (exposed) blocks.add(new Block(pos, state));
            }
        }
    }

    /** {@code chunk.getBlockState} for neighbors that stay within the already-fetched chunk (the
     * common case: only the 4 horizontal directions can ever leave it, and only right at a chunk
     * edge — up/down never do) instead of {@code Level#getBlockState}, which re-resolves the chunk
     * from the level's chunk cache on every single call. */
    private BlockState stateAt(LevelChunk chunk, int chunkX, int chunkZ, BlockPos pos) {
        if ((pos.getX() >> 4) == chunkX && (pos.getZ() >> 4) == chunkZ) {
            return chunk.getBlockState(pos);
        }
        return mc.level.getBlockState(pos);
    }

    /** CPU-heavy step: dispatches every sampled block through the real block/fluid renderer, same
     * as before, but with the pose fixed to {@link #anchorX}/{@link #anchorY}/{@link #anchorZ}
     * instead of the camera — so the resulting vertex positions stay valid for any future camera
     * angle — and stores the result in persistent {@link VertexBuffer}s per render type instead of
     * drawing it immediately. Runs only when {@link #prepare} decides the block set changed enough
     * to be worth it. */
    private void rebuildGeometry() {
        anchorX = sampledX; anchorY = mc.level.getMinBuildHeight(); anchorZ = sampledZ;
        Map<RenderType, BufferBuilder> active = new HashMap<>();
        var dispatcher = mc.getBlockRenderer();
        var random = RandomSource.create(0);
        PoseStack pose = new PoseStack();
        for (Block block : blocks) {
            if (!block.state.getFluidState().isEmpty()) {
                VertexConsumer fluidBuffer = bufferFor(active, CityRenderTypes.TRANSLUCENT);
                if (fluidBuffer != null) {
                    pose.pushPose();
                    pose.translate((block.position.getX() & ~15) - anchorX,
                            (block.position.getY() & ~15) - anchorY, (block.position.getZ() & ~15) - anchorZ);
                    dispatcher.renderLiquid(block.position, mc.level, new CityFluidVertices(fluidBuffer, pose.last()),
                            block.state, block.state.getFluidState());
                    pose.popPose();
                }
            }
            if (block.state.getRenderShape() != RenderShape.MODEL) continue;
            pose.pushPose();
            pose.translate(block.position.getX() - anchorX, block.position.getY() - anchorY, block.position.getZ() - anchorZ);
            var model = dispatcher.getBlockModel(block.state);
            var data = model.getModelData(mc.level, block.position, block.state, ModelData.EMPTY);
            random.setSeed(block.state.getSeed(block.position));
            for (var layer : model.getRenderTypes(block.state, random, data)) {
                RenderType output = layer == RenderType.translucent() ? CityRenderTypes.TRANSLUCENT : layer;
                VertexConsumer buffer = bufferFor(active, output);
                // Blocks using a render type outside the standard chunk layers (LAYER_TYPES) are
                // rare (most vanilla/modded blocks stick to the chunk-layer convention); silently
                // skipping that one layer for such a block is a far smaller correctness risk than
                // sharing a buffer between two unrelated unknown types.
                if (buffer != null) dispatcher.renderBatched(block.state, block.position, mc.level, pose, buffer, true, random, data, layer);
            }
            pose.popPose();
        }
        for (RenderType type : LAYER_TYPES) {
            BufferBuilder builder = active.get(type);
            MeshData mesh = builder != null ? builder.build() : null;
            VertexBuffer buffer = cachedBuffers.get(type);
            if (mesh == null) {
                if (buffer != null) { buffer.close(); cachedBuffers.remove(type); }
                continue;
            }
            if (buffer == null) { buffer = new VertexBuffer(VertexBuffer.Usage.STATIC); cachedBuffers.put(type, buffer); }
            // Must bind before upload: VertexBuffer.upload() writes vertex-attribute state into
            // whichever VAO is currently bound, not necessarily this buffer's own (vanilla always
            // binds first too, e.g. LevelRenderer's cloud/sky buffers). Skipping this left the
            // attribute state in an unrelated/default VAO, so the later draw() read uninitialized
            // GPU state and crashed the driver (EXCEPTION_ACCESS_VIOLATION in atio6axx.dll).
            buffer.bind();
            buffer.upload(mesh); // closes `mesh` internally once its data is copied to the GPU buffer
        }
    }

    @Nullable
    private VertexConsumer bufferFor(Map<RenderType, BufferBuilder> active, RenderType type) {
        BufferBuilder existing = active.get(type);
        if (existing != null) return existing;
        ByteBufferBuilder backing = layerStorage.get(type);
        if (backing == null) return null;
        BufferBuilder created = new BufferBuilder(backing, type.mode(), type.format());
        active.put(type, created);
        return created;
    }

    /** Cheap step: redraws the persistent {@link #cachedBuffers} — no CPU geometry work at all —
     * with a model-view matrix reflecting the CURRENT camera. Runs every frame the camera or the
     * geometry changed (see {@link #prepare}), which is what makes pan/zoom/rotate smooth. */
    private void draw(CityMapCamera camera) {
        var sorting = RenderSystem.getVertexSorting();
        var shader = RenderSystem.getShader();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int[] viewport = new int[4]; GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            modelView.identity(); RenderSystem.applyModelViewMatrix();
            RenderSystem.disableScissor();
            RenderSystem.setShaderFogStart(Float.MAX_VALUE); RenderSystem.setShaderFogEnd(Float.MAX_VALUE);
            target.setClearColor(0.13f, 0.16f, 0.19f, 1);
            target.clear(Minecraft.ON_OSX); target.bindWrite(true);
            Matrix4f ortho = new Matrix4f().setOrtho(0, target.width, target.height, 0, -10000, 10000);
            RenderSystem.setProjectionMatrix(ortho, VertexSorting.ORTHOGRAPHIC_Z);
            RenderSystem.enableDepthTest(); RenderSystem.depthMask(true);

            float scale = (float) (camera.zoom * target.width / camera.width);
            PoseStack pose = new PoseStack();
            pose.translate(target.width / 2.0, target.height / 2.0, 0);
            pose.scale(scale, -scale, scale);
            pose.mulPose(new Quaternionf().rotationX((float) camera.pitch).rotateY((float) -camera.rotation));
            pose.translate(anchorX - camera.x, anchorY - camera.y, anchorZ - camera.z);
            Matrix4f cameraView = new Matrix4f(pose.last().pose());

            for (Map.Entry<RenderType, VertexBuffer> entry : cachedBuffers.entrySet()) {
                RenderType type = entry.getKey();
                VertexBuffer buffer = entry.getValue();
                type.setupRenderState();
                buffer.bind();
                buffer.drawWithShader(cameraView, ortho, RenderSystem.getShader());
                VertexBuffer.unbind();
                type.clearRenderState();
            }
        } finally {
            mc.getMainRenderTarget().bindWrite(true);
            modelView.popMatrix(); RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderFogStart(fogStart); RenderSystem.setShaderFogEnd(fogEnd);
            GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            if (scissor) GL11.glEnable(GL11.GL_SCISSOR_TEST);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            if (depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
            if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
            if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
            RenderSystem.depthMask(depthMask); RenderSystem.defaultBlendFunc();
        }
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        if (target != null) { mc.getTextureManager().release(texture); target.destroyBuffers(); }
        blocks.clear();
        cachedBuffers.values().forEach(VertexBuffer::close);
        cachedBuffers.clear();
        layerStorage.values().forEach(ByteBufferBuilder::close);
    }
}
