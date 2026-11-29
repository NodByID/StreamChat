package com.nodby.streamchat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class StreamChatMod implements ModInitializer, ClientModInitializer {
    public static final String MOD_ID = "streamchat";
    public static StreamChatConfig CONFIG;
    public static TikTokLiveBridge ttBridge;
    public static YouTubeLiveScraper ytScraper;
    public static int viewerCount = 0;

    public static class ChatMessage {
        public final String platform;
        public final Formatting badgeColor;
        public final String author;
        public final String text;
        public final String iconUrl;
        public final long timestamp;

        public ChatMessage(String platform, Formatting badgeColor, String author, String text, String iconUrl) {
            this.platform = platform;
            this.badgeColor = badgeColor;
            this.author = author;
            this.text = text;
            this.iconUrl = iconUrl;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public static final List<ChatMessage> MESSAGES = new CopyOnWriteArrayList<>();

    @Override
    public void onInitialize() {
    }

    @Override
    public void onInitializeClient() {
        CONFIG = StreamChatConfig.load();
        ttBridge = new TikTokLiveBridge();
        ytScraper = new YouTubeLiveScraper();

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            StreamChatHud.render(context, false);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("stream")
                    .executes(ctx -> {
                        MinecraftClient client = MinecraftClient.getInstance();
                        client.send(() -> client.setScreen(new StreamChatSettingsScreen(null)));
                        return 1;
                    }));
        });
    }

    public static void pushSystem(String text) {
        pushChat("SYS", Formatting.AQUA, "StreamChat", text, null);
    }

    public static void pushChat(String platform, Formatting badgeColor, String author, String text) {
        pushChat(platform, badgeColor, author, text, null);
    }

    public static void pushChat(String platform, Formatting badgeColor, String author, String text, String iconUrl) {
        MESSAGES.add(new ChatMessage(platform, badgeColor, author, text, iconUrl));
        while (MESSAGES.size() > 50) {
            MESSAGES.remove(0);
        }
    }
}
