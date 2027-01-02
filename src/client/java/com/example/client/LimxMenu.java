package com.example.client;

import static com.example.client.ExampleModClient.*;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

class LimxMenu extends Screen {
    static final String[] TAB_NAMES = {"Visuals", "HUD", "Utilities",
        "Метки", "Команды", "Цвет", "Клавиши",
        "Конфиг"};
    static final int[][] TAB_MODS = {{35, 38, 34, 33, 7, 8, 9, 10, 14, 18, 19, 20},
        {0, 1, 2, 3, 4, 5, 6, 17, 31, 36, 37},
        {32, 11, 12, 13, 15, 16, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30}};
    static final String[] NAMES = {"Плашка", "Координаты", "Target HUD",
        "Броня", "Эффекты", "Пинг", "Клавиши", "Хитмаркер", "Прицел",
        "Частицы", "Круги прыжка", "Мало HP", "Прочность", "Точка смерти",
        "Trails", "NoRender", "Streamer", "Инвентарь", "Target ESP",
        "China Hat", "Fullbright", "Шалкеры", "Траектории", "Swap",
        "PvP Safe", "Авто-гриф", "Quick Report", "AutoCommand",
        "Автопродажа", "Click Pearl", "Firework", "Инфо", "Sprint", "Руки", "Чанки", "Weather", "Hotkeys", "Свечение", "Better Hands"};
    static final String[] DESC = {"FPS и название", "Где ты стоишь",
        "Здоровье цели", "Прочность вещей", "Таймеры зелий",
        "Задержка сети", "WASD на экране", "Отметка удара",
        "Свой по центру", "Искры при ударе", "Кольцо из частиц",
        "Крупная надпись", "Скоро сломается", "Метка на месте",
        "След за тобой", "Лишнее с экрана", "Прячет данные",
        "Вещи на экране", "Кольца у цели", "Вид от 3 лица",
        "Ночное зрение", "Shift: содержимое", "Лук и жемчуг",
        "Круг: кнопка G", "Блок команд в бою", "Заход на гриф",
        "Жалоба: кнопка H", "Команда по таймеру", "Sell по таймеру", "Жемчуг по кнопке",
        "Ракета по кнопке", "Время и тотемы", "Авто-бег", "Вид рук и взмах", "Плавное появление", "Погода и фильтры", "Список клавиш", "Вокруг плашек", "Живые руки"};

    private static final String[] CMD_NAMES = {"Гриф (Авто-гриф)",
        "AutoCommand (таймер)", "Автопродажа", "Жалоба (%s = ник)",
        "Команда 1 (по кнопке)", "Команда 2 (по кнопке)",
        "Команда 3 (по кнопке)"};
    private static final String[] KEY_NAMES = {"Swap", "Click Pearl",
        "Firework", "Quick Report", "Команда 1", "Команда 2", "Команда 3",
        "Zoom", "Следующий меч", "Зайти на гриф"};
    private net.minecraft.client.KeyMapping waiting;
    private int hovered = -1;

    private int tab = 0;
    private float tabAnim = 1;
    private float scroll = 0;
    private float scrollTarget = 0;
    private float marker = 0;
    private final net.minecraft.client.gui.components.EditBox[] boxes =
        new net.minecraft.client.gui.components.EditBox[7];
    private float open = 0;
    private long last = System.nanoTime();
    private final boolean[] expanded = new boolean[NAMES.length];
    private final float[] slide = new float[NAMES.length];
    private final float[] knob = new float[NAMES.length];

    LimxMenu() {
        super(Component.literal("LimX"));
        for (int i = 0; i < NAMES.length; i++) knob[i] = on(i) ? 1 : 0;
    }

    @Override
    protected void init() {
        for (int i = 0; i < boxes.length; i++) {
            int index = i;
            boxes[i] = new net.minecraft.client.gui.components.EditBox(font,
                left() + 82, top() + 41 + i * 25, 230, 14,
                Component.literal(CMD_NAMES[i]));
            boxes[i].setMaxLength(100);
            boxes[i].setValue(LimxFeatures.cmds[i]);
            boxes[i].setResponder(text -> {
                LimxFeatures.cmds[index] = text;
                LimxFeatures.saveCmds();
            });
            boxes[i].visible = tab == 4;
            addWidget(boxes[i]);
        }
    }

