package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "أمر التوريد" (المخزون → العمليات): {@code /inventory/supply-orders}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code supply-orders}; the number is given on save (RO…); API
 *     {@code POST /api/ShipmentV/filter/1} (112 records: 97 معتمد، 14 مسودة، 1 ملغي);</li>
 *     <li>header: النوع*، الرقم المرجعي، المستند المرجعي، الرقم المرجعي الخارجي، الحساب*،
 *     الحساب التحليلي (read-only)، العملة، التعادل، الفرع*، المخزن* ({@code sourceId})، مركز التكلفة،
 *     امين المخزن، التاريخ ({@code shipmentDate})، تاريخ الاعتماد، تكاليف الأصناف (متوسط التكلفة /
 *     آخر سعر توريد / أقل سعر شراء / سعر المورد)، انزال من (12 sources) + الرقم، البيان;</li>
 *     <li>lines: … الكمية، التكلفة ({@code costPrice})، الإجمالي، تاريخ الإنتاج، تاريخ الانتهاء …;</li>
 *     <li>"حفظ" stays disabled on a new order until something is entered;</li>
 *     <li>toolbar: Draft and Approved → copy/edit/delete/approve/cancel enabled (Approved: journal
 *     entry too); Cancelled → edit/approve/cancel/attachments disabled but <b>delete enabled</b>.</li>
 *     <li>QC run 2026-11-29 13:36 (RO2611T74-000003): "الحساب التحليلي" is editable and required (*)
 *     after "الحساب" = 11212 - عملاء الفرع 2; left empty, save shows "هذا الحقل مطلوب" and nothing is
 *     saved. Every required select left empty is now filled ({@link #fillRequiredEmptySelects()}, in
 *     {@link InventoryDocumentPage} since 2026-11-30, shared with "أمر الصرف").</li>
 * </ul>
 */
public class SupplyOrderPage extends InventoryDocumentPage {

    public static final String PREFIX = "supply-orders";
    public static final String API_RESOURCE = "ShipmentV/filter/1";

    public static final List<String> COST_METHODS = List.of("متوسط التكلفة", "آخر سعر توريد", "أقل سعر شراء", "سعر المورد");

    public SupplyOrderPage(WebDriver driver) {
        super(driver, InventoryScreen.SUPPLY_ORDERS, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "accountName", "sourceName", "currencyName", "currencyFactor", "costCenterName",
                "responsibleName", "shipmentDate", "branchName", "referenceDocument", "recordStatus", "approvalDate");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("النوع", "الحساب", "الفرع", "المخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("operationTypeCategoryId", "contactAccountId", "branchId", "sourceId");
    }

    @Override
    public String dateField() {
        return "shipmentDate";
    }

    @Override
    public String costColumn() {
        return "costPrice";
    }

    @Override
    public String totalColumn() {
        return "total";
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "itemSupplierCode", "uomId", "displayPackingUnit", "quantity", "costPrice",
                "total", "productionDate", "expireDate", "period", "sourceId", "note");
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("currencyId", "costCenterId", "responsibleId", "itemsCostsMethode");
    }

    @Override
    public Map<String, String> headerTexts() {
        return Map.of("externalReferenceNo", "EXT-AUTO");
    }

    /** Optional header, then every required select still empty (e.g. "الحساب التحليلي"). */
    @Override
    public Map<String, String> fillOptionalHeader() {
        Map<String, String> filled = super.fillOptionalHeader();
        filled.putAll(fillRequiredEmptySelects());
        return filled;
    }

    /**
     * Id of the input "الرقم" beside "انزال من" (the source document's number, with the picker and
     * download buttons), found from its label: its {@code id}, else its data-testid without the prefix.
     * "" when the form has none.
     */
    public String downloadNumberField() {
        return inputIdOfLabel("الرقم");
    }

    /**
     * Id of the input "المستند المرجعي" (QC 2026-11-29: editable on a new order, but without the
     * list / download buttons of the other reference fields), found from its label; "" when none.
     */
    public String referenceDocumentField() {
        return inputIdOfLabel("المستند المرجعي");
    }
}
