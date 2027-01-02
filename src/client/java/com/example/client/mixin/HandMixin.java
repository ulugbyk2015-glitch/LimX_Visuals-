package com.example.client.mixin;

import com.example.client.LimxHands;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class HandMixin {
    @Invoker("renderPlayerArm")
    abstract void limx$arm(PoseStack pose, SubmitNodeCollector collector,
            int light, float equip, float attack, HumanoidArm arm);

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
    private void limx$before(CallbackInfo info,
            @Local(argsOnly = true) PoseStack pose,
            @Local(argsOnly = true) InteractionHand hand,
            @Local(argsOnly = true, ordinal = 2) float attack,
            @Local(argsOnly = true, ordinal = 3) float equip,
            @Local(argsOnly = true) AbstractClientPlayer player,
            @Local(argsOnly = true) ItemStack stack,
            @Local(argsOnly = true) SubmitNodeCollector collector,
            @Local(argsOnly = true, ordinal = 0) int light) {
        pose.pushPose();
        LimxHands.apply(pose, hand, stack, attack, equip);
        HumanoidArm arm = LimxHands.arm(player, hand, stack);
        if (arm == null) return;
        pose.pushPose();
        // under a held item the arm moves up to the handle
        if (!stack.isEmpty()) {
            float side = arm == HumanoidArm.RIGHT ? 1 : -1;
            pose.translate(side * -0.15f, -0.1f, 0.36f);
        }
        limx$arm(pose, collector, light, equip, attack, arm);
        pose.popPose();
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
    private void limx$after(CallbackInfo info,
            @Local(argsOnly = true) PoseStack pose) {
        pose.popPose();
    }
}
