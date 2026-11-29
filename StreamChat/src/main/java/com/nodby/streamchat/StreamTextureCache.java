package com.nodby.streamchat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class StreamTextureCache {
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.ALWAYS)
        .build();

    private static final Map<String, Identifier> CACHE = new ConcurrentHashMap<>();
    private static final Set<String> IN_FLIGHT = ConcurrentHashMap.newKeySet();

    public static Identifier getOrFetch(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) return null;
        if (CACHE.containsKey(imageUrl)) return CACHE.get(imageUrl);

        if (IN_FLIGHT.add(imageUrl)) {
            CompletableFuture.runAsync(() -> {
                try {
                    HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(imageUrl))
                        .header("User-Agent", "Mozilla/5.0")
                        .GET()
                        .build();

                    HttpResponse<InputStream> res = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
                    if (res.statusCode() == 200) {
                        NativeImage img = NativeImage.read(res.body());
                        MinecraftClient client = MinecraftClient.getInstance();
                        client.execute(() -> {
                            Identifier id = Identifier.of("streamchat", "dynamic/" + Integer.toHexString(imageUrl.hashCode()));
                            client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> id.toString(), img));
                            CACHE.put(imageUrl, id);
                        });
                    }
                } catch (Exception ignored) {
                } finally {
                    IN_FLIGHT.remove(imageUrl);
                }
            });
        }
        return null;
    }
}
