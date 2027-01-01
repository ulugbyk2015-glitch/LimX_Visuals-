package com.example.client;

import static com.example.client.ExampleModClient.*;

import com.example.client.mixin.ParticleAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.levelgen.Heightmap;

/** Client-side weather, time of day and screen filters. Only you see them. */
final class LimxWeather {
    private static final long[] TIMES = {0, 500, 6000, 12500, 18000};
    private static boolean changed = false;
    private static float oldRain, oldThunder;

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            changed = false;
            return;
        }
        if (!on(35)) {
            if (changed) {
                mc.level.setRainLevel(oldRain);
                mc.level.setThunderLevel(oldThunder);
                changed = false;
            }
            return;
        }
        if (!changed) {
            oldRain = mc.level.getRainLevel(1f);
            oldThunder = mc.level.getThunderLevel(1f);
            changed = true;
        }
        int weather = set[22];
        mc.level.setRainLevel(weather == 1 || weather == 3 ? 1f : 0f);
        mc.level.setThunderLevel(weather == 3 ? 1f : 0f);
        if (weather == 2 && !mc.isPaused()) {
            for (int i = 0; i < 12; i++) {
                mc.level.addParticle(ParticleTypes.SNOWFLAKE,
                    mc.player.getX() + (Math.random() - 0.5) * 24,
                    mc.player.getY() + Math.random() * 10,
                    mc.player.getZ() + (Math.random() - 0.5) * 24,
                    0, -0.08, 0);
            }
            settle(mc);
        }
        if (set[28] > 0 && !mc.isPaused()) {
            var type = switch (set[28]) {
                case 1 -> ParticleTypes.FIREFLY;
                case 2 -> ParticleTypes.CHERRY_LEAVES;
                case 3 -> ParticleTypes.WHITE_ASH;
                default -> ParticleTypes.END_ROD;
            };
            // stars are bright and live long, so spawn fewer of them
            int count = (1 << set[29]) * (set[28] == 4 ? 1 : 2);
            for (int i = 0; i < count; i++) {
                mc.level.addParticle(type,
                    mc.player.getX() + (Math.random() - 0.5) * 20,
                    mc.player.getY() + 0.5 + Math.random() * 6,
                    mc.player.getZ() + (Math.random() - 0.5) * 20,
                    0, 0, 0);
            }
        }
        if (set[23] > 0) {
            mc.level.setTimeFromServer(mc.level.getGameTime(),
                TIMES[set[23]], false);
        }
    }

    // flakes that stay for a while on the ground and on water
    private static void settle(Minecraft mc) {
        int count = 2 << set[29];
        for (int i = 0; i < count; i++) {
            double x = mc.player.getX() + (Math.random() - 0.5) * 20;
            double z = mc.player.getZ() + (Math.random() - 0.5) * 20;
            int top = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                (int) Math.floor(x), (int) Math.floor(z));
            if (Math.abs(top - mc.player.getY()) > 12) continue;
            var below = BlockPos.containing(x, top - 1, z);
            // a water surface is a little lower than a full block
            boolean water = !mc.level.getFluidState(below).isEmpty();
            double y = water ? top - 0.08 : top + 0.03;
            var flake = mc.particleEngine.createParticle(
                ParticleTypes.SNOWFLAKE, x, y, z, 0, 0, 0);
            if (flake == null) continue;
            ((ParticleAccessor) flake).limx$setGravity(0f);
            flake.setParticleSpeed(0, 0, 0);
            flake.setLifetime(120 + (int) (Math.random() * 80));
        }
    }

    private static int alpha(int color, float power) {
        int a = Math.min(255, (int) ((color >>> 24) * power));
        return (a << 24) | (color & 0xFFFFFF);
    }

    // a screen-space imitation of a wet gloss, it moves when you turn
    private static void reflection(GuiGraphics g, int w, int h, int level,
            float yaw) {
        g.fillGradient(0, h * 3 / 5, w, h, 0x00BFE4FF,
            alpha(0x14BFE4FF, level * 1.3f));
        for (int i = 0; i < 7; i++) {
            int x = Math.floorMod((int) (i * w / 7 - yaw * 3), w + 40) - 20;
            int top = h * 3 / 5 + (i * 11) % (h / 6 + 1);
            for (int k = 0; k < 3; k++) {
                g.fillGradient(x - k * 4, top + k * 6, x + 6 + k * 4, h,
                    0x00FFFFFF, alpha(0x08FFFFFF, level));
            }
        }
    }

    static void overlay(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!on(35) || mc.level == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        float power = 0.5f * (set[30] + 1);
        switch (set[24]) {
            case 1 -> g.fill(0, 0, w, h, alpha(0x22FF9A30, power));  // warm
            case 2 -> g.fill(0, 0, w, h, alpha(0x222A7BFF, power));  // cold
            case 3 -> {                                              // cinema
                g.fill(0, 0, w, h, alpha(0x18203850, power));
                g.fill(0, 0, w, h / 10, 0xFF000000);
                g.fill(0, h - h / 10, w, h, 0xFF000000);
            }
            case 4 -> g.fill(0, 0, w, h, alpha(0x26A040C0, power)); // dusk
            default -> { }
        }
        if (set[27] > 0 && mc.player != null) {
            reflection(g, w, h, set[27], mc.player.getYRot());
        }
        if (set[25] == 1) {
            g.fillGradient(0, 0, w, h / 3, 0x90000000, 0x00000000);
            g.fillGradient(0, h - h / 3, w, h, 0x00000000, 0x90000000);
        }
    }
}
