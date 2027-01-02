package com.example.client.mixin;

import com.example.client.LimxHands;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemInHandRenderer.class)
public abstract class HandMixin {
    @Invoker("renderPlayerArm")
    abstract void limx$arm(PoseStack pose, SubmitNodeCollector collector,
            int light, float equip, float attack, HumanoidArm arm);

    @WrapMethod(method = "renderArmWithItem")
    private void limx$hand(AbstractClientPlayer player, float partialTick,
            float pitch, InteractionHand hand, float attack, ItemStack stack,
            float equip, PoseStack pose, SubmitNodeCollector collector,
            int light, Operation<Void> original) {
        LimxHands.frame(hand, attack);
        float swing = LimxHands.swing(hand, attack);
        float raised = LimxHands.equip(hand, equip);
        pose.pushPose();
        LimxHands.apply(pose, hand, stack, attack, raised);
        HumanoidArm arm = LimxHands.arm(player, hand, stack);
        if (arm != null) {
            pose.pushPose();
            // under a held item the arm moves up to the handle
            if (!stack.isEmpty()) {
                float side = arm == HumanoidArm.RIGHT ? 1 : -1;
                pose.translate(side * -0.155f, 0.08f, 0.36f);
            }
            limx$arm(pose, collector, light, raised, swing, arm);
            pose.popPose();
        }
        original.call(player, partialTick, pitch, hand, swing, stack, raised,
            pose, collector, light);
        pose.popPose();
    }
}
