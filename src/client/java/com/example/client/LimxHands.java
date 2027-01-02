package com.example.client;

import static com.example.client.ExampleModClient.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

/** First person hand position, size and swing style. Purely visual. */
public final class LimxHands {
    private static final float[] SHIFT = {-0.2f, -0.1f, 0f, 0.1f, 0.2f};
    private static final float[] SIZE = {0.5f, 0.7f, 0.85f, 1f, 1.15f, 1.3f, 1.5f};
    private static final float[] STRENGTH = {0.6f, 1f, 1.6f};

    // smoothed player movement, refreshed once per frame
    private static long last = 0;
    private static float walk, fall, run, phase, breath;

    private static void update(LocalPlayer player) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        if (dt < 0.002f) return; // the second hand of the same frame
        last = now;
        var v = player.getDeltaMovement();
        float speed = player.onGround()
            ? Math.min(1f, (float) Math.hypot(v.x, v.z) * 4) : 0;
        float vy = player.onGround() ? 0
            : Math.max(-1f, Math.min(1f, (float) v.y));
        float blend = Math.min(1f, dt * 9);
        walk += (speed - walk) * blend;
        fall += (vy - fall) * blend;
        run += ((player.isSprinting() ? 1 : 0) - run) * blend;
        phase += dt * (8 + 4 * run);
        breath += dt * 1.7f;
    }

    private static void better(PoseStack pose, InteractionHand hand,
            float attack) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        update(player);
        float k = STRENGTH[set[35]];
        float side = (hand == InteractionHand.MAIN_HAND)
            == (player.getMainArm() == HumanoidArm.RIGHT) ? 1 : -1;

        // breathing, steps (hands move in turn) and jumping
        float step = (float) Math.sin(phase) * side * walk;
        pose.translate(0.012f * step * k,
            ((float) Math.sin(breath + side) * 0.008f
                + Math.abs(step) * 0.035f - fall * 0.09f) * k,
            0.05f * step * k);

        // punch and sprint, turned around the hand itself
        float wave = (float) Math.sin(Math.sqrt(attack) * Math.PI);
        pose.translate(-side * 0.07f * wave * k, 0.03f * wave * k,
            -0.22f * wave * k);
        float px = side * 0.56f, py = -0.52f, pz = -0.72f;
        pose.translate(px, py, pz);
        pose.mulPose(Axis.XP.rotationDegrees((-16 * wave - 9 * run) * k));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (11 * wave + 5 * run) * k));
        pose.translate(-px, -py, -pz);
    }

    /** Which arm to draw for this hand in Better Hands, or null. */
    public static HumanoidArm arm(AbstractClientPlayer player,
            InteractionHand hand, ItemStack stack) {
        if (!on(38) || player.isInvisible() || player.isScoping()) return null;
        boolean main = hand == InteractionHand.MAIN_HAND;
        // maps, crossbows and items in use have their own vanilla poses
        ItemStack held = player.getMainHandItem();
        if (held.has(DataComponents.MAP_ID)) return null;
        if (player.isUsingItem() && (player.getUsedItemHand() == hand
                || player.getUseItem().getItem() instanceof BowItem)) {
            return null;
        }
        if (stack.getItem() instanceof CrossbowItem) return null;
        // vanilla already draws the empty main hand
        if (stack.isEmpty() && (main || set[34] == 1)) return null;
        return main ? player.getMainArm() : player.getMainArm().getOpposite();
    }

    public static void apply(PoseStack pose, InteractionHand hand, float attack) {
        if (on(38)) {
            better(pose, hand, attack);
            return;
        }
        if (!on(33)) return;
        float side = hand == InteractionHand.MAIN_HAND ? 1 : -1;
        pose.translate(side * SHIFT[set[15]], SHIFT[set[16]], -SHIFT[set[17]]);

        // rotate and scale around the hand, not around the camera
        float px = side * 0.56f, py = -0.52f, pz = -0.72f;
        pose.translate(px, py, pz);
        float size = SIZE[set[18]];
        pose.scale(size, size, size);

        float wave = (float) Math.sin(Math.sqrt(attack) * Math.PI);
        if (set[19] == 1) {
            pose.mulPose(Axis.XP.rotationDegrees(-50 * wave));
            pose.mulPose(Axis.ZP.rotationDegrees(side * 25 * wave));
        } else if (set[19] == 2) {
            pose.mulPose(Axis.YP.rotationDegrees(side * 360 * attack));
        } else if (set[19] == 3) {
            pose.translate(0, 0.08f * wave, -0.45f * wave);
        }
        pose.translate(-px, -py, -pz);
    }
}
