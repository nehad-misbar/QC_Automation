package com.erp.automation.pages.inventory;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.erp.automation.ui.DocumentApi.intOf;

/**
 * "تحويل مخزني على طلب" (المخزون → العمليات → التحويل المخزني): {@code /inventory/stock-transfer}.
 *
 * <p>QC 2026-11-25, checked again in the browser and the API on 2026-12-08:</p>
 * <ul>
 *     <li>prefix {@code stock-transfer}; API {@code POST /api/ShipmentV/filter/3?isDirectTransfer=false}. The
 *     list sends the filter {@code transferKind >= 1}: it shows 19 transfers, the call without that filter
 *     returns 57 (38 old transfers without "النوع", e.g. id 52, that the list never shows). The page's API
 *     reader keeps the same filter ({@link com.erp.automation.ui.DocumentApi#restrictTo});</li>
 *     <li>"النوع" in the list ({@code transferKind}): 1 عادي (from a transfer request), 2 عكسي and 3 إضافي
 *     (made by "استلام التحويل" for a shortage / an excess), 4 مرتجع ("⋮ → مرتجع تحويل");</li>
 *     <li>the status shown on the form follows {@code transferCycleStatus} (not {@code recordStatus}):
 *     0 مسودة، 1 «معتمد – تحت الاستلام»، 2 مستلم جزئياً، 3 مغلق، 4 مرتجع، 5 ملغي (recordStatus 0 / 1 / 2 =
 *     Draft / approved / cancelled). The list has no status column; "تجميع حسب الحالة" groups by
 *     {@code transferCycleStatus} but shows no label on the group rows (QC 2026-12-08);</li>
 *     <li>header: نوع التحويل* ({@code transferKind}, "عادي", always read-only)، النوع* (its options come from OperationTypeCategory/Lookup; the number
 *     IT&lt;yyMM&gt;T&lt;id of the type&gt;-nnnnnn is given when it is chosen)، الرقم المرجعي، المستند المرجعي (طلب التحويل)*
 *     ({@code transferRequestCode}: picker + download ⬇; read-only after the download)، العملة، التعادل،
 *     تاريخ التحويل*، تاريخ الاعتماد، تاريخ الاستلام، من فرع* / من مخزن* / إلى فرع* / إلى مخزن* (read-only,
 *     from the request)، مركز التكلفة، امين المخزن، البيان، الحالة. Under the header: "الأصناف والمخازن تنزل
 *     من طلب التحويل ولا يمكن إضافة صنف من خارجه.";</li>
 *     <li>the picker offers the APPROVED requests only (TransferRequest status 1): not the Drafts (0), not
 *     the requests transferred in full (3 "منفذ بالكامل"), not the cancelled ones (5);</li>
 *     <li>the download: من = "المخزن المطلوب منه"، إلى = "المخزن الطالب"، one line per request line with
 *     الكمية المطلوبة / المحولة سابقاً / المتبقي, and "الكمية المحولة" = المتبقي. Totals row under the lines;</li>
 *     <li>save: "الكمية المحولة" above "المتبقي" is refused ("الصف 1 - الكمية: الكمية المحولة يجب ألا تزيد عن
 *     المتبقي في الطلب (2)"); a line with 0 is dropped from the saved transfer; "النوع" empty → "هذا الحقل
 *     مطلوب";</li>
 *     <li>a saved transfer does NOT show its request in "المستند المرجعي (طلب التحويل)" (the field is empty;
 *     {@code GET ShipmentV/<id>} returns {@code transferRequestCode} null and the request in
 *     {@code referenceDocument}) — QC 2026-12-08, IT2612T12-000024;</li>
 *     <li>edit mode of a Draft: النوع، العملة، تاريخ التحويل، مركز التكلفة، امين المخزن، البيان and the line
 *     cells can change; نوع التحويل, the request and the four warehouses stay read-only;</li>
 *     <li>"⋮": استلام التحويل المخزني (→ {@code /inventory/transfer-receipt/add?transferId=<id>}), مرتجع
 *     تحويل (asks, then makes a Draft "مرتجع" with the whole pending quantity). Both disabled on a Draft, a
 *     closed and a cancelled transfer; enabled on «معتمد – تحت الاستلام».</li>
 * </ul>
 */
public class StockTransferPage extends InventoryDocumentPage {

    public static final String PREFIX = "stock-transfer";
    public static final String API_RESOURCE = "ShipmentV/filter/3?isDirectTransfer=false";

    // ----- header -----
    public static final String REQUEST_FIELD = "transferRequestCode";
    public static final String TRANSFER_KIND = "transferKind";
    public static final String TYPE_FIELD = "operationTypeCategoryId";
    public static final String FROM_BRANCH = "sourceBranchId";
    public static final String FROM_WAREHOUSE = "sourceId";
    public static final String TO_BRANCH = "destinationBranchId";
    public static final String TO_WAREHOUSE = "distentionId";
    /** The fields the request fills and nobody may change: نوع التحويل and the four warehouse selects. */
    public static final List<String> LOCKED_FIELDS = List.of(TRANSFER_KIND, FROM_BRANCH, FROM_WAREHOUSE, TO_BRANCH, TO_WAREHOUSE);

