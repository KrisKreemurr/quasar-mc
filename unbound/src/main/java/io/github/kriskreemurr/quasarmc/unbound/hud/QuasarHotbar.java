package io.github.kriskreemurr.quasarmc.unbound.hud;

import java.lang.reflect.Method;

import org.joml.Matrix3x2fStack;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.HudLayer;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;

/**
 * Quasar's own hotbar: nine 24x24 tilted slots with 1 px gaps (224x24 strip),
 * a 26x26 selection frame, and the offhand drawn as one more slot.
 *
 * The hotbar is 2 px taller than vanilla's and sits BOTTOM_GAP px off the bottom,
 * and the XP bar above it ({@link QuasarXpBar}) is 1 px taller, so everything vanilla
 * stacks above them (XP level, hearts, hunger, armor, air) moves up by {@link #LIFT} px.
 */
public final class QuasarHotbar {
    private static final HudArt.Pair HOTBAR = HudArt.of(QuasarUnbound.MODID, "hotbar");
    private static final HudArt.Pair SELECTION = HudArt.of(QuasarUnbound.MODID, "hotbar_selection");
    /** user's red X (24x24, same size as a slot) drawn over the offhand slot while it's disabled */
    private static final Identifier OFFHAND_X = Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "hud/offhand_disabled");

    static final int SLOT = 24, PITCH = 25, WIDTH = 224, HEIGHT = 24;
    /** Space between the hotbar and the bottom of the screen. */
    static final int BOTTOM_GAP = 3;
    /** How far above vanilla's positions the stat rows (hearts, armor, food, air) move. */
    static final int LIFT = 7;
    /** How far above vanilla's positions the locator / horse-jump bars move (lines up with our XP bar). */
    static final int BAR_LIFT = 6;
    /** How far past the hotbar the stat rows reach: out to the outer edge of the offhand / sanity dial. */
    static final int SIDE_REACH = 24 + 13; // SLOT + OFFHAND_GAP (declared below)
    /** Distance between stat icons: 9-px icons with 1 px of space (vanilla: 8). */
    static final int ICON_PITCH = 10;
    /** GUI width seen by the last hotbar draw; stat icons are drawn after it in the same frame. */
    private static int guiWidth = 0;
    /** Gap between the hotbar and the offhand slot (half a slot plus 1). */
    static final int OFFHAND_GAP = 13;

    private QuasarHotbar() {}

    public static void register(RegisterHudLayersEvent event) {
        event.wrapLayer(VanillaHudLayers.HOTBAR, vanilla -> g -> draw(g, vanilla));
    }

    /** True when the offhand slot goes left of the hotbar (main hand set to Right). */
    static boolean offhandOnLeft(Player player) {
        return player.getMainArm() == HumanoidArm.RIGHT;
    }

    /** Top edge of the hotbar strip on screen. */
    static int top(GuiGraphicsExtractor g) {
        return g.guiHeight() - HEIGHT - BOTTOM_GAP;
    }

    /** Left edge of the hotbar strip on screen. */
    static int left(GuiGraphicsExtractor g) {
        return g.guiWidth() / 2 - WIDTH / 2;
    }

    /** Draws a vanilla bar layer {@link #BAR_LIFT} px higher. */
    static HudLayer lifted(HudLayer vanilla) {
        return lifted(vanilla, BAR_LIFT);
    }

    /** New x for a left-side stat icon (hearts, armor) drawn by vanilla at {@code x}. */
    public static int respaceLeft(int x) {
        if (guiWidth == 0) return x;
        int rel = x - (guiWidth / 2 - 91);
        int i = Math.floorDiv(rel + 4, 8);
        return guiWidth / 2 - WIDTH / 2 - SIDE_REACH + i * ICON_PITCH + (rel - i * 8);
    }

    /** Index (0 = leftmost) of a left-side stat icon drawn by vanilla at {@code x}. */
    public static int leftIconIndex(int x) {
        if (guiWidth == 0) return 0;
        return Math.floorMod(Math.floorDiv(x - (guiWidth / 2 - 91) + 4, 8), 10);
    }

    /** New x for a right-side stat icon (food, air, mount hearts) drawn by vanilla at {@code x}. */
    public static int respaceRight(int x) {
        if (guiWidth == 0) return x;
        int rel = (guiWidth / 2 + 91 - 9) - x;
        int i = Math.floorDiv(rel + 4, 8);
        return guiWidth / 2 - WIDTH / 2 + WIDTH + SIDE_REACH - 9 - i * ICON_PITCH - (rel - i * 8);
    }

    /** Draws a vanilla layer {@code lift} px higher. */
    static HudLayer lifted(HudLayer vanilla, int lift) {
        return g -> {
            if (net.minecraft.client.Minecraft.getInstance().gui.hud.isHidden()) return; // F1 / Quasar Studio: wrapped layers lose vanilla's hidden check
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(0, -lift);
            vanilla.render(g);
            pose.popMatrix();
        };
    }

    private static void draw(GuiGraphicsExtractor g, HudLayer vanilla) {
        if (net.minecraft.client.Minecraft.getInstance().gui.hud.isHidden()) return; // F1 / Quasar Studio: wrapped layers lose vanilla's hidden check
        Minecraft mc = Minecraft.getInstance();
        Hud hud = mc.gui.hud;
        // Rows stacked above the hotbar (hearts, armor, food, air) start LIFT px higher.
        int lift = LIFT + (QuasarXpBar.jumpBarStacked() ? QuasarXpBar.JUMP_ABOVE : 0);
        hud.leftHeight += lift;
        hud.rightHeight += lift;

        if (!(mc.getCameraEntity() instanceof Player player) || mc.gameMode == null || mc.player == null
                || mc.player.isSpectator()) {
            guiWidth = 0; // vanilla layout for anything drawn this frame
            vanilla.render(g); // spectator menu keeps vanilla's look
            return;
        }

        guiWidth = g.guiWidth();
        int x = left(g);
        int y = top(g);
        g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, HOTBAR.get(), x, y, WIDTH, HEIGHT);
        int sel = player.getInventory().getSelectedSlot();
        g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, SELECTION.get(), x + sel * PITCH - 1, y - 1, SLOT + 2, SLOT + 2);

        // Offhand slot is always shown (empty frame when nothing is held), one slot cut from the strip.
        ItemStack offhand = player.getOffhandItem();
        // Vanilla rule: offhand on the left for right-handed players, right for left-handed.
        // The sanity dial takes the other side.
        int offX = offhandOnLeft(player) ? x - SLOT - OFFHAND_GAP : x + WIDTH + OFFHAND_GAP;
        g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, HOTBAR.get(), WIDTH, HEIGHT, 0, 0, offX, y, SLOT, SLOT);

        int seed = 1;
        for (int i = 0; i < 9; i++) {
            slot(g, player, player.getInventory().getItem(i), x + i * PITCH + 4, y + 4, seed++);
        }
        slot(g, player, offhand, offX + 4, y + 4, seed);
        // two-handed block in the main hand: the offhand is disabled, so its slot greys out and gets the red X (over the item)
        if (io.github.kriskreemurr.quasarmc.unbound.twohand.TwoHanded.blocksOffhand(player)) {
            g.nextStratum();
            g.fill(offX + 2, y + 2, offX + SLOT - 2, y + SLOT - 2, OFFHAND_DISABLED);
            g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, OFFHAND_X, offX, y, SLOT, SLOT);
        }
    }

    /** dark see-through cover on the disabled offhand slot */
    private static final int OFFHAND_DISABLED = 0xA0101010;

    private static Method vanillaSlot;
    private static boolean vanillaSlotFailed;

    /** Item plus count/durability, with vanilla's pick-up bounce when available. */
    private static void slot(GuiGraphicsExtractor g, Player p, ItemStack stack, int x, int y, int seed) {
        if (stack.isEmpty()) return;
        if (!vanillaSlotFailed) {
            try {
                if (vanillaSlot == null) {
                    vanillaSlot = Hud.class.getDeclaredMethod("extractSlot", GuiGraphicsExtractor.class, int.class,
                            int.class, Player.class, ItemStack.class, int.class);
                    vanillaSlot.setAccessible(true);
                }
                vanillaSlot.invoke(Minecraft.getInstance().gui.hud, g, x, y, p, stack, seed);
                return;
            } catch (ReflectiveOperationException | RuntimeException e) {
                vanillaSlotFailed = true;
                QuasarUnbound.LOGGER.warn("Quasar hotbar: vanilla slot drawing unavailable, using plain items", e);
            }
        }
        g.item(p, stack, x, y, seed);
        g.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    }
}
