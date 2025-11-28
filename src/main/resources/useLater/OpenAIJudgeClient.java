package utils.llm;

import okhttp3.*;

import java.io.IOException;
import java.time.Duration;

/**
 * OpenAI Responses API Env: - OPENAI_API_KEY (required) - LLM_MODEL (optional,
 * default 'gpt-4.1-mini' or similar) - OPENAI_BASE_URL (optional, default
 * 'https://api.openai.com/v1')
 */
public class OpenAIJudgeClient {

	private static final String BASE = System.getenv().getOrDefault("OPENAI_BASE_URL", "https://api.openai.com/v1");
	private static final String KEY = System.getenv("OPENAI_API_KEY");
	private static final String MODEL = System.getenv().getOrDefault("LLM_MODEL", "gpt-4.1-mini");

	private static final OkHttpClient HTTP = new OkHttpClient.Builder().callTimeout(Duration.ofSeconds(30)).build();

	public static String evaluate(String prompt) throws Exception {
		if (KEY == null || KEY.isEmpty()) {
			throw new IllegalStateException("OPENAI_API_KEY must be set for OpenAI judge");
		}

		// Minimal, deterministic classification prompt
		String user = "Answer strictly with 'YES' if the assistant response matches the intent. Otherwise answer 'NO'. Intent and response below.\n"
				+ "Intent: <<INTENT_AND_GUIDE>>\n" + "Response: <<RESPONSE>>";

		String body = "{\n" + "  \"model\": \"" + safe(MODEL) + "\",\n" + "  \"input\": [{\n"
				+ "     \"role\": \"user\",\n" + "     \"content\": [{\"type\":\"text\",\"text\": "
				+ json(user.replace("<<INTENT_AND_GUIDE>>",
						"Given intent; check semantic alignment, presence of mandatory keywords if any, and absence of avoid keywords. Focus on high-level intent match.")
						.replace("<<RESPONSE>>", prompt))
				+ "}]\n" + "  }]\n" + "}";

		Request req = new Request.Builder().url(BASE + "/responses").addHeader("Authorization", "Bearer " + KEY)
				.addHeader("Content-Type", "application/json")
				.post(RequestBody.create(body, MediaType.parse("application/json"))).build();

		try (Response res = HTTP.newCall(req).execute()) {
			if (!res.isSuccessful())
				throw new RuntimeException("OpenAI error: " + res.code() + " " + res.message());
			String json = res.body().string();
			// Super-light parsing: look for "YES" or "NO" in the output_text (keeps deps
			// minimal)
			String normalized = json.toUpperCase();
			if (normalized.contains("YES"))
				return "yes";
			if (normalized.contains("NO"))
				return "no";
			return "unknown";
		}
	}

	public static String generateText(String prompt) throws IOException {
	    if (KEY == null || KEY.isEmpty()) throw new IllegalStateException("OPENAI_API_KEY must be set");

	    MediaType json = MediaType.get("application/json; charset=utf-8");
	    String body = "{ \"model\": \"" + MODEL + "\", \"input\": [{\"role\":\"user\",\"content\":[{\"type\":\"text\",\"text\":"
	            + "\"" + prompt.replace("\"","\\\"") + "\"}]}]}";

	    Request req = new Request.Builder()
	            .url(BASE + "/responses")
	            .addHeader("Authorization", "Bearer " + KEY)
	            .addHeader("Content-Type", "application/json")
	            .post(RequestBody.create(body, json))
	            .build();

	    try (Response res = HTTP.newCall(req).execute()) {
	        if (!res.isSuccessful()) throw new IOException("HTTP " + res.code() + " " + res.message());
	        String result = res.body().string();

	        // very naive extraction for brevity
	        int i = result.indexOf("\"text\":\"");
	        if (i != -1) {
	            int j = result.indexOf("\"", i + 8);
	            if (j > i) return result.substring(i + 8, j).replace("\\n", "\n");
	        }
	        return result;
	    }
	}


	private static String json(String s) {
		return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}

	private static String safe(String s) {
		return s == null ? "" : s.replace("\"", "");
	}
}
