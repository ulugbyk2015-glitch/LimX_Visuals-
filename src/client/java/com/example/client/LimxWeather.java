package com.example.client;

import static com.example.client.ExampleModClient.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;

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
        }
        if (set[23] > 0) {
            mc.level.setTimeFromServer(mc.level.getGameTime(),
                TIMES[set[23]], false);
        }
    }

    static void overlay(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!on(35) || mc.level == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        switch (set[24]) {
            case 1 -> g.fill(0, 0, w, h, 0x22FF9A30);   // warm
            case 2 -> g.fill(0, 0, w, h, 0x222A7BFF);   // cold
            case 3 -> {                                 // cinema
                g.fill(0, 0, w, h, 0x18203850);
                g.fill(0, 0, w, h / 10, 0xFF000000);
                g.fill(0, h - h / 10, w, h, 0xFF000000);
            }
            case 4 -> g.fill(0, 0, w, h, 0x26A040C0);   // purple dusk
            default -> { }
        }
        if (set[25] == 1) {
            g.fillGradient(0, 0, w, h / 3, 0x90000000, 0x00000000);
            g.fillGradient(0, h - h / 3, w, h, 0x00000000, 0x90000000);
        }
    }
}
