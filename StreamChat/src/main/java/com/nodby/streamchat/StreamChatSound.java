package com.nodby.streamchat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * Memutar efek suara (SFX) ringan untuk chat masuk dan gift di Minecraft 1.21.11
 * dengan anti-spam cooldown 180ms agar telinga streamer tetap nyaman saat chat ramai.
 */
public class StreamChatSound {
    private static long lastChatSfxMs = 0L;
    private static final long COOLDOWN_MS = 180L;

    public static void playChatSfx() {
        StreamChatConfig cfg = StreamChatMod.CONFIG;
        if (!cfg.sfxEnabled || cfg.sfxVolume <= 0) return;

        long now = System.currentTimeMillis();
        if (now - lastChatSfxMs < COOLDOWN_MS) return;
        lastChatSfxMs = now;

        playPresetPreview(cfg.sfxPreset, cfg.sfxVolume);
    }

    public static void playPresetPreview(String preset, int volumePercent) {
        if (volumePercent <= 0) return;
        MinecraftClient client = MinecraftClient.getInstance();
        float vol = Math.max(0.05f, Math.min(1.0f, volumePercent / 100.0f)) * 0.55f;

        client.execute(() -> {
            if (client.getSoundManager() == null) return;
            SoundEvent event;
            float pitch;

            switch (preset) {
                case "xp" -> {
                    event = SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
                    pitch = 1.05f + (float) (Math.random() * 0.15f);
                }
                case "pling" -> {
                    event = SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
                    pitch = 1.45f;
                }
                case "bubble" -> {
                    event = SoundEvents.BLOCK_BUBBLE_COLUMN_BUBBLE_POP;
                    pitch = 1.25f;
                }
                default -> {
                    // "pop" - Pop Halus
                    event = SoundEvents.ENTITY_ITEM_PICKUP;
                    pitch = 1.65f;
                }
            }
            client.getSoundManager().play(PositionedSoundInstance.master(event, pitch, vol));
        });
    }

    public static void playGiftSfx() {
        StreamChatConfig cfg = StreamChatMod.CONFIG;
        if (!cfg.giftSfxEnabled || cfg.sfxVolume <= 0) return;

        MinecraftClient client = MinecraftClient.getInstance();
        float vol = Math.max(0.05f, Math.min(1.0f, cfg.sfxVolume / 100.0f)) * 0.65f;

        client.execute(() -> {
            if (client.getSoundManager() == null) return;
            client.getSoundManager().play(
                PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.55f, vol)
            );
        });
    }
}