package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "اوامر التوالف" (المخزون → العمليات): {@code /inventory/scrap-operations-order}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code scrap-operations-order}; number SCOyyMM-nnnnnn shown on a new order; API
 *     {@code POST /api/ScrapOperationV/filter} (6 records: 3 معتمد، 2 مسودة، 1 ملغي);</li>
 *     <li>header: النوع، الرقم المرجعي، المستند المرجعي، التاريخ ({@code scrapOperationDate})، تاريخ
 *     الاعتماد، الفرع*، المخزن* ({@code sourceWarehouseMasterId})، مركز التكلفة، انزال من + الرقم، البيان;</li>
 *     <li>lines: الكمية، التكلفة، الإجمالي، تاريخ الانتهاء، البيان ({@code reason});</li>
 *     <li>toolbar: <b>no copy / add / delete</b>; Draft and Approved → edit/approve/cancel enabled;
 *     Cancelled → edit/approve/cancel/attachments/journal disabled.</li>
 * </ul>
 */
public class ScrapOrderPage extends InventoryDocumentPage {

    public static final String PREFIX = "scrap-operations-order";
    public static final String API_RESOURCE = "ScrapOperationV";

    public ScrapOrderPage(WebDriver driver) {
        super(driver, InventoryScreen.SCRAP_ORDERS, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "referenceDocument", "scrapOperationDate", "responsibleName", "branchName",
                "sourceName", "approvalDate", "recordStatus", "costCenterName", "balance");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("الفرع", "المخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("operationTypeCategoryId", "branchId", "sourceWarehouseMasterId");
    }

    @Override
    public String codePrefix() {
        return "SCO";
    }

    @Override
    public String dateField() {
        return "scrapOperationDate";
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
        return List.of("code", "itemId", "uomId", "displayPackingUnit", "quantity", "cost", "total", "expireDate",
                "reason");
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("costCenterId");
    }
}
