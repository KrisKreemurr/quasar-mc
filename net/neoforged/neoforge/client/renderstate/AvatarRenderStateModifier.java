package net.neoforged.neoforge.client.renderstate;

import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;

public abstract class AvatarRenderStateModifier {
   public abstract <T extends Avatar & ClientAvatarEntity> void accept(T var1, AvatarRenderState var2);
}
