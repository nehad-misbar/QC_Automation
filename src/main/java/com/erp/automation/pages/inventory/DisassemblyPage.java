package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "التفكيك" (المخزون → العمليات): {@code /inventory/inventory-disAssembly}.
 *
 * <p>QC 2026-11-25: same form as "التجميع" ({@link AssemblyPage}) without "طلب التجميع" and
 * "تاريخ الانتهاء", plus "آلية احتساب التكلفة*" ({@code isManulCalculate}: تكلفة الأصناف المفككة /
 * إدخال يدوي) and "آلية التوزيع" ({@code expensessDistrbuteType}, disabled until expenses are entered).
 * Number DSOyyMM-nnnnnn; API {@code POST /api/ItemAssembly/filter/1} (8 records: 5 مسودة، 2 قيد
 * المعالجة، 1 مكتمل). Lines: الكمية، التكلفة، المصاريف، الإجمالي، المخزن، تاريخ الإنتاج … (no actions
 * column). "⋮": التصدير الى Excel، انهاء عملية التفكيك.</p>
 */
public class DisassemblyPage extends AssemblyPage {

    public static final String PREFIX = "inventory-disAssembly";
    public static final String API_RESOURCE = "ItemAssembly/filter/1";

    public static final String MENU_FINISH = "انهاء عملية التفكيك";
    public static final List<String> COST_METHODS = List.of("تكلفة الأصناف المفككة", "إدخال يدوي");

    public DisassemblyPage(WebDriver driver) {
        super(driver, InventoryScreen.DISASSEMBLY, PREFIX, API_RESOURCE);
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "itemName", "qyantity", "date", "approvalDate", "finlizedDate", "sourceName",
                "distinationName", "cost", "additionalExpensesValue", "expensessDistrbuteType", "note");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("الصنف", "الكمية", "الفرع", "مخزن الاخراج", "مخزن الادخال", "آلية احتساب التكلفة");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("itemId", "branchId", "warehouseSourceId", "warehouseDestinationId", "isManulCalculate");
    }

    @Override
    public String codePrefix() {
        return "DSO";
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "uomId", "displayPackingUnit", "quantity", "cost", "expenses", "total",
                "warehouseId", "productionDate", "expireDate", "validityPeriod", "note");
    }

    @Override
    public String finishMenuItem() {
        return MENU_FINISH;
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("costCenterId", "isAdditionalExpensesRatio", "expensessDistrbuteType");
    }

    @Override
    public Map<String, java.time.LocalDate> headerDates() {
        return Map.of("date", java.time.LocalDate.now());
    }
}
