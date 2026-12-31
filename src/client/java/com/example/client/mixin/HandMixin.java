package com.example.client.mixin;

import com.example.client.LimxHands;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class HandMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
    private void limx$before(CallbackInfo info,
            @Local(argsOnly = true) PoseStack pose,
            @Local(argsOnly = true) InteractionHand hand,
            @Local(argsOnly = true, ordinal = 2) float attack) {
        pose.pushPose();
        LimxHands.apply(pose, hand, attack);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
    private void limx$after(CallbackInfo info,
            @Local(argsOnly = true) PoseStack pose) {
        pose.popPose();
    }
}
