package io.github.kriskreemurr.quasarmc.unbound.hud;

import java.util.Random;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import io.github.kriskreemurr.quasarmc.unbound.thirst.ThirstClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;

/**
 * Thirst row: 10 droplets (user's 9x9 sprites) right above the food row, same spacing and right edge
 * as food. Air bubbles stack above it.
 * <ul>
 * <li>Blink (white-outlined container) when you drink, or when something takes 2+ points at once;
 * the normal slow drain doesn't blink.</li>
 * <li>Jiggle like hunger once thirst is 3 droplets or less.</li>
 * <li>Hidden while riding something whose hearts take the food row (vanilla hides food then too).</li>
 * </ul>
 */
public final class QuasarThirstRow {
    private static HudArt.Pair sprite(String name) {
        return HudArt.of(QuasarUnbound.MODID, "thirst/" + name);
    }
    private static final HudArt.Pair EMPTY = sprite("thirst_empty");
    private static final HudArt.Pair BLINKING = sprite("thirst_blinking");
    private static final HudArt.Pair FULL = sprite("thirst_full");
    private static final HudArt.Pair HALF = sprite("thirst_half");
    /** Fill by quarters of a drop (index 0 unused). A drop is 2 points, so a quarter is half a point.
     *  Partial drops drain top-down like a glass of water (wavy surface line). */
    private static final HudArt.Pair[] FILL = { null, sprite("thirst_quarter"), HALF, sprite("thirst_3quarters"), FULL };

    /** Jiggle at this many points or fewer (3 droplets). */
    static final int LOW = 6;
    static final int BLINK_GAIN_TICKS = 10, BLINK_LOSS_TICKS = 20;

    private static int lastValue = -1;
    private static int blinkUntil = 0;
    private final static Random RANDOM = new Random();

    private QuasarThirstRow() {}

    public static void register(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.FOOD_LEVEL, Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "thirst"),
                QuasarThirstRow::draw);
    }

    private static void draw(GuiGraphicsExtractor g) {
        if (net.minecraft.client.Minecraft.getInstance().gui.hud.isHidden()) return; // F1 / Quasar Studio: wrapped layers lose vanilla's hidden check
        Minecraft mc = Minecraft.getInstance();
        Hud hud = mc.gui.hud;
        if (hud.isHidden() || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        if (!(mc.getCameraEntity() instanceof Player player) || player.isSpectator()) return;
        // a mount's hearts take the food row: hide like vanilla's food
        if (player.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth()) return;

        int v = ThirstClientState.value;
        int tick = player.tickCount;
        if (lastValue >= 0 && v != lastValue) {
            if (v > lastValue) blinkUntil = tick + BLINK_GAIN_TICKS;
            else if (lastValue - v >= 2) blinkUntil = tick + BLINK_LOSS_TICKS;
        }
        if (blinkUntil - tick > 40) blinkUntil = 0; // tickCount restarted (respawn / new world)
        lastValue = v;
        boolean blink = blinkUntil > tick && (blinkUntil - tick) / 3 % 2 == 1;

        int right = QuasarHotbar.left(g) + QuasarHotbar.WIDTH + QuasarHotbar.SIDE_REACH;
        int y = g.guiHeight() - hud.rightHeight;
        RANDOM.setSeed(tick * 312871L);
        boolean jiggle = v <= LOW && tick % (v * 3 + 1) == 0;
        int halfPoints = v * 2 - (ThirstClientState.half && v > 0 ? 1 : 0);
        for (int i = 0; i < 10; i++) {
            int x = right - 9 - i * QuasarHotbar.ICON_PITCH;
            int yo = jiggle ? y + RANDOM.nextInt(3) - 1 : y;
            g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, (blink ? BLINKING : EMPTY).get(), x, yo, 9, 9);
            int q = Math.max(0, Math.min(4, halfPoints - i * 4));
            if (q > 0) g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, FILL[q].get(), x, yo, 9, 9);
        }
        hud.rightHeight += 10;
    }
}
