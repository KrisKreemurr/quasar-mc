package io.github.kriskreemurr.quasarmc.unbound.hud;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Quasar's armor row: the user's shields replace vanilla's, and Protection shows as bulky
 * lapis shields. Protection points = sum of Protection levels on worn armor, capped at 20
 * (vanilla's cap); each icon covers 2 points like armor does. Enchanted shields only go on
 * icons that have armor, so the row never claims armor you don't have.
 *
 * Quarter steps: each icon is 2 armor points, so a quarter is half a point. The armor amount comes from
 * the real (decimal) armor attribute, not vanilla's rounded-down number, so fractional armor shows.
 * Protection overlays go on top in the same quarter steps, never past the armor under them.
 *
 * Sprites are drawn 11x11 (double-resolution art, 22x22; normal shields have a clear border,
 * protect shields fill it), 1 px up-left of vanilla's 9x9 icon position.
 */
public final class QuasarArmorRow {
    private static HudArt.Pair sprite(String n) {
        return HudArt.of(QuasarUnbound.MODID, "armor/" + n);
    }
    /** Indexed by quarters filled: 0 = empty ... 4 = full. */
    private static final HudArt.Pair[] ARMOR_Q = { sprite("armor_empty"), sprite("armor_quarter"), sprite("armor_half"),
            sprite("armor_3quarters"), sprite("armor_full") };
    /** Protection overlays by quarters (index 0 unused); a full one replaces the armor shield. */
    private static final HudArt.Pair[] PROT_Q = { null, sprite("protect_quarter"), sprite("protect_half"),
            sprite("protect_3quarters"), sprite("protect_full") };
    private static final EquipmentSlot[] ARMOR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    /** Extra lift for the armor row above the hearts (user tuned). */
    static final int RAISE = 1;

    private QuasarArmorRow() {}

    /**
     * Draws one armor icon in place of vanilla's.
     * @param vanillaSprite vanilla's armor_full / armor_half / armor_empty id
     * @param vanillaX vanilla's x (before Quasar's respacing), used to find the icon's index
     */
    public static void draw(GuiGraphicsExtractor g, Identifier vanillaSprite, int vanillaX, int y) {
        String path = vanillaSprite.getPath();
        int x = QuasarHotbar.respaceLeft(vanillaX) - 1;
        int iy = y - 1 - RAISE;
        int index = QuasarHotbar.leftIconIndex(vanillaX);
        Player player = Minecraft.getInstance().player;
        int armorQ = quarters(player != null ? player.getAttributeValue(Attributes.ARMOR) : 0, index);
        int protQ = Math.min(armorQ, quarters(protectionPoints(), index));
        if (protQ == 4) {
            g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, PROT_Q[4].get(), x, iy, 11, 11);
        } else {
            g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, ARMOR_Q[armorQ].get(), x, iy, 11, 11);
            if (protQ > 0) g.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, PROT_Q[protQ].get(), x, iy, 11, 11);
        }
    }

    /** How many quarters (0-4) of icon {@code index} an amount of points fills (2 points per icon). */
    static int quarters(double points, int index) {
        double left = points - index * 2.0;
        return (int) Math.max(0, Math.min(4, Math.floor(left * 2.0 + 1e-6)));
    }

    /** Sum of Protection levels on worn armor, capped at 20. */
    static int protectionPoints() {
        Player p = Minecraft.getInstance().player;
        if (p == null) return 0;
        Holder<Enchantment> protection = p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION);
        int sum = 0;
        for (EquipmentSlot slot : ARMOR) sum += EnchantmentHelper.getItemEnchantmentLevel(protection, p.getItemBySlot(slot));
        return Math.min(20, sum);
    }
}
