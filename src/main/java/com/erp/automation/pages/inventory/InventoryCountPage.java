package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "جرد الأصناف" (المخزون → العمليات): {@code /inventory/inventory-items}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code inventory-items}; API {@code POST /api/StockItemsOperation/filter} (11 records);
 *     {@code status} 0 = غير مُستخدَم (9)، 1 = مُستخدَم (2);</li>
 *     <li>same header as "الجرد الأولي" plus "الجرد الأولي*" ({@code initialStockItemIds}): the count is
 *     built from one or more initial counts of the warehouse; no "الكمية الافتراضية";</li>
 *     <li>list adds الفئة ({@code targetCategories}) and الصنف ({@code targetItems});</li>
 *     <li>no approve / cancel; "⋮": معاينة الجرد، التصدير الى Excel.</li>
 * </ul>
 */
public class InventoryCountPage extends InventoryDocumentPage {

    public static final String PREFIX = "inventory-items";
    public static final String API_RESOURCE = "StockItemsOperation";

    public static final String MENU_PREVIEW = "معاينة الجرد";
    public static final String INITIAL_COUNTS_FIELD = "initialStockItemIds";

    public InventoryCountPage(WebDriver driver) {
        super(driver, InventoryScreen.INVENTORY_ITEMS, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "branchName", "warehouseName", "dateAndTime", "isYearlyCounting", "status", "note",
                "targetCategories", "targetItems");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("الفرع", "المخزن", "الجرد الأولي");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("branchId", "warehouseId", INITIAL_COUNTS_FIELD);
    }

    @Override
    public String statusField() {
        return "status";
    }

    @Override
    public Map<Integer, String> statusLabels() {
        return Map.of(0, InitialInventoryPage.UNUSED, 1, InitialInventoryPage.USED);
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
}
