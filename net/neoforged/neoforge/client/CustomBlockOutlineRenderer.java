package net.neoforged.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;

public interface CustomBlockOutlineRenderer {
   boolean render(BlockOutlineRenderState var1, SubmitNodeCollector var2, PoseStack var3, LevelRenderState var4);
}
