package com.qa.saucedemo.tests;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

import com.qa.saucedemo.pages.InventoryPage;
import com.qa.saucedemo.pages.LoginPage;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;

/**
 * Session termination behaviour.
 */
@Epic("Authentication")
@Feature("Logout")
public class LogoutTest extends BaseTest {

    /**
     * TC-09: logging out ends the session and returns the user to the login page.
     */
    @Test(description = "TC-09: logout terminates the session and returns the user to the login page")
    @Story("Logout")
    @Severity(SeverityLevel.BLOCKER)
    public void userCanLogOutAndSessionIsTerminated() {
        InventoryPage inventoryPage = new LoginPage(driver())
                .open()
                .login(config().standardUser(), config().password());

        assertTrue(inventoryPage.isLoaded(), "Precondition failed: the inventory page did not load");

        LoginPage loginPage = inventoryPage.menu().logout();

        assertTrue(loginPage.isLoaded(), "The login page must be displayed after logout");
        assertEquals(normalizeUrl(loginPage.getCurrentUrl()), normalizeUrl(config().baseUrl()),
                "Logout must return the user to the login page");
    }
}
