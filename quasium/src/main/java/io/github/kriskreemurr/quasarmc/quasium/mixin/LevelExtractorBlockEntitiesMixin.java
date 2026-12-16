package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.kriskreemurr.quasarmc.quasium.world.BlockEntitySections;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** be-sections-1: walk only the sections that hold block entities (see BlockEntitySections). */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorBlockEntitiesMixin {
    @WrapOperation(method = "extractVisibleBlockEntities", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;visibleSections()Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> quasium$blockEntitySections(
            LevelRenderer renderer, Operation<ObjectArrayList<SectionRenderDispatcher.RenderSection>> original,
            @Local(argsOnly = true) Camera camera) {
        SectionRenderDispatcher dispatcher = renderer.sectionRenderDispatcher();
        if (!BlockEntitySections.ENABLED || dispatcher == null) return original.call(renderer);
        return BlockEntitySections.frame(dispatcher, camera.getCullFrustum());
    }
}
