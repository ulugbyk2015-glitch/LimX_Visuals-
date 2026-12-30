package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class ExampleModClient implements ClientModInitializer {
    static final String[][] TABS = {
        {"Плашка", "Координаты", "Target HUD", "Броня", "Эффекты", "Пинг",
            "Клавиши"},
        {"Хитмаркер", "Прицел", "Частицы", "Круги прыжка"},
        {"Мало HP", "Прочность", "Точка смерти"}};
    static final int[] START = {0, 7, 11};
    static final String[] TAB_NAMES = {"HUD", "PvP", "PvE", "Метки", "Цвет"};
    static final int[] COLORS = {0xFF9B5CFF, 0xFFFF5CC8, 0xFFFF4D5E,
        0xFF4DFF88, 0xFF2EE6E6, 0xFF4D8BFF};
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD,
        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND};

    record Mark(int x, int y, int z, String name, String place) {}

    static final List<Mark> marks = new ArrayList<>();
    static int accent = COLORS[0];
    static int enabled = 16383;
    static int hitTicks = 0;
    static boolean wasGround = true;
    static boolean wasDead = false;

    static boolean on(int i) {
        return (enabled & (1 << i)) != 0;
    }

    static String place() {
        Minecraft mc = Minecraft.getInstance();
        String server = mc.getCurrentServer() == null
            ? "single" : mc.getCurrentServer().ip;
        return server + " " + mc.level.dimension();
    }

    static List<Mark> here() {
        String p = place();
        return marks.stream().filter(m -> m.place().equals(p)).toList();
    }

    static void addMark(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        marks.add(new Mark(mc.player.getBlockX(), mc.player.getBlockY(),
            mc.player.getBlockZ(), name, place()));
        save();
    }

    @Override
    public void onInitializeClient() {
        load();
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("limx", "hud"),
            (graphics, tickCounter) -> hud(graphics));

        KeyMapping.Category category = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("limx", "main"));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "Меню LimX", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) mc.setScreen(new Menu());
            tick(mc);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity) {
                hitTicks = 8;
                if (on(9)) {
                    for (int i = 0; i < 12; i++) {
                        level.addParticle(ParticleTypes.CRIT, entity.getX(),
                            entity.getY() + entity.getBbHeight() / 2,
                            entity.getZ(), Math.random() - 0.5,
                            Math.random() - 0.3, Math.random() - 0.5);
                    }
                }
            }
            return InteractionResult.PASS;
        });
    }

    private void tick(Minecraft mc) {
        if (hitTicks > 0) hitTicks--;
        if (mc.player == null || mc.level == null) return;

        boolean ground = mc.player.onGround();
        if (on(10) && wasGround && !ground
                && mc.player.getDeltaMovement().y > 0) {
            var dust = new DustParticleOptions(accent & 0xFFFFFF, 1.0f);
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16;
                mc.level.addParticle(dust,
                    mc.player.getX() + Math.cos(a) * 0.8,
                    mc.player.getY() + 0.1,
                    mc.player.getZ() + Math.sin(a) * 0.8, 0, 0, 0);
            }
        }
        wasGround = ground;

        boolean dead = mc.player.isDeadOrDying();
        if (on(13) && dead && !wasDead) {
            marks.removeIf(m -> m.name().equals("Смерть"));
            addMark("Смерть");
        }
        wasDead = dead;
    }

    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        int y = 6;
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;

        if (on(0) || on(5)) {
            String s = on(0) ? "LimX  |  " + mc.getFps() + " FPS" : "LimX";
            if (on(5) && mc.getConnection() != null) {
                var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                if (info != null) s += "  |  " + info.getLatency() + " ms";
            }
            line(g, s, 6, y);
            y += 22;
        }
        if (on(1)) {
            line(g, mc.player.getBlockX() + "  " + mc.player.getBlockY()
                + "  " + mc.player.getBlockZ(), 6, y);
            y += 22;
        }
        if (on(4)) {
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                int sec = e.getDuration() / 20;
                String time = e.isInfiniteDuration() ? "∞"
                    : String.format("%d:%02d", sec / 60, sec % 60);
                String name = e.getEffect().value().getDisplayName().getString();
                line(g, name + " " + (e.getAmplifier() + 1) + "  " + time, 6, y);
                y += 20;
            }
        }

        int armorY = cy - 20;
        boolean broken = false;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack item = mc.player.getItemBySlot(slot);
            if (item.isEmpty()) continue;
            int left = item.getMaxDamage() - item.getDamageValue();
            if (item.isDamageableItem() && left <= item.getMaxDamage() / 10) {
                broken = true;
            }
            if (on(3)) {
                g.renderItem(item, 6, armorY);
                g.renderItemDecorations(mc.font, item, 6, armorY);
                if (item.isDamageableItem()) {
                    g.drawString(mc.font, String.valueOf(left), 26,
                        armorY + 4, 0xFFFFFFFF, true);
                }
                armorY += 18;
            }
        }

        if (on(11) && mc.player.getHealth() <= 6) {
            g.drawCenteredString(mc.font, "МАЛО ЗДОРОВЬЯ!", cx, cy - 40,
                0xFFFF4D5E);
        }
        if (on(12) && broken) {
            g.drawCenteredString(mc.font, "Предмет скоро сломается!", cx,
                cy - 28, 0xFFFFC14D);
        }
        if (on(8)) {
            g.fill(cx - 8, cy, cx - 4, cy + 1, accent);
            g.fill(cx + 5, cy, cx + 9, cy + 1, accent);
            g.fill(cx, cy - 8, cx + 1, cy - 4, accent);
            g.fill(cx, cy + 5, cx + 1, cy + 9, accent);
        }
        if (on(7) && hitTicks > 0) {
            for (int i = 5; i < 10; i++) {
                g.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, 0xFFFFFFFF);
                g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, 0xFFFFFFFF);
                g.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, 0xFFFFFFFF);
                g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, 0xFFFFFFFF);
            }
        }

        int row = 0;
        for (Mark m : here()) {
            double dx = m.x() + 0.5 - mc.player.getX();
            double dz = m.z() + 0.5 - mc.player.getZ();
            float angle = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float rel = Mth.wrapDegrees(angle - mc.player.getYRot());
            int mx = cx + (int) Mth.clamp(rel, -100, 100);
            g.drawCenteredString(mc.font, "◆ " + m.name() + " "
                + (int) Math.sqrt(dx * dx + dz * dz) + "м",
                mx, 8 + row * 11, accent);
            row++;
        }

        if (on(6)) {
            int x = g.guiWidth() - 64;
            key(g, "W", x + 20, 60, 18, mc.options.keyUp.isDown());
            key(g, "A", x, 80, 18, mc.options.keyLeft.isDown());
            key(g, "S", x + 20, 80, 18, mc.options.keyDown.isDown());
            key(g, "D", x + 40, 80, 18, mc.options.keyRight.isDown());
            key(g, "SPACE", x, 100, 58, mc.options.keyJump.isDown());
        }
        if (on(2) && mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target) {
            int x = cx + 14;
            int ty = cy + 14;
            String name = target.getName().getString();
            int w = Math.max(120, mc.font.width(name) + 16);
            float hp = Math.min(1f, target.getHealth() / target.getMaxHealth());
            box(g, x, ty, w, 36, 0xC0121016);
            g.drawString(mc.font, name, x + 8, ty + 7, 0xFFFFFFFF, true);
            g.drawString(mc.font, String.format("%.1f HP", target.getHealth()),
                x + 8, ty + 18, 0xFFC9C3D6, true);
            g.fill(x + 8, ty + 29, x + w - 8, ty + 32, 0xFF2A2533);
            g.fill(x + 8, ty + 29, x + 8 + (int) ((w - 16) * hp), ty + 32, accent);
        }
    }

    static void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    static void line(GuiGraphics g, String s, int x, int y) {
        var font = Minecraft.getInstance().font;
        box(g, x, y, font.width(s) + 16, 18, 0xC0121016);
        g.fill(x + 2, y + 3, x + 4, y + 15, accent);
        g.drawString(font, s, x + 8, y + 5, 0xFFFFFFFF, true);
    }

    static void key(GuiGraphics g, String s, int x, int y, int w, boolean down) {
        box(g, x, y, w, 18, down ? accent : 0xC0121016);
        g.drawCenteredString(Minecraft.getInstance().font, s,
            x + w / 2, y + 5, 0xFFFFFFFF);
    }

    static Path file(String name) {
        return FabricLoader.getInstance().getConfigDir().resolve(name);
    }

    static void load() {
        try {
            String[] data = Files.readString(file("limx2.txt")).trim().split(",");
            accent = Integer.parseInt(data[0]);
            enabled = Integer.parseInt(data[1]);
        } catch (Exception e) {
            System.out.println("LimX: настройки по умолчанию");
        }
        try {
            for (String s : Files.readAllLines(file("limx_marks.txt"))) {
                String[] d = s.split(";", 5);
                marks.add(new Mark(Integer.parseInt(d[0]),
                    Integer.parseInt(d[1]), Integer.parseInt(d[2]), d[3], d[4]));
            }
        } catch (Exception e) {
            System.out.println("LimX: меток пока нет");
        }
    }

    static void save() {
        try {
            Files.writeString(file("limx2.txt"), accent + "," + enabled);
            Files.write(file("limx_marks.txt"), marks.stream()
                .map(m -> m.x() + ";" + m.y() + ";" + m.z() + ";"
                    + m.name() + ";" + m.place())
                .toList());
        } catch (Exception e) {
            System.out.println("LimX: не сохранено " + e);
        }
    }

    static class Menu extends Screen {
        private int tab = 0;

        Menu() {
            super(Component.literal("LimX"));
        }

        private int left() {
            return width / 2 - 150;
        }

        private int top() {
            return height / 2 - 83;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float delta) {
            super.render(g, mx, my, delta);
            int x = left(), y = top();
            box(g, x, y, 300, 166, 0xF0100E14);
            g.drawString(font, "LimX", x + 10, y + 11, accent, true);
            for (int i = 0; i < TAB_NAMES.length; i++) {
                key(g, TAB_NAMES[i], x + 40 + i * 51, y + 6, 49, tab == i);
            }

            if (tab < 3) {
                for (int i = 0; i < TABS[tab].length; i++) {
                    int bx = x + 10 + (i % 2) * 144;
                    int by = y + 34 + (i / 2) * 32;
                    boolean active = on(START[tab] + i);
                    box(g, bx, by, 136, 26, 0xFF1C1923);
                    g.drawString(font, TABS[tab][i], bx + 8, by + 9,
                        0xFFFFFFFF, false);
                    box(g, bx + 104, by + 8, 24, 10,
                        active ? accent : 0xFF3A3545);
                    int knob = active ? bx + 118 : bx + 106;
                    g.fill(knob, by + 10, knob + 8, by + 16, 0xFFFFFFFF);
                }
            } else if (tab == 3) {
                key(g, "+ Метка здесь", x + 10, y + 34, 280, false);
                List<Mark> list = here();
                for (int i = 0; i < Math.min(5, list.size()); i++) {
                    Mark m = list.get(i);
                    int by = y + 58 + i * 20;
                    box(g, x + 10, by, 280, 18, 0xFF1C1923);
                    g.drawString(font, m.name() + "  " + m.x() + " " + m.y()
                        + " " + m.z(), x + 18, by + 5, 0xFFFFFFFF, false);
                    g.drawString(font, "✕", x + 276, by + 5, 0xFFFF4D5E, false);
                }
            } else {
                for (int i = 0; i < COLORS.length; i++) {
                    int bx = x + 10 + (i % 2) * 144;
                    int by = y + 34 + (i / 2) * 32;
                    box(g, bx, by, 136, 26, COLORS[i]);
                    if (accent == COLORS[i]) {
                        g.drawCenteredString(font, "✔", bx + 68, by + 9,
                            0xFFFFFFFF);
                    }
                }
            }
        }

        private boolean inside(double mx, double my, int x, int y, int w, int h) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            double mx = event.x(), my = event.y();
            int x = left(), y = top();
            for (int i = 0; i < TAB_NAMES.length; i++) {
                if (inside(mx, my, x + 40 + i * 51, y + 6, 49, 18)) {
                    tab = i;
                    return true;
                }
            }
            if (tab == 3) {
                List<Mark> list = here();
                if (inside(mx, my, x + 10, y + 34, 280, 18) && list.size() < 5) {
                    addMark("Метка " + (list.size() + 1));
                }
                for (int i = 0; i < Math.min(5, list.size()); i++) {
                    if (inside(mx, my, x + 266, y + 58 + i * 20, 24, 18)) {
                        marks.remove(list.get(i));
                        save();
                    }
                }
                return true;
            }
            int count = tab < 3 ? TABS[tab].length : COLORS.length;
            for (int i = 0; i < count; i++) {
                if (inside(mx, my, x + 10 + (i % 2) * 144,
                        y + 34 + (i / 2) * 32, 136, 26)) {
                    if (tab < 3) enabled ^= 1 << (START[tab] + i);
                    else accent = COLORS[i];
                    save();
                }
            }
            return true;
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
