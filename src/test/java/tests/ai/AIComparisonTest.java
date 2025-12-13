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

    // Client requirement: threshold 0.75
    private static final double GLOBAL_THRESHOLD = 0.75;

    @Test
    @Parameters("language")
    public void compareAIvsChatbotResponses(@Optional("EN") String language) throws Exception {
        // 1) Login
        new LoginPage(driver).login("farrukh.mohsin@northbaysolutions.net", "test1234");
        ChatPage chat = new ChatPage(driver);

        String lang = (language == null || language.isEmpty()) ? "EN" : language;
        JsonNode root = JsonReader.getRoot();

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

            extentTest.log(Status.INFO, "Test case: " + id );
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

            // 3) Similarity: LLM-based only (mini LLM judge)
         
            double llmScore = AIValidator.llmSimilarityScore(expected, actual);
            boolean pass = llmScore >= GLOBAL_THRESHOLD;

            // Log the exact score
            extentTest.log(Status.INFO, String.format(
                    "LLM-based similarity (mini LLM): %.3f (threshold=%.2f)",
                    llmScore, GLOBAL_THRESHOLD));

            // Build a clear message with score used
            String similarityMsg = String.format(
                    "Similarity score = %.3f, threshold = %.2f",
                    llmScore, GLOBAL_THRESHOLD);

            if (pass) {
                extentTest.pass("Test case " + id + " PASS – " + similarityMsg);
            } else {
                extentTest.fail("Test case " + id + " FAIL – " + similarityMsg);
            }

            // 4) Assert for CI/Maven with score included
            Assert.assertTrue(
                    pass,
                    "Similarity assertion failed for " + id +
                    "\n" + similarityMsg +
                    "\nPrompt: " + prompt +
                    "\nExpected: " + expected +
                    "\nActual: " + actual
            );

        }
    }
}
