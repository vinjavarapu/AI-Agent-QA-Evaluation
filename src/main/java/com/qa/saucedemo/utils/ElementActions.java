package com.qa.saucedemo.utils;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reusable, wait-aware element interactions shared by every page object.
 *
 * <p>Each mutating action first waits for the element to reach the required state, so page
 * objects never need to synchronise manually and never fall back to fixed sleeps.</p>
 */
public final class ElementActions {

    private static final Logger LOG = LoggerFactory.getLogger(ElementActions.class);

    private final WebDriver driver;
    private final WaitUtils wait;

    /**
     * @param driver the driver used to inspect the page
     * @param wait   the explicit wait helper bound to the same driver
     */
    public ElementActions(WebDriver driver, WaitUtils wait) {
        this.driver = driver;
        this.wait = wait;
    }

    /**
     * Waits until the element is clickable and clicks it.
     *
     * @param locator element locator
     */
    public void click(By locator) {
        LOG.debug("Clicking {}", locator);
        wait.clickable(locator).click();
    }

    /**
     * Waits until the element is visible, clears it and types the supplied text.
     *
     * @param locator element locator
     * @param text    text to enter; may be empty to simulate a blank field
     */
    public void type(By locator, String text) {
        LOG.debug("Typing {} character(s) into {}", text.length(), locator);
        WebElement element = wait.visible(locator);
        element.clear();
        element.sendKeys(text);
    }

    /**
     * Returns the trimmed visible text of an element.
     *
     * @param locator element locator
     * @return the element text
     */
    public String getText(By locator) {
        return wait.visible(locator).getText().trim();
    }

    /**
     * Returns an attribute of an element once it is present in the DOM.
     *
     * @param locator   element locator
     * @param attribute attribute name
     * @return the attribute value, or {@code null} when the attribute is absent
     */
    public String getAttribute(By locator, String attribute) {
        return wait.present(locator).getAttribute(attribute);
    }

    /**
     * Checks visibility without waiting, for use in assertions and branching.
     *
     * @param locator element locator
     * @return {@code true} when at least one matching element is displayed
     */
    public boolean isDisplayed(By locator) {
        try {
            return driver.findElements(locator).stream().findFirst().map(WebElement::isDisplayed).orElse(false);
        } catch (StaleElementReferenceException e) {
            return false;
        }
    }

    /**
     * Checks presence in the DOM without waiting.
     *
     * @param locator element locator
     * @return {@code true} when at least one matching element exists
     */
    public boolean isPresent(By locator) {
        return !driver.findElements(locator).isEmpty();
    }
}
