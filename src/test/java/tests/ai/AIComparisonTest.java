package tests.ai;

import base.BaseTest;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.fasterxml.jackson.databind.JsonNode;
import org.testng.Assert;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;
import org.testng.annotations.Test;
import pages.ChatPage;
import pages.LoginPage;
import utils.AIValidator;
import utils.JsonReader;
import utils.ReportManager;

public class AIComparisonTest extends BaseTest {

    private static final double GLOBAL_THRESHOLD = 0.7;

    @Test
    @Parameters("language")
    public void compareAIvsChatbotResponses(@Optional("EN") String language) throws Exception {
        // 1) Login (password from the assignment README)
        new LoginPage(driver).login("farrukh.mohsin@northbaysolutions.net", "test1234");
        ChatPage chat = new ChatPage(driver);

        String lang = (language == null || language.isEmpty()) ? "EN" : language;
        JsonNode root = JsonReader.getRoot();

        // Use the ExtentTest created by TestListener (one per TestNG method)
        ExtentTest extentTest = ReportManager.getTest();

        for (JsonNode t : root.get("tests")) {
            String id       = t.get("id").asText();
            String promptEn = t.get("prompt_en").asText();
            String promptAr = t.get("prompt_ar").asText();
            String prompt   = lang.equalsIgnoreCase("AR") ? promptAr : promptEn;

            // Expected = ChatGPT full answer (snapshot) from JSON
            String expected = lang.equalsIgnoreCase("AR")
                    ? t.path("expected_ar").asText("")
                    : t.path("expected_en").asText("");

            extentTest.log(Status.INFO, "---------- Test case: " + id + " ----------");
            extentTest.log(Status.INFO, "Prompt: " + prompt);

            if (expected.isEmpty()) {
                extentTest.log(Status.FAIL, "No expected ChatGPT answer found in test-data.json for " + id);
                Assert.fail("Missing expected_en/expected_ar in test-data for " + id);
            }

            extentTest.log(Status.INFO, "Expected (ChatGPT snapshot): " + expected);

            // 2) Actual from GovGPT
            chat.sendPrompt(prompt);
            String actual = chat.latestBotText();
            extentTest.log(Status.INFO, "Actual (GovGPT): " + actual);

            // 3) Similarity: lexical Jaccard + semantic (embeddings or fallback)
            double jaccard  = AIValidator.jaccardSimilarity(expected, actual);
            double semantic = AIValidator.semanticSimilarity(expected, actual); // may fall back to Jaccard if no embeddings/LLM

            // Use semantic similarity for pass/fail (threshold 0.7)
            double usedSimilarity = semantic;
            boolean pass = usedSimilarity >= GLOBAL_THRESHOLD;

            extentTest.log(Status.INFO, String.format("Jaccard similarity: %.3f", jaccard));
            extentTest.log(Status.INFO, String.format("Semantic similarity: %.3f", semantic));
            extentTest.log(Status.INFO, String.format(
                    "Similarity used for decision (semantic): %.3f (threshold=%.2f)",
                    usedSimilarity, GLOBAL_THRESHOLD
            ));

            if (pass) {
                extentTest.log(Status.PASS,
                        "Test case " + id + " PASS (similarity ≥ " + GLOBAL_THRESHOLD + ")");
            } else {
                extentTest.log(Status.FAIL,
                        "Test case " + id + " FAIL (similarity < " + GLOBAL_THRESHOLD + ")");
            }

            // 4) Assert for CI/Maven
            Assert.assertTrue(
                    pass,
                    "Similarity below threshold (" + GLOBAL_THRESHOLD + ") for " + id +
                    "\nPrompt: " + prompt +
                    "\nExpected: " + expected +
                    "\nActual: " + actual +
                    "\nJaccard: " + jaccard +
                    "\nSemantic: " + semantic
            );
        }
    }
}
