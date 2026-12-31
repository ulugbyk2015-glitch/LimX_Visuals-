package com.example.client;

import static com.example.client.ExampleModClient.*;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

class LimxMenu extends Screen {
    static final String[] TAB_NAMES = {"HUD", "Visuals", "Utilities",
        "Метки", "Цвет"};
    static final int[][] TAB_MODS = {{0, 1, 2, 3, 4, 5, 6, 17},
        {7, 8, 9, 10, 14, 18, 19, 20}, {11, 12, 13, 15, 16, 21, 22, 23}};
    static final String[] NAMES = {"Плашка", "Координаты", "Target HUD",
        "Броня", "Эффекты", "Пинг", "Клавиши", "Хитмаркер", "Прицел",
        "Частицы", "Круги прыжка", "Мало HP", "Прочность", "Точка смерти",
        "Trails", "NoRender", "Streamer", "Инвентарь", "Target ESP",
        "China Hat", "Fullbright", "Шалкеры", "Траектории", "Swap"};
    static final String[] DESC = {"FPS и название", "Где ты стоишь",
        "Здоровье цели", "Прочность вещей", "Таймеры зелий",
        "Задержка сети", "WASD на экране", "Отметка удара",
        "Свой по центру", "Искры при ударе", "Кольцо из частиц",
        "Крупная надпись", "Скоро сломается", "Метка на месте",
        "След за тобой", "Лишнее с экрана", "Прячет данные",
        "Вещи на экране", "Кольца у цели", "Вид от 3 лица",
        "Ночное зрение", "Что внутри", "Лук и жемчуг", "Тотем: кнопка G"};

    private int tab = 0;
    private float open = 0;
    private long last = System.nanoTime();
    private final boolean[] expanded = new boolean[NAMES.length];
    private final float[] slide = new float[NAMES.length];
    private final float[] knob = new float[NAMES.length];

    LimxMenu() {
        super(Component.literal("LimX"));
        for (int i = 0; i < NAMES.length; i++) knob[i] = on(i) ? 1 : 0;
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
        float y = top() + 32;
        for (int i = col; i < index; i += 2) {
            y += 34 + settings(mods[i]) * 14 * slide[mods[i]];
        }
        return new int[] {left() + 78 + col * 122, Math.round(y)};
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        long now = System.nanoTime();
        float step = Math.min(1f, (now - last) / 1e9f * 14);
        last = now;
        open = approach(open, 1, step);
        for (int i = 0; i < NAMES.length; i++) {
            knob[i] = approach(knob[i], on(i) ? 1 : 0, step);
            slide[i] = approach(slide[i], expanded[i] ? 1 : 0, step);
        }

        int x = left(), y = top();
        float scale = 0.85f + 0.15f * open;
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f);
        g.pose().scale(scale, scale);
        g.pose().translate(-width / 2f, -height / 2f);

        round(g, x, y, 324, 214, 10, 0xF4100E14);
        g.fill(x + 70, y + 10, x + 71, y + 204, 0xFF2A2533);
        g.drawString(font, "LimX", x + 12, y + 12, accent, true);
        for (int i = 0; i < TAB_NAMES.length; i++) {
            key(g, TAB_NAMES[i], x + 6, y + 32 + i * 24, 58, tab == i);
        }
        g.drawString(font, TAB_NAMES[tab], x + 78, y + 12, 0xFFFFFFFF, true);
        key(g, "✕", x + 298, y + 8, 18, false);

        if (tab < 3) {
            for (int i = 0; i < TAB_MODS[tab].length; i++) {
                card(g, i);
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
        }
        g.pose().popMatrix();
    }

    private void card(GuiGraphics g, int index) {
        int mod = TAB_MODS[tab][index];
        int[] p = cardPos(index);
        int x = p[0], y = p[1];
        float extra = settings(mod) * 14 * slide[mod];

        round(g, x, y, 118, 31 + extra, 7, 0xFF1C1923);
        g.drawString(font, NAMES[mod], x + 6, y + 6, 0xFFFFFFFF, false);
        g.drawString(font, DESC[mod], x + 6, y + 19, 0xFF8C859A, false);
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
        double mx = event.x(), my = event.y();
        boolean right = event.button() == 1;
        int x = left(), y = top();
        if (inside(mx, my, x + 298, y + 8, 18, 18)) {
            onClose();
            return true;
        }
        for (int i = 0; i < TAB_NAMES.length; i++) {
            if (inside(mx, my, x + 6, y + 32 + i * 24, 58, 18)) {
                tab = i;
                return true;
            }
        }
        if (tab < 3) {
            for (int i = 0; i < TAB_MODS[tab].length; i++) {
                int mod = TAB_MODS[tab][i];
                int[] p = cardPos(i);
                int n = settings(mod);
                if (inside(mx, my, p[0], p[1], 118, 31)) {
                    boolean gear = inside(mx, my, p[0] + 100, p[1] + 16, 18, 15);
                    if (right || (gear && n > 0)) {
                        if (n > 0) expanded[mod] = !expanded[mod];
                    } else {
                        enabled ^= 1 << mod;
                        save();
                    }
                    return true;
                }
                if (!expanded[mod]) continue;
                int row = 0;
                for (int s = 0; s < SET_MOD.length; s++) {
                    if (SET_MOD[s] != mod) continue;
                    if (inside(mx, my, p[0], p[1] + 31 + row * 14, 118, 14)) {
                        set[s] = (set[s] + 1) % SET_OPT[s].length;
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