    // ----- lines -----
    public static final String AVAILABLE_QTY = "availableQty";
    public static final String REQUESTED_QTY = "requestedQty";
    public static final String PREVIOUSLY_TRANSFERRED_QTY = "previouslyTransferredQty";
    public static final String REMAINING_QTY = "remainingQty";
    public static final String TRANSFERRED_QTY = "quantity";

    // ----- "⋮" -----
    public static final String MENU_RECEIVE_TRANSFER = "استلام التحويل المخزني";
    public static final String MENU_TRANSFER_RETURN = "مرتجع تحويل";

    // ----- toolbar -----
    public static final String ACTION_ITEMS_PRICING = "itemsPricing";
    public static final String ACTION_PRINT_BARCODE = "printBarcode";

    // ----- values seen in QC (2026-12-08) -----
    /** "نوع التحويل" of every transfer made on this screen. */
    public static final String KIND_NORMAL = "عادي";
    /** {@code transferKind} → label of the list's "النوع" column. */
    public static final Map<Integer, String> TRANSFER_KINDS = Map.of(1, KIND_NORMAL, 2, "عكسي", 3, "إضافي", 4, "مرتجع");
    /**
     * API the form loads the options of "النوع" from (QC 2026-12-08: {@code OperationTypeCategory/Lookup?moveId=14},
     * records {id, code, name}). The types are not written in the tests: they are read from this lookup, so
     * a type added or removed in the system needs no change here.
     */
    public static final String TYPE_LOOKUP = "OperationTypeCategory/Lookup";
    /**
     * Number given when "النوع" is chosen: IT&lt;yyMM&gt;T&lt;id of the type&gt;-nnnnnn, e.g. IT2612T12-000024 for
     * "تحويل مؤكد" (id 12), IT2612T92-000010 for id 92 (QC 2026-12-08).
     */
    public static final String CODE_PATTERN = "IT\\d{4}T\\d+-\\d{6}";
    /** Text under the header of a new transfer. */
    public static final String LINES_FROM_REQUEST_HINT = "الأصناف والمخازن تنزل من طلب التحويل ولا يمكن إضافة صنف من خارجه";
    /** Start of the refusal of a "الكمية المحولة" above "المتبقي". */
    public static final String ABOVE_REMAINING_MESSAGE = "الكمية المحولة يجب ألا تزيد عن المتبقي";
    /** Start of the question of "مرتجع تحويل". */
    public static final String RETURN_QUESTION = "سيتم إنشاء مستند «مرتجع» مسودة";

    // ----- statuses (transferCycleStatus) -----
    public static final String UNDER_RECEIPT = "معتمد – تحت الاستلام"; // with an en dash (U+2013), as shown
    public static final String PARTLY_RECEIVED = "مستلم جزئياً";
    public static final String CLOSED = "مغلق";
    public static final String RETURNED = "مرتجع";
    public static final int STATUS_DRAFT = 0;
    public static final int STATUS_UNDER_RECEIPT = 1;
    public static final int STATUS_PARTLY_RECEIVED = 2;
    public static final int STATUS_CLOSED = 3;
    public static final int STATUS_RETURNED = 4;
    public static final int STATUS_CANCELLED = 5;

    // ----- transfer request (TransferRequest API, field "status") -----
    public static final int REQUEST_DRAFT = 0;
    public static final int REQUEST_APPROVED = 1;
    public static final int REQUEST_FULLY_TRANSFERRED = 3;
    public static final int REQUEST_CANCELLED = 5;

    public StockTransferPage(WebDriver driver) {
        super(driver, InventoryScreen.STOCK_TRANSFER, PREFIX, API_RESOURCE, "code");
        api.restrictTo(r -> intOf(r, TRANSFER_KIND) >= 1, "transferKind >= 1");
    }

    /** QC 2026-12-08: the form shows the status of {@code transferCycleStatus}. */
    @Override
    public String statusField() {
        return "transferCycleStatus";
    }

    @Override
    public Map<Integer, String> statusLabels() {
        return Map.of(STATUS_DRAFT, DRAFT, STATUS_UNDER_RECEIPT, UNDER_RECEIPT, STATUS_PARTLY_RECEIVED, PARTLY_RECEIVED,
                STATUS_CLOSED, CLOSED, STATUS_RETURNED, RETURNED, STATUS_CANCELLED, CANCELLED);
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "shipmentDate", TRANSFER_KIND, "referenceDocument", "referenceShipmentCode",
                "sourceBranchName", "sourceName", "destinationBranchName", "distinationName", "approvalDate", "balance", "note");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("نوع التحويل", "النوع", "المستند المرجعي (طلب التحويل)", "تاريخ التحويل", "من فرع", "من مخزن",
                "إلى فرع", "إلى مخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of(TYPE_FIELD);
    }

