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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

/** First person hand position, size and swing style. Purely visual. */
public final class LimxHands {
    private static final float[] SHIFT = {-0.2f, -0.1f, 0f, 0.1f, 0.2f};
    private static final float[] SIZE = {0.5f, 0.7f, 0.85f, 1f, 1.15f, 1.3f, 1.5f};
    private static final float[] STRENGTH = {0.6f, 1f, 1.6f};

    // smoothed player movement, refreshed once per frame
    private static long last = 0;
    private static float dt, walk, fall, run, swim, phase, breath;
    private static final float[] raise = new float[2];

    private static float look = 1, drop = 0;

    /** Starts turning the item in front of the eyes. */
    static void inspect() {
        look = 0;
    }

    private static float ease(float from, float to, float speed) {
        return from + (to - from) * (1 - (float) Math.exp(-speed * dt));
    }

    private static void update(LocalPlayer player) {
        long now = System.nanoTime();
        float passed = (now - last) / 1_000_000_000f;
        if (passed < 0.002f) return; // the second hand of the same frame
        dt = Math.min(0.1f, passed);
        last = now;
        var v = player.getDeltaMovement();
        float speed = player.onGround()
            ? Math.min(1f, (float) Math.hypot(v.x, v.z) * 4) : 0;
        float vy = player.onGround() ? 0
            : Math.max(-1f, Math.min(1f, (float) v.y));
        walk = ease(walk, speed, 6);
        fall = ease(fall, vy, 6);
        run = ease(run, player.isSprinting() ? 1 : 0, 5);
        swim = ease(swim, player.isSwimming() ? 1 : 0, 4);
        phase += dt * (8 + 4 * run);
        breath += dt * 1.7f;
        if (time < 1) time = Math.min(1, time + dt / LENGTH);
        if (look < 1) look = Math.min(1, look + dt / 2.6f);
    }

    // sword combo: every quick hit in a row looks different
    private static final float LENGTH = 0.42f;
    private static float time = 1, lastAttack = 0;
    private static long lastHit = 0;
    private static int combo = 0;

    private static void count(LocalPlayer player, float attack) {
        boolean started = attack > 0
            && (lastAttack == 0 || attack < lastAttack - 0.3f);
        lastAttack = attack;
        // let the last motion finish, a restart in the middle would jump
        if (!started || time < 0.85f) return;
        long now = System.nanoTime();
        boolean jump = !player.onGround() && !player.isInWater()
            && player.getDeltaMovement().y < 0;
        if (jump) combo = 3;
        else combo = now - lastHit < 1_200_000_000L ? (combo + 1) % 3 : 0;
        lastHit = now;
        time = 0;
        look = 1; // a hit stops the inspection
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
            float t, float k) {
        // both curves start and end at rest
        float bell = (float) Math.sin(Math.PI * Math.pow(t, 0.75));
        float w = bell * bell;
        // first a short lift back, then the blow
        float chop = (float) (Math.sin(t * Math.PI * 2)
            * Math.sin(t * Math.PI));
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
        float k = STRENGTH[set[35]];
        boolean main = hand == InteractionHand.MAIN_HAND;
        float side = main == (player.getMainArm() == HumanoidArm.RIGHT)
            ? 1 : -1;

        // further from the camera, so the arm does not fill the screen
        // a shield keeps its normal place
        if (!(stack.getItem() instanceof ShieldItem)) {
            pose.translate(side * 0.12f, stack.isEmpty() ? -0.04f : 0.06f,
                -0.22f);
        }

        // breathing, steps (hands move in turn) and jumping
        float land = 1 - swim;
        float step = (float) Math.sin(phase) * side * walk;
        // empty arms swing wider when running
        float pump = stack.isEmpty() ? run : 0;
        pose.translate(0.012f * step * k * land,
            ((float) Math.sin(breath + side) * 0.008f
                + step * step * 0.03f - fall * 0.07f) * k * land,
            (0.04f + 0.1f * pump) * step * k * land);
        turn(pose, side, (-8 * run + 12 * pump * step) * k * land, 0,
            4 * run * k * land);

        // breaststroke: both arms reach forward and sweep aside
        float s = (float) Math.sin(breath * 2.4f);
        float c = (float) Math.cos(breath * 2.4f);
        pose.translate(side * (0.06f + 0.16f * s) * k * swim,
            0.05f * c * k * swim, -0.2f * c * k * swim);
        turn(pose, side, -8 * c * k * swim, -20 * s * k * swim,
            -12 * s * k * swim);

        // a new item is turned into the hand, not just raised
        turn(pose, side, -30 * equip * k, 16 * equip * k, 22 * equip * k);
        if (main && time < 1) strike(pose, side, stack, time, k);
        if (main && look < 1) {
            // in, show one side, then the other, and back
            float f = Math.min(1, Math.min(look, 1 - look) * 5);
            f = f * f * (3 - 2 * f);
            float sweep = (float) Math.sin(look * Math.PI * 2);
            pose.translate(-side * 0.24f * f, 0.14f * f, 0.04f * f);
            turn(pose, side, -12 * f, 70 * sweep * f, 22 * f);
        }
    }

