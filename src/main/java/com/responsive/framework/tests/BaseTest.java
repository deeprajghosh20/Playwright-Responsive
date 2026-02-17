package com.responsive.framework.tests;

import com.microsoft.playwright.Page;
import com.responsive.framework.config.FrameworkConfig;
import com.responsive.framework.config.Viewport;
import com.responsive.framework.listeners.ExtentReportListener;
import com.responsive.framework.utils.BrowserManager;
import com.responsive.framework.utils.ResponsiveAssertions;
import io.qameta.allure.Allure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Base class for all responsive tests.
 *
 * How to extend:
 *   public class MyPageTest extends BaseTest {
 *       @Test
 *       public void verifyNavigation() {
 *           page.navigate(config.getBaseUrl());
 *           assertions.assertElementVisible("nav.main-nav");
 *       }
 *   }
 *
 * TestNG will inject the 'viewport' parameter from testng.xml.
 * Each viewport runs in its own thread thanks to thread-count configuration.
 */
public abstract class BaseTest {

    protected static final Logger log = LoggerFactory.getLogger(BaseTest.class);
    protected static final FrameworkConfig config = FrameworkConfig.getInstance();

    // Populated in @BeforeMethod; available to all subclass @Test methods
    protected Page page;
    protected Viewport currentViewport;
    protected ResponsiveAssertions assertions;

    @BeforeMethod(alwaysRun = true)
    @Parameters("viewport")
    public void setUp(@Optional("DESKTOP_HD") String viewportName, Method method) {
        // Parse viewport enum from TestNG parameter
        try {
            currentViewport = Viewport.valueOf(viewportName.toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Unknown viewport '{}', defaulting to DESKTOP_HD", viewportName);
            currentViewport = Viewport.DESKTOP_HD;
        }

        log.info("▶ Starting test '{}' on viewport: {}", method.getName(), currentViewport);

        // Boot browser and page
        page = BrowserManager.initBrowser(currentViewport);
        assertions = new ResponsiveAssertions(page, currentViewport);

        // Register with Extent Reports
        ExtentReportListener.createTest(
                method.getName() + " [" + currentViewport.getDisplayName() + "]",
                currentViewport
        );
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        String testName = result.getMethod().getMethodName();
        boolean passed  = result.isSuccess();

        try {
            // Screenshot on failure (always) or on pass (if configured)
            if (!passed && config.isScreenshotOnFailure()) {
                Path screenshot = BrowserManager.captureScreenshot(testName, "FAIL");
                attachScreenshotToAllure(screenshot, "Failure Screenshot");
                ExtentReportListener.attachScreenshot(screenshot);
            } else if (passed && config.isScreenshotOnPass()) {
                Path screenshot = BrowserManager.captureScreenshot(testName, "PASS");
                attachScreenshotToAllure(screenshot, "Pass Screenshot");
            }

            // Update Extent Reports result
            if (passed) {
                ExtentReportListener.passTest("Test passed on " + currentViewport.getDisplayName());
            } else {
                Throwable t = result.getThrowable();
                String msg = t != null ? t.getMessage() : "Unknown failure";
                ExtentReportListener.failTest(msg);
            }
        } finally {
            BrowserManager.closeBrowser();
            log.info("◼ Finished test '{}' → {} on {}",
                    testName, passed ? "PASS" : "FAIL", currentViewport);
        }
    }

    // ─── Allure attachment helper ─────────────────────────────────────────────

    protected void attachScreenshotToAllure(Path path, String name) {
        if (path == null) return;
        try {
            byte[] bytes = Files.readAllBytes(path);
            Allure.addAttachment(name, "image/png", new ByteArrayInputStream(bytes), ".png");
        } catch (Exception e) {
            log.warn("Could not attach screenshot to Allure", e);
        }
    }

    // ─── Convenience navigation helper ───────────────────────────────────────

    protected void navigateTo(String url) {
        log.info("Navigating to: {}", url);
        page.navigate(url, new Page.NavigateOptions()
                .setWaitUntil(com.microsoft.playwright.options.WaitUntilState.NETWORKIDLE));
    }

    protected void navigateToBase() {
        navigateTo(config.getBaseUrl());
    }
}
