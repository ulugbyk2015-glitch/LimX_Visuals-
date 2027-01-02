package com.example.client;

import static com.example.client.ExampleModClient.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.nio.file.Files;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

/** Hand Editor: where the item and the arm sit, for each hand. */
final class LimxEditor extends Screen {
    private static final String[] NAMES = {"Вбок", "Высота", "Дальше",
        "Наклон", "Поворот", "Крен", "Размер"};
    // how much a slider at either end changes the value
    private static final float[] RANGE = {0.6f, 0.6f, 0.6f, 90, 90, 90, 0.5f};
    // [hand][0 item, 1 arm][parameter], every slider goes from -1 to 1
    private static final float[][][] data = new float[2][2][7];
    private static boolean loaded = false;

    private final Screen parent;
    private int hand = 0, part = 0;

    LimxEditor(Screen parent) {
        super(Component.literal("Hand Editor"));
        this.parent = parent;
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            String[] d = Files.readString(file("limx_handedit.txt"))
                .trim().split(",");
            for (int i = 0; i < Math.min(28, d.length); i++) {
                data[i / 14][i / 7 % 2][i % 7] = Float.parseFloat(d[i]);
            }
        } catch (Exception e) {
            System.out.println("LimX: руки по умолчанию");
        }
    }

    private static void store() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 28; i++) {
            sb.append(data[i / 14][i / 7 % 2][i % 7]).append(',');
        }
        try {
            Files.writeString(file("limx_handedit.txt"), sb.toString());
        } catch (Exception e) {
            System.out.println("LimX: руки не сохранены");
        }
    }

    static void item(PoseStack pose, InteractionHand hand) {
        apply(pose, hand, 0, 0.56f, -0.52f, -0.72f);
    }

    static void arm(PoseStack pose, InteractionHand hand) {
        apply(pose, hand, 1, 0.66f, -0.55f, -0.8f);
    }

    private static void apply(PoseStack pose, InteractionHand hand, int part,
            float px, float py, float pz) {
        if (!on(38)) return;
        load();
        float[] v = data[hand.ordinal()][part];
        float side = hand == InteractionHand.MAIN_HAND ? 1 : -1;
        pose.translate(side * v[0] * RANGE[0], v[1] * RANGE[1],
            -v[2] * RANGE[2]);
        pose.translate(side * px, py, pz);
        pose.mulPose(Axis.XP.rotationDegrees(v[3] * RANGE[3]));
        pose.mulPose(Axis.YP.rotationDegrees(side * v[4] * RANGE[4]));
        pose.mulPose(Axis.ZP.rotationDegrees(side * v[5] * RANGE[5]));
        float size = 1 + v[6] * RANGE[6];
        pose.scale(size, size, size);
        pose.translate(-side * px, -py, -pz);
    }

    private final class Value extends AbstractSliderButton {
        private final int index;

        Value(int x, int y, int index) {
            super(x, y, 140, 18, Component.empty(),
                (data[hand][part][index] + 1) / 2.0);
            this.index = index;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            float v = data[hand][part][index] * RANGE[index];
            String text = index == 6
                ? Math.round((1 + v) * 100) + "%"
                : index > 2 ? Math.round(v) + "°"
                : String.format(Locale.ROOT, "%.2f", v);
            setMessage(Component.literal(NAMES[index] + ": " + text));
        }

        @Override
        protected void applyValue() {
            data[hand][part][index] = (float) (value * 2 - 1);
        }
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text),
            b -> action.run()).bounds(x, y, w, 18).build());
    }

    @Override
    protected void init() {
        load();
        button(hand == 0 ? "Основная" : "Левая", 8, 8, 69, () -> {
            hand = 1 - hand;
            rebuildWidgets();
        });
        button(part == 0 ? "Предмет" : "Рука", 79, 8, 69, () -> {
            part = 1 - part;
            rebuildWidgets();
        });
        for (int i = 0; i < NAMES.length; i++) {
            addRenderableWidget(new Value(8, 28 + i * 19, i));
        }
        button("Сброс", 8, 163, 69, () -> {
            data[hand][part] = new float[7];
            rebuildWidgets();
        });
        button("В другую", 79, 163, 69, () -> {
            data[1 - hand][part] = data[hand][part].clone();
            rebuildWidgets();
        });
        button("Готово", 8, 183, 140, this::onClose);
    }

    // no blur and no dimming: the hands behind are the preview
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY,
            float delta) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        store();
        minecraft.setScreen(parent);
    }
}
