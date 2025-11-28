package base;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

public class DriverFactory {
	private static final ThreadLocal<WebDriver> driverThread = new ThreadLocal<>();

	public static WebDriver getDriver() {
		if (driverThread.get() == null) {
			ChromeOptions options = new ChromeOptions();
			options.addArguments("--start-maximized");
// enable headless if needed via system property
			if (System.getProperty("headless") != null && System.getProperty("headless").equals("true")) {
				options.addArguments("--headless=new");
			}
			WebDriverManager.chromedriver().setup();
			driverThread.set(new ChromeDriver(options));
		}
		return driverThread.get();
	}

	public static void quitDriver() {
		WebDriver driver = driverThread.get();
		if (driver != null) {
			driver.quit();
			driverThread.remove();
		}
	}
}