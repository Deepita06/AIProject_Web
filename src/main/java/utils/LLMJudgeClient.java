package utils;

import okhttp3.*;

import java.io.IOException;
import java.time.Duration;

public class LLMJudgeClient {

    private static final String PROVIDER_URL = "http://localhost:11434/api/generate";
    private static final String MODEL        = "phi3:mini";

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(10))
            .readTimeout(Duration.ofSeconds(60))
            .callTimeout(Duration.ofSeconds(60))
            .build();

    public static String evaluateWithLLM(String prompt) throws IOException {
        MediaType json = MediaType.get("application/json; charset=utf-8");

        String body = "{\n" +
                "  \"model\": \"" + MODEL + "\",\n" +
                "  \"prompt\": " + toJsonString(prompt) + ",\n" +
                "  \"stream\": false,\n" +
                "  \"options\": {\"num_predict\": 50}\n" +
                "}";

        Request req = new Request.Builder()
                .url(PROVIDER_URL)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(body, json))
                .build();

        try (Response res = HTTP.newCall(req).execute()) {
            if (!res.isSuccessful()) {
                String respBody = res.body() != null ? res.body().string() : "";
                throw new IOException("Mini LLM judge error: HTTP " + res.code() + " " + res.message()
                        + " body: " + respBody);
            }
            return res.body().string();
        }
    }

    private static String toJsonString(String s) {
        if (s == null) s = "";
        return "\"" + s.replace("\\", "\\\\")
                       .replace("\"", "\\\"")
                       .replace("\n", "\\n") + "\"";
    }
}
