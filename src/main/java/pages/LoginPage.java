package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;
import java.util.List;

public class LoginPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    private static final By LOGIN_LINK = By.xpath("//span[contains(text(),'Log in')]");
    private static final By EMAIL      = By.xpath("//input[@type='email' or @name='email' or @id='email' or @name='username']");
    private static final By PASSWORD   = By.xpath("//input[@type='password' or @name='password' or @id='password']");
    private static final By SUBMIT     = By.xpath("//button[@type='submit' or contains(.,'Sign in') or contains(.,'Login') or contains(.,'Continue')]");

    public LoginPage(WebDriver driver) {
        this.driver = driver;
        this.wait   = new WebDriverWait(driver, Duration.ofSeconds(12));
    }

    public void login(String email, String password) {
        // 1) Click the "Log in" span at the bottom
        clickLoginLink();

        // 2) Find auth form (default or iframe), fill credentials, submit
        int ctx = switchToContextWithAuthFields();
        if (ctx == -2) {
            // no auth form; assume already logged in
            return;
        }

        WebElement emailEl = wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL));
        emailEl.clear();
        emailEl.sendKeys(email);

        WebElement passEl = wait.until(ExpectedConditions.visibilityOfElementLocated(PASSWORD));
        passEl.clear();
        passEl.sendKeys(password);

        try {
            wait.until(ExpectedConditions.elementToBeClickable(SUBMIT)).click();
        } catch (Exception e) {
            passEl.sendKeys(Keys.ENTER);
        }

        try { 
        	driver.switchTo().defaultContent(); 
        	} catch (Exception ignored) {}

        // 3) Wait until we’re past /auth OR the chat input shows
        wait.until(ExpectedConditions.or(
                ExpectedConditions.not(ExpectedConditions.urlContains("/auth")),
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("textarea, input[type='text']"))
        ));
    }

    private void clickLoginLink() {
        try {
            WebElement span = new WebDriverWait(driver, Duration.ofSeconds(8))
                    .until(ExpectedConditions.presenceOfElementLocated(LOGIN_LINK));
            // if span inside a button, click the button
            try {
                span = span.findElement(By.xpath("./ancestor::button[1]"));
            } catch (NoSuchElementException ignored) {}
            wait.until(ExpectedConditions.elementToBeClickable(span)).click();
            System.out.println("[LoginPage] Clicked Log in link");
        } catch (Exception e) {
            System.out.println("[LoginPage] No Log in link found, continuing without click");
        }
    }

    /** returns -1 if default content, >=0 if frame index, -2 if not found */
    private int switchToContextWithAuthFields() {
        driver.switchTo().defaultContent();
        if (bothFieldsVisible(2)) return -1;

        List<WebElement> frames = driver.findElements(By.tagName("iframe"));
        for (int i = 0; i < frames.size(); i++) {
            try {
                driver.switchTo().defaultContent();
                driver.switchTo().frame(i);
                if (bothFieldsVisible(2)) return i;
            } catch (Exception ignored) {}
        }
        driver.switchTo().defaultContent();
        return -2;
    }

    private boolean bothFieldsVisible(int seconds) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(seconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(EMAIL));
            new WebDriverWait(driver, Duration.ofSeconds(seconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(PASSWORD));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
	