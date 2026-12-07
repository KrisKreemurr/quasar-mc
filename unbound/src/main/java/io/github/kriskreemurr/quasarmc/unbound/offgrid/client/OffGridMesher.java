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
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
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
 * into the section buffer, lit again at its real position ({@link #lightAt}). Side shading and ambient occlusion
 * follow the unturned model (like a falling block).
 */
final class OffGridMesher {
    private OffGridMesher() {}

    private record Prepared(OffGridPiece piece, List<OffGrid.Part> parts, List<BlockStateModel> models) {}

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
            if (p.cell().getY() >> 4 != sy) continue;
            List<OffGrid.Part> parts = OffGrid.parts(p.state());
            List<BlockStateModel> ms = new ArrayList<>();
            for (OffGrid.Part part : parts) ms.add(models.get(part.state()));
            mine.add(new Prepared(p, parts, ms));
        }
        if (mine.isEmpty()) return;
        boolean ao = mc.options.ambientOcclusion().get();
        BlockColors colors = mc.getBlockColors();
        e.addRenderer(ctx -> {
            ModelBlockRenderer renderer = new ModelBlockRenderer(ao, false, colors);
            for (Prepared pr : mine) mesh(ctx, renderer, origin, pr);
        });
    }

    /**
     * Smooth light at a turned vertex's real position (x/z in world space) in the carpet's block layer: the four
     * cells around it blended by distance, like terrain corners. Goes through vanilla's per-block light lookup, which
     * Quasium's round light answers during a section build, so the carpet follows the round falloff around a torch
     * instead of its one cell's light turned with it. Solid cells (no light inside) don't count.
     */
    private static int lightAt(BlockAndTintGetter region, double x, int y, double z) {
        double fx = x - 0.5, fz = z - 0.5;
        int x0 = (int) Math.floor(fx), z0 = (int) Math.floor(fz);
        double tx = fx - x0, tz = fz - z0;
        double block = 0, sky = 0, wsum = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                pos.set(x0 + i, y, z0 + j);
                BlockState state = region.getBlockState(pos);
                if (state.isSolidRender()) continue;
                double w = (i == 0 ? 1 - tx : tx) * (j == 0 ? 1 - tz : tz);
                if (w <= 0) continue;
                int packed = LightCoordsUtil.getLightCoords(region, pos);
                block += (packed & 0xFFFF) * w;
                sky += (packed >>> 16) * w;
                wsum += w;
            }
        }
        if (wsum <= 1e-6) {
            pos.set((int) Math.floor(x), y, (int) Math.floor(z));
            return LightCoordsUtil.getLightCoords(region, pos);
        }
        return ((int) Math.round(block / wsum) & 0xFFFF) | ((int) Math.round(sky / wsum) << 16);
    }

    /** build thread: every part of the piece (a bed: foot and head) */
    private static void mesh(AddSectionGeometryEvent.SectionRenderingContext ctx, ModelBlockRenderer renderer, BlockPos origin, Prepared pr) {
        OffGridPiece p = pr.piece();
        double[] a = OffGrid.axes(p.yaw());
        for (int i = 0; i < pr.parts().size(); i++) {
            OffGrid.Part part = pr.parts().get(i);
            double px = p.x() + part.u() * a[0] + part.v() * a[2], pz = p.z() + part.u() * a[1] + part.v() * a[3];
            meshPart(ctx, renderer, origin, p, part.state(), pr.models().get(i), px, pz, a);
        }
    }

    private static void meshPart(AddSectionGeometryEvent.SectionRenderingContext ctx, ModelBlockRenderer renderer, BlockPos origin,
                                 OffGridPiece p, BlockState state, BlockStateModel model, double px, double pz, double[] a) {
        BlockPos cell = BlockPos.containing(px, p.y() + 1e-4, pz);
        float cx = (float) (px - origin.getX()), cy = (float) (p.y() - origin.getY()), cz = (float) (pz - origin.getZ());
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
                float wx = cx + lx * ux + lz * vx, wz = cz + lx * uz + lz * vz;
                int light = lightAt(ctx.getRegion(), origin.getX() + wx, cell.getY(), origin.getZ() + wz);
                if (emission > 0) light = LightCoordsUtil.withBlock(light, Math.max(LightCoordsUtil.block(light), emission));
                buf.addVertex(wx, cy + pos.y(), wz,
                        ARGB.multiply(instance.getColor(v), quad.bakedColors().color(v)),
                        UVPair.unpackU(uv), UVPair.unpackV(uv), instance.overlayCoords(),
                        light, nx, n.y(), nz);
            }
        };
        renderer.tesselateBlock(out, 0f, 0f, 0f, ctx.getRegion(), cell, state, model, state.getSeed(cell));
    }
}
