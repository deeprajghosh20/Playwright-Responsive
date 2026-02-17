package com.responsive.tests;

import com.responsive.framework.config.Viewport;
import com.responsive.framework.tests.BaseTest;
import com.responsive.framework.utils.BrowserManager;
import com.responsive.framework.utils.ResponsiveAssertions;
import com.responsive.framework.utils.ViewportDataProvider;
import io.qameta.allure.*;
import org.testng.annotations.Test;

/**
 * Example: Homepage layout responsive tests.
 *
 * Demonstrates:
 *   - Column layout changes (1 col mobile → 3 col desktop)
 *   - Hero section rendering
 *   - Footer layout
 *   - Font / text visibility
 */
@Epic("Responsive UI")
@Feature("Homepage Layout")
public class HomepageLayoutTest extends BaseTest {

    // Update selectors to match your application
    private static final String HERO_SECTION     = ".hero, [data-testid='hero']";
    private static final String HERO_TITLE       = ".hero h1, .hero-title";
    private static final String HERO_CTA_BUTTON  = ".hero .cta-button, .hero a.button";
    private static final String FEATURE_CARDS    = ".features-grid .card, .feature-card";
    private static final String FEATURE_CARD_1   = ".features-grid .card:nth-child(1)";
    private static final String FEATURE_CARD_2   = ".features-grid .card:nth-child(2)";
    private static final String FEATURE_CARD_3   = ".features-grid .card:nth-child(3)";
    private static final String FOOTER           = "footer";
    private static final String FOOTER_LOGO      = "footer .logo";
    private static final String FOOTER_LINKS_COL1 = "footer .links-col:nth-child(1)";
    private static final String FOOTER_LINKS_COL2 = "footer .links-col:nth-child(2)";

    @Test(dataProvider = "coreViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Hero section is visible and title is readable on all viewports")
    @Story("Hero Section")
    public void testHeroVisibility(Viewport viewport) {
        initForViewport(viewport);
        navigateToBase();

        assertions.assertElementVisible(HERO_SECTION);
        assertions.assertElementVisible(HERO_TITLE);
        assertions.assertTextNotTruncated(HERO_TITLE);
        assertions.assertElementVisible(HERO_CTA_BUTTON);
    }

    @Test(dataProvider = "coreViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Hero CTA button meets minimum touch target size")
    @Story("Touch Accessibility")
    public void testHeroCtaTouchTarget(Viewport viewport) {
        initForViewport(viewport);
        navigateToBase();
        assertions.assertTouchTargetSize(HERO_CTA_BUTTON, 44);
    }

    @Test(dataProvider = "mobileViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Feature cards stack vertically on mobile")
    @Story("Feature Cards — Mobile Layout")
    public void testFeatureCardsStackOnMobile(Viewport viewport) {
        initForViewport(viewport);
        navigateToBase();

        // On mobile, cards should be stacked one below the other
        assertions.assertVerticallyStacked(
                FEATURE_CARD_1,
                FEATURE_CARD_2,
                FEATURE_CARD_3
        );
    }

    @Test(dataProvider = "desktopViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Feature cards appear side-by-side on desktop")
    @Story("Feature Cards — Desktop Layout")
    public void testFeatureCardsInRowOnDesktop(Viewport viewport) {
        initForViewport(viewport);
        navigateToBase();

        // On desktop, cards should be in the same horizontal row
        assertions.assertOnSameRow(
                FEATURE_CARD_1,
                FEATURE_CARD_2,
                FEATURE_CARD_3
        );
    }

    @Test(dataProvider = "allViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("No horizontal overflow on homepage for any viewport")
    @Story("No Overflow")
    public void testNoHorizontalOverflow(Viewport viewport) {
        initForViewport(viewport);
        navigateToBase();
        assertions.assertNoHorizontalOverflow();
    }

    @Test(dataProvider = "mobileViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Footer links stack vertically on mobile")
    @Story("Footer — Mobile Layout")
    public void testFooterStacksOnMobile(Viewport viewport) {
        initForViewport(viewport);
        navigateToBase();

        assertions.assertElementVisible(FOOTER);
        assertions.assertVerticallyStacked(FOOTER_LOGO, FOOTER_LINKS_COL1, FOOTER_LINKS_COL2);
    }

    @Test(dataProvider = "desktopViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Footer columns appear side by side on desktop")
    @Story("Footer — Desktop Layout")
    public void testFooterColumnsOnDesktop(Viewport viewport) {
        initForViewport(viewport);
        navigateToBase();

        assertions.assertOnSameRow(FOOTER_LINKS_COL1, FOOTER_LINKS_COL2);
    }

    // ─── Helper ──────────────────────────────────────────────────────────────

    private void initForViewport(Viewport viewport) {
        // When using DataProvider, re-init browser for the given viewport
        BrowserManager.closeBrowser();
        page = BrowserManager.initBrowser(viewport);
        assertions = new ResponsiveAssertions(page, viewport);
        currentViewport = viewport;
    }
}