    @Override
    public String codePrefix() {
        return null; // the number is given by "النوع", not on "جديد"
    }

    @Override
    public String dateField() {
        return "shipmentDate";
    }

    @Override
    public String quantityColumn() {
        return TRANSFERRED_QTY;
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
        return List.of("code", "itemId", "itemSupplierCode", "uomId", "displayPackingUnit", AVAILABLE_QTY,
                REQUESTED_QTY, PREVIOUSLY_TRANSFERRED_QTY, REMAINING_QTY, TRANSFERRED_QTY, "costPrice", "total",
                "productionDate", "expireDate", "period", "note");
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("currencyId", "costCenterId", "responsibleId");
    }

    /**
     * No header date is written or edited: "تاريخ التحويل" stays as the form gives it (today). QC run
     * 2026-12-08 16:09 (IT2612T12-000025, TR-2026-000052): the shared edit test moved it two days back and
     * the save was refused, "لا يجوز أن يسبق تاريخ التحويل تاريخ الطلب" (the request is dated today).
     * So the edit / undo tests neither change it nor expect it changed (QC request 2026-12-08).
     */
    @Override
    public Map<String, java.time.LocalDate> headerDates() {
        return Map.of();
    }

    /**
     * No line date is written: "تاريخ الإنتاج" / "تاريخ الانتهاء" of a transfer line pick the stock that
     * leaves "من مخزن", so a date the stock does not have would block the approval (the same happened to
     * supply orders, QC run 2026-12-06 11:57). The downloaded lines keep their dates.
     */
    @Override
    public Map<String, java.time.LocalDate> lineDates() {
        return Map.of();
    }

    // =====================================================================
    // Screen helpers
    // =====================================================================

    /** "المستند المرجعي (طلب التحويل)" as shown ("" when empty). */
    public String requestShown() {
        return textValue(REQUEST_FIELD).trim();
    }

    /** True when "المستند المرجعي (طلب التحويل)" cannot be typed in or picked. */
    public boolean isRequestLocked() {
        return !isInputEditable(REQUEST_FIELD);
    }

    /** True when the form shows the text "the items and warehouses come from the request". */
    public boolean showsLinesFromRequestHint() {
        Object shown = ((JavascriptExecutor) driver).executeScript(
                "return (document.querySelector('main')||document.body).innerText.replace(/\\s+/g,' ').includes(arguments[0]);",
                LINES_FROM_REQUEST_HINT);
        return Boolean.TRUE.equals(shown);
    }

    /**
     * Types of "النوع" as the system defines them: name → id ({@link #TYPE_LOOKUP}, read with the url the
     * open form loaded). Throws when the form has not loaded it.
     */
    public Map<String, Integer> typesFromApi() {
        return typesFromLookup(TYPE_LOOKUP);
    }

    /**
     * Opens the request picker, looks for request {@code code} and closes the dialog again WITHOUT
     * choosing it ({@link #isReferenceOffered}).
     *
     * @return true when the picker offers {@code code}.
     */
    public boolean isRequestOffered(String code) {
        return isReferenceOffered(REQUEST_FIELD, code);
    }

    /**
     * Text of column {@code colId} of the list rows shown now, by document number (the list must be on
     * screen). Read by row-index, as the grid splits a row over its pinned and centre parts.
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> listColumnByCode(String colId) {
        Object rows = ((JavascriptExecutor) driver).executeScript(
                "const col=arguments[0]; const out={};"
                        + "const byIndex={};"
                        + "document.querySelectorAll('.ag-root [role=\"row\"][row-index]').forEach(r=>{"
                        + "  const i=r.getAttribute('row-index'); byIndex[i]=byIndex[i]||{};"
                        + "  r.querySelectorAll('[col-id]').forEach(c=>{const t=c.innerText.trim(); if(t) byIndex[i][c.getAttribute('col-id')]=t;});"
                        + "});"
                        + "Object.values(byIndex).forEach(v=>{ if(v.code) out[v.code]=v[col]||''; });"
                        + "return out;", colId);
        Map<String, String> result = new LinkedHashMap<>();
        if (rows instanceof Map<?, ?> map) {
            map.forEach((k, v) -> result.put(String.valueOf(k), v == null ? "" : String.valueOf(v)));
        }
        log.info("List column {}: {}", colId, result);
        return result;
    }

    /** "الكمية المحولة" of every item line (item code → quantity), as shown. */
    public Map<String, java.math.BigDecimal> transferredQuantities() {
        Map<String, java.math.BigDecimal> quantities = new LinkedHashMap<>();
        for (int row = 0; row < lineCount(); row++) {
            String item = lineText(row, "code");
            if (!item.isEmpty()) {
                quantities.put(item, lineNumber(row, TRANSFERRED_QTY));
            }
        }
        return quantities;
    }
}
