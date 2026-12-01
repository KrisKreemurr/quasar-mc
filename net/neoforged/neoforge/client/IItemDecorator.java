package net.neoforged.neoforge.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public interface IItemDecorator {
   boolean render(GuiGraphicsExtractor var1, Font var2, ItemStack var3, int var4, int var5);
}
