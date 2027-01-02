package com.example.client;

import static com.example.client.ExampleModClient.*;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.util.List;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

final class LimxFeatures {
    // 0 grief join, 1 auto command, 2 auto sell, 3 report, 4-6 key commands
    static final String[] cmds = {"", "", "", "report %s", "", "", ""};
    static KeyMapping swapKey;
    static KeyMapping reportKey;
    static KeyMapping pearlKey;
    static KeyMapping rocketKey;
    static KeyMapping zoomKey;
    static KeyMapping swordKey;
    static KeyMapping joinKey;
    static KeyMapping inspectKey;
    private static final int[] DELAYS = {60, 100, 200, 400};
    private static final String[] SWORDS = {"black", "red", "white", "blue"};
    // per-module toggle keys, 0 = not bound
    static final int[] binds = new int[39];
    private static final boolean[] held = new boolean[39];
    private static int savedFov = -1;
    static final KeyMapping[] commandKeys = new KeyMapping[3];
    private static final List<String> RISKY = List.of("spawn", "home", "hub",
        "lobby", "tpa", "tpaccept", "tpahere", "kit", "kill", "suicide",
        "drop", "sell", "an");
    private static final int[] MINUTES = {1, 5, 10, 30};

    private static int fightTicks = 0;
    private static int joinTimer = 0;
    private static boolean joined = false;
    private static int autoTicks = 0;
    private static int sellTicks = 0;
    private static String killer = null;
    private static String attacker = null;
    private static int attackerTicks = 0;
    private static boolean dead = false;

    private static final int[][] offset = new int[8][2];
    private static int dragging = -1;
    private static double lastX, lastY;
    private static final int[][] rects = new int[8][4];

    static void fight() {
        fightTicks = 600;
    }

