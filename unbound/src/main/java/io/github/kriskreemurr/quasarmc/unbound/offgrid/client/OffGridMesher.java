package io.github.kriskreemurr.quasarmc.unbound.offgrid.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridChunkData;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridPiece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import org.joml.Vector3fc;

/**
 * Bakes off-grid pieces into the chunk section mesh (NeoForge's section-geometry hook), so Quasar Meshelium draws them
 * with the terrain: same smooth light, ambient occlusion, round light and colored light as the blocks around them, and
 * no per-frame cost.
 *
 * <p>How: vanilla's block renderer lights the piece's model as if it sat on the grid in the cell holding its centre
 * (real neighbours → real AO and light), and every quad it produces is turned around the piece's centre on the way
 * into the section buffer. Side shading follows each face's direction before turning (like a falling block).
 */
final class OffGridMesher {
    private OffGridMesher() {}

    private record Prepared(OffGridPiece piece, BlockStateModel model) {}

    /** main thread, when a section is about to be rebuilt: pick its pieces and add a renderer for the build thread */
    static void onSectionRebuild(AddSectionGeometryEvent e) {
        Level level = e.getLevel();
        BlockPos origin = e.getSectionOrigin();
        LevelChunk chunk = level.getChunkSource().getChunkNow(origin.getX() >> 4, origin.getZ() >> 4);
        if (chunk == null) return;
        OffGridChunkData data = chunk.getExistingDataOrNull(OffGrid.DATA.get());
        if (data == null || data.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        var models = mc.getModelManager().getBlockStateModelSet();
        List<Prepared> mine = new ArrayList<>();
        int sy = origin.getY() >> 4;
        for (OffGridPiece p : data.pieces()) {
            if (p.cell().getY() >> 4 == sy) mine.add(new Prepared(p, models.get(p.state())));
        }
        if (mine.isEmpty()) return;
        boolean ao = mc.options.ambientOcclusion().get();
        BlockColors colors = mc.getBlockColors();
        e.addRenderer(ctx -> {
            ModelBlockRenderer renderer = new ModelBlockRenderer(ao, false, colors);
            for (Prepared pr : mine) mesh(ctx, renderer, origin, pr);
        });
    }

    /** build thread */
    private static void mesh(AddSectionGeometryEvent.SectionRenderingContext ctx, ModelBlockRenderer renderer, BlockPos origin, Prepared pr) {
        OffGridPiece p = pr.piece();
        BlockPos cell = p.cell();
        float cx = (float) (p.x() - origin.getX()), cy = (float) (p.y() - origin.getY()), cz = (float) (p.z() - origin.getZ());
        double[] a = OffGrid.axes(p.yaw());
        float ux = (float) a[0], uz = (float) a[1], vx = (float) a[2], vz = (float) a[3];
        BlockQuadOutput out = (x, y, z, quad, instance) -> {
            VertexConsumer buf = ctx.getOrCreateChunkBuffer(quad.materialInfo().layer());
            Vector3fc n = quad.direction().getUnitVec3f();
            float nx = n.x() * ux + n.z() * vx, nz = n.x() * uz + n.z() * vz;
            int emission = quad.materialInfo().lightEmission();
            for (int v = 0; v < 4; v++) {
                Vector3fc pos = quad.position(v);
                float lx = pos.x() - 0.5f, lz = pos.z() - 0.5f;
                long uv = quad.packedUV(v);
                buf.addVertex(cx + lx * ux + lz * vx, cy + pos.y(), cz + lx * uz + lz * vz,
                        ARGB.multiply(instance.getColor(v), quad.bakedColors().color(v)),
                        UVPair.unpackU(uv), UVPair.unpackV(uv), instance.overlayCoords(),
                        instance.getLightCoordsWithEmission(v, emission), nx, n.y(), nz);
            }
        };
        renderer.tesselateBlock(out, 0f, 0f, 0f, ctx.getRegion(), cell, p.state(), pr.model(), p.state().getSeed(cell));
    }
}
