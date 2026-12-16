package io.github.kriskreemurr.quasarmc.quasium.mixin;

import io.github.kriskreemurr.quasarmc.quasium.world.BlockEntitySections;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** be-sections-1: track which sections hold renderable block entities (see BlockEntitySections). */
@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class RenderSectionBlockEntityMixin {
    @Shadow @Final SectionRenderDispatcher this$0;

    @Inject(method = "setSectionMesh", at = @At("RETURN"))
    private void quasium$trackBlockEntities(SectionMesh sectionMesh, CallbackInfoReturnable<SectionMesh> cir) {
        if (BlockEntitySections.ENABLED)
            BlockEntitySections.meshSet(this$0, (SectionRenderDispatcher.RenderSection) (Object) this, sectionMesh);
    }

    @Inject(method = "reset", at = @At("RETURN"))
    private void quasium$untrack(CallbackInfo ci) {
        if (BlockEntitySections.ENABLED)
            BlockEntitySections.reset(this$0, (SectionRenderDispatcher.RenderSection) (Object) this);
    }
}