    private float maxScroll() {
        if (tab > 2) return 0;
        float[] h = new float[2];
        for (int i = 0; i < TAB_MODS[tab].length; i++) {
            int mod = TAB_MODS[tab][i];
            h[i % 2] += 34 + settings(mod) * 14 * slide[mod];
        }
        return Math.max(0, Math.max(h[0], h[1]) - 174);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scrollTarget = (float) Math.max(0,
            Math.min(maxScroll(), scrollTarget - sy * 28));
        return true;
    }

    private void select(int next) {
        if (next != tab) {
            tab = next;
            tabAnim = 0;
            scroll = 0;
            scrollTarget = 0;
            setFocused(null);
            waiting = null;
            for (var b : boxes) b.visible = tab == 4;
        }
    }

    private float zoom() {
        if (set[31] == 1) return 1f;
        if (set[31] == 2) return 0.85f;
        return Math.max(1f, Math.min(1.35f,
            Math.min((width - 12) / 328f, (height - 8) / 220f)));
    }

    // screen coordinates -> coordinates of the unscaled window
    private double unzoomX(double x) {
        return width / 2.0 + (x - width / 2.0) / zoom();
    }

    private double unzoomY(double y) {
        return height / 2.0 + (y - height / 2.0) / zoom();
    }

    private int left() {
        return width / 2 - 162;
    }

    private int top() {
        return height / 2 - 107;
    }

    private static int settings(int mod) {
        int n = 0;
        for (int m : SET_MOD) {
            if (m == mod) n++;
        }
        return n;
    }

    private static float approach(float value, float target, float step) {
        return value + (target - value) * step;
    }

    private int[] cardPos(int index) {
        int[] mods = TAB_MODS[tab];
        int col = index % 2;
        float y = top() + 32 - scroll;
        for (int i = col; i < index; i += 2) {
            y += 34 + settings(mods[i]) * 14 * slide[mods[i]];
        }
        return new int[] {left() + 78 + col * 122, Math.round(y)};
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        long now = System.nanoTime();
        float seconds = Math.min(0.05f, (now - last) / 1e9f);
        float step = Math.min(1f, seconds * 14);
        last = now;
        open = approach(open, 1, step);
        tabAnim = Math.min(1, tabAnim + seconds / 0.4f);
        marker = approach(marker, tab, step);
        scrollTarget = Math.min(scrollTarget, maxScroll());
        scroll = approach(scroll, scrollTarget, Math.min(1f, seconds * 10));
        for (int i = 0; i < NAMES.length; i++) {
            knob[i] = approach(knob[i], on(i) ? 1 : 0, step);
            slide[i] = approach(slide[i], expanded[i] ? 1 : 0, step);
        }

        int x = left(), y = top();
        hovered = -1;
        if (tab < 3) {
            double ux = unzoomX(mx), uy = unzoomY(my);
            for (int i = 0; i < TAB_MODS[tab].length; i++) {
                int[] p = cardPos(i);
                if (uy > y + 30 && uy < y + 208 && inside(ux, uy, p[0], p[1], 118, 31)) {
                    hovered = TAB_MODS[tab][i];
                }
            }
        }
        float scale = (0.85f + 0.15f * open) * zoom();
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f);
        g.pose().scale(scale, scale);
        g.pose().translate(-width / 2f, -height / 2f);

        round(g, x, y, 324, 214, 10, 0xF4100E14);
        g.fill(x + 70, y + 10, x + 71, y + 204, 0xFF2A2533);
        g.drawString(font, "LimX", x + 12, y + 12, accent, true);
        round(g, x + 6, y + 32 + marker * 22, 58, 18, 6, accent);
        for (int i = 0; i < TAB_NAMES.length; i++) {
            g.drawCenteredString(font, TAB_NAMES[i], x + 35, y + 37 + i * 22,
                tab == i ? 0xFFFFFFFF : 0xFF8C859A);
        }
        g.drawString(font, TAB_NAMES[tab], x + 78, y + 12, 0xFFFFFFFF, true);
        key(g, "✕", x + 298, y + 8, 18, false);

