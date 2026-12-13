package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "طلبات التوالف" (المخزون → العمليات): {@code /inventory/scrap-requests}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code scrap-requests}; number {@code #requestCode} SCRyyMM-nnnnnn shown on a new request;
 *     API {@code POST /api/ScrapRequest/filter} (9 records, all {@code status} 1 = معتمد);</li>
 *     <li>header: النوع ({@code typeId})، نوع مردود المشتريات* ({@code purchaseReturnTypeId})، الرقم
 *     المرجعي، التاريخ (read-only, today)، الفرع*، المخزن*، مركز التكلفة، تاريخ الاعتماد، الكمية
 *     الافتراضية، البيان، انزال من + الرقم; line tab "تفاصيل طلب التوالف";</li>
 *     <li>lines: الكمية، التكلفة، الإجمالي، تاريخ الانتهاء ({@code expiryDate})، سبب الاتلاف ({@code reason});</li>
 *     <li>Approved: delete disabled; edit/approve (disapprove)/cancel enabled; "⋮": التصدير الى Excel، معالجة.</li>
 * </ul>
 */
public class ScrapRequestPage extends InventoryDocumentPage {

    public static final String PREFIX = "scrap-requests";
    public static final String API_RESOURCE = "ScrapRequest";
    public static final String MENU_PROCESS = "معالجة";

    public ScrapRequestPage(WebDriver driver) {
        super(driver, InventoryScreen.SCRAP_REQUESTS, PREFIX, API_RESOURCE, "requestCode");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("typeName", "requestCode", "requestDate", "branchName", "warehouseName", "costCenterName",
                "approvalDate", "total", "status");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("نوع مردود المشتريات", "الفرع", "المخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("typeId", "purchaseReturnTypeId", "branchId", "warehouseId");
    }

    @Override
    public String statusField() {
        return "status";
    }

    @Override
    public Map<Integer, String> statusLabels() {
        return RECORD_STATUS_LABELS;
    }

    @Override
    public String codePrefix() {
        return "SCR";
    }

    @Override
    public String dateField() {
        return "requestDate";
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
        return List.of("code", "itemId", "uomId", "displayPackingUnit", "quantity", "cost", "total", "expiryDate",
                "reason");
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("costCenterId");
    }
}
