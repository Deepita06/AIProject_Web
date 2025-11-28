package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class ChatPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    // We start with this; if your input is different, we can adjust later
    private static final By INPUT = By.cssSelector(
            "div.is-empty.is-editor-empty[contenteditable='true'], " +
            "div[contenteditable='true'], " +
            "textarea, input[type='text']"
    );
    private static final By SEND  = By.cssSelector("button[type='submit'], button.send");
    private static final By BOT = By.cssSelector("div#response-content-container");



    public ChatPage(WebDriver driver) {
        this.driver = driver;
        this.wait   = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    /**
     * Finds the chat input box in default content or any first-level iframe.
     * Returns -1 for default content, >=0 for iframe index, -2 if not found.
     */
    private int switchToContextWithInputBox() {
        // 1) default content
        driver.switchTo().defaultContent();
        if (isInputVisible(2)) {
            System.out.println("[ChatPage] Input found in default content");
            return -1;
        }

        // 2) search in each iframe
        List<WebElement> frames = driver.findElements(By.tagName("iframe"));
        for (int i = 0; i < frames.size(); i++) {
            try {
                driver.switchTo().defaultContent();
                driver.switchTo().frame(i);
                if (isInputVisible(2)) {
                    System.out.println("[ChatPage] Input found in iframe index " + i);
                    return i;
                }
            } catch (Exception ignored) {}
        }

        // 3) not found
        driver.switchTo().defaultContent();
        System.out.println("[ChatPage] No input box found in any context");
        return -2;
    }

    private boolean isInputVisible(int seconds) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(seconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(INPUT));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // --------- MAIN API FOR YOUR TEST ---------

    public void sendPrompt(String text) {
        int ctx = switchToContextWithInputBox();
        if (ctx == -2) {
            throw new RuntimeException("Chat input box not found in any frame.");
        }

        WebElement box = wait.until(ExpectedConditions.visibilityOfElementLocated(INPUT));
        box.clear();
        box.sendKeys(text);

        try {
            WebElement send = driver.findElement(SEND);
            wait.until(ExpectedConditions.elementToBeClickable(send)).click();
        } catch (NoSuchElementException e) {
            // fallback: ENTER
            box.sendKeys(Keys.ENTER);
        }
    }

    public String latestBotText() {
        // Let any loader finish if present (no-op if none)
        waitForLoaderToDisappear(60);

        long end = System.currentTimeMillis() + 60_000L; // up to 60s
        String lastStable = "";
        String lastReal   = "";
        int unchangedCount = 0;

        // Minimum length for a "real" answer (tune if needed)
        int minLen = Integer.parseInt(System.getProperty("minBotLen", "80"));

        while (System.currentTimeMillis() < end) {
            try {
                WebElement container = driver.findElement(BOT);
                String txt = container.getText().trim();
                if (txt.isEmpty()) {
                    // nothing yet, just wait
                    unchangedCount = 0;
                } else if (!isRealAnswerText(txt, minLen)) {
                    // status / very short / interim text – remember but don't treat as final
                    lastReal = txt;
                    unchangedCount = 0;
                    System.out.println("[ChatPage] Interim/ignored text:\n" + txt);
                } else {
                    // looks like a real answer
                    if (!txt.equals(lastStable)) {
                        lastStable = txt;
                        lastReal   = txt;
                        unchangedCount = 0;
                        System.out.println("[ChatPage] Answer changed, waiting for it to stabilize...");
                    } else {
                        unchangedCount++;
                        // e.g. 6 × 500ms = 3s of no change => treat as final
                        if (unchangedCount >= 6) {
                            System.out.println("[ChatPage] BOT FINAL TEXT:\n" + txt);
                            return txt;
                        }
                    }
                }
            } catch (NoSuchElementException | StaleElementReferenceException ignored) {
                unchangedCount = 0; // DOM changing, reset
            }

            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
        }

        // Fallback: if we never reached "stable", return last real text we saw
        System.out.println("[ChatPage] BOT FALLBACK TEXT (never fully stabilized):\n" + lastReal);
        return lastReal;
    }

    private boolean isRealAnswerText(String txt, int minLen) {
        if (txt == null) return false;
        txt = txt.trim();
        if (txt.isEmpty()) return false;

        String lower = txt.toLowerCase();

        // ignore obvious status / loading / search messages
        if (txt.equalsIgnoreCase("Working on it")) return false;
        if (lower.startsWith("searching") || lower.startsWith("searched")) return false;
        if (lower.contains("shortlisting results")) return false;

        // require a minimum length so headings/status lines don't count
        return txt.length() >= minLen;
    }





    // --------- BACKWARD-COMPAT WRAPPERS (if old tests use them) ---------

    public void sendMessage(String message) { sendPrompt(message); }

    public String getLatestBotMessageText() { return latestBotText(); }

    public boolean isRTL() {
        try {
            WebElement el = driver.findElement(By.cssSelector(".conversation, .chat-area, body"));
            String dir = el.getCssValue("direction");
            return dir != null && dir.equalsIgnoreCase("rtl");
        } catch (Exception e) {
            return false;
        }
    }
    
    public void switchToChatIframeIfPresent() {
        // Just try to switch to context where the input box exists
        switchToContextWithInputBox();
    }

    public boolean isLoaderDisplayed() {
        try {
            WebElement loader = driver.findElement(By.cssSelector(".loader, .loading"));
            return loader.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    private void waitForLoaderToDisappear(int seconds) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(seconds))
                    .until(d -> {
                        try {
                            WebElement loader = d.findElement(By.cssSelector(".loader, .loading"));
                            return !loader.isDisplayed();
                        } catch (NoSuchElementException ex) {
                            return true; // loader not present
                        }
                    });
        } catch (Exception ignored) {}
    }

}
