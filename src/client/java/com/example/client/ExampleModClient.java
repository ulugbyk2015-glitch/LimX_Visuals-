package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

public class ExampleModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("limx", "hud"),
            (graphics, tickCounter) -> render(graphics));
    }

    private void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        String title = "LimX Visuals | " + mc.getFps() + " FPS";
        String pos = "XYZ: " + mc.player.getBlockX() + " "
            + mc.player.getBlockY() + " " + mc.player.getBlockZ();
        int w = Math.max(mc.font.width(title), mc.font.width(pos)) + 12;

        g.fill(5, 5, 5 + w, 32, 0x90000000);
        g.fill(5, 5, 7, 32, 0xFF9B5CFF);
        g.drawString(mc.font, title, 11, 9, 0xFFFFFFFF, true);
        g.drawString(mc.font, pos, 11, 21, 0xFFBBBBBB, true);
    }
}
