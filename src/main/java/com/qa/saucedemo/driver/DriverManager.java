package com.qa.saucedemo.driver;

import java.util.Optional;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Owns the {@link WebDriver} lifecycle for the current thread.
 *
 * <p>A {@link ThreadLocal} holder keeps drivers isolated when TestNG executes methods in
 * parallel, while still allowing a single driver per test to be shared by every page object
 * involved in that test.</p>
 */
public final class DriverManager {

    private static final Logger LOG = LoggerFactory.getLogger(DriverManager.class);
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() {
    }

    /**
     * Creates a driver for the current thread and binds it to that thread.
     *
     * @throws IllegalStateException if a driver is already bound to the current thread
     */
    public static void initDriver() {
        if (DRIVER.get() != null) {
            throw new IllegalStateException("A WebDriver is already active on thread " + Thread.currentThread().getName() + ".");
        }
        DRIVER.set(DriverFactory.createDriver());
    }

    /**
     * Returns the driver bound to the current thread.
     *
     * @return the active driver
     * @throws IllegalStateException if no driver has been initialised on this thread
     */
    public static WebDriver getDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("No WebDriver is bound to thread " + Thread.currentThread().getName()
                    + ". Call DriverManager.initDriver() first.");
        }
        return driver;
    }

    /**
     * Returns the driver bound to the current thread without throwing when absent.
     *
     * <p>Used by listeners that must stay safe when setup fails before a driver exists.</p>
     *
     * @return the active driver, or empty when none exists
     */
    public static Optional<WebDriver> getDriverIfPresent() {
        return Optional.ofNullable(DRIVER.get());
    }

    /**
     * Quits the driver bound to the current thread and releases the thread-local reference.
     *
     * <p>Quit failures are logged rather than propagated so that a broken browser session never
     * masks the outcome of the test itself.</p>
     */
    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            return;
        }
        try {
            driver.quit();
        } catch (WebDriverException e) {
            LOG.warn("Failed to quit WebDriver cleanly: {}", e.getMessage());
        } finally {
            DRIVER.remove();
        }
    }
}
