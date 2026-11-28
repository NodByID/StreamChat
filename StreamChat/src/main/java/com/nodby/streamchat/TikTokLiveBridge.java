package com.nodby.streamchat;

import io.github.jwdeveloper.tiktok.TikTokLive;
import io.github.jwdeveloper.tiktok.live.LiveClient;
import net.minecraft.util.Formatting;

public class TikTokLiveBridge {

    private LiveClient client;
    private volatile boolean connected = false;

    public void connect(String username) {
        disconnect();
        StreamChatMod.pushSystem("Menghubungkan ke TikTok @" + username + "...");

        try {
            client = TikTokLive.newClient(username)
                .onConnected((liveClient, event) -> {
                    connected = true;
                    StreamChatMod.pushSystem("Berhasil terhubung ke TikTok Live @" + username + "!");
                })
                .onRoomUser((liveClient, event) -> {
                    StreamChatHud.tiktokViewers = event.getViewerCount();
                })
                .onComment((liveClient, event) -> {
                    String author = event.getUser().getProfileName();
                    String text = event.getText();
                    if (text != null && !text.isBlank()) {
                        StreamChatMod.pushChat("TT", Formatting.LIGHT_PURPLE, author, text);
                    }
                })
                .onGift((liveClient, event) -> {
                    if (!StreamChatMod.CONFIG.showGifts) return;
                    if (event.getStreakFinished()) {
                        String author = event.getUser().getProfileName();
                        String giftName = event.getGift().getName();
                        int combo = event.getCombo();
                        StreamChatMod.pushChat("GIFT", Formatting.GOLD, author,
                            "mengirim " + combo + "x " + giftName);
                    }
                })
                .onDisconnected((liveClient, event) -> {
                    connected = false;
                    StreamChatHud.tiktokViewers = 0;
                    StreamChatMod.pushSystem("TikTok Live terputus.");
                })
                .onError((liveClient, event) -> {
                    connected = false;
                    StreamChatHud.tiktokViewers = 0;
                    StreamChatMod.pushSystem("TikTok Error: " + event.getException().getMessage());
                })
                .buildAndConnectAsync();
        } catch (Exception e) {
            connected = false;
            StreamChatHud.tiktokViewers = 0;
            StreamChatMod.pushSystem("Gagal konek TikTok: " + e.getMessage());
        }
    }

    public void disconnect() {
        connected = false;
        StreamChatHud.tiktokViewers = 0;
        if (client != null) {
            try {
                client.disconnect();
            } catch (Exception ignored) {}
            client = null;
        }
    }

    public boolean isConnected() {
        return connected;
    }
}
