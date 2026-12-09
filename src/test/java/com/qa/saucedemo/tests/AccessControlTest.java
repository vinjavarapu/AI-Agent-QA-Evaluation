package com.qa.saucedemo.tests;

import static org.testng.Assert.assertEquals;

import org.testng.annotations.Test;

import com.qa.saucedemo.pages.InventoryPage;
import com.qa.saucedemo.pages.LoginPage;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;

/**
 * Authorisation boundary between anonymous and authenticated areas.
 */
@Epic("Authentication")
@Feature("Access control")
public class AccessControlTest extends BaseTest {

    private static final String UNAUTHENTICATED_REDIRECT_MESSAGE =
            "Epic sadface: You can only access '/inventory.html' when you are logged in.";

    /**
     * TC-10: an unauthenticated user requesting a protected page is redirected to the login page
     * with an explanatory message.
     */
    @Test(description = "TC-10: an unauthenticated user is redirected away from a protected page")
    @Story("Protected resources")
    @Severity(SeverityLevel.BLOCKER)
    public void unauthenticatedUserIsRedirectedToLogin() {
        driver().get(config().url(InventoryPage.PATH));

        LoginPage loginPage = new LoginPage(driver()).waitUntilLoaded();

        assertEquals(normalizeUrl(loginPage.getCurrentUrl()), normalizeUrl(config().baseUrl()),
                "An unauthenticated request for a protected page must be redirected to the login page");
        assertEquals(loginPage.getErrorMessage(), UNAUTHENTICATED_REDIRECT_MESSAGE,
                "Unexpected message when accessing a protected page anonymously");
    }
}
