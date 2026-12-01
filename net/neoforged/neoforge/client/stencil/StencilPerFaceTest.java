package net.neoforged.neoforge.client.stencil;

import com.mojang.renderpearl.api.pipeline.CompareOp;

public record StencilPerFaceTest(StencilOperation fail, StencilOperation depthFail, StencilOperation pass, CompareOp compare) {
}
