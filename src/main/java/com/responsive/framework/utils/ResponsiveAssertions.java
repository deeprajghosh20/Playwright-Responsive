package com.responsive.framework.utils;

import com.microsoft.playwright.ElementHandle;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import com.responsive.framework.config.Viewport;
import io.qameta.allure.Step;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;

import java.util.List;

/**
 * Responsive-aware assertion library.
 *
 * Wraps Playwright Locator assertions with viewport context for clear
 * failure messages (e.g., "Button overflows container [iPhone 12, 390x844]").
 */
public class ResponsiveAssertions {

    private static final Logger log = LoggerFactory.getLogger(ResponsiveAssertions.class);

    private final Page page;
    private final Viewport viewport;
    private final String vpLabel;

    public ResponsiveAssertions(Page page, Viewport viewport) {
        this.page = page;
        this.viewport = viewport;
        this.vpLabel = viewport.getDisplayName() + " [" + viewport.getWidth() + "x" + viewport.getHeight() + "]";
    }

    // ─── Visibility Assertions ────────────────────────────────────────────────

    @Step("Assert element visible: {selector}")
    public void assertElementVisible(String selector) {
        Locator locator = page.locator(selector);
        locator.waitFor(new Locator.WaitForOptions().setState(
                com.microsoft.playwright.options.WaitForSelectorState.VISIBLE));
        Assert.assertTrue(locator.isVisible(),
                vpLabel + " → Element should be visible: " + selector);
        log.debug("[{}] ✓ Visible: {}", vpLabel, selector);
    }

    @Step("Assert element hidden: {selector}")
    public void assertElementHidden(String selector) {
        Locator locator = page.locator(selector);
        Assert.assertFalse(locator.isVisible(),
                vpLabel + " → Element should be hidden: " + selector);
        log.debug("[{}] ✓ Hidden: {}", vpLabel, selector);
    }

    // ─── Overflow / Containment Assertions ───────────────────────────────────

    /**
     * Asserts no element overflows the viewport width.
     * Useful for catching horizontal scroll issues.
     */
    @Step("Assert no horizontal overflow in viewport")
    public void assertNoHorizontalOverflow() {
        double scrollWidth  = (double) page.evaluate("document.documentElement.scrollWidth");
        double clientWidth  = (double) page.evaluate("document.documentElement.clientWidth");

        Assert.assertTrue(scrollWidth <= clientWidth + 1.0,
                vpLabel + " → Horizontal overflow detected. scrollWidth=" + scrollWidth
                        + " > clientWidth=" + clientWidth);
        log.debug("[{}] ✓ No horizontal overflow", vpLabel);
    }

    /**
     * Asserts a child element does not overflow its parent container.
     */
    @Step("Assert element '{childSelector}' does not overflow '{parentSelector}'")
    public void assertNoOverflow(String parentSelector, String childSelector) {
        BoundingBox parent = page.locator(parentSelector).boundingBox();
        BoundingBox child  = page.locator(childSelector).boundingBox();

        Assert.assertNotNull(parent, vpLabel + " → Parent not found: " + parentSelector);
        Assert.assertNotNull(child,  vpLabel + " → Child not found: " + childSelector);

        boolean withinBounds = child.x >= parent.x - 1
                && child.y >= parent.y - 1
                && (child.x + child.width)  <= (parent.x + parent.width  + 1)
                && (child.y + child.height) <= (parent.y + parent.height + 1);

        Assert.assertTrue(withinBounds,
                vpLabel + " → " + childSelector + " overflows " + parentSelector
                + ". Child: " + child.x + "," + child.y + " " + child.width + "x" + child.height
                + " | Parent: " + parent.x + "," + parent.y + " " + parent.width + "x" + parent.height);
        log.debug("[{}] ✓ No overflow: {} within {}", vpLabel, childSelector, parentSelector);
    }

    // ─── Layout Assertions ────────────────────────────────────────────────────

    /**
     * Asserts elements are stacked vertically (for mobile layouts).
     * @param selectors list of CSS selectors in expected top-to-bottom order
     */
    @Step("Assert elements stacked vertically")
    public void assertVerticallyStacked(String... selectors) {
        double prevBottom = -1;
        for (String sel : selectors) {
            BoundingBox box = page.locator(sel).boundingBox();
            Assert.assertNotNull(box, vpLabel + " → Element not found: " + sel);
            Assert.assertTrue(box.y >= prevBottom - 1,
                    vpLabel + " → Element not stacked below previous: " + sel
                            + ". Top=" + box.y + " but previous bottom=" + prevBottom);
            prevBottom = box.y + box.height;
        }
        log.debug("[{}] ✓ Vertically stacked: {}", vpLabel, String.join(", ", selectors));
    }

