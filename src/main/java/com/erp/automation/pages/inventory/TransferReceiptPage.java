package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "استلام التحويل" (المخزون → العمليات → التحويل المخزني): {@code /inventory/transfer-receipt}.
 *
 * <p>QC 2026-11-25, checked again in the browser and the API on 2026-12-09 (23 receipts):</p>
 * <ul>
 *     <li>prefix {@code transfer-receipt}; API {@code POST /api/ShipmentV/filter/5}; one receipt:
 *     {@code GET ShipmentV/<id>} (lines in {@code shipmentDetails});</li>
 *     <li>list: الرقم المرجعي، تاريخ الاستلام، المستند المرجعي (رقم التحويل)، من فرع، من مخزن، إلى فرع، إلى
 *     مخزن، تاريخ الاعتماد، البيان، الحالة. No "⋮" (so no "الاستيراد من Excel"), no "عدم اعتماد";</li>
 *     <li>header: النوع* ({@code operationTypeCategoryId}, options from {@code OperationTypeCategory/Lookup?moveId=15}:
 *     نوع استلام تحويل مخزنى 25، استلام تحويل كامل 101، جزئي 102، مع تلف 103، بفروق 104، متنوع 105); choosing it
 *     gives the number INTREC&lt;yyMM&gt;T&lt;id of the type&gt;-nnnnnn (e.g. INTREC2612T102-000005); الرقم
 *     المرجعي ({@code code}, read-only)، المستند المرجعي (رقم التحويل)* ({@code referenceShipmentCode}: picker +
 *     download ⬇, read-only after the download)، حالة التحويل (badge, e.g. «معتمد – تحت الاستلام»)، العملة /
 *     التعادل (read-only)، تاريخ الاستلام*، تاريخ الاعتماد، تاريخ التحويل (read-only; stays EMPTY after the
 *     download and on saved receipts, QC 2026-12-09)، من فرع / من مخزن* / إلى فرع / إلى مخزن* (read-only, from
 *     the transfer)، مركز التكلفة، امين المخزن، البيان، الحالة (مسودة / معتمد / ملغي);</li>
 *     <li>the picker offers the approved transfers on request (transferKind 1) «معتمد – تحت الاستلام» or
 *     «مستلم جزئياً» (transferCycleStatus 1 / 2) only; the download ({@code /add/<transfer id>?origin=InternalTransfer})
 *     brings the warehouses and one line per transfer line: الكمية المحولة ({@code transferredQty})، كميات تم
 *     استلامها سابقاً ({@code previouslyReceivedQty})، الكمية المستلمة الآن ({@code quantity}, = what is left)،
 *     الفارق ({@code difference}, shown "n (عجز)" when less is received, "n (زيادة)" when more)، التكلفة، الإجمالي
 *     = الكمية المستلمة الآن × التكلفة; totals row under the lines;</li>
 *     <li>a receipt above what is left is saved (no refusal) and, once approved, closes the transfer
 *     (INTREC2612T102-000001: 4 received of 3). API of an approved line: {@code differenceQty} = المحولة −
 *     المستلمة سابقاً − المستلمة الآن, {@code differenceType} 1 shortage / 2 excess / 0 none; a Draft has none;</li>
 *     <li>edit mode of a Draft: النوع، تاريخ الاستلام، مركز التكلفة، امين المخزن، البيان and the line cells
 *     "الكمية المستلمة الآن" and "البيان" change; the rest is read-only;</li>
 *     <li>toolbars: Draft — everything but حفظ / القيد; approved — إضافة، طباعة، طباعة الباركود، تسعير الأصناف،
 *     المرفقات، بحث، القيد، خروج، السجل; cancelled — like approved without المرفقات and القيد. "حذف" is enabled
 *     on a Draft but refused: «لايمكن حذف استلام مخزني» (INTREC2612T102-000005, 2026-12-09).</li>
 * </ul>
 */
public class TransferReceiptPage extends InventoryDocumentPage {

