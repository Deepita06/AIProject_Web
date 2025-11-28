package utils;

import okhttp3.*;
import java.io.IOException;
import java.time.Duration;

/**
 * Optional helper to call an LLM as a judge. Configure LLM_PROVIDER_URL and
 * LLM_API_KEY as environment variables. This is intentionally generic — adapt
 * to the provider API you use (OpenAI, Anthropic, Google).
 */
public class LLMJudgeClient {
	private static final String providerUrl = System.getenv("LLM_PROVIDER_URL");
	private static final String apiKey = System.getenv("LLM_API_KEY");
	private static final OkHttpClient client = new OkHttpClient.Builder().callTimeout(Duration.ofSeconds(30)).build();

	public static String evaluateWithLLM(String prompt) throws IOException {
		if (providerUrl == null || apiKey == null) {
			throw new IllegalStateException("LLM_PROVIDER_URL and LLM_API_KEY must be set to use LLM judge");
		}
		MediaType json = MediaType.get("application/json; charset=utf-8");
		String bodyJson = "{\"input\": \"" + prompt.replace("\"", "\\\"") + "\"}"; // simple wrapper — adapt as required
		Request request = new Request.Builder().url(providerUrl).addHeader("Authorization", "Bearer " + apiKey)
				.post(RequestBody.create(bodyJson, json)).build();
		try (Response response = client.newCall(request).execute()) {
			if (!response.isSuccessful())
				throw new IOException("Unexpected code " + response);
			return response.body().string();
		}
	}
}
