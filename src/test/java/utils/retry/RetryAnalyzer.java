package utils.retry;

import base.DriverFactory;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;
import org.openqa.selenium.WebDriver;

public class RetryAnalyzer implements IRetryAnalyzer {
    private int attempt = 0;
    private final int max = Math.max(0, Integer.parseInt(System.getProperty("retry.count", "1")));

    @Override
    public boolean retry(ITestResult result) {
        if (attempt < max) {
            attempt++;
            // Light self-heal: refresh once between attempts
            try {
                WebDriver d = DriverFactory.getDriver();
                if (d != null) d.navigate().refresh();
            } catch (Exception ignored) {}
            return true;
        }
        return false;
    }
}
