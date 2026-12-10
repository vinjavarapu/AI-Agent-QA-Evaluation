package com.qa.saucedemo.utils;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Central place for every explicit wait in the framework.
 *
 * <p>Implicit waits are deliberately disabled in {@link com.qa.saucedemo.driver.DriverFactory};
 * mixing implicit and explicit waits produces unpredictable timeouts. Conditions are expressed
 * as lambdas rather than {@code ExpectedConditions} so behaviour stays stable across Selenium
 * releases and stale elements are retried transparently.</p>
 */
public final class WaitUtils {

    private static final Duration POLLING_INTERVAL = Duration.ofMillis(250);

    private final WebDriver driver;
    private final Duration timeout;

    /**
     * @param driver  the driver used to evaluate conditions
     * @param timeout maximum time to wait for each condition
     */
    public WaitUtils(WebDriver driver, Duration timeout) {
        this.driver = driver;
        this.timeout = timeout;
    }

    /**
     * Waits until an element is present in the DOM and visible.
     *
     * @param locator element locator
     * @return the visible element
     * @throws org.openqa.selenium.TimeoutException if the element does not become visible in time
     */
    public WebElement visible(By locator) {
        return until(d -> {
            WebElement element = findOnce(d, locator);
            return element != null && element.isDisplayed() ? element : null;
        });
    }

    /**
     * Waits until an element is present in the DOM, regardless of visibility.
     *
     * @param locator element locator
     * @return the located element
     * @throws org.openqa.selenium.TimeoutException if the element does not appear in time
     */
    public WebElement present(By locator) {
        return until(d -> findOnce(d, locator));
    }

    /**
     * Waits until an element is visible and enabled, that is, ready to receive a click.
     *
     * @param locator element locator
     * @return the clickable element
     * @throws org.openqa.selenium.TimeoutException if the element never becomes clickable
     */
    public WebElement clickable(By locator) {
        return until(d -> {
            WebElement element = findOnce(d, locator);
            return element != null && element.isDisplayed() && element.isEnabled() ? element : null;
        });
    }

    /**
     * Waits until an element is absent from the DOM or no longer visible.
     *
     * @param locator element locator
     * @return {@code true} once the element is gone
     * @throws org.openqa.selenium.TimeoutException if the element is still present after the timeout
     */
    public boolean invisible(By locator) {
        return until(d -> findOnce(d, locator) == null);
    }

    /**
     * Waits until the current URL contains the given fragment.
     *
     * @param fragment expected URL fragment
     * @return {@code true} once the fragment is present
     * @throws org.openqa.selenium.TimeoutException if the URL does not change in time
     */
    public boolean urlContains(String fragment) {
        return until(d -> d.getCurrentUrl().contains(fragment));
    }

    /**
     * Waits until an element attribute equals the expected value.
     *
     * @param locator   element locator
     * @param attribute attribute name
     * @param expected  expected attribute value
     * @return {@code true} once the attribute matches
     * @throws org.openqa.selenium.TimeoutException if the attribute never matches
     */
    public boolean attributeEquals(By locator, String attribute, String expected) {
        return until(d -> {
            WebElement element = findOnce(d, locator);
            return element != null && expected.equals(element.getAttribute(attribute));
        });
    }

    /**
     * Waits until an element is visible and has stopped moving.
     *
     * <p>A sidebar that slides in reports {@link WebElement#isDisplayed()} while it is still
     * travelling, so a click dispatched at that moment can land beside the element and be lost
     * without any error. This condition returns the element only once its bounding box is identical
     * on two consecutive polls, which is what makes the following click reliable.</p>
     *
     * @param locator element locator
     * @return the element, settled at its final position
     * @throws org.openqa.selenium.TimeoutException if the element never settles
     */
    public WebElement stable(By locator) {
        AtomicReference<Rectangle> previous = new AtomicReference<>();
        return until(d -> {
            WebElement element = findOnce(d, locator);
            if (element == null || !element.isDisplayed()) {
                previous.set(null);
                return null;
            }
            Rectangle current = element.getRect();
            return current.equals(previous.getAndSet(current)) ? element : null;
        });
    }

    /**
     * Waits until at least one matching element is present and returns all matches.
     *
     * <p>Reading a collection without this guard can return an empty or partial result while the
     * page is still rendering, which surfaces as a flaky count rather than a timeout.</p>
     *
     * @param locator element locator
     * @return the located elements, never empty
     * @throws org.openqa.selenium.TimeoutException if no element appears in time
     */
    public List<WebElement> allPresent(By locator) {
        return until(d -> {
            List<WebElement> found = d.findElements(locator);
            return found.isEmpty() ? null : found;
        });
    }

    private <T> T until(Function<WebDriver, T> condition) {
        return new FluentWait<>(driver)
                .withTimeout(timeout)
                .pollingEvery(POLLING_INTERVAL)
                .ignoring(NoSuchElementException.class)
                .ignoring(StaleElementReferenceException.class)
                .until(condition);
    }

    private static WebElement findOnce(WebDriver driver, By locator) {
        try {
            List<WebElement> found = driver.findElements(locator);
            return found.isEmpty() ? null : found.get(0);
        } catch (StaleElementReferenceException e) {
            return null;
        }
    }
}