        g.enableScissor(x + 74, y + 30, x + 322, y + 208);
        g.pose().pushMatrix();
        g.pose().translate(tab < 3 ? 0 : slideIn(0), 0);
        if (tab < 3) {
            for (int i = 0; i < TAB_MODS[tab].length; i++) {
                g.pose().pushMatrix();
                g.pose().translate(slideIn(i), 0);
                card(g, i);
                g.pose().popMatrix();
            }
        } else if (tab == 3) {
            key(g, "+ Метка здесь", x + 78, y + 32, 240, false);
            List<Mark> list = here();
            for (int i = 0; i < Math.min(6, list.size()); i++) {
                Mark m = list.get(i);
                int by = y + 56 + i * 22;
                box(g, x + 78, by, 240, 19, 0xFF1C1923);
                String pos = streamer(9) ? ""
                    : "  " + m.x() + " " + m.y() + " " + m.z();
                g.drawString(font, m.name() + pos, x + 84, by + 6,
                    0xFFFFFFFF, false);
                g.drawString(font, "✕", x + 306, by + 6, 0xFFFF4D5E, false);
            }
        } else if (tab == 4) {
            for (int i = 0; i < boxes.length; i++) {
                g.drawString(font, CMD_NAMES[i], x + 82, y + 32 + i * 25,
                    0xFFC9C3D6, false);
                boxes[i].render(g, mx, my, delta);
            }
        } else if (tab == 6) {
            var keys = keys();
            for (int i = 0; i < keys.length; i++) {
                int by = y + 32 + i * 17;
                box(g, x + 78, by, 240, 16, 0xFF1C1923);
                g.drawString(font, KEY_NAMES[i], x + 84, by + 4,
                    0xFFFFFFFF, false);
                String label = waiting == keys[i] ? "Нажми клавишу..."
                    : keys[i].isUnbound() ? "не назначена"
                    : keys[i].getTranslatedKeyMessage().getString();
                g.drawString(font, label, x + 312 - font.width(label), by + 4,
                    accent, false);
            }
        } else if (tab == 7) {
            for (int n = 1; n <= 3; n++) {
                int by = y + 32 + (n - 1) * 26;
                box(g, x + 78, by, 240, 22, 0xFF1C1923);
                g.drawString(font, "Профиль " + n, x + 84, by + 7,
                    0xFFFFFFFF, false);
                key(g, "Сохранить", x + 170, by + 2, 70, false);
                key(g, "Загрузить", x + 244, by + 2, 70,
                    LimxProfiles.exists(n));
            }
            for (int i = 0; i < 3; i++) {
                int by = y + 116 + i * 26;
                box(g, x + 78, by, 240, 22, 0xFF1C1923);
                g.drawString(font, SET_NAME[31 + i], x + 84, by + 7,
                    0xFFFFFFFF, false);
                String value = SET_OPT[31 + i][set[31 + i]];
                g.drawString(font, value, x + 312 - font.width(value), by + 7,
                    accent, false);
            }
        } else {
            for (int i = 0; i < COLORS.length; i++) {
                int bx = x + 78 + (i % 2) * 122;
                int by = y + 32 + (i / 2) * 34;
                round(g, bx, by, 118, 31, 8, COLORS[i]);
                if (accent == COLORS[i]) {
                    g.drawCenteredString(font, "✔", bx + 59, by + 12,
                        0xFFFFFFFF);
                }
            }
            box(g, x + 200, y + 134, 118, 31, 0xFF1C1923);
            g.drawCenteredString(font, "Снег: " + SET_OPT[13][set[13]],
                x + 259, y + 146, 0xFFFFFFFF);
            box(g, x + 78, y + 170, 240, 22, 0xFF1C1923);
            g.drawCenteredString(font, "Меч: " + SET_OPT[14][set[14]],
                x + 198, y + 177, accent);
        }
        g.pose().popMatrix();
        g.disableScissor();
        if (set[13] == 1) snowCap(g, x, y);
        g.pose().popMatrix();
        if (set[13] == 1) snow(g);
    }

    private static net.minecraft.client.KeyMapping[] keys() {
        return new net.minecraft.client.KeyMapping[] {LimxFeatures.swapKey,
            LimxFeatures.pearlKey, LimxFeatures.rocketKey,
            LimxFeatures.reportKey, LimxFeatures.commandKeys[0],
            LimxFeatures.commandKeys[1], LimxFeatures.commandKeys[2],
            LimxFeatures.zoomKey, LimxFeatures.swordKey,
            LimxFeatures.joinKey};
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        // point at a module and press a key to bind it, Delete unbinds
        if (waiting == null && hovered >= 0 && event.key() != 256) {
            LimxFeatures.binds[hovered] =
                event.key() == 261 || event.key() == 259 ? 0 : event.key();
            LimxFeatures.saveBinds();
            return true;
        }
        if (waiting == null) return super.keyPressed(event);
        // Escape removes the binding
        waiting.setKey(event.key() == 256
            ? com.mojang.blaze3d.platform.InputConstants.UNKNOWN
            : com.mojang.blaze3d.platform.InputConstants.getKey(event));
        net.minecraft.client.KeyMapping.resetMapping();
        minecraft.options.save();
        waiting = null;
        return true;
    }

    private void snowCap(GuiGraphics g, int x, int y) {
        double time = System.nanoTime() / 1e9;
        // icicles, longer and uneven; kept short above the close button
        for (int i = 0; i < 23; i++) {
            float ix = x + 8 + i * 14;
            float length = 5 + (i * 5) % 6;
            if (ix > x + 294 && ix < x + 318) length = 5;
            round(g, ix, y + 1, 3, length * 0.65f, 1.5f, 0xFFDCEFFF);
            round(g, ix + 0.75f, y + 1, 1.5f, length, 0.75f, 0xFFDCEFFF);
        }
        round(g, x - 2, y - 4, 328, 7, 3.5f, 0xFFF4FAFF);

        // drifts on both corners that slowly creep down and back
        for (int side = 0; side < 2; side++) {
            float edge = side == 0 ? x : x + 324;
            float creep = (float) (Math.sin(time * 0.9 + side * 2) * 0.5 + 0.5);
            float length = 16 + 14 * creep;
            for (int i = 0; i < 8; i++) {
                float part = i / 7f;
                float size = 8 - 5 * part;
                round(g, edge - size / 2, y - 4 + part * length, size, size,
                    size / 2, 0xFFF4FAFF);
            }
            // lumps that break off a corner and slide down the side
            for (int i = 0; i < 3; i++) {
                float fall = (float) ((time * 0.35 + i / 3.0 + side * 0.17) % 1);
                float size = 4 * (1 - fall) + 1;
                int alpha = (int) (230 * (1 - fall));
                float lx = edge - size / 2 + (side == 0 ? -1 : 1) * fall * 3;
                round(g, lx, y + length + fall * fall * 90, size, size,
                    size / 2, (alpha << 24) | 0xF4FAFF);
            }
        }
    }

    private void snow(GuiGraphics g) {
        double time = System.nanoTime() / 1e9;
        for (int i = 0; i < 70; i++) {
            double speed = 22 + (i * 13) % 34;
            float fy = (float) ((time * speed + i * 53) % (height + 10)) - 5;
            float fx = (float) (((i * 97) % Math.max(1, width))
                + Math.sin(time * 1.8 + i) * 9
                + Math.sin(time * 0.6) * 5);
            float size = 1 + (i % 3) * 0.6f;
            round(g, fx, fy, size, size, size / 2, 0xB0FFFFFF);
        }
    }

    // ease-out slide, each next card starts a little later
    private float slideIn(int index) {
        float delay = Math.min(index, 7) * 0.07f;
        float t = Math.max(0, Math.min(1, (tabAnim - delay) / (1 - delay)));
        float rest = 1 - t;
        return rest * rest * rest * 250;
    }

    private void card(GuiGraphics g, int index) {
        int mod = TAB_MODS[tab][index];
        int[] p = cardPos(index);
        int x = p[0], y = p[1];
        float extra = settings(mod) * 14 * slide[mod];

        round(g, x, y, 118, 31 + extra, 7, 0xFF1C1923);
        g.drawString(font, NAMES[mod], x + 6, y + 6, 0xFFFFFFFF, false);
        int code = LimxFeatures.binds[mod];
        String hint = code > 0 ? "Бинд: " + com.mojang.blaze3d.platform.InputConstants
            .Type.KEYSYM.getOrCreate(code).getDisplayName().getString()
            : DESC[mod];
        g.drawString(font, hint, x + 6, y + 19,
            code > 0 ? accent : 0xFF8C859A, false);
        round(g, x + 93, y + 4, 21, 11, 5.5f, on(mod) ? accent : 0xFF3A3545);
        round(g, x + 94.5f + 9 * knob[mod], y + 5.5f, 8, 8, 4, 0xFFFFFFFF);
        if (settings(mod) == 0) return;
        g.drawString(font, "⚙", x + 105, y + 19,
            expanded[mod] ? accent : 0xFFB8B1C8, false);

        int row = 0;
        for (int s = 0; s < SET_MOD.length; s++) {
            if (SET_MOD[s] != mod) continue;
            if (extra >= (row + 1) * 14 - 2) {
                int ry = y + 32 + row * 14;
                String value = SET_OPT[s][set[s]];
                g.drawString(font, SET_NAME[s], x + 6, ry, 0xFFC9C3D6, false);
                g.drawString(font, value, x + 112 - font.width(value), ry,
                    accent, false);
            }
            row++;
        }
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = unzoomX(event.x()), my = unzoomY(event.y());
        if (set[33] == 1) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds
                .SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.2f));
        }
        boolean right = event.button() == 1;
        int x = left(), y = top();
        if (inside(mx, my, x + 298, y + 8, 18, 18)) {
            onClose();
            return true;
        }
        for (int i = 0; i < TAB_NAMES.length; i++) {
            if (inside(mx, my, x + 6, y + 32 + i * 22, 58, 18)) {
                select(i);
                return true;
            }
        }
        if (my < y + 30 || my > y + 208) return true;
        if (tab == 6) {
            var keys = keys();
            for (int i = 0; i < keys.length; i++) {
                if (inside(mx, my, x + 78, y + 32 + i * 17, 240, 16)) {
                    waiting = keys[i];
                }
            }
        } else if (tab == 5 && inside(mx, my, x + 200, y + 134, 118, 31)) {
            set[13] = 1 - set[13];
            save();
        } else if (tab == 5 && inside(mx, my, x + 78, y + 170, 240, 22)) {
            set[14] = (set[14] + 1) % SET_OPT[14].length;
            save();
            LimxFeatures.applySword(minecraft);
        } else if (tab == 7) {
            for (int n = 1; n <= 3; n++) {
                int by = y + 32 + (n - 1) * 26;
                if (inside(mx, my, x + 170, by + 2, 70, 18)) {
                    LimxProfiles.store(n);
                }
                if (inside(mx, my, x + 244, by + 2, 70, 18)) {
                    LimxProfiles.apply(minecraft, n);
                }
            }
            for (int i = 0; i < 3; i++) {
                if (inside(mx, my, x + 78, y + 116 + i * 26, 240, 22)) {
                    set[31 + i] = (set[31 + i] + 1) % SET_OPT[31 + i].length;
                    save();
                }
            }
        } else if (tab == 4) {
            super.mouseClicked(new MouseButtonEvent(mx, my, event.buttonInfo()),
                doubleClick);
        } else if (tab < 3) {
            for (int i = 0; i < TAB_MODS[tab].length; i++) {
                int mod = TAB_MODS[tab][i];
                int[] p = cardPos(i);
                int n = settings(mod);
                if (inside(mx, my, p[0], p[1], 118, 31)) {
                    boolean gear = inside(mx, my, p[0] + 100, p[1] + 16, 18, 15);
                    if (right || (gear && n > 0)) {
                        if (n > 0) expanded[mod] = !expanded[mod];
                    } else {
                        toggle(mod);
                        save();
                    }
                    return true;
                }
                if (!expanded[mod]) continue;
                int row = 0;
                for (int s = 0; s < SET_MOD.length; s++) {
                    if (SET_MOD[s] != mod) continue;
                    if (inside(mx, my, p[0], p[1] + 31 + row * 14, 118, 14)) {
                        if (s == 37) {
                            if (!on(38)) toggle(38);
                            save();
                            minecraft.setScreen(new LimxEditor(this));
                            return true;
                        }
                        int length = SET_OPT[s].length;
                        set[s] = (set[s] + (right ? length - 1 : 1)) % length;
                        save();
                        return true;
                    }
                    row++;
                }
            }
        } else if (tab == 3) {
            List<Mark> list = here();
            if (inside(mx, my, x + 78, y + 32, 240, 18) && list.size() < 6) {
                addMark("Метка " + (list.size() + 1));
            }
            for (int i = 0; i < Math.min(6, list.size()); i++) {
                if (inside(mx, my, x + 296, y + 56 + i * 22, 22, 19)) {
                    marks.remove(list.get(i));
                    save();
                }
            }
        } else {
            for (int i = 0; i < COLORS.length; i++) {
                if (inside(mx, my, x + 78 + (i % 2) * 122,
                        y + 32 + (i / 2) * 34, 118, 31)) {
                    accent = COLORS[i];
                    save();
                }
            }
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
