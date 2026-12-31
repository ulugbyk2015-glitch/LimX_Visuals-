package com.example.client;

import static com.example.client.ExampleModClient.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Radial menu: one click moves one chosen item to the off hand. */
class SwapMenu extends Screen {
    private static final Item[] WANTED = {Items.TOTEM_OF_UNDYING,
        Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.SHIELD,
        Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.FIREWORK_ROCKET,
        Items.EXPERIENCE_BOTTLE};

    SwapMenu() {
        super(Component.literal("Swap"));
    }

    private List<Integer> slots() {
        List<Integer> found = new ArrayList<>();
        for (Item item : WANTED) {
            for (int i = 0; i < 36; i++) {
                if (minecraft.player.getInventory().getItem(i).is(item)) {
                    found.add(i);
                    break;
                }
            }
        }
        return found;
    }

    private int[] pos(int i, int count) {
        double a = -Math.PI / 2 + i * Math.PI * 2 / count;
        return new int[] {width / 2 + (int) (Math.cos(a) * 56) - 14,
            height / 2 + (int) (Math.sin(a) * 56) - 14};
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        List<Integer> list = slots();
        g.drawCenteredString(font, list.isEmpty() ? "Нечего менять" : "Swap",
            width / 2, height / 2 - 4, accent);
        for (int i = 0; i < list.size(); i++) {
            int[] p = pos(i, list.size());
            boolean hover = mx >= p[0] && mx < p[0] + 28
                && my >= p[1] && my < p[1] + 28;
            round(g, p[0], p[1], 28, 28, 14, hover ? accent : 0xE0121016);
            ItemStack item = minecraft.player.getInventory().getItem(list.get(i));
            g.renderItem(item, p[0] + 6, p[1] + 6);
            g.renderItemDecorations(font, item, p[0] + 6, p[1] + 6);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        List<Integer> list = slots();
        for (int i = 0; i < list.size(); i++) {
            int[] p = pos(i, list.size());
            if (event.x() >= p[0] && event.x() < p[0] + 28
                    && event.y() >= p[1] && event.y() < p[1] + 28) {
                int index = list.get(i);
                minecraft.gameMode.handleInventoryMouseClick(
                    minecraft.player.inventoryMenu.containerId,
                    index < 9 ? 36 + index : index, 40, ClickType.SWAP,
                    minecraft.player);
            }
        }
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
