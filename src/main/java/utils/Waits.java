package utils;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class Waits {

	public static WebElement visible(WebDriver driver, By locator, int timeoutSec) {
		return new WebDriverWait(driver, Duration.ofSeconds(timeoutSec))
				.until(ExpectedConditions.visibilityOfElementLocated(locator));
	}

	public static WebElement clickable(WebDriver driver, By locator, int timeoutSec) {
		return new WebDriverWait(driver, Duration.ofSeconds(timeoutSec))
				.until(ExpectedConditions.elementToBeClickable(locator));
	}

	public static void untilGone(WebDriver driver, By locator, int timeoutSec) {
		new WebDriverWait(driver, Duration.ofSeconds(timeoutSec))
				.until(ExpectedConditions.invisibilityOfElementLocated(locator));
	}

	public static void waitForNetworkQuiet(WebDriver driver, int timeoutSec) {
		// Works when browser exposes 'window.performance'
		new WebDriverWait(driver, Duration.ofSeconds(timeoutSec)).until((ExpectedCondition<Boolean>) wd -> {
			try {
				String script = "return (window.performance && performance.getEntriesByType('resource')"
						+ " .filter(r => ['xmlhttprequest','fetch'].includes(r.initiatorType)).length) || 0;";
				Long inflight = (Long) ((JavascriptExecutor) wd).executeScript(script);
				return inflight == 0;
			} catch (Exception e) {
				return true; // be permissive
			}
		});
	}
}
