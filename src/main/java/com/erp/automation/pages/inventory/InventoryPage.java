package com.erp.automation.pages.inventory;

import com.erp.automation.pages.BasePage;
import com.erp.automation.utils.LocatorUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Inventory module navigation: the "المخزون" icon of the modules bar, then the
 * sidebar group "العمليات" and its screens (see {@link InventoryScreen}).
 *
 * <p>Checked in QC on 2026-11-25:</p>
 * <ul>
 *     <li>the module icon is a {@code span} "المخزون" inside a div (same markup as
 *     "المشتريات" / "المبيعات") and opens {@code /inventory/};</li>
 *     <li>sidebar groups: {@code inventory-preparation} (التهيئة), {@code inventory-inputs}
 *     (المدخلات), {@code inventory-operations} (العمليات), {@code inventory-reports} (التقارير);</li>
 *     <li>"التحويل المخزني" ({@code inventory-transfers}) is a collapsible sub-group of
 *     "العمليات"; its links are rendered only once it is opened.</li>
 * </ul>
 */
public class InventoryPage extends BasePage {

    private static final Duration WAIT = Duration.ofSeconds(15);

    private final By inventoryModule =
            LocatorUtils.xpath("//span[normalize-space()='المخزون']/parent::div");

    private final By operationsMenu = By.cssSelector("[data-testid='inventory-operations']");

    private final By transfersGroup = By.cssSelector("[data-testid='inventory-transfers']");

    public InventoryPage(WebDriver driver) {
        super(driver);
    }

    /** Modules bar → "المخزون". */
    public void clickInventory() {
        click(inventoryModule);
        new WebDriverWait(driver, WAIT).until(ExpectedConditions.urlContains("/inventory"));
    }

    /** Sidebar → "العمليات" (opens the group with the screen links). */
    public void clickOperations() {
        click(operationsMenu);
    }

    /** "العمليات" → "التحويل المخزني" (opens the sub-group of the transfer screens). */
    public void openTransfersGroup() {
        if (!driver.findElements(link(InventoryScreen.DIRECT_TRANSFER)).isEmpty()) {
            return; // already open
        }
        click(transfersGroup);
        new WebDriverWait(driver, WAIT)
                .until(ExpectedConditions.presenceOfElementLocated(link(InventoryScreen.DIRECT_TRANSFER)));
    }

    /**
     * "العمليات" → {@code screen}: opens the sub-group first for a transfer screen,
     * clicks the link and waits for the screen's URL.
     */
    public void open(InventoryScreen screen) {
        // The sidebar remembers open groups: a click on "العمليات" may have closed it again.
        if (!isPresent(link(InventoryScreen.OPENING_BALANCE), Duration.ofSeconds(3))) {
            clickOperations();
        }
        if (screen.inTransfersGroup()) {
            openTransfersGroup();
        }
        By link = link(screen);
        WebElement element = new WebDriverWait(driver, WAIT)
                .ignoring(StaleElementReferenceException.class)
                .until(ExpectedConditions.presenceOfElementLocated(link));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", element);
        try {
            click(link);
        } catch (RuntimeException covered) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", driver.findElement(link));
        }
        new WebDriverWait(driver, WAIT).until(ExpectedConditions.urlContains(screen.path()));
    }

    /** True when the menu shows a link to {@code screen} (the transfer sub-group is opened first). */
    public boolean isLinkShown(InventoryScreen screen) {
        if (screen.inTransfersGroup()) {
            openTransfersGroup();
        }
        List<WebElement> links = driver.findElements(link(screen));
        return !links.isEmpty() && links.get(0).isDisplayed();
    }

    /** Text of the menu link of {@code screen}. */
    public String linkText(InventoryScreen screen) {
        return driver.findElement(link(screen)).getText().trim();
    }

    private boolean isPresent(By locator, Duration timeout) {
        try {
            new WebDriverWait(driver, timeout).until(ExpectedConditions.presenceOfElementLocated(locator));
            return true;
        } catch (org.openqa.selenium.TimeoutException absent) {
            return false;
        }
    }

    private static By link(InventoryScreen screen) {
        return screen.linkTestId() != null
                ? By.cssSelector("a[data-testid='" + screen.linkTestId() + "']")
                : By.cssSelector("a[href='" + screen.path() + "']");
    }
}
