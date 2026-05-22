package com.spawnertracker.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.spawnertracker.SpawnerEspMod;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SpawnerBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders ESP outlines (axis-aligned bounding boxes) and tracer lines
 * for every player-placed spawner in loaded chunks.
 *
 * Call renderWorld() from a WorldRenderLastCallback.
 */
public class SpawnerEspRenderer {

    // ESP box colour  – orange-red, semi-transparent fill + solid outline
    private static final float BOX_R = 1.0f, BOX_G = 0.4f, BOX_B = 0.0f;
    private static final float BOX_FILL_A   = 0.15f;
    private static final float BOX_LINE_A   = 1.0f;

    // Tracer line colour – bright cyan
    private static final float TRC_R = 0.0f, TRC_G = 1.0f, TRC_B = 1.0f, TRC_A = 0.9f;

    private static final float LINE_WIDTH = 1.5f;

    public static void renderWorld(MatrixStack matrices, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.gameRenderer == null) return;

        World world = mc.world;

        // Collect all player-placed spawners in loaded chunks
        List<BlockPos> targets = new ArrayList<>();
        for (WorldChunk chunk : getLoadedChunks(world)) {
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (!(be instanceof SpawnerBlockEntity spawner)) continue;
                NbtCompound nbt = spawner.createNbt(world.getRegistryManager());
                if (nbt.getBoolean(SpawnerEspMod.PLAYER_PLACED_KEY)) {
                    targets.add(spawner.getPos().toImmutable());
                }
            }
        }

        if (targets.isEmpty()) return;

        // Camera position (already accounts for partial tick interpolation)
        Vec3d cam = mc.gameRenderer.getCamera().getPos();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();       // see through walls
        RenderSystem.disableCull();
        RenderSystem.lineWidth(LINE_WIDTH);

        matrices.push();

        // Translate so (0,0,0) in matrix space == camera position
        matrices.translate(-cam.x, -cam.y, -cam.z);

        Matrix4f posMatrix = matrices.peek().getPositionMatrix();

        // ── 1. ESP filled boxes ──────────────────────────────────────────────
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        for (BlockPos pos : targets) {
            Box box = new Box(pos).expand(0.02); // tiny inflate so outline is visible
            drawFilledBox(buf, posMatrix, box, BOX_R, BOX_G, BOX_B, BOX_FILL_A);
        }

        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        // ── 2. ESP outline boxes ─────────────────────────────────────────────
        buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        for (BlockPos pos : targets) {
            Box box = new Box(pos).expand(0.02);
            drawOutlineBox(buf, posMatrix, box, BOX_R, BOX_G, BOX_B, BOX_LINE_A);
        }

        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        // ── 3. Tracer lines ──────────────────────────────────────────────────
        // Origin: screen centre projected to world — approximate with camera pos
        // offset slightly forward so the line starts at the crosshair
        Vec3d forward = Vec3d.fromPolar(
            mc.gameRenderer.getCamera().getPitch(),
            mc.gameRenderer.getCamera().getYaw()
        ).multiply(0.5);
        Vec3d origin = cam.add(forward);

        buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        for (BlockPos pos : targets) {
            Vec3d center = Vec3d.ofCenter(pos);
            buf.vertex(posMatrix,
                (float)(origin.x - cam.x),
                (float)(origin.y - cam.y),
                (float)(origin.z - cam.z))
               .color(TRC_R, TRC_G, TRC_B, TRC_A);
            buf.vertex(posMatrix,
                (float)(center.x - cam.x),
                (float)(center.y - cam.y),
                (float)(center.z - cam.z))
               .color(TRC_R, TRC_G, TRC_B, TRC_A);
        }

        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        matrices.pop();

        // Restore GL state
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1.0f);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static Iterable<WorldChunk> getLoadedChunks(World world) {
        List<WorldChunk> chunks = new ArrayList<>();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.worldRenderer == null) return chunks;

        int renderDist = mc.options.getViewDistance().getValue();
        BlockPos center = mc.player.getBlockPos();
        int cx = center.getX() >> 4;
        int cz = center.getZ() >> 4;

        for (int x = cx - renderDist; x <= cx + renderDist; x++) {
            for (int z = cz - renderDist; z <= cz + renderDist; z++) {
                if (world.isChunkLoaded(x, z)) {
                    chunks.add(world.getChunk(x, z));
                }
            }
        }
        return chunks;
    }

    private static void drawFilledBox(BufferBuilder buf, Matrix4f mat, Box b,
                                      float r, float g, float bl, float a) {
        float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ;
        float x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;

        // Bottom
        buf.vertex(mat, x0, y0, z0).color(r, g, bl, a);
        buf.vertex(mat, x1, y0, z0).color(r, g, bl, a);
        buf.vertex(mat, x1, y0, z1).color(r, g, bl, a);
        buf.vertex(mat, x0, y0, z1).color(r, g, bl, a);
        // Top
        buf.vertex(mat, x0, y1, z0).color(r, g, bl, a);
        buf.vertex(mat, x0, y1, z1).color(r, g, bl, a);
        buf.vertex(mat, x1, y1, z1).color(r, g, bl, a);
        buf.vertex(mat, x1, y1, z0).color(r, g, bl, a);
        // North (z0)
        buf.vertex(mat, x0, y0, z0).color(r, g, bl, a);
        buf.vertex(mat, x0, y1, z0).color(r, g, bl, a);
        buf.vertex(mat, x1, y1, z0).color(r, g, bl, a);
        buf.vertex(mat, x1, y0, z0).color(r, g, bl, a);
        // South (z1)
        buf.vertex(mat, x0, y0, z1).color(r, g, bl, a);
        buf.vertex(mat, x1, y0, z1).color(r, g, bl, a);
        buf.vertex(mat, x1, y1, z1).color(r, g, bl, a);
        buf.vertex(mat, x0, y1, z1).color(r, g, bl, a);
        // West (x0)
        buf.vertex(mat, x0, y0, z0).color(r, g, bl, a);
        buf.vertex(mat, x0, y0, z1).color(r, g, bl, a);
        buf.vertex(mat, x0, y1, z1).color(r, g, bl, a);
        buf.vertex(mat, x0, y1, z0).color(r, g, bl, a);
        // East (x1)
        buf.vertex(mat, x1, y0, z0).color(r, g, bl, a);
        buf.vertex(mat, x1, y1, z0).color(r, g, bl, a);
        buf.vertex(mat, x1, y1, z1).color(r, g, bl, a);
        buf.vertex(mat, x1, y0, z1).color(r, g, bl, a);
    }

    private static void drawOutlineBox(BufferBuilder buf, Matrix4f mat, Box b,
                                       float r, float g, float bl, float a) {
        float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ;
        float x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;

        // Bottom ring
        line(buf, mat, x0, y0, z0, x1, y0, z0, r, g, bl, a);
        line(buf, mat, x1, y0, z0, x1, y0, z1, r, g, bl, a);
        line(buf, mat, x1, y0, z1, x0, y0, z1, r, g, bl, a);
        line(buf, mat, x0, y0, z1, x0, y0, z0, r, g, bl, a);
        // Top ring
        line(buf, mat, x0, y1, z0, x1, y1, z0, r, g, bl, a);
        line(buf, mat, x1, y1, z0, x1, y1, z1, r, g, bl, a);
        line(buf, mat, x1, y1, z1, x0, y1, z1, r, g, bl, a);
        line(buf, mat, x0, y1, z1, x0, y1, z0, r, g, bl, a);
        // Verticals
        line(buf, mat, x0, y0, z0, x0, y1, z0, r, g, bl, a);
        line(buf, mat, x1, y0, z0, x1, y1, z0, r, g, bl, a);
        line(buf, mat, x1, y0, z1, x1, y1, z1, r, g, bl, a);
        line(buf, mat, x0, y0, z1, x0, y1, z1, r, g, bl, a);
    }

    private static void line(BufferBuilder buf, Matrix4f mat,
                              float x0, float y0, float z0,
                              float x1, float y1, float z1,
                              float r, float g, float b, float a) {
        buf.vertex(mat, x0, y0, z0).color(r, g, b, a);
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a);
    }
}
