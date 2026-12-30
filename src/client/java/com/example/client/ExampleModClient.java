package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class ExampleModClient implements ClientModInitializer {
    static final String[] NAMES = {"Фиолет", "Розовый", "Красный",
        "Зелёный", "Бирюза", "Синий"};
    static final int[] COLORS = {0xFF9B5CFF, 0xFFFF5CC8, 0xFFFF4D5E,
        0xFF4DFF88, 0xFF2EE6E6, 0xFF4D8BFF};
    static int accent = COLORS[0];

    @Override
    public void onInitializeClient() {
        load();
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("limx", "hud"),
            (graphics, tickCounter) -> render(graphics));

        KeyMapping.Category category = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("limx", "main"));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "Меню LimX", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) mc.setScreen(new Menu());
        });
    }

    private void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        String title = "LimX  |  " + mc.getFps() + " FPS";
        panel(g, 6, 6, mc.font.width(title) + 16, 18);
        g.drawString(mc.font, title, 14, 11, 0xFFFFFFFF, true);

        String pos = mc.player.getBlockX() + "  "
            + mc.player.getBlockY() + "  " + mc.player.getBlockZ();
        panel(g, 6, 28, mc.font.width(pos) + 16, 18);
        g.drawString(mc.font, pos, 14, 33, 0xFFC9C3D6, true);

        if (mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target) {
            int x = g.guiWidth() / 2 + 12;
            int y = g.guiHeight() / 2 + 12;
            String name = target.getName().getString();
            int w = Math.max(120, mc.font.width(name) + 16);
            float hp = Math.min(1f, target.getHealth() / target.getMaxHealth());

            panel(g, x, y, w, 36);
            g.drawString(mc.font, name, x + 8, y + 7, 0xFFFFFFFF, true);
            g.drawString(mc.font, String.format("%.1f HP", target.getHealth()),
                x + 8, y + 18, 0xFFC9C3D6, true);
            g.fill(x + 8, y + 29, x + w - 8, y + 32, 0xFF2A2533);
            g.fill(x + 8, y + 29, x + 8 + (int) ((w - 16) * hp), y + 32, accent);
        }
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 2, y, x + w - 2, y + h, 0xC0121016);
        g.fill(x, y + 2, x + 2, y + h - 2, 0xC0121016);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, 0xC0121016);
        g.fill(x + 2, y + 3, x + 4, y + h - 3, accent);
    }

    static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("limx.txt");
    }

    static void load() {
        try {
            accent = Integer.parseInt(Files.readString(file()).trim());
        } catch (Exception e) {
            accent = COLORS[0];
        }
    }

    static void save() {
        try {
            Files.writeString(file(), String.valueOf(accent));
        } catch (Exception e) {
            System.out.println("LimX: цвет не сохранён " + e);
        }
    }

    static class Menu extends Screen {
        Menu() {
            super(Component.literal("LimX"));
        }

        @Override
        protected void init() {
            for (int i = 0; i < COLORS.length; i++) {
                int color = COLORS[i];
                int x = width / 2 - 102 + (i % 2) * 104;
                int y = height / 2 - 34 + (i / 2) * 26;
                addRenderableWidget(Button.builder(
                    Component.literal(NAMES[i]).withColor(color & 0xFFFFFF),
                    button -> {
                        accent = color;
                        save();
                    }).bounds(x, y, 100, 20).build());
            }
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
            super.renderBackground(g, mx, my, delta);
            panel(g, width / 2 - 116, height / 2 - 62, 232, 112);
            g.drawCenteredString(font, "LimX: цвет визуала",
                width / 2, height / 2 - 52, accent);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
