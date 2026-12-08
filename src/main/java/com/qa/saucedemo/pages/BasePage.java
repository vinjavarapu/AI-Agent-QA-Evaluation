package com.qa.saucedemo.pages;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.qa.saucedemo.config.ConfigManager;
import com.qa.saucedemo.utils.ElementActions;
import com.qa.saucedemo.utils.WaitUtils;

/**
 * Base class for all page objects.
 *
 * <p>Provides the shared vocabulary (navigation, element interaction, page state) and wires the
 * explicit wait and element action helpers to the driver supplied by the test. Subclasses declare
 * locators and user-intent methods only; assertions belong to the test layer.</p>
 */
public abstract class BasePage {

    private static final Logger LOG = LoggerFactory.getLogger(BasePage.class);

    protected final WebDriver driver;
    protected final WaitUtils wait;
    protected final ElementActions actions;
    protected final ConfigManager config = ConfigManager.getInstance();

    /**
     * @param driver the driver bound to the current test
     */
    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WaitUtils(driver, Duration.ofSeconds(config.explicitWaitTimeoutSeconds()));
        this.actions = new ElementActions(driver, wait);
    }

    /**
     * Indicates whether the browser is currently showing this page.
     *
     * @return {@code true} when the page's identifying element is displayed
     */
    public abstract boolean isLoaded();

    /**
     * Returns the current browser URL.
     *
     * @return the absolute URL
     */
    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    /**
     * Returns the current document title.
     *
     * @return the page title
     */
    public String getPageTitle() {
        return driver.getTitle();
    }

    /**
     * Returns the current page HTML, used for diagnostics and security assertions.
     *
     * @return the page source
     */
    public String getPageSource() {
        return driver.getPageSource();
    }

    /**
     * Navigates the browser to an absolute URL.
     *
     * @param url target URL
     */
    protected void openUrl(String url) {
        LOG.info("Navigating to {}", url);
        driver.get(url);
    }

    /**
     * Waits for an element to be clickable and clicks it.
     *
     * @param locator element locator
     */
    protected void click(By locator) {
        actions.click(locator);
    }

    /**
     * Waits for an element to be visible, clears it and types the supplied text.
     *
     * @param locator element locator
     * @param text    text to enter
     */
    protected void type(By locator, String text) {
        actions.type(locator, text);
    }

    /**
     * Waits for an element and returns its trimmed text.
     *
     * @param locator element locator
     * @return the element text
     */
    protected String text(By locator) {
        return actions.getText(locator);
    }

    /**
     * Waits for an element and returns one of its attributes.
     *
     * @param locator   element locator
     * @param attribute attribute name
     * @return the attribute value
     */
    protected String attribute(By locator, String attribute) {
        return actions.getAttribute(locator, attribute);
    }

    /**
     * Checks whether an element is currently displayed without waiting.
     *
     * @param locator element locator
     * @return {@code true} when the element is displayed
     */
    protected boolean isDisplayed(By locator) {
        return actions.isDisplayed(locator);
    }

    /**
     * Waits until an element is visible.
     *
     * @param locator element locator
     */
    protected void waitForVisible(By locator) {
        wait.visible(locator);
    }
}
