package utils;

import base.DriverFactory;
import org.apache.commons.io.FileUtils;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.File;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ScreenshotUtil {

	public static String takeScreenshot(String testName) {
		WebDriver driver = DriverFactory.getDriver();
		if (!(driver instanceof TakesScreenshot))
			return null;

		try {
			File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
			String ts = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date());
			File outDir = Paths.get("test-output", "screenshots").toFile();
			if (!outDir.exists())
				outDir.mkdirs();
			File dest = new File(outDir, testName + "_" + ts + ".png");
			FileUtils.copyFile(src, dest);
			return dest.getPath();
		} catch (Exception e) {
			return null;
		}
	}
}
