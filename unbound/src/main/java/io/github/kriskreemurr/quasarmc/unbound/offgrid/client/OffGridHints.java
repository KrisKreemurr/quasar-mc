package io.github.kriskreemurr.quasarmc.unbound.offgrid.client;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * Key hints in the bottom-right corner while you hold a carpet (user, 2026-12-01: "add the tool tips on the bottom
 * right side for now"). Off: only the toggle. On: turning, step, copy angle, free placement, the current angle and
 * why the preview can't go there. Key names follow your bindings.
 */
public final class OffGridHints {
    private OffGridHints() {}

    static final int MARGIN = 4, LINE = 10, PAD = 2;
    static final int ON = 0xFF7CFF7C, OFF = 0xFFAAAAAA, TEXT = 0xFFFFFFFF, DIM = 0xFFBBBBBB, BAD = 0xFFFF6060;
    static final int BACKDROP = 0x80000000;

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "offgrid_hints"), OffGridHints::render);
    }

    private record Line(String text, int color) {}

    private static String key(KeyMapping k) {
        return "[" + k.getTranslatedKeyMessage().getString() + "]";
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator()) return;
        if (!OffGrid.canGoOffGrid(mc.player.getMainHandItem())) return;
        List<Line> lines = new ArrayList<>();
        boolean on = OffGridClient.on;
        lines.add(new Line(key(OffGridClient.TOGGLE) + " Off-grid: " + (on ? "ON" : "OFF"), on ? ON : OFF));
        if (on) {
            boolean fence = OffGrid.isFenceItem(mc.player.getMainHandItem());
            if (fence && OffGridClient.ghost != null && OffGridClient.snapped) {
                float t = OffGridClient.fenceTurn;
                lines.add(new Line(key(OffGridClient.TURN_LEFT) + " " + key(OffGridClient.TURN_RIGHT) + " Fence turn: "
                        + (t > 0 ? "+" : "") + Math.round(t) + "°" + (t == 0 ? " (straight)" : ""), TEXT));
            } else {
                float shown = OffGridClient.ghost != null ? OffGridClient.gyaw : OffGridClient.yaw;
                String angle = (Math.round(shown * 10f) / 10f) + "°";
                lines.add(new Line(key(OffGridClient.TURN_LEFT) + " " + key(OffGridClient.TURN_RIGHT) + " Turn: " + angle
                        + (OffGridClient.ghost != null && OffGridClient.snapped ? " (lined up)" : ""), TEXT));
            }
            lines.add(new Line(key(OffGridClient.STEP) + " Turn step: " + OffGridClient.STEPS[OffGridClient.step] + "°", TEXT));
            lines.add(new Line(key(OffGridClient.COPY) + (fence ? " Copy angle of an object / straight" : " Copy angle of an object"), DIM));
            lines.add(new Line("Hold " + key(OffGridClient.FREE) + " Don't line up", DIM));
            if (OffGridClient.ghost == null) lines.add(new Line("Aim at the top of a block", DIM));
            else if (OffGridClient.why != null) lines.add(new Line("Can't place: " + OffGridClient.why, BAD));
        }
        Font font = mc.font;
        int width = 0;
        for (Line l : lines) width = Math.max(width, font.width(l.text()));
        int right = g.guiWidth() - MARGIN;
        int top = g.guiHeight() - MARGIN - lines.size() * LINE;
        g.fill(right - width - PAD * 2, top - PAD, right, top + lines.size() * LINE, BACKDROP);
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            g.text(font, l.text(), right - PAD - font.width(l.text()), top + i * LINE + 1, l.color(), true);
        }
    }
}
