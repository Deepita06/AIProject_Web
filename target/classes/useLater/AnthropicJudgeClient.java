package utils.llm;

import okhttp3.*;
import java.time.Duration;

/**
 * Anthropic Messages API (Claude)
 * Env:
 *  - ANTHROPIC_API_KEY
 *  - LLM_MODEL (e.g., "claude-3-5-haiku-latest")
 */
public class AnthropicJudgeClient {
    private static final String KEY = System.getenv("ANTHROPIC_API_KEY");
    private static final String MODEL = System.getenv().getOrDefault("LLM_MODEL", "claude-3-5-haiku-latest");
    private static final OkHttpClient HTTP = new OkHttpClient.Builder().callTimeout(Duration.ofSeconds(30)).build();

    public static String evaluate(String prompt) throws Exception {
        if (KEY == null || KEY.isEmpty()) {
            throw new IllegalStateException("ANTHROPIC_API_KEY must be set for Anthropic judge");
        }

        String body = "{\n" +
                "  \"model\": \"" + MODEL + "\",\n" +
                "  \"max_tokens\": 50,\n" +
                "  \"messages\": [{\"role\":\"user\",\"content\":\"Answer strictly with YES or NO: " + prompt.replace("\"","\\\"") + "\"}]\n" +
                "}";

        Request req = new Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .addHeader("x-api-key", KEY)
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("content-type", "application/json")
                .post(RequestBody.create(body, MediaType.parse("application/json")))
                .build();

        try (Response res = HTTP.newCall(req).execute()) {
            if (!res.isSuccessful()) throw new RuntimeException("Anthropic error: " + res.code() + " " + res.message());
            String json = res.body().string().toUpperCase();
            if (json.contains("YES")) return "yes";
            if (json.contains("NO"))  return "no";
            return "unknown";
        }
    }
}
