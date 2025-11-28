//package utils.llm;
//
//public class LLMJudge {
//
//	public static String evaluate(String prompt) throws Exception {
//		String provider = System.getenv().getOrDefault("LLM_PROVIDER", "openai").toLowerCase();
//		switch (provider) {
//		case "anthropic":
//			return AnthropicJudgeClient.evaluate(prompt);
//		case "google":
//			return GoogleJudgeClient.evaluate(prompt);
//		default:
//			return OpenAIJudgeClient.evaluate(prompt);
//		}
//	}
//}
