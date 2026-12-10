package com.qa.saucedemo.tests;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.regex.Pattern;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import com.qa.saucedemo.pages.InventoryPage;
import com.qa.saucedemo.pages.LoginPage;
import com.qa.saucedemo.utils.ScreenshotUtils;
import com.qa.saucedemo.utils.TestDataLoader;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;

/**
 * Login behaviour of the SauceDemo application.
 *
 * <p>Test identifiers (TC-01 to TC-08) map directly to the agreed test cases; TC-02 to TC-06 are
 * executed as one data-driven method so that the scenario matrix lives in
 * {@code testdata/login-negative.csv} rather than in Java code.</p>
 */
@Epic("Authentication")
@Feature("Login")
public class LoginTest extends BaseTest {

    private static final String PASSWORD_REFERENCE_VALID = "VALID";
    private static final String PASSWORD_REFERENCE_INVALID = "INVALID";
    private static final String PASSWORD_REFERENCE_EMPTY = "EMPTY";
    private static final String USER_REFERENCE_STANDARD = "STANDARD_USER";
    private static final String USER_REFERENCE_LOCKED = "LOCKED_USER";
    private static final String USER_REFERENCE_EMPTY = "EMPTY";

    private static final String INVALID_PASSWORD = "wrong_password_123";
    private static final String LOCKED_OUT_MESSAGE = "Epic sadface: Sorry, this user has been locked out.";
    private static final String INVENTORY_TITLE = "Products";
    private static final int EXPECTED_PRODUCT_COUNT = 6;

    /** Reference-shaped tokens are upper case; anything else is a literal user name. */
    private static final Pattern REFERENCE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]*$");

    /**
     * TC-01: a valid user is authenticated and lands on the inventory page.
     */
    @Test(description = "TC-01: valid credentials authenticate the user and open the inventory page")
    @Story("Successful login")
    @Severity(SeverityLevel.BLOCKER)
    public void successfulLoginWithValidCredentials() {
        InventoryPage inventoryPage = new LoginPage(driver())
                .open()
                .login(config().standardUser(), config().password());

        assertTrue(inventoryPage.isLoaded(), "The inventory page must be displayed after a valid login");
        assertTrue(inventoryPage.getCurrentUrl().contains(InventoryPage.PATH),
                "The URL must contain " + InventoryPage.PATH + " but was " + inventoryPage.getCurrentUrl());
        assertEquals(inventoryPage.getTitleText(), INVENTORY_TITLE, "Unexpected page heading");
        assertEquals(inventoryPage.getProductCount(), EXPECTED_PRODUCT_COUNT, "Unexpected product count");
    }

    /**
     * TC-02 to TC-06: invalid or missing credentials are rejected with the documented message and
     * the user is not navigated away from the login page.
     *
     * @param scenario      scenario identifier from the data file
     * @param usernameRef   username value or reference
     * @param passwordRef   password reference, never a real credential
     * @param expectedError expected validation message
     */
    @Test(dataProvider = "invalidLoginScenarios",
            description = "TC-02..TC-06: invalid or missing credentials are rejected with the documented message")
    @Story("Rejected login")
    @Severity(SeverityLevel.CRITICAL)
    public void loginIsRejectedForInvalidCredentials(String scenario, String usernameRef,
                                                     String passwordRef, String expectedError) {
        LoginPage loginPage = new LoginPage(driver())
                .open()
                .loginExpectingFailure(resolveUsername(usernameRef), resolvePassword(passwordRef));

        assertTrue(loginPage.isErrorDisplayed(), "A validation message must be displayed");
        assertEquals(loginPage.getErrorMessage(), expectedError, "Unexpected validation message");
        assertEquals(normalizeUrl(loginPage.getCurrentUrl()), normalizeUrl(config().baseUrl()),
                "A rejected login must not navigate away from the login page");
    }

    /**
     * TC-07: a locked-out account is rejected with an explicit message.
     */
    @Test(description = "TC-07: a locked-out user is rejected with an explicit message")
    @Story("Locked account")
    @Severity(SeverityLevel.CRITICAL)
    public void lockedOutUserCannotLogIn() {
        LoginPage loginPage = new LoginPage(driver())
                .open()
                .loginExpectingFailure(config().lockedOutUser(), config().password());

        assertEquals(loginPage.getErrorMessage(), LOCKED_OUT_MESSAGE, "Unexpected message for a locked-out account");
        assertEquals(normalizeUrl(loginPage.getCurrentUrl()), normalizeUrl(config().baseUrl()),
                "A locked-out user must not reach a protected page");
    }

    /**
     * TC-08: the password field masks entered characters.
     *
     * <p>The browser masks input when the field type is {@code password}. A screenshot is attached
     * to the report as visual evidence alongside the attribute assertion.</p>
     */
    @Test(description = "TC-08: the password field masks the entered value")
    @Story("Credential handling")
    @Severity(SeverityLevel.NORMAL)
    public void passwordFieldMasksEnteredPassword() {
        LoginPage loginPage = new LoginPage(driver()).open().enterPassword(config().password());

        assertEquals(loginPage.getPasswordFieldType(), "password",
                "The password field must use type=password so the browser masks the input");
        ScreenshotUtils.attachToAllure("Password field with masked input",
                ScreenshotUtils.capture(driver()));
    }

    /**
     * Provides the negative login matrix from the data file.
     *
     * @return one row per scenario
     */
    @DataProvider(name = "invalidLoginScenarios")
    public Object[][] invalidLoginScenarios() {
        return TestDataLoader.readCsv("testdata/login-negative.csv");
    }

    /**
     * Resolves a username cell from the data file.
     *
     * <p>Known references map to configuration values and lower-case tokens are treated as literal
     * user names. Any other reference-shaped token is rejected: sending a misspelled reference as a
     * user name produces a misleading "no match" failure instead of naming the typo.</p>
     *
     * @param reference value from the data file
     * @return the user name to type, possibly empty
     * @throws IllegalArgumentException if the token looks like a reference but is not a known one
     */
    private String resolveUsername(String reference) {
        return switch (reference) {
            case USER_REFERENCE_STANDARD -> config().standardUser();
            case USER_REFERENCE_LOCKED -> config().lockedOutUser();
            case USER_REFERENCE_EMPTY -> "";
            default -> {
                if (REFERENCE_PATTERN.matcher(reference).matches()) {
                    throw new IllegalArgumentException("Unknown username reference '" + reference
                            + "'. Known references: " + USER_REFERENCE_STANDARD + ", " + USER_REFERENCE_LOCKED
                            + ", " + USER_REFERENCE_EMPTY + ". Use lower case for a literal user name.");
                }
                yield reference;
            }
        };
    }

    private String resolvePassword(String reference) {
        return switch (reference) {
            case PASSWORD_REFERENCE_VALID -> config().password();
            case PASSWORD_REFERENCE_INVALID -> INVALID_PASSWORD;
            case PASSWORD_REFERENCE_EMPTY -> "";
            default -> throw new IllegalArgumentException("Unknown password reference: " + reference);
        };
    }
}
