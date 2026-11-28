package com.nodby.streamchat;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class StreamChatSettingsScreen extends Screen {
    private static final String[] SFX_PRESETS = {"pop", "xp", "pling", "bubble"};
    private final Screen parent;

    public StreamChatSettingsScreen(Screen parent) {
        super(Text.literal("StreamChat Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        StreamChatConfig cfg = StreamChatMod.CONFIG;
        int w = Math.min(340, this.width - 20);
        int left = (this.width - w) / 2;
        int half = (w - 6) / 2;
        int y = 26;

        TextFieldWidget ttInput = new TextFieldWidget(this.textRenderer, left, y, w - 72, 18, Text.literal("TikTok"));
        ttInput.setText(cfg.tiktokUsername);
        this.addDrawableChild(ttInput);
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Connect"), b -> {
            cfg.tiktokUsername = ttInput.getText().trim();
            cfg.save();
            StreamChatMod.ttBridge.connect(cfg.tiktokUsername);
        }).dimensions(left + w - 68, y, 68, 18).build());
        y += 22;

        // SFX Chat Toggle & Preset Cycler
        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("SFX Chat: " + (cfg.sfxEnabled ? "ON" : "OFF")),
            b -> {
                cfg.sfxEnabled = !cfg.sfxEnabled;
                cfg.save();
                b.setMessage(Text.literal("SFX Chat: " + (cfg.sfxEnabled ? "ON" : "OFF")));
                if (cfg.sfxEnabled) StreamChatSound.playPresetPreview(cfg.sfxPreset, cfg.sfxVolume);
            }
        ).dimensions(left, y, half, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Preset: " + cfg.sfxPreset.toUpperCase()),
            b -> {
                int idx = 0;
                for (int i = 0; i < SFX_PRESETS.length; i++) {
                    if (SFX_PRESETS[i].equals(cfg.sfxPreset)) idx = (i + 1) % SFX_PRESETS.length;
                }
                cfg.sfxPreset = SFX_PRESETS[idx];
                cfg.save();
                b.setMessage(Text.literal("Preset: " + cfg.sfxPreset.toUpperCase()));
                StreamChatSound.playPresetPreview(cfg.sfxPreset, cfg.sfxVolume);
            }
        ).dimensions(left + half + 6, y, half, 18).build());
        y += 22;

        // SFX Volume Slider & Gift SFX Toggle
        this.addDrawableChild(new SliderWidget(left, y, half, 18, Text.literal("Volume: " + cfg.sfxVolume + "%"), cfg.sfxVolume / 100.0) {
            @Override protected void updateMessage() {
                setMessage(Text.literal("Volume: " + (int) Math.round(value * 100) + "%"));
            }
            @Override protected void applyValue() {
                cfg.sfxVolume = (int) Math.round(value * 100);
                cfg.save();
                StreamChatSound.playPresetPreview(cfg.sfxPreset, cfg.sfxVolume);
            }
        });

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("SFX Gift: " + (cfg.giftSfxEnabled ? "ON" : "OFF")),
            b -> {
                cfg.giftSfxEnabled = !cfg.giftSfxEnabled;
                cfg.save();
                b.setMessage(Text.literal("SFX Gift: " + (cfg.giftSfxEnabled ? "ON" : "OFF")));
                if (cfg.giftSfxEnabled) StreamChatSound.playGiftSfx();
            }
        ).dimensions(left + half + 6, y, half, 18).build());
        y += 26;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Simpan & Tutup"), b -> this.close())
            .dimensions(left, y, w, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        StreamChatHud.render(context, true);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}