    public static final String PREFIX = "transfer-receipt";
    public static final String API_RESOURCE = "ShipmentV/filter/5";

    // ----- header -----
    public static final String TRANSFER_FIELD = "referenceShipmentCode";
    public static final String TYPE_FIELD = "operationTypeCategoryId";
    public static final String FROM_BRANCH = "sourceBranchId";
    public static final String FROM_WAREHOUSE = "sourceId";
    public static final String TO_BRANCH = "destinationBranchId";
    public static final String TO_WAREHOUSE = "distentionId";
    public static final String TRANSFER_DATE = "transferDate";
    /** Fields that come from the transfer and that nobody may change on a new receipt. */
    public static final List<String> LOCKED_SELECTS = List.of("currencyId", FROM_BRANCH, FROM_WAREHOUSE, TO_BRANCH, TO_WAREHOUSE);
    /** Label of the badge with the status of the transfer. */
    public static final String TRANSFER_STATUS_LABEL = "حالة التحويل";

    // ----- lines -----
    public static final String TRANSFERRED_QTY = "transferredQty";
    public static final String PREVIOUSLY_RECEIVED_QTY = "previouslyReceivedQty";
    public static final String RECEIVED_QTY = "quantity";
    public static final String DIFFERENCE = "difference";

    // ----- toolbar -----
    public static final String ACTION_ITEMS_PRICING = "itemsPricing";
    public static final String ACTION_PRINT_BARCODE = "printBarcode";

    // ----- values seen in QC (2026-12-09) -----
    /** API the form loads the options of "النوع" from. */
    public static final String TYPE_LOOKUP = "OperationTypeCategory/Lookup";
    /** Number given when "النوع" is chosen: INTREC&lt;yyMM&gt;T&lt;id of the type&gt;-nnnnnn. */
    public static final String CODE_PATTERN = "INTREC\\d{4}T\\d+-\\d{6}";
    /** "الفارق" of a line that receives less than is left. */
    public static final String SHORTAGE = "عجز";
    /** "الفارق" of a line that receives more than is left. */
    public static final String EXCESS = "زيادة";
    /** API {@code differenceType} → label shown in "الفارق". */
    public static final Map<Integer, String> DIFFERENCE_TYPES = Map.of(1, SHORTAGE, 2, EXCESS);
    /** Toast of "حذف" on a Draft receipt (QC 2026-12-09). */
    public static final String DELETE_REFUSED_MESSAGE = "لايمكن حذف استلام مخزني";

    public TransferReceiptPage(WebDriver driver) {
        super(driver, InventoryScreen.TRANSFER_RECEIPT, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "shipmentDate", "referenceDocument", "sourceBranchName", "sourceName",
                "destinationBranchName", "distinationName", "approvalDate", "note", "recordStatus");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("النوع", "المستند المرجعي (رقم التحويل)", "تاريخ الاستلام", "من مخزن", "إلى مخزن");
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
        return RECEIVED_QTY;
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
        return List.of("code", "itemId", "itemSupplierCode", "uomId", "displayPackingUnit", TRANSFERRED_QTY,
                PREVIOUSLY_RECEIVED_QTY, RECEIVED_QTY, DIFFERENCE, "costPrice", "total", "productionDate",
                "expireDate", "period", "note");
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("costCenterId", "responsibleId");
    }

    /**
     * No header date is written or edited: "تاريخ الاستلام" stays as the form gives it (today), the day the
     * tests' transfer is made (a receipt dated before its transfer would be refused, like "تحويل مخزني على
     * طلب", QC run 2026-12-08 16:09).
     */
    @Override
    public Map<String, java.time.LocalDate> headerDates() {
        return Map.of();
    }

    /**
     * No line date is written: the dates of a received line are the ones of the stock that left "من مخزن"
     * (read-only in edit mode, QC 2026-12-09).
     */
    @Override
    public Map<String, java.time.LocalDate> lineDates() {
        return Map.of();
    }

