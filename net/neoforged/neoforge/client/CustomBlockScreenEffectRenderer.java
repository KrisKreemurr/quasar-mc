package net.neoforged.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.resources.model.sprite.SpriteGetter;

public interface CustomBlockScreenEffectRenderer {
   CustomBlockScreenEffectRenderer NO_OP = (var0, var1, var2, var3, var4, var5, var6) -> true;

   boolean submit(PlayerRenderState var1, CameraRenderState var2, SubmitNodeCollector var3, PoseStack var4, SpriteGetter var5, float var6, boolean var7);
}
