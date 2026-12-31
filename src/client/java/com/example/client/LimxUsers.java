package com.example.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

/** Players marked with the orange L: yourself plus the public list users.txt. */
public final class LimxUsers {
    private static final String LIST = "https://raw.githubusercontent.com/"
        + "ulugbyk2015-glitch/LimX_Visuals-/1.21.11/users.txt";
    private static volatile Set<String> names = Set.of();

    // only downloads the list, nothing about the player is sent
    static void load() {
        HttpClient.newHttpClient().sendAsync(
                HttpRequest.newBuilder(URI.create(LIST)).build(),
                HttpResponse.BodyHandlers.ofString())
            .thenAccept(response -> {
                if (response.statusCode() != 200) return;
                names = response.body().lines()
                    .map(line -> line.trim().toLowerCase())
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .collect(Collectors.toSet());
            })
            .exceptionally(error -> {
                System.out.println("LimX: список игроков не загружен " + error);
                return null;
            });
    }

    public static boolean marked(String name) {
        return name.equalsIgnoreCase(Minecraft.getInstance().getUser().getName())
            || names.contains(name.toLowerCase());
    }

    public static Component withMark(Component original) {
        return Component.empty()
            .append(Component.literal("L ").withStyle(style -> style
                .withColor(TextColor.fromRgb(0xFF7A00)).withBold(true)))
            .append(original);
    }
}
