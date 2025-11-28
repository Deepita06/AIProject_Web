package utils.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class OpenAIEmbeddingsClient {

    private static final String BASE  = System.getenv().getOrDefault("OPENAI_BASE_URL", "https://api.openai.com/v1");
    private static final String KEY   = System.getenv("OPENAI_API_KEY");
    private static final String MODEL = System.getenv().getOrDefault("EMBEDDING_MODEL", "text-embedding-3-small");

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .callTimeout(Duration.ofSeconds(30))
            .build();

    public static boolean isConfigured() {
        return KEY != null && !KEY.isEmpty();
    }

    public static double[] embed(String text) throws IOException {
        if (!isConfigured()) {
            throw new IllegalStateException("OPENAI_API_KEY must be set for embeddings");
        }

        MediaType json = MediaType.get("application/json; charset=utf-8");
        String body = "{ \"model\": \"" + MODEL + "\", \"input\": " + toJsonString(text) + " }";

        Request req = new Request.Builder()
                .url(BASE + "/embeddings")
                .addHeader("Authorization", "Bearer " + KEY)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(body, json))
                .build();

        try (Response res = HTTP.newCall(req).execute()) {
            if (!res.isSuccessful()) {
                throw new IOException("HTTP " + res.code() + " " + res.message());
            }

            String responseJson = res.body().string();
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(responseJson);

            JsonNode embNode = root.path("data").get(0).path("embedding");
            if (!embNode.isArray()) {
                throw new IOException("Invalid embedding response: " + responseJson);
            }

            List<Double> vals = new ArrayList<>();
            for (JsonNode v : embNode) {
                vals.add(v.asDouble());
            }
            double[] vec = new double[vals.size()];
            for (int i = 0; i < vals.size(); i++) {
                vec[i] = vals.get(i);
            }
            return vec;
        }
    }

    public static double cosineSimilarity(double[] a, double[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) return 0.0;
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na  += a[i] * a[i];
            nb  += b[i] * b[i];
        }
        if (na == 0 || nb == 0) return 0.0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    private static String toJsonString(String s) {
        if (s == null) s = "";
        return "\"" + s.replace("\\", "\\\\")
                       .replace("\"", "\\\"")
                       .replace("\n", "\\n") + "\"";
    }
}
