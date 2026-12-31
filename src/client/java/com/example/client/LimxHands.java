package com.example.client;

import static com.example.client.ExampleModClient.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.InteractionHand;

/** First person hand position, size and swing style. Purely visual. */
public final class LimxHands {
    private static final float[] SHIFT = {-0.2f, -0.1f, 0f, 0.1f, 0.2f};
    private static final float[] SIZE = {0.5f, 0.7f, 0.85f, 1f, 1.15f, 1.3f, 1.5f};

    public static void apply(PoseStack pose, InteractionHand hand, float attack) {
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
