package com.qa.saucedemo.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import io.qameta.allure.Allure;
import io.qameta.allure.Step;

/**
 * Page object for the SauceDemo login screen.
 *
 * <p>Exposes user-intent methods only. Every method that changes page state waits explicitly for
 * the resulting state, so tests never need to synchronise.</p>
 */
public class LoginPage extends BasePage {

    private static final By USERNAME_INPUT = By.cssSelector("[data-test='username']");
    private static final By PASSWORD_INPUT = By.cssSelector("[data-test='password']");
    private static final By LOGIN_BUTTON = By.cssSelector("[data-test='login-button']");
    private static final By ERROR_MESSAGE = By.cssSelector("[data-test='error']");

    /**
     * @param driver the driver bound to the current test
     */
    public LoginPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Opens the login page and waits until it is ready for input.
     *
     * @return this page object
     */
    @Step("Open the login page")
    public LoginPage open() {
        openUrl(config.baseUrl());
        waitForVisible(LOGIN_BUTTON);
        return this;
    }

    /**
     * Types a username into the username field.
     *
     * @param username value to enter; an empty string simulates a blank field
     * @return this page object
     */
    @Step("Enter username")
    public LoginPage enterUsername(String username) {
        type(USERNAME_INPUT, username);
        return this;
    }

    /**
     * Types a password into the password field.
     *
     * <p>Deliberately not annotated with {@link Step}: Allure's AspectJ aspect records every
     * {@code @Step} argument as a report parameter, which would publish the credential in clear
     * text inside {@code allure-results}. The step is emitted programmatically so the report keeps
     * its structure without the value.</p>
     *
     * @param password value to enter; an empty string simulates a blank field
     * @return this page object
     */
    public LoginPage enterPassword(String password) {
        Allure.step("Enter password");
        type(PASSWORD_INPUT, password);
        return this;
    }

    /**
     * Submits the login form without assuming the outcome.
     *
     * @return this page object
     */
    @Step("Submit the login form")
    public LoginPage submit() {
        click(LOGIN_BUTTON);
        return this;
    }

    /**
     * Logs in with credentials that are expected to be accepted.
     *
     * @param username valid username
     * @param password valid password
     * @return the inventory page, once it has loaded
     */
    public InventoryPage login(String username, String password) {
        return Allure.step("Log in as '" + username + "'", () -> {
            enterUsername(username).enterPassword(password).submit();
            return new InventoryPage(driver).waitUntilLoaded();
        });
    }

    /**
     * Attempts to log in with credentials that are expected to be rejected and waits for the
     * validation message.
     *
     * @param username username to submit
     * @param password password to submit
     * @return this page object, with the error message displayed
     */
    public LoginPage loginExpectingFailure(String username, String password) {
        return Allure.step("Attempt login as '" + username + "' (expected to fail)", () -> {
            enterUsername(username).enterPassword(password).submit();
            waitForVisible(ERROR_MESSAGE);
            return this;
        });
    }

    /**
     * Returns the validation message shown after a rejected login attempt.
     *
     * @return the error text, trimmed
     */
    public String getErrorMessage() {
        return text(ERROR_MESSAGE);
    }

    /**
     * Checks whether a validation message is displayed.
     *
     * @return {@code true} when an error is visible
     */
    public boolean isErrorDisplayed() {
        return isDisplayed(ERROR_MESSAGE);
    }

    /**
     * Returns the {@code type} attribute of the password input.
     *
     * <p>A value of {@code password} is what instructs the browser to mask the entered value.</p>
     *
     * @return the password field type attribute
     */
    public String getPasswordFieldType() {
        return attribute(PASSWORD_INPUT, "type");
    }

    /**
     * Waits until the login form is ready for interaction.
     *
     * @return this page object
     */
    public LoginPage waitUntilLoaded() {
        Allure.step("Wait for the login page to load");
        waitForVisible(LOGIN_BUTTON);
        return this;
    }

    @Override
    public boolean isLoaded() {
        return isDisplayed(USERNAME_INPUT) && isDisplayed(LOGIN_BUTTON);
    }
}
