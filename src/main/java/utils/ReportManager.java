package utils;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;

public class ReportManager {
	private static ExtentReports extent;
	private static final ThreadLocal<ExtentTest> testThread = new ThreadLocal<>();

	public static synchronized void init() {
		if (extent == null) {
			ExtentSparkReporter spark = new ExtentSparkReporter("test-output/extent.html");
			spark.config().setDocumentTitle("UAsk Automation Report");
			spark.config().setReportName("UAskSuite");
			extent = new ExtentReports();
			extent.attachReporter(spark);
		}
	}

	public static synchronized ExtentReports getExtent() {
		init();
		return extent;
	}

	public static void flush() {
		if (extent != null)
			extent.flush();
	}

	public static void setTest(ExtentTest test) {
		testThread.set(test);
	}

	public static ExtentTest getTest() {
		return testThread.get();
	}

	public static void remove() {
		testThread.remove();
	}
}
