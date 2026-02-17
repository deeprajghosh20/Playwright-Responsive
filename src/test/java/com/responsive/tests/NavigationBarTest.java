package com.responsive.tests;

import com.responsive.framework.config.Viewport;
import com.responsive.framework.tests.BaseTest;
import com.responsive.framework.utils.ViewportDataProvider;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

/**
 * Example: Navigation Bar responsive tests.
 *
 * Tests that:
 *   - Mobile: hamburger menu is visible, desktop nav is hidden
 *   - Desktop: full nav is visible, hamburger is hidden
 *   - No horizontal overflow on any viewport
 *   - Logo is always visible
 */
@Epic("Responsive UI")
@Feature("Navigation Bar")
public class NavigationBarTest extends BaseTest {

    // Selectors — update these to match your actual app
    private static final String HAMBURGER_MENU     = ".hamburger-menu, [data-testid='mobile-menu-btn']";
    private static final String DESKTOP_NAV        = "nav.desktop-nav, nav.main-navigation";
    private static final String LOGO               = "header .logo, header img.site-logo";
    private static final String NAV_LINKS          = "nav a";
    private static final String HEADER             = "header, .header";

    @Test(dataProvider = "coreViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Verify the hamburger menu is shown on mobile and hidden on desktop")
    @Story("Hamburger Menu")
    public void testHamburgerMenuVisibility(Viewport viewport) {
        // Override the viewport set by TestNG parameter
        page = com.responsive.framework.utils.BrowserManager.initBrowser(viewport);
        assertions = new com.responsive.framework.utils.ResponsiveAssertions(page, viewport);

        navigateToBase();

        // Smart assertion — auto-adapts based on viewport type
        assertions.assertHamburgerMenuBehavior(HAMBURGER_MENU, DESKTOP_NAV);
    }

    @Test(dataProvider = "allViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Logo must be visible on every viewport")
    @Story("Logo Visibility")
    public void testLogoAlwaysVisible(Viewport viewport) {
        page = com.responsive.framework.utils.BrowserManager.initBrowser(viewport);
        assertions = new com.responsive.framework.utils.ResponsiveAssertions(page, viewport);

        navigateToBase();
        assertions.assertElementVisible(LOGO);
    }

    @Test(dataProvider = "coreViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("No horizontal scrollbar / overflow on any viewport")
    @Story("No Overflow")
    public void testNoHorizontalOverflow(Viewport viewport) {
        page = com.responsive.framework.utils.BrowserManager.initBrowser(viewport);
        assertions = new com.responsive.framework.utils.ResponsiveAssertions(page, viewport);

        navigateToBase();
        assertions.assertNoHorizontalOverflow();
    }

    @Test(dataProvider = "mobileViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Header must be full-width on mobile")
    @Story("Mobile Layout")
    public void testHeaderFullWidthOnMobile(Viewport viewport) {
        page = com.responsive.framework.utils.BrowserManager.initBrowser(viewport);
        assertions = new com.responsive.framework.utils.ResponsiveAssertions(page, viewport);

        navigateToBase();
        assertions.assertFullWidth(HEADER);
    }

    @Test(dataProvider = "mobileViewports", dataProviderClass = ViewportDataProvider.class)
    @Description("Nav links must meet 44x44px touch target size on mobile")
    @Story("Touch Targets")
    public void testNavLinkTouchTargets(Viewport viewport) {
        page = com.responsive.framework.utils.BrowserManager.initBrowser(viewport);
        assertions = new com.responsive.framework.utils.ResponsiveAssertions(page, viewport);

        navigateToBase();
        assertions.assertTouchTargetSize(NAV_LINKS, 44);
    }
}
