package com.qa.saucedemo.pages.components;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import com.qa.saucedemo.pages.LoginPage;
import com.qa.saucedemo.utils.ElementActions;
import com.qa.saucedemo.utils.WaitUtils;

import io.qameta.allure.Allure;
import io.qameta.allure.Step;

/**
 * Page component for the hamburger navigation menu.
 *
 * <p>The menu appears on every authenticated page, so it is modelled as a component rather than
 * duplicated inside each page object.</p>
 */
public class MenuComponent {

    private static final By MENU_BUTTON = By.id("react-burger-menu-btn");
    private static final By LOGOUT_LINK = By.id("logout_sidebar_link");

    private final WebDriver driver;
    private final WaitUtils wait;
    private final ElementActions actions;

    /**
     * @param driver  the driver bound to the current test
     * @param wait    explicit wait helper for the same driver
     * @param actions element action helper for the same driver
     */
    public MenuComponent(WebDriver driver, WaitUtils wait, ElementActions actions) {
        this.driver = driver;
        this.wait = wait;
        this.actions = actions;
    }

    /**
     * Opens the navigation menu and waits until the sidebar has finished sliding, so the links are
     * at their final position and a click cannot miss them.
     *
     * @return this component
     */
    @Step("Open the navigation menu")
    public MenuComponent open() {
        actions.click(MENU_BUTTON);
        wait.stable(LOGOUT_LINK);
        return this;
    }

    /**
     * Opens the menu and logs the current user out.
     *
     * @return the login page, once it has loaded
     */
    @Step("Log out")
    public LoginPage logout() {
        open();
        Allure.step("Select the Logout link");
        actions.click(LOGOUT_LINK);
        return new LoginPage(driver).waitUntilLoaded();
    }
}
