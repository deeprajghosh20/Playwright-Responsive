package com.responsive.framework.utils;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.RecordVideoSize;
import com.responsive.framework.config.FrameworkConfig;
import com.responsive.framework.config.Viewport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Thread-local Playwright lifecycle manager.
 * Each thread gets its own Playwright, Browser, BrowserContext, and Page.
 * Call initBrowser(viewport) at test start and closeBrowser() at test end.
 */
public class BrowserManager {

    private static final Logger log = LoggerFactory.getLogger(BrowserManager.class);
    private static final FrameworkConfig config = FrameworkConfig.getInstance();

    // Thread-local storage ensures parallel test safety
    private static final ThreadLocal<Playwright>      playwrightTL     = new ThreadLocal<>();
    private static final ThreadLocal<Browser>         browserTL        = new ThreadLocal<>();
    private static final ThreadLocal<BrowserContext>  contextTL        = new ThreadLocal<>();
    private static final ThreadLocal<Page>            pageTL           = new ThreadLocal<>();
    private static final ThreadLocal<Viewport>        currentViewport  = new ThreadLocal<>();

    // ────────────────────────────────────────────────────────────────────────────
    // Public API
    // ────────────────────────────────────────────────────────────────────────────

    /**
     * Initializes Playwright, launches browser, creates context sized to viewport,
     * and opens a fresh page. Call once per test/viewport combination.
     */
    public static Page initBrowser(Viewport viewport) {
        log.info("Initializing browser [{}] for viewport: {}", config.getBrowser(), viewport);
        currentViewport.set(viewport);

        Playwright playwright = Playwright.create();
        playwrightTL.set(playwright);

        Browser browser = launchBrowser(playwright);
        browserTL.set(browser);

        BrowserContext context = createContext(browser, viewport);
        contextTL.set(context);

        Page page = context.newPage();
        page.setDefaultTimeout(config.getDefaultTimeout());
        page.setDefaultNavigationTimeout(config.getNavigationTimeout());
        pageTL.set(page);

        log.info("Browser ready → viewport {}x{}", viewport.getWidth(), viewport.getHeight());
        return page;
    }

    /** Returns the current thread's Page instance. */
    public static Page getPage() {
        Page page = pageTL.get();
        if (page == null) throw new IllegalStateException("Page not initialised. Call initBrowser() first.");
        return page;
    }

    /** Returns the current thread's BrowserContext. */
    public static BrowserContext getContext() {
        return contextTL.get();
    }

    /** Returns the viewport currently under test on this thread. */
    public static Viewport getCurrentViewport() {
        return currentViewport.get();
    }

    /**
     * Captures a full-page screenshot and returns the file path.
     *
     * @param testName  used to build the filename
     * @param status    e.g. "PASS", "FAIL", "DIFF"
     */
    public static Path captureScreenshot(String testName, String status) {
        try {
            Viewport vp = currentViewport.get();
            String safeName = testName.replaceAll("[^a-zA-Z0-9_\\-]", "_");
            String filename = String.format("%s_%s_%dx%d_%s.png",
                    safeName, vp != null ? vp.name() : "UNKNOWN",
                    vp != null ? vp.getWidth() : 0,
                    vp != null ? vp.getHeight() : 0,
                    status);

            Path dir = Paths.get(config.getScreenshotDir());
            dir.toFile().mkdirs();
            Path path = dir.resolve(filename);

            getPage().screenshot(new Page.ScreenshotOptions()
                    .setPath(path)
                    .setFullPage(true));

            log.info("Screenshot saved → {}", path);
            return path;
        } catch (Exception e) {
            log.error("Failed to capture screenshot", e);
            return null;
        }
    }

    /** Closes page, context, browser, and Playwright for the current thread. */
    public static void closeBrowser() {
        try {
            if (pageTL.get() != null)      { pageTL.get().close();      pageTL.remove(); }
            if (contextTL.get() != null)   { contextTL.get().close();   contextTL.remove(); }
            if (browserTL.get() != null)   { browserTL.get().close();   browserTL.remove(); }
            if (playwrightTL.get() != null){ playwrightTL.get().close(); playwrightTL.remove(); }
            currentViewport.remove();
            log.info("Browser closed for thread {}", Thread.currentThread().getName());
        } catch (Exception e) {
            log.error("Error closing browser", e);
        }
    }

    // ────────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ────────────────────────────────────────────────────────────────────────────

    private static Browser launchBrowser(Playwright playwright) {
        BrowserType.LaunchOptions opts = new BrowserType.LaunchOptions()
                .setHeadless(config.isHeadless());

        if (config.isSlowMo()) {
            opts.setSlowMo(config.getSlowMoMs());
        }

        return switch (config.getBrowser().toLowerCase()) {
            case "firefox" -> playwright.firefox().launch(opts);
            case "webkit"  -> playwright.webkit().launch(opts);
            default        -> playwright.chromium().launch(opts);
        };
    }

    private static BrowserContext createContext(Browser browser, Viewport viewport) {
        Browser.NewContextOptions ctxOpts = new Browser.NewContextOptions()
                .setViewportSize(viewport.getWidth(), viewport.getHeight());

        // Enable video recording if configured
        if (config.isVideoOnFailure()) {
            Path videoDir = Paths.get(config.getReportDir(), "videos");
            videoDir.toFile().mkdirs();
            ctxOpts.setRecordVideoDir(videoDir)
                   .setRecordVideoSize(new RecordVideoSize(viewport.getWidth(), viewport.getHeight()));
        }

        // Emulate touch for mobile/tablet viewports
        if (viewport.getDeviceType() == Viewport.DeviceType.MOBILE ||
            viewport.getDeviceType() == Viewport.DeviceType.MOBILE_LANDSCAPE ||
            viewport.getDeviceType() == Viewport.DeviceType.TABLET ||
            viewport.getDeviceType() == Viewport.DeviceType.TABLET_LANDSCAPE) {
            ctxOpts.setHasTouch(true)
                   .setIsMobile(viewport.getDeviceType() == Viewport.DeviceType.MOBILE ||
                                viewport.getDeviceType() == Viewport.DeviceType.MOBILE_LANDSCAPE);
        }

        return browser.newContext(ctxOpts);
    }
}
