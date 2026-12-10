package com.qa.saucedemo.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import com.qa.saucedemo.pages.components.MenuComponent;

import io.qameta.allure.Allure;

/**
 * Page object for the authenticated inventory screen.
 */
public class InventoryPage extends BasePage {

    /** Relative path of the protected inventory page. */
    public static final String PATH = "/inventory.html";

    private static final By PAGE_TITLE = By.cssSelector("[data-test='title']");
    private static final By INVENTORY_ITEMS = By.cssSelector("[data-test='inventory-item']");

    private final MenuComponent menu;

    /**
     * @param driver the driver bound to the current test
     */
    public InventoryPage(WebDriver driver) {
        super(driver);
        this.menu = new MenuComponent(driver, wait, actions);
    }

    /**
     * Returns the navigation menu component available on authenticated pages.
     *
     * @return the menu component
     */
    public MenuComponent menu() {
        return menu;
    }

    /**
     * Returns the page heading.
     *
     * @return the heading text, for example {@code Products}
     */
    public String getTitleText() {
        return text(PAGE_TITLE);
    }

    /**
     * Returns the number of products rendered on the inventory page.
     *
     * <p>Waits for the grid to render first: reading the collection directly can observe an empty
     * DOM while the page is still painting, which makes the count intermittently zero.</p>
     *
     * @return product count
     */
    public int getProductCount() {
        return wait.allPresent(INVENTORY_ITEMS).size();
    }

    /**
     * Waits until the inventory page has finished loading.
     *
     * @return this page object
     */
    public InventoryPage waitUntilLoaded() {
        Allure.step("Wait for the inventory page to load");
        waitForVisible(PAGE_TITLE);
        return this;
    }

    @Override
    public boolean isLoaded() {
        return isDisplayed(PAGE_TITLE);
    }
}
