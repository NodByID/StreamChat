package com.nodby.streamchat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class StreamChatHud {

    public record ChatEntry(
        String platform,
        Formatting badgeColor,
        String roleTag,
        String author,
        String message,
        String iconUrl,
        boolean isGift,
        int comboCount,
        long timestampMs
    ) {}

    private static final Identifier SMOOTH_FONT = Identifier.of("streamchat", "smooth");
    private static final CopyOnWriteArrayList<ChatEntry> MESSAGES = new CopyOnWriteArrayList<>();

    public static volatile int tiktokViewers = 0;
    public static volatile int youtubeViewers = 0;

    public static void addEntry(ChatEntry entry) {
        MESSAGES.add(entry);
        while (MESSAGES.size() > 30) {
            MESSAGES.remove(0);
        }
        if (entry.isGift()) {
            StreamChatSound.playGiftSfx();
        } else {
            StreamChatSound.playChatSfx();
        }
    }

    public static void render(DrawContext context, boolean previewMode) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null && !previewMode) return;

        StreamChatConfig cfg = StreamChatMod.CONFIG;
        if (!previewMode && cfg.displayMode == 1) return;
        if (!previewMode && client.currentScreen instanceof StreamChatSettingsScreen) return;

        long now = System.currentTimeMillis();
        long hideMs = cfg.autoHideSeconds * 1000L;

        List<ChatEntry> visible = new ArrayList<>();
        for (ChatEntry e : MESSAGES) {
            if (!cfg.showGifts && e.isGift()) continue;
            if (previewMode || hideMs == 0 || (now - e.timestampMs) <= hideMs) {
                visible.add(e);
            }
        }

        int totalViewers = tiktokViewers + youtubeViewers;
        if (previewMode && totalViewers == 0) totalViewers = 284;

        boolean showHeader = cfg.showViewers && (previewMode || totalViewers > 0);
        if (visible.isEmpty() && !showHeader) return;

        int start = Math.max(0, visible.size() - cfg.maxMessages);
        List<ChatEntry> slice = visible.subList(start, visible.size());

        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();
        int boxW = MathHelper.clamp(cfg.boxWidth, 140, Math.max(150, screenW - 12));
        int pad = 7;
        int lineH = 14;

        int headerH = showHeader ? 16 : 0;
        int bodyH = slice.size() * (lineH + 4);
        int boxH = Math.max(24, headerH + bodyH + pad * 2);

        int x = Math.round((cfg.posXPercent / 100.0f) * Math.max(0, screenW - boxW));
        int y = Math.round((cfg.posYPercent / 100.0f) * Math.max(0, screenH - boxH));

        int alpha = Math.round((cfg.bgOpacity / 100.0f) * 255.0f);
        if (alpha > 0 || previewMode) {
            context.fill(x, y, x + boxW, y + boxH, (alpha << 24) | 0x0E1118);
        }

        Style fontStyle = cfg.modernFont ? Style.EMPTY.withFont(SMOOTH_FONT) : Style.EMPTY;
        int drawY = y + pad;

        if (showHeader) {
            MutableText vText = Text.literal("● ").formatted(Formatting.RED)
                .append(Text.literal(totalViewers + " penonton").setStyle(fontStyle.withBold(true).withColor(Formatting.WHITE)));
            context.drawTextWithShadow(client.textRenderer, vText, x + pad, drawY, 0xFFFFFFFF);
            drawY += 15;
        }

        for (ChatEntry entry : slice) {
            int textX = x + pad;
            Identifier tex = (entry.iconUrl() != null && (entry.isGift() || cfg.showStickers))
                ? StreamTextureCache.getOrFetch(entry.iconUrl())
                : null;

            if (tex != null) {
                context.drawTexture(RenderLayer::getGuiTextured, tex, textX, drawY - 2, 0, 0, 14, 14, 14, 14);
                textX += 18;
            }

            MutableText line = Text.empty();
            if (cfg.showBadge) {
                line.append(Text.literal("[" + entry.platform() + "] ").setStyle(fontStyle.withBold(true).withColor(entry.badgeColor())));
            }
            line.append(Text.literal(entry.author() + ": ").setStyle(fontStyle.withColor(Formatting.GRAY)));
            line.append(Text.literal(entry.message()).setStyle(fontStyle.withColor(entry.isGift() ? Formatting.GOLD : Formatting.WHITE)));

            context.drawTextWithShadow(client.textRenderer, line, textX, drawY, 0xFFFFFFFF);
            drawY += lineH + 4;
        }
    }
}