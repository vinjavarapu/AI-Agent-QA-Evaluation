package com.qa.saucedemo.listeners;

import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.qa.saucedemo.driver.DriverManager;
import com.qa.saucedemo.utils.ScreenshotUtils;

import io.qameta.allure.Allure;

/**
 * TestNG listener that provides uniform execution logging and attaches failure evidence to the
 * Allure report.
 *
 * <p>On failure the listener captures a screenshot, the page source and the current URL while the
 * browser is still alive, so a red build is always diagnosable. Test parameters are deliberately
 * not logged, because data-driven scenarios reference credentials.</p>
 */
public class TestListener implements ITestListener, IInvokedMethodListener {

    private static final Logger LOG = LoggerFactory.getLogger(TestListener.class);

    @Override
    public void onStart(ITestContext context) {
        LOG.info("Suite started: {}", context.getName());
    }

    @Override
    public void onTestStart(ITestResult result) {
        LOG.info("RUN  {}", methodName(result));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        LOG.info("PASS {} ({} ms)", methodName(result), durationMillis(result));
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        Throwable cause = result.getThrowable();
        LOG.warn("SKIP {}: {}", methodName(result), cause == null ? "no reason reported" : cause.getMessage());
    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(ITestResult result) {
        LOG.warn("FLAKY {} passed only within the configured success percentage", methodName(result));
    }

    @Override
    public void onTestFailure(ITestResult result) {
        LOG.error("FAIL {} ({} ms)", methodName(result), durationMillis(result), result.getThrowable());
    }

    /**
     * Captures failure evidence while the Allure test case is still open.
     *
     * <p>TestNG delivers {@code afterInvocation} for the test method before the success/failure
     * callbacks, and Allure closes the test case inside those callbacks. Attaching from
     * {@code onTestFailure} is therefore too late: Allure has no current test case by then and drops
     * the attachment with "no test is running".</p>
     *
     * @param method     the invoked method
     * @param testResult the result of that invocation
     */
    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult testResult) {
        if (!method.isTestMethod() || testResult.isSuccess()) {
            return;
        }
        DriverManager.getDriverIfPresent()
                .ifPresent(driver -> attachFailureEvidence(driver, testResult));
    }

    @Override
    public void onFinish(ITestContext context) {
        LOG.info("Suite finished: {} | passed={} failed={} skipped={}", context.getName(),
                context.getPassedTests().size(),
                context.getFailedTests().size(),
                context.getSkippedTests().size());
    }

    private static void attachFailureEvidence(WebDriver driver, ITestResult result) {
        String name = methodName(result);
        try {
            ScreenshotUtils.attachToAllure("Failure screenshot - " + name, ScreenshotUtils.capture(driver));
        } catch (RuntimeException e) {
            LOG.warn("Unable to attach failure screenshot: {}", e.getMessage());
        }
        try {
            Allure.addAttachment("Page source - " + name, "text/html", driver.getPageSource(), ".html");
            Allure.addAttachment("Current URL - " + name, "text/plain", driver.getCurrentUrl());
        } catch (RuntimeException e) {
            LOG.warn("Unable to attach page diagnostics: {}", e.getMessage());
        }
    }

    private static String methodName(ITestResult result) {
        return result.getMethod().getMethodName();
    }

    private static long durationMillis(ITestResult result) {
        return result.getEndMillis() - result.getStartMillis();
    }
}