    /** Called before a hand is drawn: updates the timers. */
    public static void frame(InteractionHand hand, float attack) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!on(38) || player == null) return;
        update(player);
        if (hand == InteractionHand.MAIN_HAND) count(player, attack);
    }

    /** The main hand swing is animated by us, not by the game. */
    public static float swing(InteractionHand hand, float attack) {
        return on(38) && hand == InteractionHand.MAIN_HAND ? 0 : attack;
    }

    /** Softens the raising and lowering of items. */
    public static float equip(InteractionHand hand, float value) {
        if (!on(38)) return value;
        int i = hand.ordinal();
        raise[i] = ease(raise[i], value, 16);
        return raise[i];
    }

    private static boolean eats(ItemStack stack) {
        var use = stack.getUseAnimation();
        return use == ItemUseAnimation.EAT || use == ItemUseAnimation.DRINK;
    }

    /**
     * Moves the arm behind the grip of the item and makes it thinner, so it
     * does not cover what it holds. The numbers come from the vanilla item
     * and arm transforms.
     */
    public static void place(PoseStack pose, AbstractClientPlayer player,
            InteractionHand hand, ItemStack stack, HumanoidArm arm,
            float partialTick) {
        if (stack.isEmpty()) return;
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        boolean using = player.isUsingItem() && player.getUsedItemHand() == hand;
        float x = -0.074f, y = -0.02f, z = 0.4f, size = 0.7f;
        if (stack.getItem() instanceof BowItem) {
            x = using ? -0.325f : -0.1f;
            y = using ? 0.37f : 0.18f;
            z = using ? 0.578f : 0.46f;
            size = using ? 0.6f : 0.65f;
        } else if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
                || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.HOES)
                || stack.is(ItemTags.SHOVELS)
                || stack.getItem() instanceof BlockItem) {
            y = -0.111f;
            z = 0.338f;
        } else if (using && eats(stack)) {
            // the food goes to the mouth and the hand goes with it
            float left = player.getUseItemRemainingTicks() - partialTick + 1;
            float t = Math.max(0, Math.min(1,
                left / stack.getUseDuration(player)));
            float f = 1 - (float) Math.pow(t, 27);
            x += (-0.69f - x) * f;
            y += (-0.07f - y) * f;
            z += (0.31f - z) * f;
        }
        // the far end of the vanilla arm, scaling keeps it in place
        float tx = side * 0.735f, ty = -0.479f, tz = -1.138f;
        pose.translate(side * x + tx, y + ty, z + tz);
        pose.scale(size, size, size);
        pose.translate(-tx, -ty, -tz);
    }

    // the editor is package private, the mixin reaches it through here
    public static void editItem(PoseStack pose, InteractionHand hand) {
        LimxEditor.item(pose, hand);
    }

    public static void editArm(PoseStack pose, InteractionHand hand) {
        LimxEditor.arm(pose, hand);
    }

    /**
     * Arms that vanilla never draws. Each is {right or left, x, y, z of the
     * hand, turn, tilt}.
     */
    public static float[][] extra(AbstractClientPlayer player, ItemStack stack,
            float partialTick) {
        if (!on(38) || player.isInvisible() || player.isScoping()
                || !player.getOffhandItem().isEmpty()) return new float[0][];
        float main = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (stack.is(Items.FLINT_AND_STEEL) && time < 1) {
            // the other hand comes to strike the spark
            float f = (float) Math.sin(Math.PI * time);
            return new float[][] {{-main, main * 0.34f * f,
                -1.1f + 0.55f * f, -0.7f - 0.12f * f, -main * 55, 0}};
        }
        if (player.isUsingItem()
                && player.getUsedItemHand() == InteractionHand.MAIN_HAND
                && (stack.getItem() instanceof BowItem
                    || stack.getItem() instanceof CrossbowItem)) {
            // the other hand pulls the string
            float used = stack.getUseDuration(player)
                - player.getUseItemRemainingTicks() + partialTick;
            float come = Math.min(1, used / 6);
            float pull = Math.min(1, used / 20);
            return new float[][] {{-main, main * 0.5f * come,
                -0.9f + 0.72f * come, -0.74f + 0.12f * pull,
                -main * 45, 0}};
        }
        return new float[0][];
    }

    /** Both hands hold on in a boat or a minecart, or null. */
    public static float[][] riding(AbstractClientPlayer player) {
        var vehicle = player.getVehicle();
        if (!on(38) || vehicle == null || player.isInvisible()
                || !player.getMainHandItem().isEmpty()
                || !player.getOffhandItem().isEmpty()) return null;
        String type = vehicle.getType().getDescriptionId();
        boolean boat = type.contains("boat") || type.contains("raft");
        if (!boat && !type.contains("minecart")) return null;
        var options = Minecraft.getInstance().options;
        float[][] arms = new float[2][];
        // hands go up when the cart rushes down
        drop = ease(drop, !boat && vehicle.getY() - vehicle.yo < -0.05
            ? 1 : 0, 5);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1;
            float y = -0.45f, z = -0.88f;
            // turning left is done with the right paddle, and back
            boolean row = boat && (options.keyUp.isDown()
                || options.keyDown.isDown()
                || (i == 0 ? options.keyLeft : options.keyRight).isDown());
            if (row) {
                z += (float) Math.sin(phase * 0.6f) * 0.16f;
                y += (float) Math.cos(phase * 0.6f) * 0.06f;
            }
            arms[i] = new float[] {side, side * 0.44f, y + 0.4f * drop, z,
                side * 8, 45 * drop};
        }
        return arms;
    }

    /** Which arm to draw for this hand in Better Hands, or null. */
    public static HumanoidArm arm(AbstractClientPlayer player,
            InteractionHand hand, ItemStack stack) {
        if (!on(38) || player.isInvisible() || player.isScoping()) return null;
        boolean main = hand == InteractionHand.MAIN_HAND;
        // maps, shields and crossbows are shown without an arm
        ItemStack held = player.getMainHandItem();
        if (held.has(DataComponents.MAP_ID)) return null;
        if (stack.getItem() instanceof ShieldItem
                || stack.getItem() instanceof CrossbowItem
                    && CrossbowItem.isCharged(stack)) return null;
        if (player.isUsingItem()) {
            // of the item uses, the arm follows eating, drinking and the bow
            if (player.getUsedItemHand() == hand) {
                if (!eats(stack) && !(stack.getItem() instanceof BowItem)
                        && !(stack.getItem() instanceof CrossbowItem)) {
                    return null;
                }
            } else if (player.getUseItem().getItem() instanceof BowItem) {
                return null;
            }
        }
        // vanilla already draws the empty main hand
        if (stack.isEmpty() && (main || set[34] == 0)) return null;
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
