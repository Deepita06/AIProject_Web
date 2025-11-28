package utils.llm;

import okhttp3.*;
import java.time.Duration;

/**
 * Google Generative Language API (Gemini) Env: - GOOGLE_API_KEY - LLM_MODEL
 * (e.g., "gemini-1.5-flash")
 */
public class GoogleJudgeClient {
	private static final String KEY = System.getenv("GOOGLE_API_KEY");
	private static final String MODEL = System.getenv().getOrDefault("LLM_MODEL", "gemini-1.5-flash");
	private static final OkHttpClient HTTP = new OkHttpClient.Builder().callTimeout(Duration.ofSeconds(30)).build();

	public static String evaluate(String prompt) throws Exception {
		if (KEY == null || KEY.isEmpty()) {
			throw new IllegalStateException("GOOGLE_API_KEY must be set for Google judge");
		}

		String body = "{\n" + "  \"contents\": [{\"parts\": [{\"text\": \"Answer strictly with YES or NO: "
				+ prompt.replace("\"", "\\\"") + "\"}]}]\n" + "}";

		HttpUrl url = HttpUrl
				.parse("https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent")
				.newBuilder().addQueryParameter("key", KEY).build();

		Request req = new Request.Builder().url(url).addHeader("content-type", "application/json")
				.post(RequestBody.create(body, MediaType.parse("application/json"))).build();

		try (Response res = HTTP.newCall(req).execute()) {
			if (!res.isSuccessful())
				throw new RuntimeException("Google error: " + res.code() + " " + res.message());
			String json = res.body().string().toUpperCase();
			if (json.contains("YES"))
				return "yes";
			if (json.contains("NO"))
				return "no";
			return "unknown";
		}
	}
}
