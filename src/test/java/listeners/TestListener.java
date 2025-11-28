package listeners;

import base.DriverFactory;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import org.testng.*;

import utils.ReportManager;
import utils.ScreenshotUtil;

public class TestListener implements ITestListener, ISuiteListener {

    @Override public void onStart(ISuite suite) { ReportManager.init(); }
    @Override public void onFinish(ISuite suite) { ReportManager.flush(); }

    @Override
    public void onTestStart(ITestResult result) {
        ExtentReports extent = ReportManager.getExtent();
        String name = result.getMethod().getMethodName();
        ExtentTest test = extent.createTest(name).assignCategory(result.getTestClass().getName());
        ReportManager.setTest(test);
        test.info("Starting: " + name);
        System.out.println("▶ TEST START: " + name);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        if (ReportManager.getTest() != null) ReportManager.getTest().pass("Passed");
        System.out.println("✓ TEST PASSED: " + result.getMethod().getMethodName());
        ReportManager.remove();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest test = ReportManager.getTest();
        String screenshotPath = ScreenshotUtil.takeScreenshot(result.getMethod().getMethodName());
        if (test != null) {
            test.fail(result.getThrowable());
            if (screenshotPath != null) {
                try { test.addScreenCaptureFromPath(screenshotPath); } catch (Exception ignored) {}
                test.info("Saved screenshot: " + screenshotPath);
            }
        }
        System.err.println("✗ TEST FAILED: " + result.getMethod().getMethodName());
        if (result.getThrowable() != null) result.getThrowable().printStackTrace(System.err);
        if (screenshotPath != null) System.err.println("Screenshot: " + screenshotPath);
        ReportManager.remove();
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        if (ReportManager.getTest() != null) ReportManager.getTest().skip("Skipped");
        System.out.println("↷ TEST SKIPPED: " + result.getMethod().getMethodName());
        ReportManager.remove();
    }

    @Override public void onTestFailedButWithinSuccessPercentage(ITestResult result) {}
    @Override public void onTestFailedWithTimeout(ITestResult result) { onTestFailure(result); }
    @Override public void onStart(ITestContext context) {}
    @Override public void onFinish(ITestContext context) {
        try { DriverFactory.quitDriver(); } catch (Exception ignored) {}
    }
}
