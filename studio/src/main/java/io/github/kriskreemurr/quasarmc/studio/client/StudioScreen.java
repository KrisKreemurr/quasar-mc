package io.github.kriskreemurr.quasarmc.studio.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The Quasar Studio editor shell: a menu strip on top, a tools panel on the left,
 * a properties panel on the right, a status bar at the bottom, and the live world in
 * the middle. The world keeps running (not a pause screen) and the HUD is hidden
 * while it is open. Everything is drawn with plain boxes for now; icons and a
 * 9-slice frame can replace them later without changing the layout code.
 *
 * Widgets are immediate-mode: each frame registers clickable rectangles in
 * {@link #hits}, and clicks go to the topmost one from the last frame.
 */
public class StudioScreen extends Screen {
    // ---- look ----
    static final int MENU_H = 13, STATUS_H = 12, PANEL_W = 112, PAD = 4;
    static final int C_PANEL = 0xE41B1C21, C_HEADER = 0xFF2A2C33, C_BORDER = 0xFF3B3E48,
            C_BUTTON = 0xFF2F3139, C_HOVER = 0xFF3C3F4A, C_ACCENT = 0xFF3F7FE8,
            C_TEXT = 0xFFE4E5E9, C_DIM = 0xFF878A94, C_BAR = 0xF0141519;

    // ---- tools (placeholders until each one is built) ----
    record Tool(String label, String name, String help) {}
    static final Tool[] TOOLS = {
            new Tool("R+", "Raise", "Pushes terrain up under the brush. Hold to keep raising."),
            new Tool("R-", "Lower", "Digs terrain down under the brush."),
            new Tool("Sm", "Smooth", "Evens out bumps and spikes, keeps the overall shape."),
            new Tool("Fl", "Flatten", "Levels terrain to the height where you first click."),
            new Tool("Pt", "Paint", "Paints the surface with the active block or palette."),
            new Tool("Rp", "Replace", "Swaps one block for another inside the brush."),
            new Tool("Bx", "Box select", "Drag out a box selection."),
            new Tool("Mg", "Magic select", "Selects connected blocks of the same kind."),
            new Tool("Rd", "Road", "Click points to lay a road that follows the terrain."),
            new Tool("Pa", "Path", "Click points to draw a line or curve of blocks."),
            new Tool("St", "Stamp", "Places the clipboard or a saved build where you click."),
            new Tool("Ey", "Eyedropper", "Picks the block you click into the active slot."),
    };

    // Kept between openings so the editor comes back the way you left it.
    static int tool = 0, radius = 5, strength = 50;
    static boolean leftOpen = true, rightOpen = true, showHelp = false;
    static float speed = 1f;

    // ---- per-open state ----
    private record Hit(int x0, int y0, int x1, int y1, Runnable action) {
        boolean contains(double x, double y) { return x >= x0 && x < x1 && y >= y0 && y < y1; }
    }
    private List<Hit> hits = new ArrayList<>();
    private List<Hit> building = new ArrayList<>();
    private int openMenu = -1;
    private int menuDropX, menuDropY, menuDropW;
    private boolean rotating;
    private boolean hidHud;
    private float oldFlySpeed = -1;
    private int mx, my;

    static final String[] MENUS = {"File", "Edit", "Select", "View", "Tools", "Window", "Help"};

    public StudioScreen() {
        super(Component.literal("Quasar Studio"));
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void added() {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.gui.hud.isHidden()) {
            mc.gui.hud.toggle();
            hidHud = true;
        }
        LocalPlayer p = mc.player;
        if (p != null) {
            Abilities a = p.getAbilities();
            oldFlySpeed = a.getFlyingSpeed();
            if (a.mayfly && !a.flying) {
                a.flying = true;
                p.onUpdateAbilities();
            }
            applySpeed();
        }
    }

    @Override
    public void removed() {
        Minecraft mc = Minecraft.getInstance();
        if (hidHud && mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        if (mc.player != null && oldFlySpeed > 0) mc.player.getAbilities().setFlyingSpeed(oldFlySpeed);
        for (KeyMapping k : moveKeys()) k.setDown(false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        // No blur or dim: the world is the viewport.
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.gameMode.getPlayerMode() != GameType.CREATIVE) {
            onClose();
            return;
        }
        // Fly with the normal movement keys while the cursor is free.
        for (KeyMapping k : moveKeys()) {
            InputConstants.Key key = k.getKey();
            k.setDown(key.getType() == InputConstants.Type.KEYBOARD && InputConstants.isKeyDown(key.getValue()));
        }
        applySpeed();
    }

    private KeyMapping[] moveKeys() {
        var o = Minecraft.getInstance().options;
        return new KeyMapping[] {o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint};
    }

    private void applySpeed() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && oldFlySpeed > 0) p.getAbilities().setFlyingSpeed(oldFlySpeed * speed);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (QuasarStudioClient.TOGGLE.matches(event)) {
            onClose();
            return true;
        }
        if (event.isEscape() && openMenu >= 0) {
            openMenu = -1;
            return true;
        }
        if (event.isEscape() && showHelp) {
            showHelp = false;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        if (event.button() == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.contains(x, y)) {
                    h.action.run();
                    return true;
                }
            }
        }
        if (openMenu >= 0) {
            openMenu = -1;
            return true;
        }
        if (inViewport(x, y) && event.button() == 0) {
            rotating = true;
            return true;
        }
        return inViewport(x, y) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0) rotating = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (rotating && minecraft.player != null) {
            double s = minecraft.getWindow().getGuiScale() * sensitivity();
            minecraft.player.turn(dx * s, dy * s);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    /** Matches vanilla mouse-look feel (same curve as the sensitivity slider). */
    private double sensitivity() {
        double v = minecraft.options.sensitivity().get() * 0.6 + 0.2;
        return v * v * v * 8.0;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (inViewport(x, y) && scrollY != 0) {
            speed = clampSpeed(scrollY > 0 ? speed * 1.25f : speed / 1.25f);
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    static float clampSpeed(float s) {
        if (Math.abs(s - 1f) < 0.05f) return 1f;
        return Math.max(0.25f, Math.min(6f, s));
    }

    private boolean inViewport(double x, double y) {
        return x >= leftEdge() && x < rightEdge() && y >= MENU_H && y < height - STATUS_H;
    }

    private int leftEdge() { return leftOpen ? PANEL_W : 0; }
    private int rightEdge() { return rightOpen ? width - PANEL_W : width; }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        mx = g.mouseX();
        my = g.mouseY();
        building = new ArrayList<>();

        crosshair(g);
        if (leftOpen) leftPanel(g);
        if (rightOpen) rightPanel(g);
        statusBar(g);
        menuBar(g);
        if (showHelp) help(g);
        if (openMenu >= 0) {
            g.nextStratum();
            dropdown(g);
        }
        super.extractRenderState(g);
        hits = building;
    }

    private void crosshair(GuiGraphicsExtractor g) {
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 4, cy, cx + 5, cy + 1, 0xC0FFFFFF);
        g.fill(cx, cy - 4, cx + 1, cy + 5, 0xC0FFFFFF);
    }

    // ---- menu strip

    private void menuBar(GuiGraphicsExtractor g) {
        g.fill(0, 0, width, MENU_H, C_BAR);
        g.fill(0, MENU_H - 1, width, MENU_H, C_BORDER);
        int x = 4;
        g.text(font, "Quasar Studio", x, 3, C_ACCENT, false);
        x += font.width("Quasar Studio") + 10;
        for (int i = 0; i < MENUS.length; i++) {
            int w = font.width(MENUS[i]) + 10;
            final int idx = i, x0 = x;
            boolean hover = over(x, 0, x + w, MENU_H - 1);
            if (openMenu == i || hover) g.fill(x, 0, x + w, MENU_H - 1, openMenu == i ? C_ACCENT : C_HOVER);
            // Moving across the strip while a menu is open switches menus, like desktop apps.
            if (hover && openMenu >= 0 && openMenu != i) openMenu = i;
            g.text(font, MENUS[i], x + 5, 3, C_TEXT, false);
            hit(x, 0, x + w, MENU_H - 1, () -> openMenu = openMenu == idx ? -1 : idx);
            if (openMenu == i) menuDropX = x0;
            x += w;
        }
        String right = "` or Esc to exit";
        g.text(font, right, width - font.width(right) - 4, 3, C_DIM, false);
    }

    private record Item(String label, Runnable action, boolean checked) {}

    private List<Item> items(int menu) {
        List<Item> l = new ArrayList<>();
        switch (menu) {
            case 0 -> {
                l.add(new Item("Open schematic...", null, false));
                l.add(new Item("Save selection...", null, false));
                l.add(new Item("Exit Studio", this::onClose, false));
            }
            case 1 -> {
                l.add(new Item("Undo", null, false));
                l.add(new Item("Redo", null, false));
                l.add(new Item("Copy", null, false));
                l.add(new Item("Paste", null, false));
            }
            case 2 -> {
                l.add(new Item("Box select", () -> tool = 6, tool == 6));
                l.add(new Item("Magic select", () -> tool = 7, tool == 7));
                l.add(new Item("Clear selection", null, false));
            }
            case 3 -> {
                l.add(new Item("Tools panel", () -> leftOpen = !leftOpen, leftOpen));
                l.add(new Item("Properties panel", () -> rightOpen = !rightOpen, rightOpen));
                l.add(new Item("Reset fly speed", () -> speed = 1f, false));
            }
            case 4 -> {
                for (int i = 0; i < TOOLS.length; i++) {
                    final int t = i;
                    l.add(new Item(TOOLS[i].name, () -> tool = t, tool == i));
                }
            }
            case 5 -> {
                boolean any = leftOpen || rightOpen;
                l.add(new Item(any ? "Hide panels" : "Show panels", () -> {
                    leftOpen = !any;
                    rightOpen = !any;
                }, false));
            }
            case 6 -> l.add(new Item("Controls", () -> showHelp = !showHelp, showHelp));
            default -> { }
        }
        return l;
    }

    private void dropdown(GuiGraphicsExtractor g) {
        List<Item> l = items(openMenu);
        int w = 90;
        for (Item it : l) w = Math.max(w, font.width(it.label) + 34);
        int x0 = menuDropX, y0 = MENU_H, rowH = 12;
        int y1 = y0 + l.size() * rowH + 4;
        g.fill(x0, y0, x0 + w, y1, 0xF8202128);
        g.outline(x0, y0, w, y1 - y0, C_BORDER);
        // Swallow clicks on the box itself so they don't fall through to the panels.
        hit(x0, y0, x0 + w, y1, () -> { });
        int y = y0 + 2;
        for (Item it : l) {
            boolean enabled = it.action != null;
            boolean hover = enabled && over(x0 + 1, y, x0 + w - 1, y + rowH);
            if (hover) g.fill(x0 + 1, y, x0 + w - 1, y + rowH, C_ACCENT);
            if (it.checked) g.text(font, "\u2714", x0 + 4, y + 2, C_TEXT, false);
            g.text(font, it.label, x0 + 14, y + 2, enabled ? C_TEXT : C_DIM, false);
            if (!enabled) g.text(font, "soon", x0 + w - font.width("soon") - 4, y + 2, 0xFF5C5F68, false);
            if (enabled) {
                Runnable a = it.action;
                hit(x0 + 1, y, x0 + w - 1, y + rowH, () -> {
                    a.run();
                    openMenu = -1;
                });
            }
            y += rowH;
        }
    }

    // ---- left: tools + tool options

    private void leftPanel(GuiGraphicsExtractor g) {
        int x0 = 0, x1 = PANEL_W, y0 = MENU_H, y1 = height - STATUS_H;
        panel(g, x0, y0, x1, y1);
        int y = header(g, "Tools", x0, y0, x1);
        int cell = 24, gap = 2, cols = 4;
        int gx = x0 + (PANEL_W - (cols * cell + (cols - 1) * gap)) / 2;
        for (int i = 0; i < TOOLS.length; i++) {
            int cx = gx + (i % cols) * (cell + gap), cy = y + (i / cols) * (cell + gap);
            boolean sel = i == tool, hover = over(cx, cy, cx + cell, cy + cell);
            g.fill(cx, cy, cx + cell, cy + cell, sel ? C_ACCENT : hover ? C_HOVER : C_BUTTON);
            g.outline(cx, cy, cell, cell, sel ? 0xFF8DB4FF : C_BORDER);
            String lab = TOOLS[i].label;
            g.text(font, lab, cx + (cell - font.width(lab)) / 2 + 1, cy + 8, C_TEXT, false);
            final int t = i;
            hit(cx, cy, cx + cell, cy + cell, () -> tool = t);
            if (hover) g.setTooltipForNextFrame(font, Component.literal(TOOLS[i].name), mx, my);
        }
        y += ((TOOLS.length + cols - 1) / cols) * (cell + gap) + 4;

        y = header(g, "Tool Options", x0, y, x1);
        Tool t = TOOLS[tool];
        g.text(font, t.name, x0 + PAD, y, C_ACCENT, false);
        y += 12;
        y = stepper(g, "Radius", radius, x0, y, x1, d -> radius = Math.max(1, Math.min(64, radius + d)));
        y = stepper(g, "Strength", strength, x0, y, x1, d -> strength = Math.max(5, Math.min(100, strength + d * 5)));
        y += 4;
        y = g.textWithWordWrap(font, Component.literal(t.help), x0 + PAD, y, PANEL_W - PAD * 2, C_DIM, false);
        y += 6;
        g.text(font, "Not built yet:", x0 + PAD, y, 0xFF5C5F68, false);
        g.text(font, "tools do nothing", x0 + PAD, y + 10, 0xFF5C5F68, false);
    }

    private interface IntStep { void step(int d); }

    private int stepper(GuiGraphicsExtractor g, String label, int value, int x0, int y, int x1, IntStep step) {
        g.text(font, label, x0 + PAD, y + 2, C_TEXT, false);
        int bw = 12, vx = x1 - PAD - bw * 2 - 24;
        smallButton(g, "-", vx, y, bw, () -> step.step(-1));
        String v = Integer.toString(value);
        g.text(font, v, vx + bw + (24 - font.width(v)) / 2, y + 2, C_TEXT, false);
        smallButton(g, "+", vx + bw + 24, y, bw, () -> step.step(1));
        return y + 14;
    }

    // ---- right: active block, palette, history, world

    private void rightPanel(GuiGraphicsExtractor g) {
        int x0 = width - PANEL_W, x1 = width, y0 = MENU_H, y1 = height - STATUS_H;
        panel(g, x0, y0, x1, y1);
        LocalPlayer p = minecraft.player;
        if (p == null) return;
        Inventory inv = p.getInventory();

        int y = header(g, "Active Block", x0, y0, x1);
        ItemStack held = inv.getItem(inv.getSelectedSlot());
        slot(g, x0 + PAD, y, held, true, null);
        String name = held.isEmpty() ? "Empty hand" : held.getHoverName().getString();
        g.text(font, font.plainSubstrByWidth(name, PANEL_W - PAD * 2 - 24), x0 + PAD + 22, y + 5, C_TEXT, false);
        y += 24;

        y = header(g, "Palette", x0, y, x1);
        int per = 5;
        for (int i = 0; i < Inventory.getSelectionSize(); i++) {
            int sx = x0 + PAD + (i % per) * 21, sy = y + (i / per) * 21;
            final int s = i;
            slot(g, sx, sy, inv.getItem(i), i == inv.getSelectedSlot(), () -> inv.setSelectedSlot(s));
        }
        y += ((Inventory.getSelectionSize() + per - 1) / per) * 21 + 4;

        y = header(g, "History", x0, y, x1);
        g.text(font, "No edits yet", x0 + PAD, y, C_DIM, false);
        y += 14;

        y = header(g, "World", x0, y, x1);
        g.text(font, "Time", x0 + PAD, y, C_DIM, false);
        y += 10;
        int bw = (PANEL_W - PAD * 2 - 6) / 4;
        String[][] times = {{"Dawn", "0"}, {"Noon", "6000"}, {"Dusk", "12000"}, {"Night", "18000"}};
        for (int i = 0; i < times.length; i++) {
            String cmd = "time set " + times[i][1];
            smallButton(g, times[i][0], x0 + PAD + i * (bw + 2), y, bw, () -> command(cmd));
        }
        y += 16;
        g.text(font, "Weather", x0 + PAD, y, C_DIM, false);
        y += 10;
        bw = (PANEL_W - PAD * 2 - 4) / 3;
        String[][] weather = {{"Clear", "clear"}, {"Rain", "rain"}, {"Storm", "thunder"}};
        for (int i = 0; i < weather.length; i++) {
            String cmd = "weather " + weather[i][1];
            smallButton(g, weather[i][0], x0 + PAD + i * (bw + 2), y, bw, () -> command(cmd));
        }
        y += 18;
        g.text(font, "Player", x0 + PAD, y, C_DIM, false);
        y += 10;
        Abilities a = p.getAbilities();
        boolean flying = a.flying;
        smallButton(g, flying ? "Flying" : "Walking", x0 + PAD, y, 50, () -> {
            if (!a.mayfly) return;
            a.flying = !a.flying;
            p.onUpdateAbilities();
        });
        g.text(font, String.format(Locale.ROOT, "%.2fx", speed), x0 + PAD + 56, y + 2, C_TEXT, false);
    }

    private void command(String cmd) {
        if (minecraft.player != null) minecraft.player.connection.sendCommand(cmd);
    }

    // ---- bottom: status bar

    private void statusBar(GuiGraphicsExtractor g) {
        int y0 = height - STATUS_H;
        g.fill(0, y0, width, height, C_BAR);
        g.fill(0, y0, width, y0 + 1, C_BORDER);
        String hint = "LMB drag - Look   WASD / Space / Shift - Fly   Scroll - Fly speed";
        g.text(font, font.plainSubstrByWidth(hint, width / 2), 4, y0 + 2, C_DIM, false);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, "Speed %.2fx", speed));
        LocalPlayer p = minecraft.player;
        if (p != null) {
            BlockPos bp = p.blockPosition();
            sb.append(String.format(Locale.ROOT, "   %d, %d, %d", bp.getX(), bp.getY(), bp.getZ()));
        }
        HitResult hr = minecraft.hitResult;
        if (hr instanceof BlockHitResult bh && hr.getType() == HitResult.Type.BLOCK && minecraft.level != null) {
            sb.append("   Target: ").append(minecraft.level.getBlockState(bh.getBlockPos()).getBlock().getName().getString());
        }
        String r = sb.toString();
        g.text(font, r, width - font.width(r) - 4, y0 + 2, C_TEXT, false);
    }

    private void help(GuiGraphicsExtractor g) {
        String[] lines = {
                "Quasar Studio - controls",
                "",
                "Left drag in the world: look around",
                "W A S D: fly    Space / Shift: up / down",
                "Ctrl (sprint): faster    Scroll: fly speed",
                "Click a tool on the left to pick it",
                "Palette: click a slot to make it active",
                "` or Esc: leave Studio",
                "",
                "Tools are placeholders in this build.",
        };
        int w = 0;
        for (String s : lines) w = Math.max(w, font.width(s));
        w += 16;
        int h = lines.length * 10 + 12;
        int x0 = (width - w) / 2, y0 = (height - h) / 2;
        g.fill(x0, y0, x0 + w, y0 + h, 0xF01B1C21);
        g.outline(x0, y0, w, h, C_ACCENT);
        for (int i = 0; i < lines.length; i++) {
            g.text(font, lines[i], x0 + 8, y0 + 6 + i * 10, i == 0 ? C_ACCENT : C_TEXT, false);
        }
        hit(x0, y0, x0 + w, y0 + h, () -> showHelp = false);
    }

    // ---- small helpers

    private void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, C_PANEL);
        g.outline(x0, y0, x1 - x0, y1 - y0, C_BORDER);
        // Clicks on empty panel space should not rotate the camera.
        hit(x0, y0, x1, y1, () -> { });
    }

    /** Draws a section header and returns the y where its content starts. */
    private int header(GuiGraphicsExtractor g, String title, int x0, int y, int x1) {
        g.fill(x0 + 1, y + 1, x1 - 1, y + 12, C_HEADER);
        g.text(font, title, x0 + PAD, y + 3, C_TEXT, false);
        return y + 15;
    }

    private void smallButton(GuiGraphicsExtractor g, String label, int x, int y, int w, Runnable action) {
        boolean hover = over(x, y, x + w, y + 12);
        g.fill(x, y, x + w, y + 12, hover ? C_HOVER : C_BUTTON);
        g.outline(x, y, w, 12, C_BORDER);
        g.text(font, font.plainSubstrByWidth(label, w - 2), x + Math.max(1, (w - font.width(label)) / 2), y + 2, C_TEXT, false);
        hit(x, y, x + w, y + 12, action);
    }

    private void slot(GuiGraphicsExtractor g, int x, int y, ItemStack stack, boolean selected, Runnable action) {
        boolean hover = action != null && over(x, y, x + 20, y + 20);
        g.fill(x, y, x + 20, y + 20, hover ? C_HOVER : C_BUTTON);
        g.outline(x, y, 20, 20, selected ? C_ACCENT : C_BORDER);
        if (!stack.isEmpty()) {
            g.item(stack, x + 2, y + 2);
            if (hover) g.setTooltipForNextFrame(font, stack, mx, my);
        }
        if (action != null) hit(x, y, x + 20, y + 20, action);
    }

    private boolean over(int x0, int y0, int x1, int y1) {
        return mx >= x0 && mx < x1 && my >= y0 && my < y1;
    }

    private void hit(int x0, int y0, int x1, int y1, Runnable action) {
        building.add(new Hit(x0, y0, x1, y1, action));
    }
}
