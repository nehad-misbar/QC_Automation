package com.erp.automation.pages.inventory;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "الجرد الأولي" (المخزون → العمليات): {@code /inventory/initial-inventory}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code initial-inventory}; number REPLIyyMM-nnnnnn shown on a new count; API
 *     {@code POST /api/InitialStockItemOperations/filter} (22 records); {@code status} 0 = غير مُستخدَم
 *     (10)، 1 = مُستخدَم (12, a "جرد الأصناف" was made from it);</li>
 *     <li>header: الرقم المرجعي، التاريخ ({@code dateAndTime}, date and time)، الفئة ({@code categories})،
 *     الصنف ({@code items})، جرد سنوي ({@code isYearlyCounting}, switch)، الفرع*، المخزن*، الكمية
 *     الافتراضية ({@code defaultQuantity} = 0)، إنزال الأصناف بكافة الوحدات (switch)، الحالة، البيان;
 *     button "انزال" loads the items of the warehouse;</li>
 *     <li>lines: … تاريخ الانتهاء، الكمية المتوفرة ({@code availableQty})، الكمية المجرودة
 *     ({@code countedQty})، الباركود، البيان;</li>
 *     <li>no approve / cancel; "⋮": انشاء جرد اصناف (enabled only while غير مُستخدَم)، التصدير الى Excel;
 *     a مُستخدَم count cannot be deleted.</li>
 * </ul>
 */
public class InitialInventoryPage extends InventoryDocumentPage {

    public static final String PREFIX = "initial-inventory";
    public static final String API_RESOURCE = "InitialStockItemOperations";

    public static final String UNUSED = "غير مُستخدَم";
    public static final String USED = "مُستخدَم";
    public static final String MENU_CREATE_ITEMS_COUNT = "انشاء جرد اصناف";

    private static final By DOWNLOAD_ITEMS = By.xpath("//main//button[normalize-space()='انزال']");

    public InitialInventoryPage(WebDriver driver) {
        super(driver, InventoryScreen.INITIAL_INVENTORY, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "branchName", "warehouseName", "dateAndTime", "isYearlyCounting", "status", "note");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("الفرع", "المخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("branchId", "warehouseId");
    }

    @Override
    public String statusField() {
        return "status";
    }

    @Override
    public Map<Integer, String> statusLabels() {
        return Map.of(0, UNUSED, 1, USED);
    }

    @Override
    public String codePrefix() {
        return "REPLI";
    }

    @Override
    public String quantityColumn() {
        return "countedQty";
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "uomId", "packingUnit", "expireDate", "availableQty", "countedQty",
                "itemBarcode", "note");
    }

    /** "انزال": loads the items of the chosen warehouse / categories / items into the lines. */
    public void downloadItems() {
        ui.clickWhenReady(DOWNLOAD_ITEMS);
        confirmDialogIfShown(java.time.Duration.ofSeconds(2));
        waitForGridToSettle();
    }

    /** "الكمية الافتراضية". */
    public boolean setDefaultQuantity(String quantity) {
        return setTextInput("defaultQuantity", quantity);
    }

    @Override
    public Map<String, String> headerTexts() {
        return Map.of("defaultQuantity", "1");
    }
}
