package com.qa.saucedemo.utils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.qameta.allure.Allure;

/**
 * Captures browser screenshots and publishes them as test evidence.
 *
 * <p>Screenshots are written to {@code target/screenshots} for local debugging and attached to
 * the Allure report as base64 content so the report stays self-contained when shared.</p>
 */
public final class ScreenshotUtils {

    private static final Logger LOG = LoggerFactory.getLogger(ScreenshotUtils.class);
    private static final Path SCREENSHOT_DIRECTORY = Path.of("target", "screenshots");
    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private ScreenshotUtils() {
    }

    /**
     * Captures a PNG screenshot of the current browser viewport.
     *
     * @param driver the active driver
     * @return the PNG bytes, or {@code null} when capture is not possible
     */
    public static byte[] capture(WebDriver driver) {
        if (!(driver instanceof TakesScreenshot screenshotCapable)) {
            LOG.warn("Driver {} does not support screenshots", driver.getClass().getSimpleName());
            return null;
        }
        try {
            byte[] png = screenshotCapable.getScreenshotAs(OutputType.BYTES);
            saveToDisk(png);
            return png;
        } catch (WebDriverException e) {
            LOG.warn("Unable to capture screenshot: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Attaches a screenshot to the current Allure test result.
     *
     * @param attachmentName display name used in the report
     * @param png            PNG bytes, ignored when {@code null}
     */
    public static void attachToAllure(String attachmentName, byte[] png) {
        if (png == null) {
            return;
        }
        Allure.addAttachment(attachmentName, "image/png", new ByteArrayInputStream(png), "png");
    }

    private static void saveToDisk(byte[] png) {
        try {
            Files.createDirectories(SCREENSHOT_DIRECTORY);
            String fileName = "screenshot-" + LocalDateTime.now().format(FILE_TIMESTAMP)
                    + "-" + Thread.currentThread().threadId() + ".png";
            Path target = SCREENSHOT_DIRECTORY.resolve(fileName);
            Files.write(target, png);
            LOG.info("Screenshot saved to {}", target.toAbsolutePath());
        } catch (IOException e) {
            LOG.warn("Unable to save screenshot to disk: {}", e.getMessage());
        }
    }
}
