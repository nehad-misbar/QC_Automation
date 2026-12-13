package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "بضاعة اول مدة" (المخزون → العمليات): {@code /inventory/opening-balance}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code opening-balance}; number {@code #code} OBOyyMM-nnnnnn, shown already on a new
 *     document; API {@code POST /api/ItemsOpeningBalanceV/filter} (64 records: 57 معتمد، 5 مسودة، 2 ملغي);</li>
 *     <li>header: الرقم المرجعي، الجرد ({@code stockItemId})، العملة، التعادل (read-only)، التاريخ*،
 *     تاريخ الاعتماد، الفرع*، المخزن*، مركز التكلفة، البيان;</li>
 *     <li>lines: رمز الصنف، اسم الصنف، الوحدة، العبوة، الكمية، التكلفة، الإجمالي، تاريخ الإنتاج،
 *     تاريخ الانتهاء، فترة الصلاحية، المخزن، البيان;</li>
 *     <li>toolbar: Draft → edit/delete/approve/cancel enabled; Approved → edit and delete disabled,
 *     journal entry enabled; Cancelled → edit/delete/approve/cancel/attachments disabled;
 *     "⋮" → التصدير الى Excel.</li>
 * </ul>
 */
public class OpeningBalancePage extends InventoryDocumentPage {

    public static final String PREFIX = "opening-balance";
    public static final String API_RESOURCE = "ItemsOpeningBalanceV";

    public OpeningBalancePage(WebDriver driver) {
        super(driver, InventoryScreen.OPENING_BALANCE, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "date", "userName", "warehouseName", "currencyName", "note", "branchName",
                "recordStatus", "costCenterName", "balance", "forignBalance", "currencyFactor", "approvalDate");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("التاريخ", "الفرع", "المخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("branchId", "warehouseId");
    }

    @Override
    public String codePrefix() {
        return "OBO";
    }

    @Override
    public String dateField() {
        return "date";
    }

    @Override
    public String costColumn() {
        return "cost";
    }

    @Override
    public String totalColumn() {
        return "total";
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "uomId", "displayPackingUnit", "quantity", "cost", "total",
                "productionDate", "expireDate", "period", "warehouseId", "note");
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("currencyId", "costCenterId");
    }
}
