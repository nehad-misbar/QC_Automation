package com.erp.automation.pages.inventory;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "التسوية المخزنية" (المخزون → العمليات): {@code /inventory/inventory-adjustments}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code inventory-adjustments}; API {@code POST /api/InvAdjustmentV/filter}
 *     (56 records: 44 معتمد، 12 مسودة);</li>
 *     <li>header: النوع، الرقم المرجعي، نوع التسوية* (تسوية الكمية / تسوية التكلفة / تسوية الكمية
 *     والتكلفة)، الحساب*، الحساب التحليلي، العملة، التعادل، الفرع*، المخزن*، مركز التكلفة، خيارات
 *     التسوية (الأصناف منتهية الصلاحية / الأصناف السالبة في نقاط البيع)، يدوي / تلقائي
 *     ({@code filterOptionType-0/1})، التاريخ، تاريخ الاعتماد، رقم الجرد، البيان; buttons
 *     "انزال من الجرد" and "إنزال من تقرير";</li>
 *     <li>lines: الكمية المتوفرة ({@code notebookInventory})، الكمية المجرودة ({@code actualInventory})،
 *     الفرق (كميه) ({@code quantityDifference})، التكلفة ({@code notebookCost})، الاجمالي
 *     ({@code totalDiff})، نوع المشكلة، السبب، البيان;</li>
 *     <li>no cancel; Draft → edit/delete/approve; Approved → approve hidden, edit/delete still enabled.</li>
 * </ul>
 */
public class InventoryAdjustmentPage extends InventoryDocumentPage {

    public static final String PREFIX = "inventory-adjustments";
    public static final String API_RESOURCE = "InvAdjustmentV";

    public static final List<String> ADJUSTMENT_TYPES = List.of("تسوية الكمية", "تسوية التكلفة", "تسوية الكمية والتكلفة");
    public static final List<String> ADJUSTMENT_OPTIONS = List.of("الأصناف منتهية الصلاحية", "الأصناف السالبة في نقاط البيع");
    public static final String QUANTITY_ADJUSTMENT = "تسوية الكمية";

    public static final String COL_BOOK_QTY = "notebookInventory";
    public static final String COL_ACTUAL_QTY = "actualInventory";
    public static final String COL_DIFFERENCE = "quantityDifference";
    public static final String COL_COST = "notebookCost";
    public static final String COL_TOTAL = "totalDiff";

    private static final By DOWNLOAD_FROM_COUNT = By.xpath("//main//button[normalize-space()='انزال من الجرد']");
    private static final By DOWNLOAD_FROM_REPORT = By.xpath("//main//button[normalize-space()='إنزال من تقرير']");

    public InventoryAdjustmentPage(WebDriver driver) {
        super(driver, InventoryScreen.INVENTORY_ADJUSTMENTS, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "date", "adjustmentType", "adjustmentOptionId", "branchName", "warehouseName",
                "inventorytocktakingId", "currencyName", "costCenterName", "recordStatus", "ratio", "forignRatio");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("نوع التسوية", "الحساب", "الفرع", "المخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("operationTypeCategoryId", "adjustmentTypeId", "accountId", "branchId", "warehouseId");
    }

    @Override
    public String dateField() {
        return "date";
    }

    @Override
    public String quantityColumn() {
        return COL_ACTUAL_QTY;
    }

    @Override
    public String costColumn() {
        return COL_COST;
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "itemSupplierCode", "uomId", "displayPackingUnit", "expireDate", "warehouseId",
                COL_BOOK_QTY, COL_ACTUAL_QTY, COL_DIFFERENCE, COL_COST, COL_TOTAL, "problemTypeId", "reasonId", "note");
    }

    public boolean isDownloadFromCountShown() {
        return !driver.findElements(DOWNLOAD_FROM_COUNT).isEmpty();
    }

    public boolean isDownloadFromReportShown() {
        return !driver.findElements(DOWNLOAD_FROM_REPORT).isEmpty();
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("currencyId", "costCenterId");
    }

    @Override
    public List<String> lineOptions() {
        return List.of("problemTypeId", "reasonId");
    }
}
