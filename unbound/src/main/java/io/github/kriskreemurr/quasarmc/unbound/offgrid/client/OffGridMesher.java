package io.github.kriskreemurr.quasarmc.unbound.offgrid.client;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.SectionBufferBuilder;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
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

    /** rails: for a fence post, its linked neighbours (each post draws the half rail toward each of them) */
    private record Prepared(OffGridPiece piece, List<OffGrid.Part> parts, List<BlockStateModel> models,
                            List<OffGridPiece> links, @org.jspecify.annotations.Nullable BlockState railState,
                            @org.jspecify.annotations.Nullable BlockStateModel railModel) {}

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
            if (OffGrid.isFence(p.state())) {
                // the vanilla fence model with its north side: we take only the rail quads from it
                BlockState rail = p.state().getBlock().defaultBlockState().setValue(net.minecraft.world.level.block.FenceBlock.NORTH, true);
                mine.add(new Prepared(p, parts, ms, OffGrid.links(level, p), rail, models.get(rail)));
            } else {
                mine.add(new Prepared(p, parts, ms, List.of(), null, null));
            }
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
        for (OffGridPiece q : pr.links()) meshRail(ctx, renderer, origin, p, pr.railState(), pr.railModel(), q);
    }

    /** a fence post is 4 pixels square around the block centre; anything reaching past it is part of a rail */
    private static final float POST_EDGE = 6f / 16f - 1e-3f;

    /**
     * Half a rail, from this post to the middle of the gap to the next one: the vanilla north rail (which runs from
     * the post centre to the block edge, half a block) turned toward the neighbour and made longer to reach the
     * middle. The texture is extended, not stretched: along the rail, UVs keep their pixels-per-block, growing from
     * the end with the smallest UV (stays inside the plank texture: a 1.5-block link needs about 13 of 16 pixels).
     */
    private static void meshRail(AddSectionGeometryEvent.SectionRenderingContext ctx, ModelBlockRenderer renderer, BlockPos origin,
                                 OffGridPiece p, BlockState state, BlockStateModel model, OffGridPiece q) {
        double dx = q.x() - p.x(), dz = q.z() - p.z(), len = Math.hypot(dx, dz);
        if (len < 1e-3) return;
        // local -z points at the neighbour: v = (sin r, cos r) = -(dx, dz) / len
        double vx0 = -dx / len, vz0 = -dz / len;
        float ux = (float) -vz0, uz = (float) vx0, vx = (float) vx0, vz = (float) vz0;
        // u = (c, -s), v = (s, c) for yaw r: with v = (s, c), u = (c, -s) = (vz, -vx)
        ux = (float) vz0;
        uz = (float) -vx0;
        float stretch = (float) (len / 2.0 / 0.5); // half the gap, vanilla half rail is 0.5 long
        BlockPos cell = p.cell();
        float cx = (float) (p.x() - origin.getX()), cy = (float) (p.y() - origin.getY()), cz = (float) (p.z() - origin.getZ());
        final float fux = ux, fuz = uz, fvx = vx, fvz = vz;
        BlockQuadOutput out = (x, y, z, quad, instance) -> {
            float minZ = Float.MAX_VALUE;
            for (int v = 0; v < 4; v++) minZ = Math.min(minZ, quad.position(v).z());
            if (minZ >= POST_EDGE) return; // a post face, not a rail
            float[] lz = new float[4], nlz = new float[4], us = new float[4], vs = new float[4], other = new float[4];
            for (int v = 0; v < 4; v++) {
                lz[v] = quad.position(v).z() - 0.5f;
                other[v] = quad.position(v).x() + quad.position(v).y() * 7.31f; // any change across the rail
                nlz[v] = lz[v] < 0 ? lz[v] * stretch : lz[v];
                long uv = quad.packedUV(v);
                us[v] = UVPair.unpackU(uv);
                vs[v] = UVPair.unpackV(uv);
            }
            extend(lz, nlz, other, us);
            extend(lz, nlz, other, vs);
            Vector3fc n = quad.direction().getUnitVec3f();
            float nx = n.x() * fux + n.z() * fvx, nz = n.x() * fuz + n.z() * fvz;
            float[] wx = new float[4], wy = new float[4], wz = new float[4];
            long[] uvs = new long[4];
            for (int v = 0; v < 4; v++) {
                Vector3fc pos = quad.position(v);
                float lx = pos.x() - 0.5f;
                wx[v] = cx + lx * fux + nlz[v] * fvx;
                wy[v] = cy + pos.y();
                wz[v] = cz + lx * fuz + nlz[v] * fvz;
                uvs[v] = UVPair.pack(us[v], vs[v]);
                instance.setLightCoords(v, lightAt(ctx.getRegion(), origin.getX() + wx[v], cell.getY(), origin.getZ() + wz[v]));
            }
            emit(ctx, quad, instance, wx, wy, wz, uvs, nx, n.y(), nz);
        };
        renderer.tesselateBlock(out, 0f, 0f, 0f, ctx.getRegion(), cell, state, model, state.getSeed(cell));
    }

    /**
     * One texture coordinate of a quad's 4 vertices, after the rail got longer (lz -> nlz): keep its rate per block
     * along the rail and re-lay it from the vertex with the smallest value, so it only grows (no stretching, and it
     * never runs below where the original started).
     */
    private static void extend(float[] lz, float[] nlz, float[] other, float[] t) {
        // rate of t along the rail, from two vertices that differ ONLY along it (an edge running lengthwise):
        // a diagonal pair would mix in the change across the rail and skew the texture
        float rate = 0;
        boolean found = false;
        for (int i = 0; i < 4 && !found; i++) {
            for (int j = i + 1; j < 4; j++) {
                if (Math.abs(lz[i] - lz[j]) > 1e-4f && Math.abs(other[i] - other[j]) < 1e-4f) {
                    rate = (t[i] - t[j]) / (lz[i] - lz[j]);
                    found = true;
                    break;
                }
            }
        }
        if (!found || Math.abs(rate) < 1e-9f) return;
        int anchor = 0;
        for (int i = 1; i < 4; i++) if (t[i] < t[anchor]) anchor = i;
        float base = t[anchor] - rate * nlz[anchor];
        // the anchor keeps its value; the others follow the same rate from it
        for (int i = 0; i < 4; i++) t[i] = base + rate * nlz[i] + (t[anchor] - (base + rate * nlz[anchor]));
    }

    private static void meshPart(AddSectionGeometryEvent.SectionRenderingContext ctx, ModelBlockRenderer renderer, BlockPos origin,
                                 OffGridPiece p, BlockState state, BlockStateModel model, double px, double pz, double[] a) {
        BlockPos cell = BlockPos.containing(px, p.y() + 1e-4, pz);
        float cx = (float) (px - origin.getX()), cy = (float) (p.y() - origin.getY()), cz = (float) (pz - origin.getZ());
        float ux = (float) a[0], uz = (float) a[1], vx = (float) a[2], vz = (float) a[3];
        BlockQuadOutput out = (x, y, z, quad, instance) -> {
            Vector3fc n = quad.direction().getUnitVec3f();
            float nx = n.x() * ux + n.z() * vx, nz = n.x() * uz + n.z() * vz;
            float[] wx = new float[4], wy = new float[4], wz = new float[4];
            long[] uvs = new long[4];
            for (int v = 0; v < 4; v++) {
                Vector3fc pos = quad.position(v);
                float lx = pos.x() - 0.5f, lz = pos.z() - 0.5f;
                wx[v] = cx + lx * ux + lz * vx;
                wy[v] = cy + pos.y();
                wz[v] = cz + lx * uz + lz * vz;
                uvs[v] = quad.packedUV(v);
                // emission is added by the section builder from the quad's material (getLightCoordsWithEmission)
                instance.setLightCoords(v, lightAt(ctx.getRegion(), origin.getX() + wx[v], cell.getY(), origin.getZ() + wz[v]));
            }
            emit(ctx, quad, instance, wx, wy, wz, uvs, nx, n.y(), nz);
        };
        renderer.tesselateBlock(out, 0f, 0f, 0f, ctx.getRegion(), cell, state, model, state.getSeed(cell));
    }

    /**
     * 26.4: section meshes hold a per-face record (whole-block offset in the section, tint, light) plus a shared table
     * of quad shapes, so a rotated face becomes its own shape: corners relative to a block offset inside the section.
     */
    private static void emit(AddSectionGeometryEvent.SectionRenderingContext ctx, BakedQuad quad, QuadInstance instance,
                             float[] wx, float[] wy, float[] wz, long[] uvs, float nx, float ny, float nz) {
        float minX = Math.min(Math.min(wx[0], wx[1]), Math.min(wx[2], wx[3]));
        float minY = Math.min(Math.min(wy[0], wy[1]), Math.min(wy[2], wy[3]));
        float minZ = Math.min(Math.min(wz[0], wz[1]), Math.min(wz[2], wz[3]));
        // the offset is packed at 1/15 block steps around 0..16, so keep it to whole blocks inside the section
        float ox = Math.clamp((float) Math.floor(minX), 0f, 15f);
        float oy = Math.clamp((float) Math.floor(minY), 0f, 15f);
        float oz = Math.clamp((float) Math.floor(minZ), 0f, 15f);
        BakedQuad shape = new BakedQuad(
                new Vector3f(wx[0] - ox, wy[0] - oy, wz[0] - oz), new Vector3f(wx[1] - ox, wy[1] - oy, wz[1] - oz),
                new Vector3f(wx[2] - ox, wy[2] - oy, wz[2] - oz), new Vector3f(wx[3] - ox, wy[3] - oy, wz[3] - oz),
                uvs[0], uvs[1], uvs[2], uvs[3],
                Direction.getApproximateNearest(nx, ny, nz), quad.materialInfo(), quad.bakedNormals(), quad.bakedColors());
        SectionBufferBuilder buf = ctx.getOrCreateChunkBuffer(quad.materialInfo().layer());
        buf.addQuad(ox, oy, oz, shape, instance);
    }
}
