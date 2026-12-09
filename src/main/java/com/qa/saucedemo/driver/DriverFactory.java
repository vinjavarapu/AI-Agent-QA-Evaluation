package com.qa.saucedemo.driver;

import java.time.Duration;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.qa.saucedemo.config.ConfigManager;

/**
 * Creates {@link WebDriver} instances from external configuration.
 *
 * <p>Driver binaries are resolved by Selenium Manager (Selenium 4.6+), so no additional driver
 * management dependency is required. Browser selection, headless mode, an optional browser
 * binary path and extra arguments are all driven by {@link ConfigManager}.</p>
 */
public final class DriverFactory {

    private static final Logger LOG = LoggerFactory.getLogger(DriverFactory.class);

    private DriverFactory() {
    }

    /**
     * Creates and configures a driver for the browser declared in configuration.
     *
     * @return a ready-to-use driver with implicit wait disabled and explicit timeouts applied
     */
    public static WebDriver createDriver() {
        ConfigManager config = ConfigManager.getInstance();
        BrowserType browser = BrowserType.from(config.browser());
        boolean headless = config.headless();

        LOG.info("Launching {} (headless={})", browser, headless);

        WebDriver driver = switch (browser) {
            case CHROME -> new ChromeDriver(chromeOptions(headless));
            case FIREFOX -> new FirefoxDriver(firefoxOptions(headless));
            case EDGE -> new EdgeDriver(edgeOptions(headless));
        };

        applyTimeouts(driver, config);
        return driver;
    }

    private static ChromeOptions chromeOptions(boolean headless) {
        ConfigManager config = ConfigManager.getInstance();
        ChromeOptions options = new ChromeOptions();
        if (headless) {
            options.addArguments("--headless");
            options.addArguments("--window-size=1920,1080");
        }
        if (config.getBoolean("browser.no.sandbox", true)) {
            options.addArguments("--no-sandbox");
        }
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments(extraArguments());
        String binary = config.get("browser.chrome.binary", "");
        if (!binary.isBlank()) {
            options.setBinary(binary);
        }
        return options;
    }

    private static FirefoxOptions firefoxOptions(boolean headless) {
        ConfigManager config = ConfigManager.getInstance();
        FirefoxOptions options = new FirefoxOptions();
        if (headless) {
            options.addArguments("-headless");
            options.addArguments("--width=1920");
            options.addArguments("--height=1080");
        }
        options.addArguments(extraArguments());
        String binary = config.get("browser.firefox.binary", "");
        if (!binary.isBlank()) {
            options.setBinary(binary);
        }
        return options;
    }

    private static EdgeOptions edgeOptions(boolean headless) {
        ConfigManager config = ConfigManager.getInstance();
        EdgeOptions options = new EdgeOptions();
        if (headless) {
            options.addArguments("--headless");
            options.addArguments("--window-size=1920,1080");
        }
        if (config.getBoolean("browser.no.sandbox", true)) {
            options.addArguments("--no-sandbox");
        }
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments(extraArguments());
        String binary = config.get("browser.edge.binary", "");
        if (!binary.isBlank()) {
            options.setBinary(binary);
        }
        return options;
    }

    private static String[] extraArguments() {
        String raw = ConfigManager.getInstance().get("browser.arguments", "");
        return raw.isBlank() ? new String[0] : raw.split("\\s*,\\s*");
    }

    private static void applyTimeouts(WebDriver driver, ConfigManager config) {
        driver.manage().timeouts()
                .implicitlyWait(Duration.ZERO)
                .pageLoadTimeout(Duration.ofSeconds(config.pageLoadTimeoutSeconds()))
                .scriptTimeout(Duration.ofSeconds(config.explicitWaitTimeoutSeconds()));
    }
}
