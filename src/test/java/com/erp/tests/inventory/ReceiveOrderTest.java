package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.inventory.ReceiveOrderPage;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.erp.automation.pages.inventory.ReceivedNotificationPage;
import com.erp.automation.ui.DocumentApi;
import org.testng.annotations.DataProvider;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.Set;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * أمر الاستلام (المخزون → العمليات → أمر الاستلام).
 *
 * <p>A receive order is made from a purchase order ("المستند المرجعي*"), so a new one is
 * filled by picking a purchase order (see {@link #fillNewDocument()}). Shared tests:
 * {@link InventoryDocumentBaseTest}. Screen facts: {@link ReceiveOrderPage}.</p>
 */
public class ReceiveOrderTest extends InventoryDocumentBaseTest<ReceiveOrderPage> {

    @Override
    protected ReceiveOrderPage createPage() {
        return new ReceiveOrderPage(driver);
    }

    private static final String SCREEN = "recieve-orders";

    // =====================================================================
    // Shared tests of InventoryDocumentBaseTest that apply to this screen, numbered in
    // this page's run order. Each one only calls the shared test; the steps are in
    // InventoryDocumentBaseTest. Tests that do not apply to this screen are not declared.
    // =====================================================================

    @Override
    @Test(priority = 1, groups = {"inventory", SCREEN, "navigation"},
            description = "المخزون → العمليات → the screen link opens the screen's list")
    public void menuLinkOpensList() {
        super.menuLinkOpensList();
    }

    @Override
    @Test(priority = 2, groups = {"inventory", SCREEN, "list"},
            description = "The list shows every expected column")
    public void listShowsExpectedColumns() {
        super.listShowsExpectedColumns();
    }

    @Override
    @Test(priority = 3, groups = {"inventory", SCREEN, "list"},
            description = "The list total (pager) equals the number of documents in the API")
    public void listTotalMatchesApi() {
        super.listTotalMatchesApi();
    }

    @Override
    @Test(priority = 4, groups = {"inventory", SCREEN, "navigation", "list"},
            description = "List row ⋯ → \"عرض\" opens that document")
    public void userCanOpenDocumentFromListRowActions() {
        super.userCanOpenDocumentFromListRowActions();
    }

    @Override
    @Test(priority = 5, groups = {"inventory", SCREEN, "navigation", "list"},
            description = "Double-click on a list row opens that document")
    public void userCanOpenDocumentByDoubleClickOnListRow() {
        super.userCanOpenDocumentByDoubleClickOnListRow();
    }

    @Override
    @Test(priority = 6, groups = {"inventory", SCREEN, "search"},
            description = "List search by number shows that document")
    public void userCanSearchListByCode() {
        super.userCanSearchListByCode();
    }

    @Override
    @Test(priority = 7, groups = {"inventory", SCREEN, "search"},
            description = "List search for a text no document has shows no rows")
    public void listSearchWithoutMatchShowsNoRows() {
        super.listSearchWithoutMatchShowsNoRows();
    }

    @Override
    @Test(priority = 8, groups = {"inventory", SCREEN, "search"},
            description = "Record search (magnifier) in the form opens the document typed")
    public void userCanOpenDocumentFromRecordSearch() {
        super.userCanOpenDocumentFromRecordSearch();
    }

    @Override
    @Test(priority = 9, groups = {"inventory", SCREEN, "navigation"},
            description = "Record navigation: first / −10 / back / next / +10 / last open the expected document, its position and the button states (waits before each click)")
    public void userCanNavigateBetweenRecords() {
        super.userCanNavigateBetweenRecords();
    }

    @Override
    @Test(priority = 10, groups = {"inventory", SCREEN, "pagination"},
            description = "List pager: first page starts at 1, last page ends at the total, Next follows page by page")
    public void userCanNavigateListPagination() {
        super.userCanNavigateListPagination();
    }

    @Override
    @Test(priority = 11, groups = {"inventory", SCREEN, "new"},
            description = "\"جديد\" opens an empty document in Add mode: number (when given on open), today's date, no status")
    public void newButtonOpensEmptyDocument() {
        super.newButtonOpensEmptyDocument();
    }

    @Override
    @Test(priority = 12, groups = {"inventory", SCREEN, "new", "validation"},
            description = "A new document marks exactly the expected required fields with *")
    public void newDocumentMarksRequiredFields() {
        super.newDocumentMarksRequiredFields();
    }

    @Override
    @Test(priority = 13, groups = {"inventory", SCREEN, "new"},
            description = "A new document shows the expected line columns")
    public void newDocumentShowsLineColumns() {
        super.newDocumentShowsLineColumns();
    }

    @Override
    @Test(priority = 14, groups = {"inventory", SCREEN, "new", "validation"},
            description = "An empty document cannot be saved: save disabled, or an error and the required fields marked")
    public void userCannotSaveEmptyDocument() {
        super.userCannotSaveEmptyDocument();
    }

    @Override
    @Test(priority = 15, groups = {"inventory", SCREEN, "create"},
            description = "Create a document (required header + one item line): saved, number given, expected status, in the API")
    public void userCanCreateDocument() {
        super.userCanCreateDocument();
    }

    @Override
    @Test(priority = 16, groups = {"inventory", SCREEN, "create", "lines"},
            description = "A new document keeps its header and lines after save and reload")
    public void savedDocumentKeepsHeaderAndLines() {
        super.savedDocumentKeepsHeaderAndLines();
    }

    @Override
    @Test(priority = 17, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: a new \"البيان\" is saved and shown after reload")
    public void userCanEditDraftDescription() {
        super.userCanEditDraftDescription();
    }

    @Override
    @Test(priority = 18, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft, change \"البيان\", then Undo: the saved value is back")
    public void undoRestoresSavedValues() {
        super.undoRestoresSavedValues();
    }

    @Override
    @Test(priority = 18, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: every header field and every line cell change except \"اسم الصنف\"; all is kept after save and reopening")
    public void userCanEditEveryFieldOfDraft() {
        super.userCanEditEveryFieldOfDraft();
    }

    @Override
    @Test(priority = 18, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: change every header field and line cell, then Undo: every saved value is back")
    public void undoRestoresEveryField() {
        super.undoRestoresEveryField();
    }

    @Override
    @Test(priority = 19, groups = {"inventory", SCREEN, "delete"},
            description = "Delete a Draft: success, not in the API any more, and the list searched by its number does not show it")
    public void userCanDeleteDraft() {
        super.userCanDeleteDraft();
    }

    @Override
    @Test(priority = 20, groups = {"inventory", SCREEN, "approve"},
            description = "Approve a Draft: status changes, approval date is today, edit/delete follow the approved rule")
    public void userCanApproveDraft() {
        super.userCanApproveDraft();
    }

    @Override
    @Test(priority = 21, groups = {"inventory", SCREEN, "approve"},
            description = "Disapprove an Approved document: back to Draft")
    public void userCanDisapproveApproved() {
        super.userCanDisapproveApproved();
    }

    @Override
    @Test(priority = 22, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "statusesWithRule",
            description = "Toolbar of a document matches its status (enabled / disabled actions observed in QC)")
    public void toolbarMatchesStatus(String label) {
        super.toolbarMatchesStatus(label);
    }

    @Override
    @Test(priority = 23, groups = {"inventory", SCREEN, "menu"},
            description = "\"⋮\" of a saved document offers the expected items")
    public void formMenuOffersExpectedItems() {
        super.formMenuOffersExpectedItems();
    }

    @Override
    @Test(priority = 24, groups = {"inventory", SCREEN, "excel"},
            description = "⋮ → التصدير الى Excel: an .xlsx with the document's items is downloaded")
    public void userCanExportDocumentToExcel() {
        super.userCanExportDocumentToExcel();
    }

    @Override
    @Test(priority = 25, enabled = false, groups = {"inventory", SCREEN, "print"},
            description = "Print preview of a random document shows its number; save as PDF downloads a PDF")
    public void userCanPrintDocumentAsPdf() {
        super.userCanPrintDocumentAsPdf();
    }

    @Override
    @Test(priority = 26, groups = {"inventory", SCREEN, "log"},
            description = "Transaction log: the first entry is the creation")
    public void userCanViewTransactionLog() {
        super.userCanViewTransactionLog();
    }

    @Override
    @Test(priority = 27, groups = {"inventory", SCREEN, "exit"},
            description = "Close a viewed document, a Draft (view and edit mode) and a new one: each returns to the list")
    public void userCanExitDocument() {
        super.userCanExitDocument();
    }

    @Override
    protected String notePrefix() {
        return "أمر استلام آلي ";
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        return Map.of(
                DRAFT, ToolbarRule.of(Set.of(ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_APPROVE), Set.of(ACTION_SAVE)),
                APPROVED, ToolbarRule.of(Set.of(ACTION_ADD, ACTION_APPROVE), Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE)));
    }

    @Override
    protected List<String> expectedMenuItems() {
        List<String> items = new ArrayList<>(List.of(MENU_EXPORT_EXCEL, ReceiveOrderPage.MENU_FOLLOW_PURCHASE_ORDER,
                ReceiveOrderPage.MENU_CREATE_PURCHASE_INVOICE, ReceiveOrderPage.MENU_APPROVE_ALL_NOTIFICATIONS));
        items.addAll(ReceiveOrderPage.NOTIFICATION_ITEMS.keySet());
        return items;
    }

    /**
     * المستند المرجعي (a purchase order, downloaded) → every header field → every editable cell of
     * every line. QC run 2026-12-02 12:20: downloading the purchase order empties "النوع*", so the
     * save did nothing; "النوع" is filled after the download (and again before saving if emptied).
     */
    @Override
    protected void fillNewDocument() {
        if (!page.hasReferencePicker("referenceDocument")) {
            throw new SkipException("\"المستند المرجعي\" has no picker on a new receive order.");
        }
        if (pickPurchaseOrderWithBranchAndWarehouse().isEmpty()) {
            throw new SkipException("No approved purchase order with a branch and a warehouse is offered for a new receive order.");
        }
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> page.itemLineCount() > 0);
        if (page.itemLineCount() == 0) {
            throw new SkipException("The chosen purchase order brought no line.");
        }
        fillEveryHeaderField();
        fillEveryLineCell();
        refillEmptiedRequired();
        page.setNote(uniqueNote());
    }

    /**
     * "المستند المرجعي" ← a purchase order that has a branch and a warehouse. The candidates come from
     * {@code POST /api/PurchasOrder/filter} (QC 2026-12-02: 394 records; fields isApproved, isCanceled,
     * branchId, warehouseId); approved, not cancelled ones with both are tried in random order (at most
     * 5) in the picker, which offers only the orders that can still be received.
     *
     * @return the number chosen, or "" when none of them is offered
     */
    private String pickPurchaseOrderWithBranchAndWarehouse() {
        for (String code : purchaseOrdersWithBranchAndWarehouse()) {
            String number = page.pickReference("referenceDocument", code);
            if (!number.isEmpty()) {
                Map<String, Object> order = new DocumentApi(driver, PURCHASE_ORDER_API).byCode(code);
                log.info("المستند المرجعي = {} (فرع [{}], مخزن [{}]).", number,
                        order == null ? "?" : order.get("branchName"), order == null ? "?" : order.get("warehouseName"));
                return number;
            }
        }
        return "";
    }

    /**
     * ⋮ → "متابعة من أمر شراء" → the row of a purchase order with a branch and a warehouse (same
     * candidates as {@link #pickPurchaseOrderWithBranchAndWarehouse()}) → "موافق".
     *
     * @return the number shown in "المستند المرجعي", or "" when the dialog offers none of them
     */
    private String followPurchaseOrderWithBranchAndWarehouse() {
        for (String code : purchaseOrdersWithBranchAndWarehouse()) {
            page.clickMenuItem(ReceiveOrderPage.MENU_FOLLOW_PURCHASE_ORDER);
            if (!page.selectRowInOpenDialogByNumber(code, 40)) {
                log.info("\"متابعة من أمر شراء\" does not offer {} → next one.", code);
                new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
                form.waitForDialogToClose(Duration.ofSeconds(3));
                continue;
            }
            page.confirmDialog();
            becomesTrue(Duration.ofSeconds(10), () -> !page.textValue("referenceDocument").isBlank());
            String number = page.textValue("referenceDocument").trim();
            log.info("⋮ متابعة من أمر شراء → {}.", number);
            return number;
        }
        return "";
    }

    /** Approved, not cancelled purchase orders with a branch and a warehouse (API), in random order, at most 5. */
    private List<String> purchaseOrdersWithBranchAndWarehouse() {
        List<String> codes = new ArrayList<>(new DocumentApi(driver, PURCHASE_ORDER_API)
                .find(r -> DocumentApi.isTrue(r, "isApproved") && !DocumentApi.isTrue(r, "isCanceled")
                        && r.get("branchId") != null && r.get("warehouseId") != null
                        && r.get("code") != null)
                .stream().map(r -> String.valueOf(r.get("code"))).distinct().toList());
        Collections.shuffle(codes);
        log.info("Purchase orders with a branch and a warehouse: {}.", codes.size());
        return codes.subList(0, Math.min(5, codes.size()));
    }

    private static final String PURCHASE_ORDER_API = "PurchasOrder";

    /**
     * Line cells the edit tests change: only those the grid lets change on a receive order
     * (QC run 2026-12-02 16:02: the shared way typed into "الكمية في الفاتورة", which is locked —
     * "Could not set quantity of line 1 to 3; it shows [2.000]").
     */
    @Override
    protected List<String> lineCellsToEdit() {
        return List.of("receivedQty", "actualCost", "actualDiscountRate", "actualAdditionRate", "freeQuantities", "note");
    }

    /**
     * As the shared values, but every "line.&lt;col&gt;" is read from the grid's data (API), not from the
     * screen: AG Grid does not render a column scrolled out of view, so a far cell read "" both before
     * and after saving and a lost value would pass unnoticed.
     */
    @Override
    protected Map<String, String> editableValues() {
        Map<String, String> values = super.editableValues();
        page.openLinesTab(ReceiveOrderPage.LINE_TABS.get(0));
        int row = firstGridItemRow();
        if (row < 0) {
            return values;
        }
        Map<String, Object> data = rowData(row);
        values.put("line.itemId", gridValue(data.get("itemId")));
        for (String col : lineCellsToEdit()) {
            values.put("line." + col, gridValue(data.get(col)));
        }
        return values;
    }

    /** First line of the grid with an item (grid data), or -1. */
    private int firstGridItemRow() {
        int count = gridRowCount();
        for (int row = 0; row < count; row++) {
            if (rowData(row).get("itemId") != null) {
                return row;
            }
        }
        return -1;
    }

    /** A grid value as text: numbers without trailing zeros (2.000 → 2), null → "". */
    private static String gridValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Number n) {
            return new BigDecimal(n.toString()).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value).trim();
    }

    /** Edit mode: every editable cell of line {@code row} gets a new value, through the grid API. */
    @Override
    protected void editLineCells(int row) {
        page.openLinesTab(ReceiveOrderPage.LINE_TABS.get(0));
        page.waitForGridToSettle();
        Map<String, Object> data = rowData(row);
        Map<String, Object> values = new java.util.LinkedHashMap<>();
        // The shared check after reopening expects the quantity column (الكمية المستلمة) = editedQuantity()
        // (QC run 2026-12-02 16:14: 19 → 18 was refused, "expected 3").
        values.put("receivedQty", Double.parseDouble(editedQuantity()));
        values.put("actualCost", number(String.valueOf(data.get("actualCost"))).add(BigDecimal.ONE).doubleValue());
        values.put("actualDiscountRate", number(String.valueOf(data.get("actualDiscountRate"))).add(BigDecimal.ONE).doubleValue());
        values.put("actualAdditionRate", number(String.valueOf(data.get("actualAdditionRate"))).add(BigDecimal.ONE).doubleValue());
        values.put("freeQuantities", number(String.valueOf(data.get("freeQuantities"))).add(BigDecimal.ONE).doubleValue());
        Object note = data.get("note");
        values.put("note", (note == null || String.valueOf(note).isBlank() ? "سطر آلي" : String.valueOf(note)) + " معدل");
        log.info("Edited line {}: {}", row + 1, setCells(row, values));
        refillEmptyAgreedPrices();
        page.waitForGridToSettle();
    }

    /**
     * Every line needs "السعر المتفق عليه*". QC run 2026-12-02 16:25: after "تكاليف الأصناف" was changed
     * to "تكلفة امر الشراء" (update the costs), line 2 lost it and the save was refused ("الصف 2 - السعر
     * المتفق عليه: هذا الحقل مطلوب"). An empty or 0 one is set to the line's cost (1 when it has none).
     */
    private void refillEmptyAgreedPrices() {
        int lines = gridRowCount();
        for (int line = 0; line < lines; line++) {
            Map<String, Object> data = rowData(line);
            if (data.get("itemId") == null || number(String.valueOf(data.get("actualCost"))).signum() != 0) {
                continue;
            }
            BigDecimal cost = number(String.valueOf(data.get("cost")));
            double price = cost.signum() > 0 ? cost.doubleValue() : 1d;
            log.info("Line {} had no \"السعر المتفق عليه\" → {}", line + 1, setCells(line, Map.of("actualCost", price)));
        }
    }

    /** Required selects, رقم فاتورة المورد, the optional selects and date, تعميم خصم (type + value). */
    private void fillEveryHeaderField() {
        page.fillSelectsInOrder(List.of("operationTypeCategoryId"), MAX_DEPENDENT_ATTEMPTS);
        page.setTextInput("vendorInvoiceCode", "INV-" + System.currentTimeMillis());
        for (String field : List.of("branchId", "warehouseId", "tagId")) {
            if (isEmpty(field)) {
                page.fillSelectsInOrder(List.of(field), MAX_DEPENDENT_ATTEMPTS);
            }
        }
        page.fillOptionalHeader(); // العملة، مركز التكلفة، طريقة احتساب الضريبة، التاريخ، امين المخزن، تكاليف الأصناف
        try {
            page.selectRandomOption("bulkDiscountType", o -> !o.isBlank() && !o.equals("اختر") && !o.contains("نوع الخصم"));
            page.confirmDialogIfShown(Duration.ofMillis(800));
            becomesTrue(Duration.ofSeconds(3), () -> page.isInputEditable("bulkDiscountAmount"));
            page.typeTextInput("bulkDiscountAmount", BULK_DISCOUNT);
            page.confirmDialogIfShown(Duration.ofMillis(800));
            log.info("تعميم خصم على الأصناف: [{}] {}", page.selectedText("bulkDiscountType"), BULK_DISCOUNT);
        } catch (RuntimeException locked) {
            log.warn("\"تعميم خصم على الأصناف\" not filled: {}", locked.getMessage());
        }
    }

    /**
     * Every cell the screen lets change (QC 2026-12-02, edit/7, grid scrolled to its end):
     * <ul>
     *     <li>"تفاصيل الفاتورة": الكمية المستلمة، الخصم المتفق عليه%، الاضافة المتفق عليها%، السعر المتفق
     *     عليه، الكمية المجانية، البيان (locked: الكمية في الفاتورة، الوحدة، التكلفة، الخصم%، الخصم، الإضافة%،
     *     the differences and totals). The value and the % of a pair are linked, so only the % is set;</li>
     *     <li>"الخصومات والإضافات": الحساب، التأثير على التكلفة، العملة، البيان and, on a discount line, نسبة
     *     الخصم / الخصم المتفق عليه%, on an addition line, نسبة الإضافي / الاضافة المتفق عليها%.</li>
     * </ul>
     * A cell still locked is logged and left.
     */
    private void fillEveryLineCell() {
        page.openLinesTab(ReceiveOrderPage.LINE_TABS.get(0));
        page.waitForGridToSettle();
        // Every line comes from the purchase order: all are edited, none is "cleaned up" (a column
        // scrolled out of view reads "" and every line looked empty — QC run 2026-12-02 12:50).
        int lines = gridRowCount();
        for (int row = 0; row < lines; row++) {
            Map<String, Object> data = rowData(row);
            BigDecimal invoiced = number(String.valueOf(data.get("quantity")));
            BigDecimal received = invoiced.compareTo(BigDecimal.ONE) > 0 ? invoiced.subtract(BigDecimal.ONE) : invoiced;
            BigDecimal cost = number(String.valueOf(data.get("cost")));
            Map<String, Object> values = new java.util.LinkedHashMap<>();
            values.put("receivedQty", received.doubleValue());
            values.put("actualCost", cost.add(BigDecimal.ONE).doubleValue());
            values.put("actualDiscountRate", LINE_DISCOUNT_RATE);
            values.put("actualAdditionRate", LINE_ADDITION_RATE);
            values.put("freeQuantities", FREE_QUANTITY);
            values.put("note", "سطر آلي " + (row + 1));
            log.info("تفاصيل الفاتورة line {}: {}", row + 1, setCells(row, values));
        }
        page.waitForGridToSettle();
        fillDiscountsAndAdditions();
        page.openLinesTab(ReceiveOrderPage.LINE_TABS.get(0));
    }

    /**
     * "الخصومات والإضافات": الحساب، التأثير على التكلفة، العملة (lists, chosen in the grid), then the
     * rates and "البيان" the line lets change (a discount line: الخصم المتفق عليه%; an addition line:
     * نسبة الإضافي، الاضافة المتفق عليها%). Locked cells are skipped by the grid's own rule.
     */
    private void fillDiscountsAndAdditions() {
        page.openLinesTab(ReceiveOrderPage.LINE_TABS.get(1));
        page.waitForGridToSettle();
        int lines = gridRowCount();
        log.info("\"الخصومات والإضافات\": {} line(s).", lines);
        for (int row = 0; row < lines; row++) {
            for (String option : List.of("accountId", "influencingOnCost", "currencyId")) {
                try {
                    cellText(row, option);
                    page.setLineOption(row, option);
                } catch (RuntimeException locked) {
                    log.warn("Discounts line {} {} not changed: {}", row + 1, option, locked.getMessage());
                }
            }
            page.stopCellEditing();
            Map<String, Object> values = new java.util.LinkedHashMap<>();
            values.put("actualDiscountRate", DISCOUNT_LINE_RATE);
            values.put("additionRate", ADDITION_LINE_RATE);
            values.put("actualAdditionRate", ADDITION_LINE_RATE);
            values.put("note", "خصم/اضافة آلي " + (row + 1));
            log.info("الخصومات والإضافات line {}: {}", row + 1, setCells(row, values));
        }
        page.waitForGridToSettle();
    }

    /** Finds the AG Grid API of the visible grid (React class component above .ag-root-wrapper). */
    private static final String GRID_API_JS =
            "const el = [...document.querySelectorAll('.ag-root-wrapper')].find(r => r.offsetParent);"
                    + "let api = null;"
                    + "for (let e = el; e && !api; e = e.parentElement) {"
                    + "  for (const k of Object.keys(e).filter(k => k.startsWith('__reactFiber'))) {"
                    + "    for (let f = e[k], d = 0; f && d < 40 && !api; d++, f = f.return) {"
                    + "      const sn = f.stateNode;"
                    + "      if (sn && sn.api && typeof sn.api.getDisplayedRowAtIndex === 'function') { api = sn.api; }"
                    + "    }"
                    + "  }"
                    + "}";

    /**
     * Sets cells of line {@code row} through the grid API (rowNode.setDataValue): the screen's
     * own change handlers run (الفارق، the linked value of a %, the totals), with no editor to open,
     * so a line takes well under a second (QC 2026-12-02: the editor way took ~30 s per cell when a
     * column was out of view). A cell the grid says is not editable on this line is left as "locked".
     *
     * @return column → value shown after the change, or "locked"
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> setCells(int row, Map<String, Object> values) {
        Object result = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(GRID_API_JS
                + "if (!api) { return null; }"
                + "const node = api.getDisplayedRowAtIndex(arguments[0]);"
                + "if (!node) { return null; }"
                + "const out = {};"
                + "for (const [col, v] of Object.entries(arguments[1])) {"
                + "  const c = api.getColumn(col);"
                + "  if (!c || !c.isCellEditable(node)) { out[col] = 'locked'; continue; }"
                + "  node.setDataValue(col, (typeof v === 'string' && /^-?\\d+(\\.\\d+)?$/.test(v)) ? Number(v) : v);"
                + "  out[col] = String(node.data[col]);"
                + "}"
                + "api.refreshCells({ rowNodes: [node], force: true });"
                + "return out;", row, values);
        if (result == null) {
            throw new IllegalStateException("No grid API or no line " + (row + 1) + " in the visible grid.");
        }
        return (Map<String, Object>) result;
    }

    /** Data of line {@code row} of the visible grid (every column, rendered or not). */
    @SuppressWarnings("unchecked")
    private Map<String, Object> rowData(int row) {
        Object data = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(GRID_API_JS
                + "const node = api && api.getDisplayedRowAtIndex(arguments[0]);"
                + "return node ? JSON.parse(JSON.stringify(node.data)) : {};", row);
        return data == null ? Map.of() : (Map<String, Object>) data;
    }

    /** Lines of the visible grid, from the grid API. */
    private int gridRowCount() {
        Object count = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(GRID_API_JS
                + "return api ? api.getDisplayedRowCount() : 0;");
        return count == null ? 0 : ((Number) count).intValue();
    }

    /**
     * Text of cell {@code col} of line {@code row} in the visible grid; the grid is scrolled
     * sideways until the column is rendered ("" when it never is).
     */
    private String cellText(int row, String col) {
        Object text = ((org.openqa.selenium.JavascriptExecutor) driver).executeAsyncScript(
                "const row = arguments[0], col = arguments[1], done = arguments[arguments.length - 1];"
                        + "const root = [...document.querySelectorAll('.ag-root-wrapper')].find(r => r.offsetParent);"
                        + "if (!root) { done(''); return; }"
                        + "const vp = root.querySelector('.ag-body-horizontal-scroll-viewport');"
                        + "const find = () => root.querySelector('.ag-center-cols-container [row-index=\"' + row + '\"] [col-id=\"' + col + '\"]');"
                        + "let i = 0, dir = -1;"
                        + "const step = () => {"
                        + "  const c = find();"
                        + "  if (c) { done(c.innerText.trim()); return; }"
                        + "  if (!vp || i > 60) { done(''); return; }"
                        + "  if (i === 0) { vp.scrollLeft = 0; } else {"
                        + "    const before = vp.scrollLeft; vp.scrollLeft = before + dir * 250;"
                        + "    if (vp.scrollLeft === before) { if (dir === -1) { dir = 1; vp.scrollLeft = before + 250; } else { done(''); return; } }"
                        + "  }"
                        + "  i++; setTimeout(step, 60);"
                        + "};"
                        + "step();", row, col);
        return text == null ? "" : text.toString();
    }



    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }


    /** A required select emptied by a later field (e.g. "النوع" by the download) is filled again. */
    private void refillEmptiedRequired() {
        for (String field : List.of("operationTypeCategoryId", "branchId", "warehouseId", "tagId")) {
            if (isEmpty(field)) {
                String chosen = page.selectRandomOption(field, o -> !o.isBlank() && !o.startsWith("اختر"));
                page.confirmDialogIfShown(Duration.ofMillis(800));
                log.info("{} was emptied → filled again with [{}].", field, chosen);
            }
        }
    }

    /** Empty, "اختر" or a placeholder such as "اختر النوع". */
    private boolean isEmpty(String field) {
        String text = page.selectedText(field).trim();
        return text.isEmpty() || text.startsWith("اختر");
    }

    private static final String BULK_DISCOUNT = "5";
    private static final String LINE_DISCOUNT_RATE = "2";
    private static final String LINE_ADDITION_RATE = "1";
    private static final String FREE_QUANTITY = "1";
    private static final String DISCOUNT_LINE_RATE = "3";
    private static final String ADDITION_LINE_RATE = "1";

    @Test(priority = 28, groups = {"inventory", SCREEN, "receive-orders"},
            description = "Line tabs \"تفاصيل الفاتورة\" and \"الخصومات والإضافات\" are shown; the first is active")
    public void lineTabsAreShown() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.isLinesTabActive(ReceiveOrderPage.LINE_TABS.get(0)), "\"تفاصيل الفاتورة\" is not the active tab.");
        page.openLinesTab(ReceiveOrderPage.LINE_TABS.get(1));
        softly.assertTrue(page.isLinesTabActive(ReceiveOrderPage.LINE_TABS.get(1)), "\"الخصومات والإضافات\" did not open.");
        softly.assertAll();
    }

    @Test(priority = 29, groups = {"inventory", SCREEN, "receive-orders", "menu"},
            description = "\"انشاء فاتورة مشتريات\" is disabled on a Draft and on an approved order with a pending notification; enabled on an approved, not invoiced order whose notifications are all approved, where it opens a purchase invoice whose \"المستند المرجعي\" is the order")
    public void createPurchaseInvoiceOnlyFromApprovedOrder() {
        SoftAssert softly = new SoftAssert();
        if (page.openRandom(r -> !ReceiveOrderPage.isApproved(r)).isPresent()) {
            softly.assertFalse(page.menuItemStates().getOrDefault(ReceiveOrderPage.MENU_CREATE_PURCHASE_INVOICE, false),
                    "\"انشاء فاتورة مشتريات\" must be disabled on the Draft " + page.code() + ".");
        }
        if (page.openRandom(r -> ReceiveOrderPage.isApproved(r) && !ReceiveOrderPage.allNotificationsPosted(r)).isPresent()) {
            softly.assertFalse(page.menuItemStates().getOrDefault(ReceiveOrderPage.MENU_CREATE_PURCHASE_INVOICE, false),
                    "\"انشاء فاتورة مشتريات\" must be disabled on the approved " + page.code() + " (a notification is not approved).");
        }
        // Only an order with every notification approved AND no purchase invoice yet is opened here.
        if (page.openRandom(r -> ReceiveOrderPage.isApproved(r) && ReceiveOrderPage.allNotificationsPosted(r)
                && !ReceiveOrderPage.isInvoiced(r)).isPresent()) {
            String code = page.waitForCode();
            boolean enabled = page.menuItemStates().getOrDefault(ReceiveOrderPage.MENU_CREATE_PURCHASE_INVOICE, false);
            softly.assertTrue(enabled,
                    "\"انشاء فاتورة مشتريات\" must be enabled on the approved " + code + " (all notifications approved, not invoiced).");
            if (enabled) {
                // QC 2026-12-02 (PURCHDR2608-000001): opens /purchase/invoice-local/add/{id}?typeName=PurchaseReciept,
                // a new local purchase invoice whose "المستند المرجعي" is the receive order (not saved here).
                page.clickMenuItemAndFollow(ReceiveOrderPage.MENU_CREATE_PURCHASE_INVOICE, ReceiveOrderPage.PURCHASE_INVOICE_PATH);
                becomesTrue(Duration.ofSeconds(15), () -> !page.textValue("referenceDocument").isBlank());
                String reference = page.textValue("referenceDocument").trim();
                log.info("Purchase invoice {} opened from {}: المستند المرجعي = {}.", page.textValue("invoiceCode"), code, reference);
                softly.assertTrue(driver.getCurrentUrl().contains("typeName=PurchaseReciept"),
                        "The invoice opened from " + code + " is not made from a receive order: " + driver.getCurrentUrl() + ".");
                softly.assertEquals(reference, code,
                        "\"المستند المرجعي\" of the purchase invoice opened from " + code + ".");
            }
        }
        softly.assertAll();
    }

    @Test(priority = 30, groups = {"inventory", SCREEN, "receive-orders", "calculation"},
            description = "Line \"الفارق\" = الكمية في الفاتورة − الكمية المستلمة")
    public void lineDifferenceIsInvoiceMinusReceived() {
        openRandomOrSkip(r -> true);
        page.waitForGridToSettle();
        int lines = page.lineCount();
        SoftAssert softly = new SoftAssert();
        for (int row = 0; row < lines; row++) {
            if (page.lineText(row, "code").isEmpty()) {
                continue;
            }
            BigDecimal expected = page.lineNumber(row, "quantity").subtract(page.lineNumber(row, "receivedQty"));
            softly.assertEquals(page.lineNumber(row, "differenceQty").abs().compareTo(expected.abs()), 0,
                    "Line " + (row + 1) + " of " + page.code() + ": الفارق " + page.lineNumber(row, "differenceQty")
                            + " ≠ " + expected + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 32, groups = {"inventory", SCREEN, "receive-orders"},
            description = "The list's \"المستند المرجعي\" of an order made from a purchase order is that order's number")
    public void referenceDocumentIsThePurchaseOrder() {
        Map<String, Object> record = openRandomOrSkip(r -> r.get("purchaseOrderCode") != null);
        assertEquals(page.textValue("referenceDocument").trim(), String.valueOf(record.get("purchaseOrderCode")),
                "\"المستند المرجعي\" of " + page.code() + ".");
        assertTrue(String.valueOf(record.get("referenceDocument")).startsWith("PO"), "Reference is not a purchase order.");
    }

    // ----- "⋮" menu of the receive order (QC request 2026-12-02) -----

    @Test(priority = 33, groups = {"inventory", SCREEN, "receive-orders", "menu"},
            description = "\"⋮\" of a Draft offers \"انشاء طلب اعتماد تكاليف\"; of an Approved order \"طلبات اعتماد التكاليف الجديده\" (and not the other)")
    public void costRequestItemFollowsStatus() {
        SoftAssert softly = new SoftAssert();
        boolean checked = false;
        if (page.openRandom(r -> !ReceiveOrderPage.isApproved(r)).isPresent()) {
            Map<String, Boolean> items = page.menuItemStates();
            softly.assertTrue(items.getOrDefault(ReceiveOrderPage.MENU_CREATE_COST_REQUEST, false),
                    "\"" + ReceiveOrderPage.MENU_CREATE_COST_REQUEST + "\" is not enabled on the Draft " + page.code() + ": " + items + ".");
            softly.assertFalse(items.containsKey(ReceiveOrderPage.MENU_NEW_COST_REQUESTS),
                    "\"" + ReceiveOrderPage.MENU_NEW_COST_REQUESTS + "\" is shown on the Draft " + page.code() + ".");
            checked = true;
        }
        if (page.openRandom(ReceiveOrderPage::isApproved).isPresent()) {
            Map<String, Boolean> items = page.menuItemStates();
            softly.assertTrue(items.containsKey(ReceiveOrderPage.MENU_NEW_COST_REQUESTS),
                    "\"" + ReceiveOrderPage.MENU_NEW_COST_REQUESTS + "\" is not shown on the approved " + page.code() + ": " + items.keySet() + ".");
            softly.assertFalse(items.containsKey(ReceiveOrderPage.MENU_CREATE_COST_REQUEST),
                    "\"" + ReceiveOrderPage.MENU_CREATE_COST_REQUEST + "\" is shown on the approved " + page.code() + ".");
            checked = true;
        }
        if (!checked) {
            throw new SkipException("QC has no receive order.");
        }
        softly.assertAll();
    }

    @Test(priority = 34, groups = {"inventory", SCREEN, "receive-orders", "menu"},
            description = "Draft in view mode: only \"التصدير الى Excel\" and \"انشاء طلب اعتماد تكاليف\" are enabled; follow, invoice and every notification are disabled")
    public void draftMenuEnablesOnlyExcelAndCostRequest() {
        openRandomOrSkip(r -> !ReceiveOrderPage.isApproved(r));
        Map<String, Boolean> items = page.menuItemStates();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(items.getOrDefault(MENU_EXPORT_EXCEL, false), "Excel is disabled on the Draft " + page.code() + ".");
        for (String disabled : disabledOnDraft()) {
            softly.assertFalse(items.getOrDefault(disabled, false),
                    "[" + disabled + "] must be disabled on the Draft " + page.code() + " (view mode).");
        }
        softly.assertAll();
    }

    @Test(priority = 35, groups = {"inventory", SCREEN, "receive-orders", "menu"},
            description = "\"متابعة من أمر شراء\" is disabled on a Draft in view mode and enabled after \"تعديل\"")
    public void followFromPurchaseOrderEnabledOnlyInEditMode() {
        openRandomOrSkip(r -> !ReceiveOrderPage.isApproved(r));
        String code = page.waitForCode();
        assertFalse(page.menuItemStates().getOrDefault(ReceiveOrderPage.MENU_FOLLOW_PURCHASE_ORDER, false),
                "\"متابعة من أمر شراء\" is enabled on " + code + " in view mode.");
        page.clickEdit();
        try {
            assertTrue(page.menuItemStates().getOrDefault(ReceiveOrderPage.MENU_FOLLOW_PURCHASE_ORDER, false),
                    "\"متابعة من أمر شراء\" is disabled on " + code + " in edit mode.");
        } finally {
            page.reopenFromList();
        }
    }

    @Test(priority = 36, groups = {"inventory", SCREEN, "receive-orders", "menu", "create"},
            description = "New order → ⋮ → \"متابعة من أمر شراء\": a purchase order is picked, \"المستند المرجعي\" and the lines are filled; saved, its purchaseOrderCode is that order")
    public void userCanFollowFromPurchaseOrder() {
        openNewOrSkip();
        page.fillSelectsInOrder(List.of("operationTypeCategoryId"), MAX_DEPENDENT_ATTEMPTS);
        if (!page.menuItemStates().getOrDefault(ReceiveOrderPage.MENU_FOLLOW_PURCHASE_ORDER, false)) {
            throw new SkipException("\"متابعة من أمر شراء\" is not enabled on a new receive order.");
        }
        String number = followPurchaseOrderWithBranchAndWarehouse();
        if (number.isEmpty()) {
            throw new SkipException("\"متابعة من أمر شراء\" offers no approved purchase order with a branch and a warehouse.");
        }
        page.downloadReferenceDocument();
        becomesTrue(Duration.ofSeconds(10), () -> page.itemLineCount() > 0);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(number.startsWith("PO"), "\"المستند المرجعي\" is not a purchase order: " + number + ".");
        softly.assertTrue(page.itemLineCount() > 0, "Purchase order " + number + " brought no line.");
        softly.assertFalse(page.selectedText("vendorId").isBlank(), "\"المورد\" is empty after following " + number + ".");
        fillEveryHeaderField();
        fillEveryLineCell();
        refillEmptiedRequired();
        page.setNote(uniqueNote());
        // The shared save: "حفظ" asks to confirm before the toast (QC run 2026-12-02 18:28: waiting for the
        // toast straight after "حفظ" timed out).
        String code = saveAndVerify(statusAfterSave());
        softly.assertEquals(String.valueOf(page.recordWithCode(code).get("purchaseOrderCode")), number,
                "purchaseOrderCode of " + code + ".");
        softly.assertAll();
    }

    @DataProvider(name = "notificationItems")
    public Object[][] notificationItems() {
        return ReceiveOrderPage.NOTIFICATION_ITEMS.keySet().stream().map(i -> new Object[]{i}).toArray(Object[][]::new);
    }

    @Test(priority = 37, groups = {"inventory", SCREEN, "receive-orders", "menu", "notifications"}, dataProvider = "notificationItems",
            description = "Approved order with the difference → ⋮ → the notification opens \"اشعار الاستلام\" of that order: code {order}-…, reference = the order, matching type")
    public void notificationOpensReceivedNotificationOfOrder(String item) {
        String code = openApprovedWithEnabledOrSkip(item);
        page.clickMenuItemAndFollow(item, ReceiveOrderPage.NOTIFICATION_PATH);
        ReceivedNotificationPage notification = new ReceivedNotificationPage(driver);
        becomesTrue(Duration.ofSeconds(10), () -> !notification.textValue("referenceDocument").isBlank());
        // The lines arrive after the header (QC run 2026-12-02 18:37: read 1 s after opening, the
        // discount notification of PURCHDR2608-000002 showed no line; a few seconds later it had 1).
        notification.waitForGridToSettle();
        // "اخطار فارق خصم" has no item lines: its grid holds one totals line (قيمة الفاتورة، اجمالي الخصم،
        // الاضافة، فارق الخصم … — QC 2026-12-02, PURCHDR2612-000044-Discount), so any line counts.
        becomesTrue(Duration.ofSeconds(10), () -> notification.lineCount() > 0);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(notification.textValue("referenceDocument").trim(), code, "\"المستند المرجعي\" of the [" + item + "].");
        softly.assertTrue(notification.textValue("code").trim().startsWith(code + "-"),
                "Code of the [" + item + "] of " + code + ": " + notification.textValue("code") + ".");
        String type = notification.textValue("notificationType").trim();
        softly.assertTrue(type.contains(ReceiveOrderPage.NOTIFICATION_ITEMS.get(item)),
                "\"نوع الإشعار\" of the [" + item + "] is [" + type + "].");
        softly.assertTrue(notification.lineCount() > 0, "The [" + item + "] of " + code + " has no line.");
        softly.assertAll();
    }

    @Test(priority = 38, groups = {"inventory", SCREEN, "receive-orders", "menu", "notifications"}, dataProvider = "notificationItems",
            description = "A notification is disabled on an approved order without that difference")
    public void notificationDisabledWithoutDifference(String item) {
        Optional<String> code = findApproved(items -> !items.getOrDefault(item, false));
        if (code.isEmpty()) {
            throw new SkipException("Every approved order checked has the [" + item + "] enabled.");
        }
        assertFalse(page.menuItemStates().getOrDefault(item, false), "[" + item + "] on " + code.get() + ".");
    }

    @Test(priority = 40, groups = {"inventory", SCREEN, "receive-orders", "menu", "cost-requests"},
            description = "Approved order → ⋮ → \"طلبات اعتماد التكاليف الجديده\" (when enabled) opens the cost approval requests of that order")
    public void newCostRequestsOpenFromApprovedOrder() {
        String code = openApprovedWithEnabledOrSkip(ReceiveOrderPage.MENU_NEW_COST_REQUESTS);
        String from = driver.getCurrentUrl();
        page.clickMenuItem(ReceiveOrderPage.MENU_NEW_COST_REQUESTS);
        boolean opened = becomesTrue(Duration.ofSeconds(10), () -> !driver.getCurrentUrl().equals(from) || form.isDialogOpen());
        assertTrue(opened, "\"" + ReceiveOrderPage.MENU_NEW_COST_REQUESTS + "\" of " + code + " opened nothing.");
    }

    @Test(priority = 41, groups = {"inventory", SCREEN, "receive-orders", "menu", "cost-requests"},
            description = "Draft → ⋮ → \"انشاء طلب اعتماد تكاليف\": no error; a message, a dialog or a new screen follows")
    public void createCostRequestFromDraft() {
        openRandomOrSkip(r -> !ReceiveOrderPage.isApproved(r));
        String code = page.waitForCode();
        String from = driver.getCurrentUrl();
        page.clickMenuItem(ReceiveOrderPage.MENU_CREATE_COST_REQUEST);
        Optional<com.erp.automation.pages.components.DocumentForm.Toast> toast = form.waitForConfirmationDialogOrToast();
        if (form.isDialogOpen()) {
            page.confirmDialog();
            toast = Optional.ofNullable(form.waitForToast());
        }
        boolean moved = !driver.getCurrentUrl().equals(from);
        assertTrue(moved || toast.isPresent(), "\"انشاء طلب اعتماد تكاليف\" on " + code + " showed nothing.");
        toast.ifPresent(t -> assertFalse(t.isError(), "\"انشاء طلب اعتماد تكاليف\" on " + code + ": " + t.fullText()));
    }

    @Test(priority = 42, groups = {"inventory", SCREEN, "receive-orders", "menu", "notifications"},
            description = "Approved order → ⋮ → \"اعتماد جميع الاشعارات\": success, and after reopening the item is disabled (uses up one order's notifications)")
    public void userCanApproveAllNotifications() {
        String code = openApprovedWithEnabledOrSkip(ReceiveOrderPage.MENU_APPROVE_ALL_NOTIFICATIONS);
        page.clickMenuItem(ReceiveOrderPage.MENU_APPROVE_ALL_NOTIFICATIONS);
        page.confirmDialogIfShown(Duration.ofSeconds(3));
        assertFalse(form.waitForToast().isError(), "\"اعتماد جميع الاشعارات\" of " + code + " failed.");
        page.openRandom(r -> code.equals(r.get("code")));
        assertFalse(page.menuItemStates().getOrDefault(ReceiveOrderPage.MENU_APPROVE_ALL_NOTIFICATIONS, false),
                "\"اعتماد جميع الاشعارات\" is still enabled on " + code + " after approving them.");
    }

    private List<String> disabledOnDraft() {
        List<String> items = new ArrayList<>(List.of(ReceiveOrderPage.MENU_FOLLOW_PURCHASE_ORDER,
                ReceiveOrderPage.MENU_CREATE_PURCHASE_INVOICE, ReceiveOrderPage.MENU_APPROVE_ALL_NOTIFICATIONS));
        items.addAll(ReceiveOrderPage.NOTIFICATION_ITEMS.keySet());
        return items;
    }

    /** Opens approved orders (random order, at most 15) until one has {@code item} enabled; skips when none. */
    private String openApprovedWithEnabledOrSkip(String item) {
        return findApproved(items -> items.getOrDefault(item, false))
                .orElseThrow(() -> new SkipException("No approved receive order checked has [" + item + "] enabled."));
    }

    /** Opens approved orders (random order, at most 15) until the ⋮ states match; the matching one stays open. */
    private Optional<String> findApproved(java.util.function.Predicate<Map<String, Boolean>> menuMatches) {
        List<String> codes = new ArrayList<>(page.listRecords().stream().filter(ReceiveOrderPage::isApproved)
                .map(r -> String.valueOf(r.get("code"))).toList());
        Collections.shuffle(codes);
        for (String code : codes.subList(0, Math.min(15, codes.size()))) {
            if (page.openRandom(r -> code.equals(r.get("code"))).isPresent() && menuMatches.test(page.menuItemStates())) {
                return Optional.of(code);
            }
        }
        return Optional.empty();
    }

    // ----- more shared tests (QC request 2026-11-26) -----

    @Override
    @Test(priority = 70, groups = {"inventory", SCREEN, "add"},
            description = "\"إضافة\" on an open document opens a new, empty form, filled and saved like \"جديد\"; the new document is kept after reopening")
    public void userCanAddNewDocumentFromOpenDocument() {
        super.userCanAddNewDocumentFromOpenDocument();
    }

    @Override
    @Test(priority = 71, groups = {"inventory", SCREEN, "print"},
            description = "\"طباعة\": the preview shows the number; printed through Chrome's print dialog")
    public void userCanPrintDocument() {
        super.userCanPrintDocument();
    }

    @Override
    @Test(priority = 72, groups = {"inventory", SCREEN, "print"},
            description = "\"طباعة الباركود\": Item Barcodes opens loaded from the document, with its items")
    public void userCanOpenPrintBarcode() {
        super.userCanOpenPrintBarcode();
    }

    @Override
    @Test(priority = 73, groups = {"inventory", SCREEN, "pricing"},
            description = "\"تسعير الأصناف\": Sales → Pricing opens with the document's items")
    public void userCanOpenItemsPricing() {
        super.userCanOpenItemsPricing();
    }

    @Override
    @Test(priority = 74, groups = {"inventory", SCREEN, "attachments"},
            description = "Attachments added to a Draft in edit mode are kept after save and reopening")
    public void userCanAddAttachments() {
        super.userCanAddAttachments();
    }

    @Override
    @Test(priority = 75, groups = {"inventory", SCREEN, "attachments"},
            description = "An attachment deleted in edit mode stays deleted after save and reopening")
    public void userCanDeleteAttachment() {
        super.userCanDeleteAttachment();
    }

    @Override
    @Test(priority = 76, groups = {"inventory", SCREEN, "list"},
            description = "List → Kanban: same documents and statuses as the list page; a card opens its document; back to the list")
    public void userCanSwitchListToKanbanAndBack() {
        super.userCanSwitchListToKanbanAndBack();
    }

    @Override
    @Test(priority = 77, groups = {"inventory", SCREEN, "list"},
            description = "Filter (group) the list by status: each group holds its status only and matches the API count")
    public void userCanFilterListByStatus() {
        super.userCanFilterListByStatus();
    }

    @Override
    @Test(priority = 78, enabled = false, groups = {"inventory", SCREEN, "excel"},
            description = "\"الاستيراد من Excel\" with the screen's template: the item and quantity are imported, the rest is filled by the system; saved and kept")
    public void userCanCreateDocumentFromExcel() {
        super.userCanCreateDocumentFromExcel();
    }
}
