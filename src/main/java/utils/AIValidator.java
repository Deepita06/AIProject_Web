package utils;

public class AIValidator {

    public static double llmSimilarityScore(String expected, String actual) {
        try {
        	String judgePrompt =
        	        "You are a scoring function.\n" +
        	        "Given an EXPECTED_ANSWER and an ACTUAL_ANSWER, return ONLY a JSON object {\"score\": x}.\n" +
        	        "- score is a number between 0.0 and 1.0.\n" +
        	        "- 1.0 = identical meaning.\n" +
        	        "- 0.75+ = acceptable.\n" +
        	        "- 0.0 = wrong or unrelated.\n\n" +
        	        "EXPECTED_ANSWER:\n" + expected + "\n\n" +
        	        "ACTUAL_ANSWER:\n" + actual + "\n\n" +
        	        "Respond ONLY with JSON. No explanation. No markdown. Just:\n" +
        	        "{\"score\": 0.xx}";


            String raw = utils.LLMJudgeClient.evaluateWithLLM(judgePrompt);
            Double score = extractScoreFromLLM(raw);
            if (score == null)
                throw new RuntimeException("Mini LLM judge returned no score. Raw response:\n" + raw);

            return score;

        } catch (Exception e) {
            throw new RuntimeException("LLM judge failed to compute similarity", e);
        }
    }

    private static Double extractScoreFromLLM(String raw) {
        if (raw == null) return null;

        try {
            // 1) Try to parse Ollama's JSON and get the "response" text
            com.fasterxml.jackson.databind.ObjectMapper mapper =
                    new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode root = mapper.readTree(raw);

            // Ollama /api/generate returns the model output in "response"
            String text = null;
            com.fasterxml.jackson.databind.JsonNode respNode = root.get("response");
            if (respNode != null && respNode.isTextual()) {
                text = respNode.asText();
            } else {
                // if no "response" field, fall back to using the whole raw string
                text = raw;
            }

            // 2) Strip markdown code fences like ```json ... ```
            text = text.replace("```json", "")
                       .replace("```", "")
                       .trim();

            // 3) Try to parse the inner JSON { "score": 0.8 }
            try {
                com.fasterxml.jackson.databind.JsonNode scoreObj = mapper.readTree(text);
                com.fasterxml.jackson.databind.JsonNode scoreNode = scoreObj.get("score");
                if (scoreNode != null && scoreNode.isNumber()) {
                    double val = scoreNode.asDouble();
                    if (val < 0.0) val = 0.0;
                    if (val > 1.0) val = 1.0;
                    return val;
                }
            } catch (Exception inner) {
                // ignore and fall through to regex-like scan
            }

            // 4) Fallback: regex-style scan for "score": <number> in the text
            String lower = text.toLowerCase();
            int idx = lower.indexOf("\"score\"");
            if (idx == -1) idx = lower.indexOf("score"); // just in case
            if (idx != -1) {
                int colon = lower.indexOf(":", idx);
                if (colon != -1) {
                    String tail = lower.substring(colon + 1);
                    StringBuilder sb = new StringBuilder();
                    for (char c : tail.toCharArray()) {
                        if ((c >= '0' && c <= '9') || c == '.') {
                            sb.append(c);
                        } else if (sb.length() > 0) {
                            break;
                        }
                    }
                    if (sb.length() > 0) {
                        double val = Double.parseDouble(sb.toString());
                        if (val < 0.0) val = 0.0;
                        if (val > 1.0) val = 1.0;
                        return val;
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through and return null
        }

        return null;
    }

}