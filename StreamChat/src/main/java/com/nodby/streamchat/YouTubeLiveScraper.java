package com.nodby.streamchat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.Formatting;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class YouTubeLiveScraper {

    private final HttpClient http = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.ALWAYS)
        .build();

    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread worker;

    public void connect(String handle) {
        disconnect();
        running.set(true);
        StreamChatMod.pushSystem("Mencari stream YouTube @" + handle + "...");

        worker = new Thread(() -> {
            try {
                HttpRequest pageReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.youtube.com/@" + handle + "/live"))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                    .GET()
                    .build();

                String html = http.send(pageReq, HttpResponse.BodyHandlers.ofString()).body();
                String apiKey = extract(html, "\"INNERTUBE_API_KEY\"\\s*:\\s*\"([^\"]+)\"");
                String continuation = extract(html, "\"continuation\"\\s*:\\s*\"([^\"]+)\"");
                String videoId = extract(html, "\"videoId\"\\s*:\\s*\"([a-zA-Z0-9_-]{11})\"");

                if (apiKey == null || continuation == null) {
                    StreamChatMod.pushSystem("Stream YouTube @" + handle + " tidak ditemukan / belum live.");
                    running.set(false);
                    return;
                }

                StreamChatMod.pushSystem("Berhasil terhubung ke YouTube Live @" + handle + "!");
                int tickCount = 0;

                while (running.get() && continuation != null) {
                    // Ambil jumlah penonton YouTube setiap ~6 detik
                    if (videoId != null && tickCount % 4 == 0) {
                        fetchYouTubeViewers(apiKey, videoId);
                    }
                    tickCount++;

                    String payload = "{\"context\":{\"client\":{\"clientName\":\"WEB\",\"clientVersion\":\"2.20250101.00.00\"}},\"continuation\":\"" + continuation + "\"}";
                    HttpRequest chatReq = HttpRequest.newBuilder()
                        .uri(URI.create("https://www.youtube.com/youtubei/v1/live_chat/get_live_chat?key=" + apiKey))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();

                    String jsonStr = http.send(chatReq, HttpResponse.BodyHandlers.ofString()).body();
                    JsonObject root = JsonParser.parseString(jsonStr).getAsJsonObject();

                    if (!root.has("continuationContents")) break;
                    JsonObject contContents = root.getAsJsonObject("continuationContents");
                    if (!contContents.has("liveChatContinuation")) break;

                    JsonObject liveCont = contContents.getAsJsonObject("liveChatContinuation");

                    if (liveCont.has("actions")) {
                        for (JsonElement actEl : liveCont.getAsJsonArray("actions")) {
                            JsonObject act = actEl.getAsJsonObject();
                            if (!act.has("addChatItemAction")) continue;

                            JsonObject item = act.getAsJsonObject("addChatItemAction").getAsJsonObject("item");

                            // 1. Pesan Chat Biasa & Membership
                            if (item.has("liveChatTextMessageRenderer")) {
                                JsonObject msgObj = item.getAsJsonObject("liveChatTextMessageRenderer");
                                String author = extractText(msgObj.getAsJsonObject("authorName"));
                                String message = extractRunsText(msgObj.getAsJsonObject("message"));
                                if (!author.isEmpty() && !message.isEmpty()) {
                                    StreamChatMod.pushChat("YT", Formatting.RED, author, message);
                                }
                            }
                            // 2. Pesan Super Chat
                            else if (item.has("liveChatPaidMessageRenderer")) {
                                JsonObject paidObj = item.getAsJsonObject("liveChatPaidMessageRenderer");
                                String author = extractText(paidObj.getAsJsonObject("authorName"));
                                String amount = extractText(paidObj.getAsJsonObject("purchaseAmountText"));
                                String message = paidObj.has("message")
                                    ? extractRunsText(paidObj.getAsJsonObject("message"))
                                    : "";
                                String fullText = amount + (message.isEmpty() ? "" : " - " + message);
                                if (!author.isEmpty()) {
                                    StreamChatMod.pushChat("YT$", Formatting.GOLD, author, fullText);
                                }
                            }
                        }
                    }

                    continuation = nextContinuation(liveCont);
                    Thread.sleep(1500);
                }
            } catch (InterruptedException ignored) {
                // Normal saat disconnect() dipanggil
            } catch (Exception e) {
                if (running.get()) {
                    StreamChatMod.pushSystem("Koneksi YouTube terputus: " + e.getMessage());
                }
            } finally {
                running.set(false);
                StreamChatHud.youtubeViewers = 0;
            }
        }, "StreamChat-YT");

        worker.setDaemon(true);
        worker.start();
    }

    public void disconnect() {
        running.set(false);
        StreamChatHud.youtubeViewers = 0;
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
    }

    public boolean isConnected() {
        return running.get();
    }

    private void fetchYouTubeViewers(String apiKey, String videoId) {
        try {
            String body = "{\"context\":{\"client\":{\"clientName\":\"WEB\",\"clientVersion\":\"2.20250101.00.00\"}},\"videoId\":\"" + videoId + "\"}";
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://www.youtube.com/youtubei/v1/updated_metadata?key=" + apiKey))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

            String res = http.send(req, HttpResponse.BodyHandlers.ofString()).body();
            JsonObject root = JsonParser.parseString(res).getAsJsonObject();
            if (!root.has("actions")) return;

            for (JsonElement el : root.getAsJsonArray("actions")) {
                JsonObject act = el.getAsJsonObject();
                if (!act.has("updateViewershipAction")) continue;

                JsonObject vc = act.getAsJsonObject("updateViewershipAction")
                    .getAsJsonObject("viewCount")
                    .getAsJsonObject("videoViewCountRenderer")
                    .getAsJsonObject("viewCount");

                String raw = extractText(vc);
                String digits = raw.replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    StreamChatHud.youtubeViewers = Integer.parseInt(digits);
                }
            }
        } catch (Exception ignored) {}
    }

    private String extractText(JsonObject obj) {
        if (obj == null) return "";
        if (obj.has("simpleText")) {
            return obj.get("simpleText").getAsString();
        }
        if (obj.has("runs")) {
            return extractRunsText(obj);
        }
        return "";
    }

    private String extractRunsText(JsonObject obj) {
        if (obj == null || !obj.has("runs")) return "";
        StringBuilder sb = new StringBuilder();
        for (JsonElement run : obj.getAsJsonArray("runs")) {
            JsonObject r = run.getAsJsonObject();
            if (r.has("text")) {
                sb.append(r.get("text").getAsString());
            } else if (r.has("emoji")) {
                JsonObject emoji = r.getAsJsonObject("emoji");
                if (emoji.has("shortcuts")) {
                    sb.append(emoji.getAsJsonArray("shortcuts").get(0).getAsString());
                }
            }
        }
        return sb.toString().trim();
    }

    private String extract(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1) : null;
    }

    private String nextContinuation(JsonObject liveCont) {
        if (!liveCont.has("continuations")) return null;
        JsonObject first = liveCont.getAsJsonArray("continuations").get(0).getAsJsonObject();
        if (first.has("invalidationContinuationData")) {
            return first.getAsJsonObject("invalidationContinuationData").get("continuation").getAsString();
        }
        if (first.has("timedContinuationData")) {
            return first.getAsJsonObject("timedContinuationData").get("continuation").getAsString();
        }
        return null;
    }
}