    // =====================================================================
    // Screen helpers
    // =====================================================================

    /** "حالة التحويل" as shown ("" when none). */
    public String transferStatusShown() {
        return badgeOf(TRANSFER_STATUS_LABEL);
    }

    /** "المستند المرجعي (رقم التحويل)" as shown ("" when empty). */
    public String transferShown() {
        return textValue(TRANSFER_FIELD).trim();
    }

    /** True when "المستند المرجعي (رقم التحويل)" cannot be typed in or picked. */
    public boolean isTransferLocked() {
        return !isInputEditable(TRANSFER_FIELD);
    }

    /** Opens the transfer picker, looks for {@code code} and closes it again without choosing it. */
    public boolean isTransferOffered(String code) {
        return isReferenceOffered(TRANSFER_FIELD, code);
    }

    /** Every transfer the picker of "المستند المرجعي (رقم التحويل)" offers (all its pages; nothing chosen). */
    public OfferedReferences transfersOffered() {
        return referenceDialogNumbers(TRANSFER_FIELD, 50);
    }

    /** Types of "النوع" as the system defines them: name → id ({@link #TYPE_LOOKUP}). */
    public Map<String, Integer> typesFromApi() {
        return typesFromLookup(TYPE_LOOKUP);
    }

    /** "الفارق" of a line: its quantity and its kind ({@link #SHORTAGE}, {@link #EXCESS}, "" when 0). */
    public record Difference(BigDecimal quantity, String kind) {

        @Override
        public String toString() {
            return quantity.stripTrailingZeros().toPlainString() + (kind.isEmpty() ? "" : " (" + kind + ")");
        }
    }

    private static final Pattern DIFFERENCE_TEXT = Pattern.compile("^\\s*(-?[\\d.,]+)\\s*(?:\\((.*)\\))?\\s*$");

    /**
     * "الفارق" of line {@code row} as shown, e.g. "1 (زيادة)", "2 (عجز)" or "0". Throws when the cell shows
     * something else (the test must not read an empty cell as 0).
     */
    public Difference differenceAt(int row) {
        String shown = lineText(row, DIFFERENCE).trim();
        Matcher m = DIFFERENCE_TEXT.matcher(shown);
        if (!m.matches()) {
            throw new IllegalStateException("\"الفارق\" of line " + (row + 1) + " is [" + shown + "], not \"n (عجز|زيادة)\".");
        }
        BigDecimal quantity = new BigDecimal(m.group(1).replace(",", ""));
        return new Difference(quantity, m.group(2) == null ? "" : m.group(2).trim());
    }

    /**
     * The "الفارق" that line {@code row} must show from its quantities: |المحولة − المستلمة سابقاً − المستلمة
     * الآن|, "عجز" when it is above 0, "زيادة" when below, "" when 0.
     */
    public Difference expectedDifferenceAt(int row) {
        BigDecimal left = lineNumber(row, TRANSFERRED_QTY).subtract(lineNumber(row, PREVIOUSLY_RECEIVED_QTY))
                .subtract(lineNumber(row, RECEIVED_QTY));
        return new Difference(left.abs(), left.signum() > 0 ? SHORTAGE : left.signum() < 0 ? EXCESS : "");
    }

    /** {@code colId} of every item line (item code → number), as shown. */
    public Map<String, BigDecimal> lineNumbersByItem(String colId) {
        Map<String, BigDecimal> values = new LinkedHashMap<>();
        for (int row = 0; row < lineCount(); row++) {
            String item = lineText(row, "code");
            if (!item.isEmpty()) {
                values.put(item, lineNumber(row, colId));
            }
        }
        return values;
    }

    /** Row of item {@code code}, or -1. */
    public int rowOfItem(String code) {
        for (int row = 0; row < lineCount(); row++) {
            if (code.equals(lineText(row, "code"))) {
                return row;
            }
        }
        return -1;
    }
}