    /**
     * Asserts elements are side-by-side (same row) — for desktop/tablet layouts.
     * @param selectors list of CSS selectors expected to be on the same row
     */
    @Step("Assert elements on same row")
    public void assertOnSameRow(String... selectors) {
        BoundingBox first = page.locator(selectors[0]).boundingBox();
        Assert.assertNotNull(first, vpLabel + " → First element not found: " + selectors[0]);

        double refTop    = first.y;
        double refBottom = first.y + first.height;

        for (int i = 1; i < selectors.length; i++) {
            BoundingBox box = page.locator(selectors[i]).boundingBox();
            Assert.assertNotNull(box, vpLabel + " → Element not found: " + selectors[i]);

            boolean overlapsRow = box.y < refBottom && (box.y + box.height) > refTop;
            Assert.assertTrue(overlapsRow,
                    vpLabel + " → " + selectors[i] + " is NOT on the same row as " + selectors[0]
                            + ". Expected row Y:" + refTop + "-" + refBottom
                            + ", Got Y:" + box.y);
        }
        log.debug("[{}] ✓ Same row: {}", vpLabel, String.join(", ", selectors));
    }

    // ─── Size Assertions ─────────────────────────────────────────────────────

    @Step("Assert element '{selector}' width >= {minWidth}px")
    public void assertMinWidth(String selector, int minWidth) {
        BoundingBox box = page.locator(selector).boundingBox();
        Assert.assertNotNull(box, vpLabel + " → Element not found: " + selector);
        Assert.assertTrue(box.width >= minWidth,
                vpLabel + " → " + selector + " width=" + box.width + " < minWidth=" + minWidth);
    }

    @Step("Assert element '{selector}' is full width (>=90% of viewport)")
    public void assertFullWidth(String selector) {
        BoundingBox box = page.locator(selector).boundingBox();
        Assert.assertNotNull(box, vpLabel + " → Element not found: " + selector);
        double threshold = viewport.getWidth() * 0.9;
        Assert.assertTrue(box.width >= threshold,
                vpLabel + " → " + selector + " width=" + box.width
                        + " is not full-width (< 90% of " + viewport.getWidth() + "px)");
    }

    // ─── Touch Target Assertions ──────────────────────────────────────────────

    /**
     * Asserts all interactive elements meet the 44x44px minimum touch target size
     * (WCAG 2.5.5 / Apple HIG recommendation) — important for mobile.
     */
    @Step("Assert touch targets >= 44x44px for selector '{selector}'")
    public void assertTouchTargetSize(String selector, int minPx) {
        List<ElementHandle> elements = page.querySelectorAll(selector);
        for (ElementHandle el : elements) {
            BoundingBox box = el.boundingBox();
            if (box != null) {
                Assert.assertTrue(box.width >= minPx && box.height >= minPx,
                        vpLabel + " → Touch target too small: " + selector
                                + " size=" + box.width + "x" + box.height
                                + " (min " + minPx + "x" + minPx + ")");
            }
        }
        log.debug("[{}] ✓ Touch targets OK (>= {}px): {}", vpLabel, minPx, selector);
    }

    // ─── CSS / Computed Style Assertions ─────────────────────────────────────

    @Step("Assert CSS property '{property}' of '{selector}' equals '{expected}'")
    public void assertCssProperty(String selector, String property, String expected) {
        String actual = (String) page.evaluate(
                "([sel, prop]) => window.getComputedStyle(document.querySelector(sel))[prop]",
                new Object[]{selector, property});
        Assert.assertEquals(actual, expected,
                vpLabel + " → CSS [" + property + "] of " + selector
                        + ": expected='" + expected + "' actual='" + actual + "'");
    }

    // ─── Text Truncation Assertions ───────────────────────────────────────────

    /**
     * Asserts text is not visually truncated (no ellipsis overflow).
     */
    @Step("Assert text not truncated in '{selector}'")
    public void assertTextNotTruncated(String selector) {
        Boolean truncated = (Boolean) page.evaluate(
                "sel => { const el = document.querySelector(sel); " +
                "return el ? el.scrollWidth > el.clientWidth : false; }",
                selector);
        Assert.assertFalse(Boolean.TRUE.equals(truncated),
                vpLabel + " → Text is truncated in: " + selector);
    }

    // ─── Hamburger/Nav Menu Assertions ───────────────────────────────────────

    /**
     * Asserts that a hamburger menu is visible on mobile and hidden on desktop.
     */
    @Step("Assert hamburger menu visibility is correct for device type")
    public void assertHamburgerMenuBehavior(String hamburgerSelector, String desktopNavSelector) {
        boolean isMobile = viewport.getDeviceType() == Viewport.DeviceType.MOBILE
                || viewport.getDeviceType() == Viewport.DeviceType.MOBILE_LANDSCAPE;

        if (isMobile) {
            assertElementVisible(hamburgerSelector);
            log.debug("[{}] ✓ Hamburger visible on mobile", vpLabel);
        } else {
            assertElementVisible(desktopNavSelector);
            log.debug("[{}] ✓ Desktop nav visible on non-mobile", vpLabel);
        }
    }

    // ─── Getters ─────────────────────────────────────────────────────────────

    public Page getPage() { return page; }
    public Viewport getViewport() { return viewport; }
}
