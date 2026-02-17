package com.responsive.framework.listeners;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.responsive.framework.config.FrameworkConfig;
import com.responsive.framework.config.Viewport;

/**
 * TestNG listener that generates an Extent Spark HTML report.
 * Register in testng.xml:
 * <listeners>
 * <listener class-name=
 * "com.responsive.framework.listeners.ExtentReportListener"/>
 * </listeners>
 */
public class ExtentReportListener implements ITestListener {

    private static final Logger log = LoggerFactory.getLogger(ExtentReportListener.class);
    private static final FrameworkConfig config = FrameworkConfig.getInstance();

    private static ExtentReports extent;
    private static final ThreadLocal<ExtentTest> testTL = new ThreadLocal<>();

    // ─── ITestListener lifecycle ──────────────────────────────────────────────

    @Override
    public void onStart(ITestContext context) {
        initExtent(context.getName());
    }

    @Override
    public void onFinish(ITestContext context) {
        if (extent != null) {
            extent.flush();
            log.info("Extent Report flushed → {}/index.html", config.getReportDir());
        }
    }

    @Override
    public void onTestStart(ITestResult result) {
        // BaseTest.setUp already calls createTest() with viewport info
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        if (testTL.get() != null) {
            testTL.get().log(Status.PASS, "Test passed ✓");
        }
        testTL.remove();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        if (testTL.get() != null) {
            Throwable t = result.getThrowable();
            testTL.get().log(Status.FAIL, t != null ? t.getMessage() : "Test failed");
        }
        testTL.remove();
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        if (testTL.get() != null) {
            testTL.get().log(Status.SKIP, "Test skipped");
        }
        testTL.remove();
    }

    // ─── Public API (called from BaseTest) ───────────────────────────────────

    public static void createTest(String testName, Viewport viewport) {
        if (extent == null)
            return;
        ExtentTest test = extent.createTest(testName)
                .assignCategory(viewport.getDeviceType().name())
                .assignCategory(viewport.getDisplayName());
        test.info("Viewport: " + viewport.toString());
        testTL.set(test);
    }

    public static void passTest(String message) {
        if (testTL.get() != null) {
            testTL.get().log(Status.PASS, message);
        }
    }

    public static void failTest(String message) {
        if (testTL.get() != null) {
            testTL.get().log(Status.FAIL, message);
        }
    }

    public static void attachScreenshot(Path screenshotPath) {
        if (testTL.get() == null || screenshotPath == null)
            return;
        try {
            testTL.get().addScreenCaptureFromPath(screenshotPath.toAbsolutePath().toString());
        } catch (Exception e) {
            log.warn("Could not attach screenshot to Extent Report", e);
        }
    }

    public static void info(String message) {
        if (testTL.get() != null) {
            testTL.get().info(message);
        }
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private static void initExtent(String suiteName) {
        try {
            Path reportDir = Paths.get(config.getReportDir());
            Files.createDirectories(reportDir);

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String reportPath = reportDir.resolve("responsive-report-" + timestamp + ".html").toString();

            ExtentSparkReporter spark = new ExtentSparkReporter(reportPath);
            spark.config().setTheme(Theme.DARK);
            spark.config().setDocumentTitle("Responsive Test Report");
            spark.config().setReportName(suiteName + " — Responsive Testing");
            spark.config().setTimeStampFormat("MMM dd, yyyy HH:mm:ss");

            extent = new ExtentReports();
            extent.attachReporter(spark);
            extent.setSystemInfo("Framework", "Playwright + Java + TestNG");
            extent.setSystemInfo("Browser", config.getBrowser());
            extent.setSystemInfo("Environment", config.getEnvironment());
            extent.setSystemInfo("Base URL", config.getBaseUrl());

            log.info("Extent Report initialized → {}", reportPath);
        } catch (IOException e) {
            log.error("Failed to initialize Extent Reports", e);
        }
    }
}
