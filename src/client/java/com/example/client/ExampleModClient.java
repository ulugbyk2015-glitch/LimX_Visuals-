package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
    static final int[] COLORS = {0xFF9B5CFF, 0xFFFF5CC8, 0xFFFF4D5E,
        0xFF4DFF88, 0xFF2EE6E6, 0xFF4D8BFF, 0xFFFF7A00};
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD,
        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND};

    static final int[] SET_MOD = {14, 14, 10, 8, 8, 15, 15, 15, 16, 16, 16,
        27, 28, -1, -1, 33, 33, 33, 33, 33, 34, 34, 35, 35, 35, 35, 25, 35, 35, 35, 35, -1, -1, -1, 38, 38, 35, 38};
    static final String[] SET_NAME = {"Вид", "Густота", "Размер", "Длина",
        "Отступ", "Боссбар", "Таблица", "Эффекты", "Координаты", "Метки",
        "Таблица", "Интервал", "Интервал", "Снег", "Меч",
        "Вбок", "Высота", "Дальше", "Размер", "Взмах",
        "Откуда", "Высота",
        "Погода", "Время", "Фильтр", "Виньетка", "Задержка",
        "Отражение", "Частицы", "Густота", "Сила фильтра",
        "Размер меню", "Размер HUD", "Звуки меню",
        "Пустая рука", "Анимация", "Дальность",
        "Hand Editor"};
    static final String[][] SET_OPT = {
        {"Пыль", "Искры", "Сердца"}, {"Мало", "Средне", "Много"},
        {"Малый", "Средний", "Большой"}, {"3", "4", "6"}, {"2", "4", "6"},
        {"Виден", "Скрыт"}, {"Видна", "Скрыта"}, {"Видны", "Скрыты"},
        {"Скрыть", "Видно"}, {"Скрыть", "Видно"}, {"Скрыть", "Видно"},
        {"1 мин", "5 мин", "10 мин", "30 мин"},
        {"1 мин", "5 мин", "10 мин", "30 мин"}, {"выкл", "вкл"},
        {"Обычный", "Чёрный", "Красный", "Белый", "Синий"},
        {"-0.2", "-0.1", "0", "+0.1", "+0.2"},
        {"-0.2", "-0.1", "0", "+0.1", "+0.2"},
        {"-0.2", "-0.1", "0", "+0.1", "+0.2"},
        {"50%", "70%", "85%", "100%", "115%", "130%", "150%"},
        {"Обычный", "Рубящий", "Вертушка", "Укол"},
        {"Снизу", "Сверху"}, {"16", "32", "64"},
        {"Ясно", "Дождь", "Снег", "Гроза"},
        {"Сервер", "Утро", "День", "Закат", "Ночь"},
        {"Нет", "Тёплый", "Холодный", "Кино", "Сумерки"},
        {"выкл", "вкл"}, {"3 с", "5 с", "10 с", "20 с"},
        {"выкл", "слабое", "среднее", "сильное"},
        {"Нет", "Светлячки", "Лепестки", "Пепел", "Звёзды"},
        {"Мало", "Средне", "Много"}, {"50%", "100%", "150%", "200%"},
        {"Крупное", "Обычное", "Мелкое"}, {"75%", "100%", "125%"},
        {"выкл", "вкл"}, {"Скрыта", "Видна"},
        {"Мягкая", "Обычная", "Сильная"},
        {"Прорисовка", "48 бл.", "Рядом"}, {"Открыть"}};
    static int[] set = {0, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 1, 1, 1, 0,
        2, 2, 2, 3, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 1, 1,
        0, 1, 1, 0, 1, 0, 0};

    record Mark(int x, int y, int z, String name, String place) {}

    static final List<Mark> marks = new ArrayList<>();
    static int accent = COLORS[0];
    static long enabled = 16383;
    static int hitTicks = 0;
    static boolean wasGround = true;
    static boolean wasDead = false;
    static double lastX, lastZ;
    static boolean nightAdded = false;
    static int age = 0;

    static boolean on(int i) {
        return (enabled & (1L << i)) != 0;
    }

    // Better Hands and the hand customisation replace each other
    static void toggle(int i) {
        enabled ^= 1L << i;
        if (on(i) && i == 38) enabled &= ~(1L << 33);
        if (on(i) && i == 33) enabled &= ~(1L << 38);
    }

    static boolean streamer(int setting) {
        return on(16) && set[setting] == 0;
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

    static void hideable(Identifier id, java.util.function.BooleanSupplier hide) {
        HudElementRegistry.replaceElement(id, original -> (g, t) -> {
            if (!hide.getAsBoolean()) original.render(g, t);
        });
    }

    @Override
    public void onInitializeClient() {
        load();
        HudElementRegistry.addFirst(
            Identifier.fromNamespaceAndPath("limx", "filter"),
            (graphics, tickCounter) -> LimxWeather.overlay(graphics));
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("limx", "hud"),
            (graphics, tickCounter) -> hud(graphics));
        hideable(VanillaHudElements.BOSS_BAR, () -> on(15) && set[5] == 1);
        hideable(VanillaHudElements.SCOREBOARD,
            () -> (on(15) && set[6] == 1) || streamer(10));
        hideable(VanillaHudElements.PLAYER_LIST, () -> on(16));
        hideable(VanillaHudElements.STATUS_EFFECTS,
            () -> on(15) && set[7] == 1);

        KeyMapping.Category category = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("limx", "main"));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "Меню LimX", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        KeyMapping swap = LimxFeatures.swapKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "LimX: круговое меню Swap", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G, category));
        LimxFeatures.init(category);
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            var inside = stack.get(DataComponents.CONTAINER);
            if (!on(21) || inside == null) return;
            var window = Minecraft.getInstance().getWindow();
            if (!InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                    && !InputConstants.isKeyDown(window,
                        GLFW.GLFW_KEY_RIGHT_SHIFT)) {
                lines.add(Component.literal("Shift: что внутри"));
                return;
            }
            for (ItemStack item : inside.nonEmptyItems()) {
                lines.add(Component.literal(item.getCount() + "x "
                    + item.getHoverName().getString()));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) mc.setScreen(new LimxMenu());
            while (swap.consumeClick()) {
                if (on(23) && mc.player != null) mc.setScreen(new SwapMenu());
            }
            tick(mc);
            LimxFeatures.tick(mc);
            LimxWeather.tick(mc);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity) {
                hitTicks = 8;
                if (entity instanceof net.minecraft.world.entity.player.Player) {
                    LimxFeatures.fight();
                }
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
        double px = mc.player.getX();
        double py = mc.player.getY();
        double pz = mc.player.getZ();
        var dust = new DustParticleOptions(accent & 0xFFFFFF, 1.0f);

        if (on(14) && Math.hypot(px - lastX, pz - lastZ) > 0.05) {
            int count = 1 << set[1];
            for (int i = 0; i < count; i++) {
                var type = set[0] == 0 ? dust
                    : set[0] == 1 ? ParticleTypes.END_ROD : ParticleTypes.HEART;
                mc.level.addParticle(type,
                    px + (Math.random() - 0.5) * 0.4,
                    py + 0.1 + Math.random() * 0.3,
                    pz + (Math.random() - 0.5) * 0.4, 0, 0, 0);
            }
        }
        lastX = px;
        lastZ = pz;

        boolean ground = mc.player.onGround();
        if (on(10) && wasGround && !ground
                && mc.player.getDeltaMovement().y > 0) {
            double r = set[2] == 0 ? 0.6 : set[2] == 1 ? 0.8 : 1.2;
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16;
                mc.level.addParticle(dust, px + Math.cos(a) * r, py + 0.1,
                    pz + Math.sin(a) * r, 0, 0, 0);
            }
        }
        wasGround = ground;

        boolean dead = mc.player.isDeadOrDying();
        if (on(13) && dead && !wasDead) {
            marks.removeIf(m -> m.name().equals("Смерть"));
            addMark("Смерть");
        }
        wasDead = dead;
        // Sprint: run whenever forward is held and vanilla would allow it
        if (on(32) && mc.screen == null && mc.options.keyUp.isDown()
                && !mc.player.isShiftKeyDown() && !mc.player.isUsingItem()
                && !mc.player.horizontalCollision
                && mc.player.getFoodData().getFoodLevel() > 6) {
            mc.player.setSprinting(true);
        }
        extras(mc, dust);
    }

    private void extras(Minecraft mc, DustParticleOptions dust) {
        age++;
        // Fullbright: client-side night vision, never removes a real potion
        if (on(20)) {
            if (nightAdded || !mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(new MobEffectInstance(
                    MobEffects.NIGHT_VISION, 600, 0, false, false, false));
                nightAdded = true;
            }
        } else if (nightAdded) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            nightAdded = false;
        }

        if (on(18) && mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target
                && !target.isInvisible()) {
            for (int i = 0; i < 2; i++) {
                double a = age * 0.4 + i * Math.PI;
                double r = target.getBbWidth();
                mc.level.addParticle(dust,
                    target.getX() + Math.cos(a) * r,
                    target.getY() + target.getBbHeight()
                        * (0.5 + 0.4 * Math.sin(age * 0.2)),
                    target.getZ() + Math.sin(a) * r, 0, 0, 0);
            }
        }

        if (on(19) && !mc.options.getCameraType().isFirstPerson()
                && age % 3 == 0) {
            double top = mc.player.getY() + mc.player.getBbHeight() + 0.3;
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                mc.level.addParticle(dust,
                    mc.player.getX() + Math.cos(a) * 0.55, top,
                    mc.player.getZ() + Math.sin(a) * 0.55, 0, 0, 0);
            }
        }

        ItemStack held = mc.player.getMainHandItem();
        boolean bow = held.is(Items.BOW) && mc.player.isUsingItem();
        boolean thrown = held.is(Items.ENDER_PEARL) || held.is(Items.SNOWBALL)
            || held.is(Items.EGG);
        if (on(22) && (bow || thrown) && age % 2 == 0) {
            double speed = 1.5;
            double gravity = 0.03;
            if (bow) {
                float t = mc.player.getTicksUsingItem() / 20f;
                speed = 3.0 * Math.min(1f, (t * t + t * 2) / 3);
                gravity = 0.05;
            }
            var pos = mc.player.getEyePosition().add(0, -0.1, 0);
            var motion = mc.player.getLookAngle().scale(speed);
            for (int i = 0; i < 40; i++) {
                pos = pos.add(motion);
                motion = motion.scale(0.99).add(0, -gravity, 0);
                if (!mc.level.getBlockState(BlockPos.containing(pos)).isAir()) {
                    break;
                }
                if (i > 1) {
                    mc.level.addParticle(dust, pos.x, pos.y, pos.z, 0, 0, 0);
                }
            }
        }
    }

    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        int y = 6;
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;

        LimxFeatures.dragHud(g);
        LimxFeatures.begin(g, 0, 6, 6, 160, 40);
        if (on(0) || on(5)) {
            String s = on(0) ? "LimX  |  " + mc.getFps() + " FPS" : "LimX";
            if (on(5) && mc.getConnection() != null) {
                var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                if (info != null) s += "  |  " + info.getLatency() + " ms";
            }
            line(g, s, 6, y);
            y += 22;
        }
        if (on(1) && !streamer(8)) {
            line(g, mc.player.getBlockX() + "  " + mc.player.getBlockY()
                + "  " + mc.player.getBlockZ(), 6, y);
            y += 22;
        }
        LimxFeatures.end(g);
        LimxFeatures.begin(g, 1, 6, 50, 130, 40);
        if (on(4)) {
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                if (nightAdded && e.getEffect().equals(MobEffects.NIGHT_VISION)) continue;
                int sec = e.getDuration() / 20;
                String time = e.isInfiniteDuration() ? "∞"
                    : String.format("%d:%02d", sec / 60, sec % 60);
                String name = e.getEffect().value().getDisplayName().getString();
                line(g, name + " " + (e.getAmplifier() + 1) + "  " + time, 6, y);
                y += 20;
            }
        }

        LimxFeatures.end(g);
        LimxFeatures.begin(g, 2, 6, cy - 20, 50, 90);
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

        LimxFeatures.end(g);
        LimxFeatures.begin(g, 4, g.guiWidth() - 170, g.guiHeight() - 62, 166, 58);
        if (on(17)) {
            int ix = g.guiWidth() - 170;
            int iy = g.guiHeight() - 62;
            box(g, ix, iy, 166, 58, 0xA0121016);
            for (int i = 9; i < 36; i++) {
                ItemStack item = mc.player.getInventory().getItem(i);
                int sx = ix + 2 + (i - 9) % 9 * 18;
                int sy = iy + 3 + (i - 9) / 9 * 18;
                g.renderItem(item, sx, sy);
                g.renderItemDecorations(mc.font, item, sx, sy);
            }
        }

        LimxFeatures.end(g);
        LimxFeatures.begin(g, 6, g.guiWidth() / 2 - 80, 4, 160, 18);
        if (on(31)) {
            String[] sides = {"Юг", "Запад", "Север", "Восток"};
            int totems = 0, arrows = 0;
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                ItemStack item = mc.player.getInventory().getItem(i);
                if (item.is(Items.TOTEM_OF_UNDYING)) totems += item.getCount();
                if (item.is(Items.ARROW)) arrows += item.getCount();
            }
            var now = java.time.LocalTime.now();
            String info = String.format("%02d:%02d", now.getHour(), now.getMinute())
                + "  " + sides[mc.player.getDirection().get2DDataValue()]
                + "  Тотемы " + totems + "  Стрелы " + arrows;
            line(g, info, g.guiWidth() / 2 - (mc.font.width(info) + 16) / 2, 4);
        }
        LimxFeatures.end(g);

        LimxFeatures.begin(g, 7, g.guiWidth() - 116, cy - 40, 110, 80);
        if (on(36)) hotkeys(g, g.guiWidth() - 116, cy - 40);
        LimxFeatures.end(g);

        if (on(11) && mc.player.getHealth() <= 6) {
            g.drawCenteredString(mc.font, "МАЛО ЗДОРОВЬЯ!", cx, cy - 40,
                0xFFFF4D5E);
        }
        if (on(12) && broken) {
            g.drawCenteredString(mc.font, "Предмет скоро сломается!", cx,
                cy - 28, 0xFFFFC14D);
        }
        if (on(8)) {
            int len = Integer.parseInt(SET_OPT[3][set[3]]);
            int gap = Integer.parseInt(SET_OPT[4][set[4]]);
            g.fill(cx - gap - len, cy, cx - gap, cy + 1, accent);
            g.fill(cx + gap + 1, cy, cx + gap + len + 1, cy + 1, accent);
            g.fill(cx, cy - gap - len, cx + 1, cy - gap, accent);
            g.fill(cx, cy + gap + 1, cx + 1, cy + gap + len + 1, accent);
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
            String dist = streamer(9) ? ""
                : " " + (int) Math.sqrt(dx * dx + dz * dz) + "м";
            g.drawCenteredString(mc.font, "◆ " + m.name() + dist,
                mx, 26 + row * 11, accent);
            row++;
        }

        LimxFeatures.begin(g, 3, g.guiWidth() - 64, 60, 60, 58);
        if (on(6)) {
            int x = g.guiWidth() - 64;
            key(g, "W", x + 20, 60, 18, mc.options.keyUp.isDown());
            key(g, "A", x, 80, 18, mc.options.keyLeft.isDown());
            key(g, "S", x + 20, 80, 18, mc.options.keyDown.isDown());
            key(g, "D", x + 40, 80, 18, mc.options.keyRight.isDown());
            key(g, "SPACE", x, 100, 58, mc.options.keyJump.isDown());
        }
        LimxFeatures.end(g);
        LimxFeatures.begin(g, 5, cx + 14, cy + 14, 120, 36);
        if (on(2) && mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target) {
            int x = cx + 14;
            int ty = cy + 14;
            String name = on(16) ? "Цель" : target.getName().getString();
            int w = Math.max(120, mc.font.width(name) + 16);
            float hp = Math.min(1f, target.getHealth() / target.getMaxHealth());
            box(g, x, ty, w, 36, 0xEC050506);
            g.drawString(mc.font, name, x + 8, ty + 7, 0xFFFFFFFF, true);
            g.drawString(mc.font, String.format("%.1f HP", target.getHealth()),
                x + 8, ty + 18, 0xFFC9C3D6, true);
            g.fill(x + 8, ty + 29, x + w - 8, ty + 32, 0xFF2A2533);
            g.fill(x + 8, ty + 29, x + 8 + (int) ((w - 16) * hp), ty + 32, accent);
        }
        LimxFeatures.end(g);
    }

    // modules and actions that have a key, with their state
    private void hotkeys(GuiGraphics g, int x, int y) {
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < LimxFeatures.binds.length; i++) {
            int code = LimxFeatures.binds[i];
            if (code <= 0) continue;
            String key = InputConstants.Type.KEYSYM.getOrCreate(code)
                .getDisplayName().getString();
            rows.add("[" + key + "] " + LimxMenu.NAMES[i]
                + (on(i) ? " +" : " -"));
        }
        KeyMapping[] actions = {LimxFeatures.swapKey, LimxFeatures.pearlKey,
            LimxFeatures.rocketKey, LimxFeatures.zoomKey};
        String[] names = {"Swap", "Pearl", "Firework", "Zoom"};
        for (int i = 0; i < actions.length; i++) {
            if (actions[i].isUnbound()) continue;
            rows.add("[" + actions[i].getTranslatedKeyMessage().getString()
                + "] " + names[i]);
        }
        for (int i = 0; i < rows.size(); i++) {
            line(g, rows.get(i), x, y + i * 20);
        }
    }

    static void glow(GuiGraphics g, int x, int y, int w, int h) {
        if (!on(37)) return;
        for (int i = 3; i >= 1; i--) {
            round(g, x - i, y - i, w + i * 2, h + i * 2, 5 + i,
                0x18000000 | (accent & 0xFFFFFF));
        }
    }

    static void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        round(g, x, y, w, h, 5, color);
    }

    static void round(GuiGraphics g, float x, float y, float w, float h,
            float radius, int color) {
        float s = (float) Minecraft.getInstance().getWindow().getGuiScale();
        int px = Math.round(x * s), py = Math.round(y * s);
        int pw = Math.round(w * s), ph = Math.round(h * s);
        int r = Math.min(Math.round(radius * s), Math.min(pw, ph) / 2);
        g.pose().pushMatrix();
        g.pose().scale(1f / s, 1f / s);
        g.fill(px, py + r, px + pw, py + ph - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double dx = r - Math.sqrt(r * r - dy * dy);
            int full = (int) Math.ceil(dx);
            int alpha = (int) ((color >>> 24) * (full - dx));
            int edge = (alpha << 24) | (color & 0xFFFFFF);
            for (int row : new int[] {py + i, py + ph - 1 - i}) {
                g.fill(px + full, row, px + pw - full, row + 1, color);
                if (full > 0) {
                    g.fill(px + full - 1, row, px + full, row + 1, edge);
                    g.fill(px + pw - full, row, px + pw - full + 1, row + 1,
                        edge);
                }
            }
        }
        g.pose().popMatrix();
    }

    static void line(GuiGraphics g, String s, int x, int y) {
        var font = Minecraft.getInstance().font;
        glow(g, x, y, font.width(s) + 16, 18);
        box(g, x, y, font.width(s) + 16, 18, 0xEC050506);
        round(g, x + 3, y + 4, 2, 10, 1, accent);
        g.drawString(font, s, x + 8, y + 5, 0xFFFFFFFF, true);
    }

    static void key(GuiGraphics g, String s, int x, int y, int w, boolean down) {
        box(g, x, y, w, 18, down ? accent : 0xEC050506);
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
            enabled = Long.parseLong(data[1]);
            // older versions saved an int, its sign bit must not spill over
            if (enabled < 0) enabled &= 0xFFFFFFFFL;
        } catch (Exception e) {
            System.out.println("LimX: настройки по умолчанию");
        }
        try {
            String[] data = Files.readString(file("limx_set.txt")).trim().split(",");
            for (int i = 0; i < Math.min(set.length, data.length); i++) {
                int v = Integer.parseInt(data[i]);
                if (v >= 0 && v < SET_OPT[i].length) set[i] = v;
            }
        } catch (Exception e) {
            System.out.println("LimX: модули по умолчанию");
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
            StringBuilder sb = new StringBuilder();
            for (int v : set) sb.append(v).append(',');
            Files.writeString(file("limx_set.txt"), sb.toString());
            Files.write(file("limx_marks.txt"), marks.stream()
                .map(m -> m.x() + ";" + m.y() + ";" + m.z() + ";"
                    + m.name() + ";" + m.place())
                .toList());
        } catch (Exception e) {
            System.out.println("LimX: не сохранено " + e);
        }
    }
}
