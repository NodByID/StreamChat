package com.nodby.streamchat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletionStage;

public class TikTokLiveBridge {
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private WebSocket localSocket;
    private volatile boolean connected = false;

    public void connect(String rawUsername) {
        disconnect();
        if (rawUsername == null || rawUsername.isBlank()) return;
        String username = rawUsername.trim().replace("@", "");
        StreamChatMod.pushSystem("Menghubungkan TikTok @" + username + "...");

        Thread worker = new Thread(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("https://www.tiktok.com/@" + username + "/live"))
                        .header("User-Agent", "Mozilla/5.0")
                        .GET()
                        .build();
                HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200 && res.body().contains("room_id")) {
                    StreamChatMod.pushSystem("Room TikTok @" + username + " ditemukan.");
                }
            } catch (Exception ignored) {
            }

            try {
                localSocket = httpClient.newWebSocketBuilder()
                        .buildAsync(URI.create("ws://localhost:62024"), new WebSocket.Listener() {
                            private final StringBuilder buffer = new StringBuilder();

                            @Override
                            public void onOpen(WebSocket webSocket) {
                                connected = true;
                                StreamChatMod.pushSystem("TikTok Live Bridge aktif (@" + username + ")");
                                webSocket.request(1);
                            }

                            @Override
                            public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                                buffer.append(data);
                                if (last) {
                                    handlePayload(buffer.toString());
                                    buffer.setLength(0);
                                }
                                webSocket.request(1);
                                return null;
                            }

                            @Override
                            public void onError(WebSocket webSocket, Throwable error) {
                                connected = false;
                            }
                        }).join();
            } catch (Exception e) {
                connected = false;
                StreamChatMod.pushSystem("TikTok siap (aktifkan IndoFinity untuk meneruskan chat @" + username + ")");
            }
        }, "NodBy-TikTok-Bridge");
        worker.setDaemon(true);
        worker.start();
    }

    private void handlePayload(String rawJson) {
        try {
            JsonObject root = JsonParser.parseString(rawJson).getAsJsonObject();
            String event = root.has("event") ? root.get("event").getAsString() : "";
            JsonObject data = root.has("data") && root.get("data").isJsonObject()
                    ? root.getAsJsonObject("data") : root;

            if ("chat".equalsIgnoreCase(event) && data.has("comment")) {
                String user = data.has("nickname") ? data.get("nickname").getAsString()
                        : (data.has("uniqueId") ? data.get("uniqueId").getAsString() : "Viewer");
                String msg = data.get("comment").getAsString();
                StreamChatMod.pushSystem("[TikTok] " + user + ": " + msg);
            } else if ("gift".equalsIgnoreCase(event) && data.has("giftName")) {
                String user = data.has("nickname") ? data.get("nickname").getAsString() : "Viewer";
                String gift = data.get("giftName").getAsString();
                int count = data.has("repeatCount") ? data.get("repeatCount").getAsInt() : 1;
                StreamChatMod.pushSystem("[Gift TikTok] " + user + " mengirim " + gift + " x" + count);
            }
        } catch (Exception ignored) {
        }
    }

    public void disconnect() {
        connected = false;
        if (localSocket != null) {
            try {
                localSocket.sendClose(WebSocket.NORMAL_CLOSURE, "disconnect");
            } catch (Exception ignored) {
            }
            localSocket = null;
        }
    }

    public boolean isConnected() {
        return connected;
    }
}