    static void init(KeyMapping.Category category) {
        loadFiles();
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) ->
                event.button() != 0 || !startDrag(event.x(), event.y()));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
                stopDrag();
                return true;
            });
        });
        reportKey = bind("LimX: Quick Report", GLFW.GLFW_KEY_H, category);
        int none = InputConstants.UNKNOWN.getValue();
        pearlKey = bind("LimX: Click Pearl", none, category);
        rocketKey = bind("LimX: Click Firework", none, category);
        zoomKey = bind("LimX: Zoom (держать)", none, category);
        swordKey = bind("LimX: следующий меч", none, category);
        joinKey = bind("LimX: зайти на гриф", none, category);
        inspectKey = bind("LimX: осмотр предмета", GLFW.GLFW_KEY_I, category);
        var container = FabricLoader.getInstance().getModContainer("limx")
            .orElseThrow();
        for (String color : SWORDS) {
            ResourceManagerHelper.registerBuiltinResourcePack(
                Identifier.fromNamespaceAndPath("limx", "sword_" + color),
                container, ResourcePackActivationType.NORMAL);
        }
        for (int i = 0; i < commandKeys.length; i++) {
            commandKeys[i] = bind("LimX: команда " + (i + 1), none, category);
        }
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
            .END_CLIENT_TICK.register(mc -> {
                while (pearlKey.consumeClick()) {
                    if (on(29)) useFromHotbar(mc, Items.ENDER_PEARL);
                }
                while (rocketKey.consumeClick()) {
                    if (on(30)) useFromHotbar(mc, Items.FIREWORK_ROCKET);
                }
                for (int i = 0; i < commandKeys.length; i++) {
                    while (commandKeys[i].consumeClick()) send(mc, cmds[4 + i]);
                }
                while (reportKey.consumeClick()) {
                    if (on(26) && killer != null) {
                        send(mc, cmds[3].replace("%s", killer));
                        killer = null;
                    }
                }
            });

        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            String name = command.split(" ")[0].toLowerCase();
            if (on(24) && fightTicks > 0 && RISKY.contains(name)) {
                say("PvP Safe: /" + name + " заблокирована, идёт бой");
                return false;
            }
            return true;
        });

        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!on(16) || mc.player == null) return message;
            String own = mc.getUser().getName();
            String text = message.getString();
            return text.contains(own)
                ? Component.literal(text.replace(own, "Player")) : message;
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            var server = client.getCurrentServer();
            if (!joined && on(25)) {
                joinTimer = DELAYS[set[26]];
            }
            joined = true;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            joined = false;
            joinTimer = 0;
            fightTicks = 0;
            killer = null;
        });
    }

    private static KeyMapping bind(String name, int key,
            KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
            name, InputConstants.Type.KEYSYM, key, category));
    }

    // one press, one use: switch to the item, use it, switch back
    private static void useFromHotbar(Minecraft mc, Item item) {
        if (mc.player == null || mc.gameMode == null) return;
        if (mc.player.getOffhandItem().is(item)) {
            mc.gameMode.useItem(mc.player, InteractionHand.OFF_HAND);
            return;
        }
        var inventory = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (!inventory.getItem(i).is(item)) continue;
            int previous = inventory.getSelectedSlot();
            inventory.setSelectedSlot(i);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            inventory.setSelectedSlot(previous);
            return;
        }
        say("В хотбаре нет нужного предмета");
    }

    static void tick(Minecraft mc) {
        if (mc.player == null) return;
        if (fightTicks > 0) fightTicks--;
        while (inspectKey.consumeClick()) LimxHands.inspect();
        while (swordKey.consumeClick()) {
            set[14] = (set[14] + 1) % SET_OPT[14].length;
            save();
            applySword(mc);
        }
        for (int i = 0; i < binds.length; i++) {
            boolean down = binds[i] > 0
                && InputConstants.isKeyDown(mc.getWindow(), binds[i]);
            if (down && !held[i] && mc.screen == null) {
                toggle(i);
                save();
                say("LimX: " + LimxMenu.NAMES[i] + (on(i) ? " вкл" : " выкл"));
            }
            held[i] = down;
        }
        // hold to zoom, the old FOV comes back on release
        boolean zoom = zoomKey.isDown() && mc.screen == null;
        if (zoom && savedFov < 0) {
            savedFov = mc.options.fov().get();
            mc.options.fov().set(30);
        } else if (!zoom && savedFov >= 0) {
            mc.options.fov().set(savedFov);
            savedFov = -1;
        }
        if (attackerTicks > 0) attackerTicks--;

        var source = mc.player.getLastDamageSource();
        if (source != null && source.getEntity() instanceof Player other
                && other != mc.player) {
            attacker = other.getGameProfile().name();
            attackerTicks = 200;
            if (mc.player.hurtTime > 0) fight();
        }
        boolean isDead = mc.player.isDeadOrDying();
        if (isDead && !dead) {
            fightTicks = 0;
            if (on(26) && attackerTicks > 0) {
                killer = attacker;
                say("Тебя убил " + (on(16) ? "игрок" : killer)
                    + ". Жалоба: кнопка H");
            }
        }
        dead = isDead;

        if (joinTimer > 0 && --joinTimer == 0) join(mc);
        while (joinKey.consumeClick()) join(mc);

        if (on(27)) {
            if (++autoTicks >= MINUTES[set[11]] * 1200) {
                autoTicks = 0;
                send(mc, cmds[1]);
            }
        } else {
            autoTicks = 0;
        }
        if (on(28)) {
            if (++sellTicks >= MINUTES[set[12]] * 1200) {
                sellTicks = 0;
                send(mc, cmds[2]);
            }
        } else {
            sellTicks = 0;
        }
    }

    // sends the saved command once and says what happened
    private static void join(Minecraft mc) {
        if (cmds[0].trim().isEmpty()) {
            say("Авто-гриф: впиши команду в меню, вкладка «Команды»");
            return;
        }
        say("Авто-гриф: отправляю " + cmds[0].trim());
        send(mc, cmds[0]);
    }

    private static void send(Minecraft mc, String command) {
        String text = command.trim();
        if (text.startsWith("/")) text = text.substring(1);
        if (text.isEmpty() || mc.getConnection() == null) return;
        mc.getConnection().sendCommand(text);
    }

    private static void say(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.displayClientMessage(Component.literal(text), false);
        }
    }

    // swaps the built-in texture pack; the game reloads resources
    static void applySword(Minecraft mc) {
        var repository = mc.getResourcePackRepository();
        for (String id : List.copyOf(repository.getSelectedIds())) {
            if (id.contains("sword_") && id.contains("limx")) {
                repository.removePack(id);
            }
        }
        if (set[14] > 0) {
            String wanted = "sword_" + SWORDS[set[14] - 1];
            for (String id : repository.getAvailableIds()) {
                if (id.contains(wanted)) repository.addPack(id);
            }
        }
        mc.options.updateResourcePacks(repository);
    }

    static void saveBinds() {
        try {
            StringBuilder sb = new StringBuilder();
            for (int code : binds) sb.append(code).append(',');
            Files.writeString(file("limx_binds.txt"), sb.toString());
        } catch (Exception e) {
            System.out.println("LimX: бинды не сохранены " + e);
        }
    }

    // HUD dragging while the chat is open
    static void dragHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (dragging < 0) return;
        if (!(mc.screen instanceof ChatScreen)) {
            stopDrag();
            return;
        }
        double mx = mc.mouseHandler.xpos() * g.guiWidth()
            / mc.getWindow().getScreenWidth();
        double my = mc.mouseHandler.ypos() * g.guiHeight()
            / mc.getWindow().getScreenHeight();
        int dx = (int) (mx - lastX), dy = (int) (my - lastY);
        offset[dragging][0] += dx;
        offset[dragging][1] += dy;
        lastX += dx;
        lastY += dy;
    }

    private static boolean startDrag(double mx, double my) {
        for (int i = 0; i < rects.length; i++) {
            int[] r = rects[i];
            if (mx >= r[0] && mx < r[0] + r[2]
                    && my >= r[1] && my < r[1] + r[3]) {
                dragging = i;
                lastX = mx;
                lastY = my;
                return true;
            }
        }
        return false;
    }

    private static void stopDrag() {
        if (dragging >= 0) saveHud();
        dragging = -1;
    }

    private static final float[] HUD_SCALE = {0.75f, 1f, 1.25f};

    static void begin(GuiGraphics g, int id, int x, int y, int w, int h) {
        float k = HUD_SCALE[set[32]];
        // scale from the nearest screen edge so nothing slides off
        float ax = x + w / 2f > g.guiWidth() * 0.6f ? x + w : x;
        float ay = y + h / 2f > g.guiHeight() * 0.6f ? y + h : y;
        rects[id] = new int[] {Math.round(ax + (x - ax) * k) + offset[id][0],
            Math.round(ay + (y - ay) * k) + offset[id][1],
            Math.round(w * k), Math.round(h * k)};
        g.pose().pushMatrix();
        g.pose().translate(offset[id][0] + ax, offset[id][1] + ay);
        g.pose().scale(k, k);
        g.pose().translate(-ax, -ay);
        if (Minecraft.getInstance().screen instanceof ChatScreen) {
            g.fill(x, y, x + w, y + h, 0x30FFFFFF);
        }
    }

    static int[] hudOffsets() {
        int[] flat = new int[offset.length * 2];
        for (int i = 0; i < flat.length; i++) flat[i] = offset[i / 2][i % 2];
        return flat;
    }

    static void setHudOffsets(String line) {
        String[] d = line.split(",");
        for (int i = 0; i < offset.length * 2 && i < d.length; i++) {
            offset[i / 2][i % 2] = Integer.parseInt(d[i].trim());
        }
        saveHud();
    }

    static void end(GuiGraphics g) {
        g.pose().popMatrix();
    }

    static void saveCmds() {
        try {
            Files.write(file("limx_cmd.txt"), List.of(cmds));
        } catch (Exception e) {
            System.out.println("LimX: команды не сохранены " + e);
        }
    }

    private static void saveHud() {
        try {
            StringBuilder sb = new StringBuilder();
            for (int[] o : offset) sb.append(o[0]).append(',').append(o[1]).append(',');
            Files.writeString(file("limx_hud.txt"), sb.toString());
        } catch (Exception e) {
            System.out.println("LimX: HUD не сохранён " + e);
        }
    }

    private static void loadFiles() {
        try {
            String[] d = Files.readString(file("limx_binds.txt")).split(",");
            for (int i = 0; i < Math.min(binds.length, d.length); i++) {
                binds[i] = Integer.parseInt(d[i].trim());
            }
        } catch (Exception e) {
            System.out.println("LimX: биндов пока нет");
        }
        try {
            var lines = Files.readAllLines(file("limx_cmd.txt"));
            for (int i = 0; i < Math.min(cmds.length, lines.size()); i++) {
                cmds[i] = lines.get(i);
            }
        } catch (Exception e) {
            System.out.println("LimX: команды по умолчанию");
        }
        try {
            String[] d = Files.readString(file("limx_hud.txt")).split(",");
            for (int i = 0; i < offset.length * 2 && i < d.length; i++) {
                offset[i / 2][i % 2] = Integer.parseInt(d[i].trim());
            }
        } catch (Exception e) {
            System.out.println("LimX: HUD по умолчанию");
        }
    }
}
