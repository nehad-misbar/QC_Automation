package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "أمر الإصلاح" (المخزون → العمليات): {@code /inventory/external-repair-orders}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code external-repair-orders}; number EROyyMM-nnnnnn shown on a new order; API
 *     {@code POST /api/ExternalRepairOrders/filter} (20 records, all معتمد);</li>
 *     <li>header: النوع داخلي / خارجي ({@code type-0} / {@code type-1})، مصدر الصنف (عميل / مخزن)، الرقم
 *     المرجعي، فاتورة المشتريات، المورد، الفرع*، العميل*، فاتورة المبيعات*، مركز التكلفة، المخزن المستلم*،
 *     التاريخ ({@code orderDate})، تاريخ المعالجة، تاريخ الاعتماد، مدة المعالجة، تاريخ الانتهاء المتوقع،
 *     مسؤول الصيانة، البيان;</li>
 *     <li>lines: الكمية، السعر ({@code salesPrice})، الإجمالي، الباركود، السبب، مدة المعالجة، تاريخ
 *     الانتهاء المتوقع، تم إنهاء الصيانة، المعالجة، تاريخ المعالجة، الحالة …;</li>
 *     <li>no cancel; Approved → edit/delete/journal enabled; "⋮": التصدير الى Excel، إنهاء الصيانة.</li>
 * </ul>
 */
public class RepairOrderPage extends InventoryDocumentPage {

    public static final String PREFIX = "external-repair-orders";
    public static final String API_RESOURCE = "ExternalRepairOrders";

    public static final String INTERNAL = "type-0";
    public static final String EXTERNAL = "type-1";
    public static final List<String> ITEM_SOURCES = List.of("عميل", "مخزن");
    public static final String MENU_FINISH_REPAIR = "إنهاء الصيانة";

    public RepairOrderPage(WebDriver driver) {
        super(driver, InventoryScreen.REPAIR_ORDERS, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("repaireSort", "itemsSource", "code", "referenceDocument", "branchName", "warhouseName",
                "customerName", "costCenterName", "recipientWarehouseName", "partnerName", "orderDate", "note");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("الفرع", "العميل", "فاتورة المبيعات", "المخزن المستلم");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("itemsSource", "branchId", "customerId", "recipientWarehouseId");
    }

    @Override
    public String codePrefix() {
        return "ERO";
    }

    @Override
    public String dateField() {
        return "orderDate";
    }

    @Override
    public String costColumn() {
        return "salesPrice";
    }

    @Override
    public String totalColumn() {
        return "total";
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "uomId", "displayPackingUnit", "quantity", "salesPrice", "total", "barCode",
                "reason", "expectedDuration", "expectedEndDate", "isRepairCompleted", "processingType",
                "processingDate", "status", "expireDate", "note");
    }

    /** "النوع": داخلي / خارجي; returns the radio id clicked. */
    public String selectType(String radioId) {
        return clickOtherRadio(radioId);
    }

    public String checkedType() {
        return checkedRadio(INTERNAL, EXTERNAL);
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("vendorId", "costCenterId");
    }

    @Override
    public Map<String, String> headerTexts() {
        return Map.of("responsiblePerson", "مسؤول صيانة آلي", "expectedDuration", "3");
    }

    @Override
    public Map<String, java.time.LocalDate> headerDates() {
        return Map.of("orderDate", java.time.LocalDate.now(), "expectedEndDate", java.time.LocalDate.now().plusDays(7));
    }
}
