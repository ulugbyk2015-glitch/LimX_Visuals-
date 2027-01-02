package com.example.client.mixin;

import com.example.client.LimxHands;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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

    // an arm placed by where its hand should be
    private void limx$free(float[] a, PoseStack pose,
            SubmitNodeCollector collector, int light) {
        pose.pushPose();
        pose.translate(a[1], a[2], a[3]);
        pose.mulPose(Axis.YP.rotationDegrees(a[4]));
        pose.mulPose(Axis.XP.rotationDegrees(a[5]));
        pose.scale(0.7f, 0.7f, 0.7f);
        pose.translate(-a[0] * 0.735f, 0.479f, 1.138f);
        limx$arm(pose, collector, light, 0, 0,
            a[0] > 0 ? HumanoidArm.RIGHT : HumanoidArm.LEFT);
        pose.popPose();
    }

    @WrapMethod(method = "renderArmWithItem")
    private void limx$hand(AbstractClientPlayer player, float partialTick,
            float pitch, InteractionHand hand, float attack, ItemStack stack,
            float equip, PoseStack pose, SubmitNodeCollector collector,
            int light, Operation<Void> original) {
        LimxHands.frame(hand, attack);
        float[][] ride = LimxHands.riding(player);
        if (ride != null) {
            if (hand == InteractionHand.MAIN_HAND) {
                for (float[] a : ride) limx$free(a, pose, collector, light);
            }
            return;
        }
        float swing = LimxHands.swing(hand, attack);
        float raised = LimxHands.equip(hand, equip);
        pose.pushPose();
        LimxHands.apply(pose, hand, stack, attack, raised);
        HumanoidArm arm = LimxHands.arm(player, hand, stack);
        if (arm != null) {
            pose.pushPose();
            LimxHands.editArm(pose, hand);
            LimxHands.place(pose, player, hand, stack, arm, partialTick);
            limx$arm(pose, collector, light, raised, swing, arm);
            pose.popPose();
        }
        pose.pushPose();
        if (stack.isEmpty()) LimxHands.editArm(pose, hand);
        else LimxHands.editItem(pose, hand);
        original.call(player, partialTick, pitch, hand, swing, stack, raised,
            pose, collector, light);
        pose.popPose();
        pose.popPose();
        if (hand == InteractionHand.MAIN_HAND) {
            for (float[] a : LimxHands.extra(player, stack, partialTick)) {
                limx$free(a, pose, collector, light);
            }
        }
    }
}
