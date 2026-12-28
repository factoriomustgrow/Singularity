package org.example;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SingularityAI {

    private static final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final Map<String, BotConfig> textBots = new HashMap<>();
    private static final Map<String, String> audioBots = new HashMap<>();

    public static String createTextBot(String endpoint, String systemPrompt) {
        if (endpoint == null || endpoint.isBlank()) return null;
        String id = "textbot_" + UUID.randomUUID().toString().substring(0, 6);
        textBots.put(id, new BotConfig(endpoint, systemPrompt));
        return id;
    }

    public static String createAudioBot(String profile) {
        String id = "audiobot_" + UUID.randomUUID().toString().substring(0, 6);
        audioBots.put(id, profile);
        return id;
    }

    public static String askBot(String botId, String userMessage) {
        BotConfig cfg = textBots.get(botId);
        if (cfg == null) return null;

        try {
            SingularitySystem.memory.put("Norespond", false);
            SingularitySystem.memory.put("НеОтвечает", false);

            String jsonBody = """
                {
                  "model": "local-model",
                  "temperature": 0.8,
                  "max_tokens": 200,
                  "messages": [
                    {"role": "system", "content": "%s"},
                    {"role": "user", "content": "%s"}
                  ]
                }
                """.formatted(escapeJson(cfg.systemPrompt), escapeJson(userMessage));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(cfg.endpoint))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(25))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                markNoRespond();
                return null;
            }
            return extractContentFromJson(response.body());
        } catch (Exception e) {
            markNoRespond();
            return null;
        }
    }

    public static void speak(String botId, String text) {
        if (text == null || text.isBlank() || !audioBots.containsKey(botId)) return;
        String clean = text.replace("\"", "").replace("'", "").replace("\n", " ");
        try {
            String psCommand = "Add-Type -AssemblyName System.Speech; " +
                    "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                    "$s.Rate = 2; $s.Speak('" + clean + "')";
            new ProcessBuilder("powershell", "-NoProfile", "-Command", psCommand)
                    .start()
                    .waitFor();
        } catch (Exception ignored) {}
    }

    private static void markNoRespond() {
        SingularitySystem.memory.put("Norespond", true);
        SingularitySystem.memory.put("НеОтвечает", true);
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static String extractContentFromJson(String json) {
        int keyIdx = json.indexOf("\"content\"");
        if (keyIdx == -1) return null;
        int colonIdx = json.indexOf(":", keyIdx);
        int startQuote = json.indexOf("\"", colonIdx + 1);
        if (startQuote == -1) return null;

        StringBuilder sb = new StringBuilder();
        boolean escaped = false;
        for (int i = startQuote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                if (c == 'n') sb.append('\n');
                else if (c == 't') sb.append('\t');
                else sb.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    private record BotConfig(String endpoint, String systemPrompt) {}
}
