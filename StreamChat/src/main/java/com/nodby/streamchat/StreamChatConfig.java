package com.nodby.streamchat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class StreamChatConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("streamchat.json");

    public String tiktokUsername = "";
    public String youtubeUsername = "";

    // SFX Settings
    public boolean sfxEnabled = true;
    public String sfxPreset = "pop"; // "pop", "xp", "pling", "bubble"
    public int sfxVolume = 65;       // 0 - 100%
    public boolean giftSfxEnabled = true;

    // Appearance & HUD Layout
    public boolean modernFont = true;
    public int displayMode = 0;      // 0 = HUD Melayang, 1 = Chat Bawaan, 2 = Keduanya
    public int posXPercent = 3;
    public int posYPercent = 6;
    public int boxWidth = 245;
    public int maxMessages = 5;
    public int bgOpacity = 52;       // 0 - 85%
    public int autoHideSeconds = 15; // 0 = selalu tampil

    public boolean showBadge = true;
    public boolean showViewers = true;
    public boolean showGifts = true;
    public boolean showStickers = true;

    public static StreamChatConfig load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                StreamChatConfig loaded = GSON.fromJson(Files.readString(CONFIG_PATH), StreamChatConfig.class);
                if (loaded != null) return loaded;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        StreamChatConfig def = new StreamChatConfig();
        def.save();
        return def;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}