package com.example.client;

import static com.example.client.ExampleModClient.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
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

    // sword combo: every quick hit in a row looks different
    private static float lastAttack = 0;
    private static long lastHit = 0;
    private static int combo = 0;

    private static void count(LocalPlayer player, float attack) {
        boolean started = attack > 0
            && (lastAttack == 0 || attack < lastAttack - 0.3f);
        lastAttack = attack;
        if (!started) return;
        long now = System.nanoTime();
        boolean jump = !player.onGround() && !player.isInWater()
            && player.getDeltaMovement().y < 0;
        if (jump) combo = 3;
        else combo = now - lastHit < 1_200_000_000L ? (combo + 1) % 3 : 0;
        lastHit = now;
    }

    // turns around the place where the hand is, not around the eyes
    private static void turn(PoseStack pose, float side, float x, float y,
            float z) {
        float px = side * 0.56f, py = -0.52f, pz = -0.72f;
        pose.translate(px, py, pz);
        pose.mulPose(Axis.YP.rotationDegrees(side * y));
        pose.mulPose(Axis.XP.rotationDegrees(x));
        pose.mulPose(Axis.ZP.rotationDegrees(side * z));
        pose.translate(-px, -py, -pz);
    }

    private static void strike(PoseStack pose, float side, ItemStack stack,
            float attack, float k) {
        float w = (float) Math.sin(Math.sqrt(attack) * Math.PI);
        // first a short lift back, then the blow
        float chop = (float) Math.sin(attack * Math.PI * 2);
        if (stack.is(ItemTags.SWORDS)) {
            switch (combo) {
                case 0 -> {                                   // slash
                    pose.translate(-side * 0.32f * w * k, 0, -0.12f * w * k);
                    turn(pose, side, -10 * w * k, 25 * w * k, 40 * w * k);
                }
                case 1 -> {                                   // backhand
                    pose.translate(-side * 0.18f * w * k, 0.1f * w * k, 0);
                    turn(pose, side, 0, -35 * w * k, -55 * w * k);
                }
                case 2 -> {                                   // thrust
                    pose.translate(-side * 0.2f * w * k, 0.08f * w * k,
                        -0.42f * w * k);
                    turn(pose, side, -40 * w * k, 0, 0);
                }
                default -> {                                  // jump attack
                    pose.translate(-side * 0.22f * w * k, 0.16f * chop * k,
                        -0.15f * w * k);
                    turn(pose, side, (35 * chop - 30 * w) * k, 0, 15 * w * k);
                }
            }
        } else if (stack.is(ItemTags.AXES)) {
            pose.translate(-side * 0.1f * w * k, 0.14f * chop * k, 0);
            turn(pose, side, (38 * chop - 20 * w) * k, 0, 18 * w * k);
        } else if (stack.is(ItemTags.PICKAXES)) {
            pose.translate(0, 0.07f * chop * k, -0.1f * w * k);
            turn(pose, side, (26 * chop - 18 * w) * k, 0, 0);
        } else if (stack.is(ItemTags.HOES)) {
            pose.translate(-side * 0.06f * w * k, -0.05f * w * k,
                0.22f * chop * k);
            turn(pose, side, -28 * w * k, 0, 0);
        } else if (stack.is(ItemTags.SHOVELS)) {
            pose.translate(0, -0.12f * w * k, -0.2f * w * k);
            turn(pose, side, (20 * chop - 30 * w) * k, 15 * w * k, 0);
        } else {                                              // punch
            pose.translate(-side * 0.07f * w * k, 0.03f * w * k,
                -0.24f * w * k);
            turn(pose, side, -16 * w * k, 0, 11 * w * k);
        }
    }

    private static void better(PoseStack pose, InteractionHand hand,
            ItemStack stack, float attack, float equip) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        update(player);
        float k = STRENGTH[set[35]];
        boolean main = hand == InteractionHand.MAIN_HAND;
        if (main) count(player, attack);
        float side = main == (player.getMainArm() == HumanoidArm.RIGHT)
            ? 1 : -1;

        if (player.isSwimming()) {
            // breaststroke: both arms reach forward and sweep aside
            float s = (float) Math.sin(breath * 2.4f);
            float c = (float) Math.cos(breath * 2.4f);
            pose.translate(side * (0.08f + 0.2f * s) * k, 0.06f * c * k,
                -0.25f * c * k);
            turn(pose, side, -8 * c * k, -22 * s * k, -14 * s * k);
        } else {
            // breathing, steps (hands move in turn) and jumping
            float step = (float) Math.sin(phase) * side * walk;
            // empty arms swing wider when running
            float pump = stack.isEmpty() ? run : 0;
            pose.translate(0.012f * step * k,
                ((float) Math.sin(breath + side) * 0.008f
                    + Math.abs(step) * 0.035f - fall * 0.09f) * k,
                (0.05f + 0.12f * pump) * step * k);
            turn(pose, side, (-9 * run + 14 * pump * step) * k, 0,
                5 * run * k);
        }

        // a new item is turned into the hand, not just raised
        turn(pose, side, -35 * equip * k, 20 * equip * k, 28 * equip * k);
        if (attack > 0) strike(pose, side, stack, attack, k);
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

    public static void apply(PoseStack pose, InteractionHand hand,
            ItemStack stack, float attack, float equip) {
        if (on(38)) {
            better(pose, hand, stack, attack, equip);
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
