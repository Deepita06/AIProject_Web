package utils;

import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

public class AIValidator {

    // -------- Lexical Jaccard similarity on normalized token sets --------

    public static double jaccardSimilarity(String a, String b) {
        String normA = normalize(a);
        String normB = normalize(b);

        Set<String> A = tokenize(normA);
        Set<String> B = tokenize(normB);

        if (A.isEmpty() && B.isEmpty()) return 1.0;

        Set<String> intersection = new HashSet<>(A);
        intersection.retainAll(B);

        Set<String> union = new HashSet<>(A);
        union.addAll(B);

        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    // -------- Primary semantic similarity entry point --------
    // This is what AIComparisonTest uses.

    public static double semanticSimilarity(String expected, String actual) {
        // 1) Try LLM-as-a-judge first (preferred in the assignment)
        Double llmScore = llmSimilarityScore(expected, actual);
        if (llmScore != null) {
            return llmScore;
        }

        // 2) Fallback: lexical Jaccard so tests still run locally
        return jaccardSimilarity(expected, actual);
    }

    // -------- LLM judge integration (private; uses LLMJudgeClient) --------

    /**
     * Uses LLMJudgeClient to get a semantic similarity score between 0.0 and 1.0.
     * Returns null if judge is not configured or fails.
     */
    private static Double llmSimilarityScore(String expected, String actual) {
        try {
            String judgePrompt =
                    "You are a strict evaluator of answer similarity for a given question.\n" +
                    "You will be given an EXPECTED_ANSWER (from a reference model, like ChatGPT)\n" +
                    "and an ACTUAL_ANSWER (from another model, like GovGPT).\n\n" +
                    "Your task:\n" +
                    "1. Consider ONLY whether the ACTUAL_ANSWER correctly and sufficiently answers the same question\n" +
                    "   as the EXPECTED_ANSWER.\n" +
                    "2. Provide a similarity score between 0.0 and 1.0, where:\n" +
                    "   - 1.0 means the answers are essentially equivalent in meaning.\n" +
                    "   - 0.7 or above means \"good enough / acceptable\".\n" +
                    "   - 0.0 means completely wrong or unrelated.\n\n" +
                    "Important:\n" +
                    "- Focus on factual correctness and completeness.\n" +
                    "- Ignore minor wording or ordering differences.\n\n" +
                    "EXPECTED_ANSWER:\n" + expected + "\n\n" +
                    "ACTUAL_ANSWER:\n" + actual + "\n\n" +
                    "Respond ONLY with a JSON object like:\n" +
                    "{\"score\": 0.85}\n";

            String raw = utils.LLMJudgeClient.evaluateWithLLM(judgePrompt);
            return extractScoreFromLLM(raw);
        } catch (IllegalStateException e) {
            // LLM_PROVIDER_URL / LLM_API_KEY not set — judge not configured in this environment
            System.err.println("[AIValidator] LLM judge not configured, skipping: " + e.getMessage());
            return null;
        } catch (Exception e) {
            // Judge failed for some reason; log and fall back
            System.err.println("[AIValidator] LLM judge failed, skipping: " + e.getMessage());
            return null;
        }
    }

    private static Double extractScoreFromLLM(String raw) {
        if (raw == null) return null;
        try {
            String lower = raw.toLowerCase();
            int idx = lower.indexOf("\"score\"");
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
        } catch (Exception ignored) {}
        return null;
    }

    // ----------------- helpers -----------------

    private static String normalize(String s) {
        if (s == null) return "";
        String txt = s.trim().toLowerCase();

        // Drop everything after "references" or "sources" (often just citations)
        txt = stripTail(txt, "references");
        txt = stripTail(txt, "sources");

        // Remove standalone numbers (like 1, 2, 3 from citations/footnotes)
        txt = txt.replaceAll("\\b\\d+\\b", " ");

        // Collapse multiple spaces
        txt = txt.replaceAll("\\s+", " ").trim();

        return txt;
    }

    private static String stripTail(String txt, String marker) {
        int idx = txt.indexOf(marker);
        if (idx != -1) {
            return txt.substring(0, idx).trim();
        }
        return txt;
    }

    private static Set<String> tokenize(String text) {
        if (text == null || text.isEmpty()) return Collections.emptySet();
        return Arrays.stream(StringUtils.split(text, " \t\n\r.,;:!?-()[]/"))
                .filter(t -> t.length() > 1) // ignore 1-char tokens
                .collect(Collectors.toSet());
    }
}
