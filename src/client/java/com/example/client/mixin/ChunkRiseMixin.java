package com.example.client.mixin;

import com.example.client.LimxChunks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.DynamicUniforms;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public class ChunkRiseMixin {
    @WrapOperation(method = "prepareChunkRenders", require = 0,
        at = @At(value = "NEW",
            target = "net/minecraft/client/renderer/DynamicUniforms$ChunkSectionInfo"))
    private DynamicUniforms.ChunkSectionInfo limx$rise(Matrix4fc modelView,
            int x, int y, int z, float visibility, int atlasWidth,
            int atlasHeight,
            Operation<DynamicUniforms.ChunkSectionInfo> original) {
        return original.call(modelView, x, y + LimxChunks.offset(visibility),
            z, visibility, atlasWidth, atlasHeight);
    }
}
