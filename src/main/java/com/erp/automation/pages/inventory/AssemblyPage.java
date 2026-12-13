package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "التجميع" (المخزون → العمليات): {@code /inventory/inventory-assembly}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code inventory-assembly}; number ASOyyMM-nnnnnn shown on a new order; API
 *     {@code POST /api/ItemAssembly/filter/0} (10 records); {@code status} 0 = مسودة (2)،
 *     1 = قيد المعالجة (approved, 2)، 2 = مكتمل (finished, 6);</li>
 *     <li>header: الرقم المرجعي، المستند المرجعي، طلب التجميع، الصنف* (the assembled item)، الكمية*
 *     ({@code itemQuanity} = 1)، تاريخ الانتهاء، الفرع*، مخزن الاخراج* ({@code warehouseSourceId})، مخزن
 *     الادخال* ({@code warehouseDestinationId})، مركز التكلفة، التاريخ، تاريخ الاعتماد، تاريخ الانهاء،
 *     مصاريف اضافية (قيمة / نسبة) + قيمة، البيان;</li>
 *     <li>lines (the components): الكمية المتوفرة، الكمية، التكلفة، الإجمالي، المخزن …;</li>
 *     <li>no cancel; "⋮": التصدير الى Excel، انهاء عملية التجميع (enabled only while قيد المعالجة).</li>
 * </ul>
 */
public class AssemblyPage extends InventoryDocumentPage {

    public static final String PREFIX = "inventory-assembly";
    public static final String API_RESOURCE = "ItemAssembly/filter/0";

    public static final String IN_PROGRESS = "قيد المعالجة";
    public static final String COMPLETED = "مكتمل";
    public static final String MENU_FINISH = "انهاء عملية التجميع";
    public static final List<String> EXPENSE_TYPES = List.of("قيمة", "نسبة");

    public AssemblyPage(WebDriver driver) {
        this(driver, InventoryScreen.ASSEMBLY, PREFIX, API_RESOURCE);
    }

    protected AssemblyPage(WebDriver driver, InventoryScreen screen, String prefix, String apiResource) {
        super(driver, screen, prefix, apiResource, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "referenceDocument", "itemName", "qyantity", "branchName", "sourceName",
                "distinationName", "costCenterName", "date", "approvalDate", "finlizedDate", "additionalExpensesValue");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("الصنف", "الكمية", "الفرع", "مخزن الاخراج", "مخزن الادخال");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("itemId", "branchId", "warehouseSourceId", "warehouseDestinationId");
    }

    @Override
    public String statusField() {
        return "status";
    }

    @Override
    public Map<Integer, String> statusLabels() {
        return Map.of(0, DRAFT, 1, IN_PROGRESS, 2, COMPLETED);
    }

    @Override
    public String codePrefix() {
        return "ASO";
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
        return List.of("code", "itemId", "uomId", "displayPackingUnit", "availableQty", "quantity", "cost", "total",
                "warehouseId", "expireDate", "note");
    }

    /** "⋮" item that finishes the operation. */
    public String finishMenuItem() {
        return MENU_FINISH;
    }

    /** "الكمية" of the assembled item. */
    public boolean setItemQuantity(String quantity) {
        return setTextInput("itemQuanity", quantity);
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("costCenterId", "isAdditionalExpensesRatio");
    }

    @Override
    public Map<String, String> headerTexts() {
        return Map.of("additionalExpensesValue", "5");
    }

    @Override
    public Map<String, java.time.LocalDate> headerDates() {
        return Map.of("date", java.time.LocalDate.now(), "expiryDate", EXPIRY_DATE);
    }
}
