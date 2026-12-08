package com.qa.saucedemo.tests;

import java.lang.reflect.Method;

import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import org.testng.annotations.Listeners;

import com.qa.saucedemo.config.ConfigManager;
import com.qa.saucedemo.driver.DriverManager;
import com.qa.saucedemo.listeners.TestListener;
import com.qa.saucedemo.reporting.AllureEnvironmentWriter;

/**
 * Common lifecycle for every UI test.
 *
 * <p>A fresh browser is created before each test method and always terminated afterwards, which
 * keeps tests independent and order-insensitive. Driver creation and teardown are the only
 * responsibilities of this class; page state belongs to page objects and assertions belong to the
 * individual tests.</p>
 */
@Listeners(TestListener.class)
public abstract class BaseTest {

    private static final Logger LOG = LoggerFactory.getLogger(BaseTest.class);

    /**
     * Returns the shared configuration.
     *
     * @return the configuration singleton
     */
    protected ConfigManager config() {
        return ConfigManager.getInstance();
    }

    /**
     * Returns the driver bound to the current test thread.
     *
     * @return the active driver
     */
    protected WebDriver driver() {
        return DriverManager.getDriver();
    }

    /**
     * Publishes environment metadata once per suite and logs the effective configuration.
     */
    @BeforeSuite(alwaysRun = true)
    public void beforeSuite() {
        AllureEnvironmentWriter.write();
        LOG.info("Suite starting | baseUrl={} browser={} headless={}",
                config().baseUrl(), config().browser(), config().headless());
    }

    /**
     * Creates a fresh browser for the test that is about to run.
     *
     * @param method the test method being executed
     */
    @BeforeMethod(alwaysRun = true)
    public void beforeMethod(Method method) {
        LOG.info("=== START: {} ===", method.getName());
        DriverManager.initDriver();
    }

    /**
     * Terminates the browser created for the completed test.
     */
    @AfterMethod(alwaysRun = true)
    public void afterMethod() {
        DriverManager.quitDriver();
    }

    /**
     * Normalises a URL for comparison by removing trailing slashes.
     *
     * @param url URL to normalise; {@code null} is treated as an empty string
     * @return the normalised URL
     */
    protected static String normalizeUrl(String url) {
        return url == null ? "" : url.replaceAll("/+$", "");
    }
}
