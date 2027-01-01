package com.example.client;

import static com.example.client.ExampleModClient.*;

import java.nio.file.Files;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Three profiles: modules, colour, module settings, binds and HUD layout. */
final class LimxProfiles {
    static boolean exists(int n) {
        return Files.exists(file("limx_profile" + n + ".txt"));
    }

    static void store(int n) {
        try {
            Files.write(file("limx_profile" + n + ".txt"), List.of(
                accent + "," + enabled, join(set), join(LimxFeatures.binds),
                join(LimxFeatures.hudOffsets())));
        } catch (Exception e) {
            System.out.println("LimX: профиль не сохранён " + e);
        }
    }

    static void apply(Minecraft mc, int n) {
        if (!exists(n)) return;
        try {
            var lines = Files.readAllLines(file("limx_profile" + n + ".txt"));
            String[] head = lines.get(0).split(",");
            accent = Integer.parseInt(head[0]);
            enabled = Long.parseLong(head[1]);
            int sword = set[14];
            fill(set, lines.get(1));
            for (int i = 0; i < set.length; i++) {
                if (set[i] < 0 || set[i] >= SET_OPT[i].length) set[i] = 0;
            }
            fill(LimxFeatures.binds, lines.get(2));
            LimxFeatures.setHudOffsets(lines.get(3));
            save();
            LimxFeatures.saveBinds();
            if (sword != set[14]) LimxFeatures.applySword(mc);
        } catch (Exception e) {
            System.out.println("LimX: профиль не загружен " + e);
        }
    }

    private static String join(int[] values) {
        StringBuilder sb = new StringBuilder();
        for (int v : values) sb.append(v).append(',');
        return sb.toString();
    }

    private static void fill(int[] target, String line) {
        String[] d = line.split(",");
        for (int i = 0; i < Math.min(target.length, d.length); i++) {
            target[i] = Integer.parseInt(d[i].trim());
        }
    }
}
