package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.InventoryPage;
import com.erp.automation.pages.inventory.InventoryScreen;
import com.erp.automation.pages.inventory.StockTransferPage;
import com.erp.automation.pages.inventory.SupplyOrderPage;
import com.erp.automation.pages.inventory.TransferRequestPage;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static com.erp.automation.pages.inventory.TransferRequestPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * طلب التحويل (المخزون → العمليات → التحويل المخزني → طلب التحويل).
 *
 * <p>Shared tests: {@link InventoryDocumentBaseTest}. Screen facts: {@link TransferRequestPage}.
 * The tests that need a saved request create one first (QC had none on 2026-11-25).</p>
 *
 * <p>Test data (QC request 2026-12-07): before the first test that fills a new request, an approved
 * "أمر توريد" of {@link #SUPPLY_QUANTITY} pieces of each of {@link #SUPPLY_ITEMS} items is created ({@code ensureSupplyStock()}).
 * Every new request ("جديد" and "إضافة") then asks that supply order's branch / warehouse
 * ("الفرع المطلوب منه" / "المخزن المطلوب منه") for that item, and checks that "المتاح في المخزن
 * المطلوب منه" holds the quantity asked. When the supply order cannot be made, those tests FAIL
 * with the reason (no fallback to a warehouse without stock).</p>
 *
 * <p>Review of 2026-12-07 (QC checked in the browser): the toolbar per status, "⋮", the list "⋮",
 * the requested quantity rules, the line columns of a saved request (المحول / المتبقي / المتبقي
 * الملغى), "أنشأه" / "اعتمده", the read-only approved request, cancelling an approved request, and
 * the link with "تحويل مخزني على طلب" (only approved requests are offered there) are covered.
 * "طباعة الباركود" is not on this screen, so its shared test is not declared any more. Nor is
 * {@code userCanCreateDocumentFromExcel}: "الاستيراد من Excel" is not offered on this screen (QC 2026-12-07).</p>
 *
 * <p>Priorities: 1–10 list and navigation, 11–19 new request, 20–39 life cycle, 40–59 this
 * screen's rules, 60–69 link with "تحويل مخزني على طلب", 70+ toolbar actions, attachments, list.</p>
 */
public class TransferRequestTest extends InventoryDocumentBaseTest<TransferRequestPage> {

    @Override
    protected TransferRequestPage createPage() {
        return new TransferRequestPage(driver);
    }

    private static final String SCREEN = "transfer-requests";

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
    @Test(priority = 20, groups = {"inventory", SCREEN, "create"},
            description = "Create a document (required header + one item line): saved, number given, expected status, in the API")
    public void userCanCreateDocument() {
        super.userCanCreateDocument();
    }

    @Override
    @Test(priority = 21, groups = {"inventory", SCREEN, "create", "lines"},
            description = "A new document keeps its header and lines after save and reload")
    public void savedDocumentKeepsHeaderAndLines() {
        super.savedDocumentKeepsHeaderAndLines();
    }

    @Override
    @Test(priority = 22, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: a new \"البيان\" is saved and shown after reload")
    public void userCanEditDraftDescription() {
        super.userCanEditDraftDescription();
    }

    @Override
    @Test(priority = 23, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft, change \"البيان\", then Undo: the saved value is back")
    public void undoRestoresSavedValues() {
        super.undoRestoresSavedValues();
    }

    @Override
    @Test(priority = 24, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: every header field and every line cell change except \"اسم الصنف\"; all is kept after save and reopening")
    public void userCanEditEveryFieldOfDraft() {
        super.userCanEditEveryFieldOfDraft();
    }

    @Override
    @Test(priority = 25, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: change every header field and line cell, then Undo: every saved value is back")
    public void undoRestoresEveryField() {
        super.undoRestoresEveryField();
    }

    @Override
    @Test(priority = 26, groups = {"inventory", SCREEN, "delete"},
            description = "Delete a Draft: success, not in the API any more, and the list searched by its number does not show it")
    public void userCanDeleteDraft() {
        super.userCanDeleteDraft();
    }

    /**
     * Not the shared test: it checks "تاريخ الاعتماد", which this screen does not have (QC run 2026-12-07
     * 18:04, TR-2026-000021: "Approval date … is [], expected today"). Here the approval is checked
     * through "اعتمده" (the approving user), with the status, the API and the approved toolbar.
     */
    @Override
    @Test(priority = 27, groups = {"inventory", SCREEN, "approve"},
            description = "Approve a Draft: status معتمد (form and API), \"اعتمده\" is filled, the toolbar follows the approved rule (the screen has no approval date)")
    public void userCanApproveDraft() {
        String code = draftForDestructiveTest();
        requireEnabled(ACTION_APPROVE, code);
        ActionOutcome outcome = performAndRecord(form, "approv", () -> {
            page.clickApproveOrDisapprove();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("approv"), "Approving " + code + " was refused: " + outcome);
        page.reopenFromList();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(waitUntilEquals(page::statusLabel, APPROVED), APPROVED, "Status of " + code + " after approval.");
        Map<String, Object> record = page.recordWithCode(code);
        softly.assertTrue(record != null && APPROVED.equals(page.statusLabelOf(record)),
                "Status of " + code + " in the API after approval: " + (record == null ? "not found" : record.get(page.statusField())) + ".");
        String approvedBy = waitUntilEquals(() -> page.textValue(APPROVED_BY).trim().isEmpty() ? "" : "filled", "filled");
        softly.assertEquals(approvedBy, "filled", "\"اعتمده\" of the approved " + code + " is empty.");
        assertToolbar(softly, toolbarRules().get(APPROVED), code + " [" + APPROVED + "]");
        softly.assertAll();
    }

    @Override
    @Test(priority = 28, groups = {"inventory", SCREEN, "cancel"},
            description = "Cancel a Draft: Cancelled after reload, and the document is read-only")
    public void userCanCancelDraft() {
        super.userCanCancelDraft();
    }

    @Override
    @Test(priority = 29, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "statusesWithRule",
            description = "Toolbar of a document matches its status (enabled / disabled actions observed in QC 2026-12-07)")
    public void toolbarMatchesStatus(String label) {
        super.toolbarMatchesStatus(label);
    }

    @Override
    @Test(priority = 30, groups = {"inventory", SCREEN, "menu"},
            description = "\"⋮\" of a saved request offers \"التصدير الى Excel\"")
    public void formMenuOffersExpectedItems() {
        super.formMenuOffersExpectedItems();
    }

    @Override
    @Test(priority = 31, groups = {"inventory", SCREEN, "excel"},
            description = "⋮ → التصدير الى Excel: an .xlsx with the document's items is downloaded")
    public void userCanExportDocumentToExcel() {
        super.userCanExportDocumentToExcel();
    }

    @Override
    @Test(priority = 32,enabled = false, groups = {"inventory", SCREEN, "print"},
            description = "Print preview of a random document shows its number; save as PDF downloads a PDF")
    public void userCanPrintDocumentAsPdf() {
        super.userCanPrintDocumentAsPdf();
    }

    @Override
    @Test(priority = 33, groups = {"inventory", SCREEN, "log"},
            description = "Transaction log: the first entry is the creation")
    public void userCanViewTransactionLog() {
        super.userCanViewTransactionLog();
    }

    @Override
    @Test(priority = 34, groups = {"inventory", SCREEN, "exit"},
            description = "Close a viewed document, a Draft (view and edit mode) and a new one: each returns to the list")
    public void userCanExitDocument() {
        super.userCanExitDocument();
    }

    // =====================================================================
    // What this screen says to the shared tests
    // =====================================================================

    @Override
    protected String notePrefix() {
        return "طلب تحويل آلي ";
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        // QC 2026-12-07 (browser, TR-2026-000008 مسودة, 000010 معتمد, 000009 ملغي). A button the screen
        // does not have ("نسخ", "قيد اليومية", "طباعة الباركود") counts as disabled, so listing it under
        // "disabled" checks it is not offered. On an approved request "اعتماد" is gone (no "عدم اعتماد").
        Set<String> never = Set.of(ACTION_SAVE, ACTION_COPY, ACTION_JOURNAL, ACTION_PRINT_BARCODE);
        return Map.of(
                DRAFT, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_PRINT, ACTION_ITEMS_PRICING, ACTION_ATTACHMENTS,
                                ACTION_RECORD_SEARCH, ACTION_APPROVE, ACTION_CANCEL, ACTION_MENU, ACTION_EXIT, ACTION_LOG),
                        never),
                APPROVED, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_PRINT, ACTION_ITEMS_PRICING, ACTION_ATTACHMENTS, ACTION_RECORD_SEARCH,
                                ACTION_CANCEL, ACTION_MENU, ACTION_EXIT, ACTION_LOG),
                        union(never, Set.of(ACTION_DELETE, ACTION_APPROVE))),
                CANCELLED, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_PRINT, ACTION_ITEMS_PRICING, ACTION_RECORD_SEARCH, ACTION_MENU, ACTION_EXIT,
                                ACTION_LOG),
                        union(never, Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_ATTACHMENTS, ACTION_APPROVE, ACTION_CANCEL))));
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(MENU_EXPORT_EXCEL); // QC 2026-12-07: the only item of a saved request's "⋮"
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> all = new java.util.HashSet<>(a);
        all.addAll(b);
        return all;
    }

    // =====================================================================
    // Test data: an approved supply order (أمر توريد) whose branch / warehouse is the
    // "الفرع المطلوب منه" / "المخزن المطلوب منه" of every new request (QC request 2026-12-07)
    // =====================================================================

    /** Quantity received by the supply order: far more than one request asks ({@link #QUANTITY}). */
    private static final String SUPPLY_QUANTITY = "100";
    private static final String SUPPLY_NOTE_PREFIX = "أمر توريد لطلب التحويل آلي ";

    /** Items received by the supply order, one line each, {@link #SUPPLY_QUANTITY} of each (QC request 2026-12-07: 3). */
    private static final int SUPPLY_ITEMS = 3;

    /** One item of the supply order: its name and code. */
    private record SupplyItem(String name, String code) {
    }

    /**
     * What the approved supply order put in stock: its number, branch, warehouse and items. {@code item()} /
     * {@code itemCode()}: the first item, used by every one-line request.
     */
    private record SupplyStock(String code, String branch, String warehouse, List<SupplyItem> items) {
        String item() {
            return items.get(0).name();
        }

        String itemCode() {
            return items.get(0).code();
        }
    }

    /** The supply order of this run (one per test class); {@code null} until made. */
    private SupplyStock stock;
    /** Why the supply order could not be made (the next tests fail at once with the same reason). */
    private String supplyFailure;

    /**
     * Creates and approves the supply order the first time a test needs stock, then opens the request
     * list again. Called BEFORE "جديد" by every test that fills a new request (a new form cannot be
     * left to make it), so list, search and navigation tests create nothing.
     * A supply order that cannot be made FAILS the test: a request without stock in
     * "المخزن المطلوب منه" is exactly what these tests must not use.
     */
    private void ensureSupplyStock() {
        if (stock != null) {
            return;
        }
        if (supplyFailure != null) {
            throw new AssertionError("No approved supply order for the requests: " + supplyFailure);
        }
        try {
            stock = createApprovedSupplyOrder();
            log.info("Requests will ask {} / {} (supply order {}) for {}, {} received of each.", stock.branch(),
                    stock.warehouse(), stock.code(), stock.items(), SUPPLY_QUANTITY);
        } catch (RuntimeException | AssertionError failed) {
            supplyFailure = failed.getMessage();
            // QC run 2026-12-08 16:19: the unsaved supply order stayed open, so going back to the list from
            // the menu timed out and a new login was needed. It is closed first.
            if (driver.getCurrentUrl().contains(InventoryScreen.SUPPLY_ORDERS.path() + "/add")) {
                leaveUnsavedSupplyOrder(new SupplyOrderPage(driver));
            }
            throw new AssertionError("No approved supply order for the requests: " + supplyFailure, failed);
        } finally {
            backToRequests();
        }
    }

    /** Every new request of the shared tests: the supply order first (once), then the shared steps. */
    @Override
    protected String createDocumentOrSkip(Runnable beforeSave) {
        ensureSupplyStock();
        return super.createDocumentOrSkip(beforeSave);
    }

    /**
     * أمر التوريد → جديد → required header + {@link #SUPPLY_ITEMS} lines of different items ×
     * {@link #SUPPLY_QUANTITY} → حفظ → اعتماد.
     */
    private SupplyStock createApprovedSupplyOrder() {
        for (int order = 1; ; order++) {
            try {
                return createApprovedSupplyOrderOnce();
            } catch (NoItemsOffered noItems) {
                if (order == MAX_SUPPLY_ORDERS) {
                    throw new AssertionError("No supply order could get items after " + MAX_SUPPLY_ORDERS
                            + " headers: " + noItems.getMessage(), noItems);
                }
                log.warn("Supply order {}/{}: {} → leaving it unsaved, a new one with another header.", order,
                        MAX_SUPPLY_ORDERS, noItems.getMessage());
                leaveUnsavedSupplyOrder(new SupplyOrderPage(driver));
            }
        }
    }

    /** New supply orders tried, each with another random header, when a header offers no item. */
    private static final int MAX_SUPPLY_ORDERS = 3;
    /** Item cells in a row that show no option before the supply order is given up for another header. */
    private static final int MAX_EMPTY_ITEM_LISTS = 2;

    /** The item cell of a new supply order offers no item (its option list never shows). */
    private static final class NoItemsOffered extends RuntimeException {
        NoItemsOffered(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** "خروج" from the open, unsaved supply order, answering "تجاهل التغييرات" with yes. */
    private void leaveUnsavedSupplyOrder(SupplyOrderPage supply) {
        try {
            new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
            supply.stopCellEditing();
            supply.clickAction(ACTION_EXIT);
            supply.confirmDialogIfShown(Duration.ofSeconds(2));
        } catch (RuntimeException notClosed) {
            log.warn("The unsaved supply order was not closed by \"خروج\" ({}).", notClosed.getMessage());
        }
    }

    /** Deletes line {@code row} of the new supply order (an item refused or repeated, a quantity not taken). */
    private void discardSupplyLine(SupplyOrderPage supply, int row, int n) {
        try {
            supply.stopCellEditing();
            if (row >= 0 && row < supply.lineCount()) {
                supply.deleteLine(row);
            }
        } catch (RuntimeException notDeleted) {
            log.warn("Supply order line {}: line {} not deleted ({}).", n, row + 1, firstLine(notDeleted.getMessage()));
        }
    }

    /** First line of an exception message (Selenium adds build / driver details below it). */
    private static String firstLine(String message) {
        return message == null ? "" : message.lines().findFirst().orElse("");
    }

    /**
     * One supply order: required header (random) → {@link #SUPPLY_ITEMS} lines → save → approve. QC run
     * 2026-12-08 14:20 (StockTransferTest, same steps; فرع1-حأ / مخزن2-حأ, مورد 19): the item cell of line 1
     * showed no option for 10 s, so {@code selectRandomItem} timed out and the run failed; now another item
     * is tried, and after {@link #MAX_EMPTY_ITEM_LISTS} empty lists in a row {@link NoItemsOffered} asks for
     * another header.
     */
    private SupplyStock createApprovedSupplyOrderOnce() {
        new InventoryPage(driver).open(InventoryScreen.SUPPLY_ORDERS);
        SupplyOrderPage supply = new SupplyOrderPage(driver);
        DocumentForm supplyForm = new DocumentForm(driver, supply.prefix());
        supply.dismissInstallPrompt();
        supply.waitForListReady();
        supply.clickNew();
        supplyForm.waitForMode(DocumentForm.Mode.ADD);
        supply.waitForFormReady();

        // Required header only (no other currency or cost method), as DirectTransferTest does.
        supply.fillSelectsInOrder(supply.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        supply.confirmDialogIfShown(Duration.ofMillis(800));
        supply.fillRequiredEmptySelects();
        supply.setNote(SUPPLY_NOTE_PREFIX + java.time.LocalDateTime.now().format(STAMP));

        // Only "تاريخ الإنتاج": an expiry date on an item without expiry dates puts its stock out of reach
        // (QC run 2026-12-06 11:57, DirectTransferTest). "تاريخ الانتهاء" only when the save asks for it.
        List<String> names = new java.util.ArrayList<>();
        List<Integer> rows = new java.util.ArrayList<>();
        for (int n = 1; n <= SUPPLY_ITEMS; n++) {
            // Each attempt works on a NEW line: a line whose item was refused, repeated or could not take its
            // quantity is deleted first. QC run 2026-12-08 16:19: line 2 got an item already on the order, a
            // second item was chosen in the same line, and its "الكمية" then stayed empty (3 tries) → failed.
            String item = null;
            int row = -1;
            int emptyLists = 0;
            for (int attempt = 1; attempt <= MAX_ITEM_ATTEMPTS && item == null; attempt++) {
                supply.deleteEmptyLines();
                row = supply.addLine();
                String chosen;
                try {
                    chosen = supply.selectRandomItem(row);
                    emptyLists = 0;
                } catch (RuntimeException noOption) {
                    emptyLists++;
                    log.warn("Supply order line {}: no item could be chosen ({}: {}) ({}/{}).", n,
                            noOption.getClass().getSimpleName(), firstLine(noOption.getMessage()), attempt, MAX_ITEM_ATTEMPTS);
                    new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
                    supply.stopCellEditing();
                    supplyForm.closeEmptyItemSearchDialog();
                    discardSupplyLine(supply, row, n);
                    if (emptyLists >= MAX_EMPTY_ITEM_LISTS) {
                        throw new NoItemsOffered("line " + n + " showed no item " + emptyLists + " times in a row (header "
                                + supply.headerValues(supply.headerSelectsToFill()) + ")", noOption);
                    }
                    continue;
                }
                if (supply.lineText(row, "code").isEmpty() || supply.lineText(row, "uomId").isEmpty()) {
                    supplyForm.closeEmptyItemSearchDialog();
                    log.warn("Supply order line {}: item {} did not load → another item ({}/{}).", n, chosen, attempt,
                            MAX_ITEM_ATTEMPTS);
                    discardSupplyLine(supply, row, n);
                    continue;
                }
                if (names.contains(chosen)) {
                    log.info("Supply order line {}: {} is already on the order → this line is deleted, another item.", n, chosen);
                    discardSupplyLine(supply, row, n);
                    continue;
                }
                try {
                    supply.setLineNumber(row, "quantity", SUPPLY_QUANTITY);
                } catch (RuntimeException notSet) {
                    log.warn("Supply order line {}: quantity of {} not set ({}) → this line is deleted, another item ({}/{}).",
                            n, chosen, firstLine(notSet.getMessage()), attempt, MAX_ITEM_ATTEMPTS);
                    discardSupplyLine(supply, row, n);
                    continue;
                }
                item = chosen;
            }
            assertTrue(item != null, "Supply order line " + n + ": no other item could be chosen after "
                    + MAX_ITEM_ATTEMPTS + " attempts (items so far " + names + ").");
            names.add(item);
            rows.add(row);
            try {
                supply.setLineNumber(row, supply.costColumn(), COST);
            } catch (RuntimeException locked) {
                log.info("Supply order line {}: cost not editable ({}) → kept.", n, locked.getMessage());
            }
            try {
                supply.setLineDate(row, "productionDate", PRODUCTION_DATE);
            } catch (RuntimeException locked) {
                log.warn("Supply order line {}: productionDate not set: {}", n, locked.getMessage());
            }
            supply.stopCellEditing();
        }
        supply.deleteEmptyLines();

        DocumentForm.Toast saved = saveSupplyOrder(supply, supplyForm);
        if (saved.isError()) {
            log.warn("Supply order refused without an expiry date [{}] → \"تاريخ الانتهاء\" = {}, saving again.",
                    saved.fullText().replace('\n', ' '), EXPIRY_DATE);
            supply.waitForToastToAppearAndClear();
            for (int row : rows) {
                supply.setLineDate(row, "expireDate", EXPIRY_DATE);
            }
            supply.stopCellEditing();
            saved = saveSupplyOrder(supply, supplyForm);
        }
        assertFalse(saved.isError(), "Supply order was not saved: " + saved);
        List<SupplyItem> items = new java.util.ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            items.add(new SupplyItem(names.get(i), supply.lineText(rows.get(i), "code")));
        }
        waitUntil("supply order in view mode", Duration.ofSeconds(20), () -> supplyForm.isInMode(DocumentForm.Mode.VIEW));
        String code = supply.waitForCode();
        String branch = supply.selectedText("branchId");
        String warehouse = supply.selectedText("sourceId");

        ActionOutcome approval = performAndRecord(supplyForm, "approv", () -> {
            supply.clickApproveOrDisapprove();
            supply.confirmDialog();
        });
        assertFalse(approval.isRejected("approv"), "Supply order " + code + " was not approved: " + approval);
        supply.reopenFromList();
        assertEquals(waitUntilEquals(supply::statusLabel, APPROVED), APPROVED,
                "Supply order " + code + " is [" + supply.statusLabel() + "] after approval.");
        return new SupplyStock(code, branch, warehouse, List.copyOf(items));
    }

    /** "حفظ" on the supply order, answering its questions; returns the toast. */
    private DocumentForm.Toast saveSupplyOrder(SupplyOrderPage supply, DocumentForm supplyForm) {
        assertTrue(supply.waitForActionEnabled(ACTION_SAVE), "Supply order: \"حفظ\" stayed disabled. Required errors: "
                + supplyForm.fieldsWithRequiredError());
        supply.clickSave();
        Optional<DocumentForm.Toast> answer = supplyForm.waitForConfirmationDialogOrToast();
        for (int question = 1; answer.isEmpty() && question <= 3; question++) {
            if (!supply.confirmDialogIfShown(Duration.ofSeconds(2))) {
                break;
            }
            answer = supplyForm.waitForConfirmationDialogOrToast();
        }
        return answer.orElseGet(supplyForm::waitForToast);
    }

    /**
     * الفرع الطالب / المخزن الطالب (any warehouse but the supply order's) → الفرع المطلوب منه / المخزن
     * المطلوب منه = the supply order's → optional header → البيان → one line of the supply order's item,
     * whose "المتاح في المخزن المطلوب منه" holds at least the quantity asked.
     */
    @Override
    protected void fillNewDocument() {
        selectWarehouses();
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        addSupplyItemLine();
    }

    /**
     * The four header selects: a requesting warehouse other than the supply order's, then the supply
     * order's branch and warehouse to request from. {@link #ensureSupplyStock()} must have run before
     * "جديد".
     */
    private void selectWarehouses() {
        assertTrue(stock != null, "No supply order: ensureSupplyStock() must run before \"جديد\".");
        Set<String> tried = new java.util.HashSet<>();
        for (int attempt = 1; attempt <= MAX_DEPENDENT_ATTEMPTS; attempt++) {
            page.selectRandomOption(REQUESTER_BRANCH, o -> !o.isBlank() && !"اختر".equals(o) && !tried.contains(o));
            page.confirmDialogIfShown(Duration.ofMillis(800));
            String branch = page.selectedText(REQUESTER_BRANCH);
            tried.add(branch);
            page.selectRandomOption(REQUESTER_WAREHOUSE, o -> !o.isBlank() && !"اختر".equals(o) && !o.equals(stock.warehouse()));
            page.confirmDialogIfShown(Duration.ofMillis(800));
            String requester = page.selectedText(REQUESTER_WAREHOUSE);
            if (!requester.isBlank() && !"اختر".equals(requester) && !requester.equals(stock.warehouse())) {
                break;
            }
            log.warn("الفرع الطالب [{}] offers no warehouse other than [{}] → another branch ({}/{}).", branch,
                    stock.warehouse(), attempt, MAX_DEPENDENT_ATTEMPTS);
        }
        String requester = page.selectedText(REQUESTER_WAREHOUSE);
        assertTrue(!requester.isBlank() && !requester.equals(stock.warehouse()),
                "No \"المخزن الطالب\" other than the supply order's [" + stock.warehouse() + "]; branches tried " + tried + ".");
        page.selectOption(REQUESTED_FROM_BRANCH, stock.branch());
        page.confirmDialogIfShown(Duration.ofMillis(800));
        page.selectOption(REQUESTED_FROM_WAREHOUSE, stock.warehouse());
        page.confirmDialogIfShown(Duration.ofMillis(800));
        assertEquals(page.selectedText(REQUESTED_FROM_WAREHOUSE), stock.warehouse(),
                "\"المخزن المطلوب منه\" is not the warehouse of supply order " + stock.code() + ".");
        log.info("Request: {} / {} asks {} / {} (supply order {}).", page.selectedText(REQUESTER_BRANCH), requester,
                stock.branch(), stock.warehouse(), stock.code());
    }

    /** One line with the supply order's first item × {@link #QUANTITY} (see {@link #addSupplyItemLine(SupplyItem, String)}). */
    private String addSupplyItemLine() {
        return addSupplyItemLine(stock.items().get(0), QUANTITY);
    }

    /**
     * One more line with supply order item {@code item} × {@code quantity}, and the line's "البيان"; FAILS
     * when its "المتاح في المخزن المطلوب منه" (waited for up to 10 s) is below the quantity. Returns the
     * item code shown on the line.
     */
    private String addSupplyItemLine(SupplyItem item, String quantity) {
        page.deleteEmptyLines();
        int row = page.addLine();
        page.selectItem(row, longestWord(item.name()), item.name());
        page.stopCellEditing();
        form.closeEmptyItemSearchDialog();
        BigDecimal needed = new BigDecimal(quantity);
        becomesTrue(Duration.ofSeconds(10), () -> page.lineNumber(row, REQUESTED_FROM_STOCK).compareTo(needed) >= 0);
        BigDecimal available = page.lineNumber(row, REQUESTED_FROM_STOCK);
        assertTrue(available.compareTo(needed) >= 0, "\"المتاح في المخزن المطلوب منه\" of " + item.name() + " in "
                + stock.warehouse() + " is " + available + " although supply order " + stock.code() + " received "
                + SUPPLY_QUANTITY + "; " + quantity + " are requested.");
        page.typeLineNumber(row, REQUESTED_QTY, quantity);
        try {
            page.setLineText(row, "note", LINE_NOTE);
        } catch (RuntimeException locked) {
            log.warn("Line {} note not set: {}", row + 1, locked.getMessage());
        }
        page.stopCellEditing();
        String code = page.lineText(row, "code");
        log.info("Line {}: {} ({}) × {}, {} available in {}.", row + 1, item.name(), code, quantity, available,
                stock.warehouse());
        return code;
    }

    /**
     * A new line: "الكمية المطلوبة" typed in its own editor ({@code typeLineNumber}), then the line's
     * "البيان". QC run 2026-12-07 17:34: the shared {@code setLineNumber} sent Enter to the item cell,
     * which opened "البحث عن صنف" before the quantity was written.
     */
    @Override
    protected void fillLine(int row) {
        page.typeLineNumber(row, REQUESTED_QTY, QUANTITY);
        try {
            page.setLineText(row, "note", LINE_NOTE);
        } catch (RuntimeException locked) {
            log.warn("Line {} note not set: {}", row + 1, locked.getMessage());
        }
        page.stopCellEditing();
    }

    // =====================================================================
    // Edit tests (QC request 2026-12-07): every header field and line cell changes, EXCEPT
    // "الفرع المطلوب منه" and "المخزن المطلوب منه" (they hold the supply order's stock) and
    // "اسم الصنف". QC run 2026-12-07 17:34 (TR-2026-000017): the shared edit changed
    // "الفرع المطلوب منه" to "فرع اختبار عميل", which has no warehouse, so "المخزن المطلوب منه"
    // stayed empty and the save never went through (timeout waiting for view mode).
    // Used by userCanEditEveryFieldOfDraft and undoRestoresEveryField.
    // =====================================================================

    /** The fields the edit must keep as they are. */
    private static final List<String> KEPT_BY_EDIT = List.of(REQUESTED_FROM_BRANCH, REQUESTED_FROM_WAREHOUSE);

    /** Header selects the edit tests change: "الفرع الطالب" and "المخزن الطالب" only. */
    @Override
    protected List<String> editableHeaderSelects() {
        return List.of(REQUESTER_BRANCH, REQUESTER_WAREHOUSE);
    }

    /**
     * The values the edit tests read and compare: the shared ones, plus "الفرع المطلوب منه" /
     * "المخزن المطلوب منه", so after save + reopening, and after "تراجع", they are checked too (they
     * must still be what was saved).
     */
    @Override
    protected Map<String, String> editableValues() {
        Map<String, String> values = new LinkedHashMap<>(super.editableValues());
        for (String field : KEPT_BY_EDIT) {
            String value;
            try {
                value = page.selectedText(field);
            } catch (RuntimeException unreadable) {
                value = "";
            }
            values.put(field, value);
        }
        return values;
    }

    /**
     * The undo test edits a NEW Draft (asking the supply order's warehouse), not a random existing one:
     * QC run 2026-12-07 17:47 opened TR-2026-000018, already edited by an earlier run, whose values
     * were the ones the edit writes.
     */
    @Override
    protected Map<String, Object> draftForUndoTest() {
        String code = createDocumentOrSkip();
        Map<String, Object> record = page.recordWithCode(code);
        assertTrue(record != null, code + " is not in the API.");
        return record;
    }

    /** Line cells the edit tests change: الوحدة (when the item has another unit), الكمية المطلوبة, البيان. */
    @Override
    protected List<String> lineCellsToEdit() {
        return List.of("uomId", REQUESTED_QTY, "note");
    }

    /** The shared edit, then a check that "الفرع / المخزن المطلوب منه" were not changed on screen. */
    @Override
    protected void editEveryField(String code) {
        Map<String, String> before = new LinkedHashMap<>();
        for (String field : KEPT_BY_EDIT) {
            before.put(field, page.selectedText(field));
        }
        super.editEveryField(code);
        for (String field : KEPT_BY_EDIT) {
            assertEquals(page.selectedText(field), before.get(field), "\"" + field + "\" of " + code
                    + " changed during the edit; it must be kept.");
        }
    }

    /**
     * تاريخ الطلب (2 days ago; "تاريخ انتهاء الصلاحية" follows by itself)، الفرع الطالب / المخزن الطالب
     * (another branch with a warehouse other than "المخزن المطلوب منه")، السبب، البيان.
     * "الفرع المطلوب منه" / "المخزن المطلوب منه" are not touched.
     */
    @Override
    protected void editEveryHeaderField() {
        try {
            if (page.isInputEditable(REQUEST_DATE)) {
                // 2 days ago (what userCanEditEveryFieldOfDraft checks); 3 days ago when the request already
                // has that date (QC run 2026-12-07 17:47: TR-2026-000018, edited by an earlier run, kept 2026-12-05).
                LocalDate value = editedHeaderDate(REQUEST_DATE, LocalDate.now());
                if (page.textValue(REQUEST_DATE).startsWith(value.toString())) {
                    value = value.minusDays(1);
                }
                page.setDate(REQUEST_DATE, value);
                log.info("{} → {}", REQUEST_DATE, value);
            }
        } catch (RuntimeException locked) {
            log.warn("{} not changed: {}", REQUEST_DATE, locked.getMessage());
        }
        changeRequester();
        try {
            String before = page.textValue(REASON);
            String base = before == null || before.isBlank() ? "سبب طلب آلي" : before.trim();
            page.typeTextInput(REASON, base.endsWith(EDITED_SUFFIX.trim()) ? base + " 2" : base + EDITED_SUFFIX);
        } catch (RuntimeException locked) {
            log.warn("{} not changed: {}", REASON, locked.getMessage());
        }
        page.typeNote(uniqueNote()); // typed: a value set from script does not enable "تراجع"
    }

    /**
     * "الفرع الطالب" → another branch (a branch not tried yet on each attempt), then "المخزن الطالب" →
     * a warehouse other than "المخزن المطلوب منه" (choosing that one would empty it). When no other
     * branch offers such a warehouse, another warehouse of the same branch is chosen.
     */
    private void changeRequester() {
        String keptWarehouse = page.selectedText(REQUESTED_FROM_WAREHOUSE);
        String branchBefore = page.selectedText(REQUESTER_BRANCH);
        String warehouseBefore = page.selectedText(REQUESTER_WAREHOUSE);
        if (!page.waitForSelectEnabled(REQUESTER_BRANCH, Duration.ofSeconds(1))) {
            log.info("الفرع الطالب is locked in edit mode → kept [{}].", branchBefore);
            return;
        }
        Set<String> tried = new java.util.HashSet<>(Set.of(branchBefore));
        for (int attempt = 1; attempt <= MAX_DEPENDENT_ATTEMPTS; attempt++) {
            try {
                page.selectRandomOption(REQUESTER_BRANCH, o -> !o.isBlank() && !"اختر".equals(o) && !tried.contains(o));
            } catch (RuntimeException noBranchLeft) {
                log.warn("No other \"الفرع الطالب\" to try ({}).", noBranchLeft.getMessage());
                break;
            }
            page.confirmDialogIfShown(Duration.ofMillis(800));
            String branch = page.selectedText(REQUESTER_BRANCH);
            tried.add(branch);
            if (requesterWarehouseOtherThan(keptWarehouse)) {
                log.info("الفرع الطالب / المخزن الطالب: [{} / {}] → [{} / {}]", branchBefore, warehouseBefore, branch,
                        page.selectedText(REQUESTER_WAREHOUSE));
                return;
            }
            log.warn("الفرع الطالب [{}] offers no warehouse other than [{}] → another branch ({}/{}).", branch,
                    keptWarehouse, attempt, MAX_DEPENDENT_ATTEMPTS);
        }
        // Back to the first branch: another of its warehouses.
        page.selectOption(REQUESTER_BRANCH, branchBefore);
        page.confirmDialogIfShown(Duration.ofMillis(800));
        page.selectRandomOption(REQUESTER_WAREHOUSE,
                o -> !o.isBlank() && !"اختر".equals(o) && !o.equals(keptWarehouse) && !o.equals(warehouseBefore));
        page.confirmDialogIfShown(Duration.ofMillis(800));
        log.info("المخزن الطالب: [{}] → [{}] (same branch {}).", warehouseBefore, page.selectedText(REQUESTER_WAREHOUSE),
                branchBefore);
        assertTrue(!page.selectedText(REQUESTER_WAREHOUSE).isBlank()
                        && !page.selectedText(REQUESTER_WAREHOUSE).equals(keptWarehouse),
                "No \"المخزن الطالب\" other than \"المخزن المطلوب منه\" [" + keptWarehouse + "]; branches tried " + tried + ".");
    }

    /** "المخزن الطالب" = a random warehouse of the chosen branch other than {@code kept}; false when there is none. */
    private boolean requesterWarehouseOtherThan(String kept) {
        try {
            page.selectRandomOption(REQUESTER_WAREHOUSE, o -> !o.isBlank() && !"اختر".equals(o) && !o.equals(kept));
        } catch (RuntimeException noWarehouse) {
            log.warn("المخزن الطالب not chosen: {}", noWarehouse.getMessage());
        }
        page.confirmDialogIfShown(Duration.ofMillis(800));
        String warehouse = page.selectedText(REQUESTER_WAREHOUSE);
        return !warehouse.isBlank() && !"اختر".equals(warehouse) && !warehouse.equals(kept);
    }

    /**
     * الوحدة (once: kept when the item has one unit only)، الكمية المطلوبة (typed in its own editor, so
     * "البحث عن صنف" does not open)، البيان. "اسم الصنف" is never touched.
     */
    @Override
    protected void editLineCells(int row) {
        try {
            String unitBefore = page.lineText(row, "uomId").trim();
            page.setLineOption(row, "uomId");
            String unitAfter = page.lineText(row, "uomId").trim();
            if (unitAfter.equals(unitBefore)) {
                log.info("Line {} الوحدة kept [{}]: the item offers no other unit.", row + 1, unitBefore);
            } else {
                log.info("Line {} الوحدة: [{}] → [{}]", row + 1, unitBefore, unitAfter);
            }
        } catch (RuntimeException locked) {
            log.warn("Line {} الوحدة not changed: {}", row + 1, locked.getMessage());
        }
        form.closeEmptyItemSearchDialog();
        // A value the line already has is changed again, so the edit always changes something (QC run
        // 2026-12-07 17:47: TR-2026-000018 already had 3 and "سطر آلي معدل" from an earlier edit).
        String quantity = editedQuantity();
        if (page.lineNumber(row, REQUESTED_QTY).compareTo(new BigDecimal(quantity)) == 0) {
            quantity = new BigDecimal(quantity).add(BigDecimal.ONE).toPlainString();
        }
        page.typeLineNumber(row, REQUESTED_QTY, quantity);
        String lineNote = LINE_NOTE + EDITED_SUFFIX;
        if (page.lineText(row, "note").trim().equals(lineNote)) {
            lineNote = lineNote + " 2";
        }
        try {
            page.setLineText(row, "note", lineNote);
        } catch (RuntimeException locked) {
            log.warn("Line {} note not changed: {}", row + 1, locked.getMessage());
        }
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
    }

    // =====================================================================
    // 15–19: new request — header rules
    // =====================================================================

    @Test(priority = 15, groups = {"inventory", SCREEN, "new"},
            description = "New request: \"تاريخ انتهاء الصلاحية\" is read-only and one day after \"تاريخ الطلب\"")
    public void expiryDateIsOneDayAfterRequestDate() {
        openNewOrSkip();
        LocalDate request = LocalDate.parse(page.textValue(REQUEST_DATE).substring(0, 10));
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(request, LocalDate.now(), "\"تاريخ الطلب\" of a new request.");
        softly.assertEquals(page.textValue(EXPIRY_DATE_FIELD).substring(0, 10), request.plusDays(1).toString(),
                "\"تاريخ انتهاء الصلاحية\" of a new request.");
        softly.assertFalse(page.isInputEditable(EXPIRY_DATE_FIELD), "\"تاريخ انتهاء الصلاحية\" must be read-only.");
        softly.assertAll();
    }

    @Test(priority = 16, groups = {"inventory", SCREEN, "new"},
            description = "Changing \"تاريخ الطلب\" moves \"تاريخ انتهاء الصلاحية\" to the new date + 1 day")
    public void expiryDateFollowsRequestDate() {
        // QC 2026-12-07: 2026-12-10 → 2026-12-11.
        openNewOrSkip();
        LocalDate changed = LocalDate.now().plusDays(3);
        page.setDate(REQUEST_DATE, changed);
        String expected = changed.plusDays(1).toString();
        String shown = waitUntilEquals(() -> page.textValue(EXPIRY_DATE_FIELD).length() >= 10
                ? page.textValue(EXPIRY_DATE_FIELD).substring(0, 10) : page.textValue(EXPIRY_DATE_FIELD), expected);
        assertEquals(shown, expected, "\"تاريخ انتهاء الصلاحية\" after \"تاريخ الطلب\" = " + changed + ".");
    }

    @Test(priority = 17, groups = {"inventory", SCREEN},
            description = "New request: \"أنشأه\" and \"اعتمده\" are read-only")
    public void createdByAndApprovedByAreReadOnly() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.isInputEditable(CREATED_BY), "\"أنشأه\" is editable.");
        softly.assertFalse(page.isInputEditable(APPROVED_BY), "\"اعتمده\" is editable.");
        softly.assertAll();
    }

    @Test(priority = 18, groups = {"inventory", SCREEN, "validation"},
            description = "\"المخزن المطلوب منه\" does not offer the warehouse chosen in \"المخزن الطالب\" (same branch on both sides)")
    public void cannotRequestFromTheSameWarehouse() {
        // QC 2026-12-07: مخزن الرياض chosen as requester → not in the list of "المخزن المطلوب منه".
        openNewOrSkip();
        page.fillSelectsInOrder(List.of(REQUESTER_BRANCH, REQUESTER_WAREHOUSE), MAX_DEPENDENT_ATTEMPTS);
        String branch = page.selectedText(REQUESTER_BRANCH);
        String warehouse = page.selectedText(REQUESTER_WAREHOUSE);
        page.selectOption(REQUESTED_FROM_BRANCH, branch);
        page.confirmDialogIfShown(Duration.ofMillis(800));
        List<String> offered = page.selectOptions(REQUESTED_FROM_WAREHOUSE);
        log.info("Requester {} / {} → \"المخزن المطلوب منه\" offers {}", branch, warehouse, offered);
        if (!offered.contains(warehouse)) {
            return; // refused up front, as in QC
        }
        // Offered after all: then the save must refuse it.
        page.selectOption(REQUESTED_FROM_WAREHOUSE, warehouse);
        page.setNote(uniqueNote());
        addItemLine();
        if (!page.waitForActionEnabled(ACTION_SAVE)) {
            return;
        }
        ActionOutcome outcome = performAndRecord(form, "TransferRequest", () -> {
            page.clickSave();
            page.confirmDialogIfShown(Duration.ofSeconds(3));
        });
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(outcome.toast() == null || !outcome.toast().isSuccess(),
                "A request from " + warehouse + " to itself was saved: " + outcome);
        softly.assertFalse(form.isInMode(DocumentForm.Mode.VIEW),
                "The form went to view mode (saved) for a request from " + warehouse + " to itself: " + outcome);
        softly.assertAll();
    }

    @Test(priority = 19, groups = {"inventory", SCREEN, "validation"},
            description = "Choosing in \"المخزن الطالب\" the warehouse already chosen in \"المخزن المطلوب منه\" empties \"المخزن المطلوب منه\"")
    public void requesterWarehouseEqualToRequestedFromClearsIt() {
        // QC 2026-12-07: الطالب مخزن الرياض / المطلوب منه مخزن الدمام, then الطالب = مخزن الدمام → المطلوب منه empty.
        ensureSupplyStock();
        openNewOrSkip();
        selectWarehouses();
        String requestedFrom = page.selectedText(REQUESTED_FROM_WAREHOUSE);
        String requestedFromBranch = page.selectedText(REQUESTED_FROM_BRANCH);
        if (!page.selectedText(REQUESTER_BRANCH).equals(requestedFromBranch)) {
            page.selectOption(REQUESTER_BRANCH, requestedFromBranch);
            page.confirmDialogIfShown(Duration.ofMillis(800));
        }
        if (!page.selectOptions(REQUESTER_WAREHOUSE).contains(requestedFrom)) {
            throw new SkipException("\"المخزن الطالب\" does not offer [" + requestedFrom + "] of branch " + requestedFromBranch + ".");
        }
        page.selectOption(REQUESTER_WAREHOUSE, requestedFrom);
        page.confirmDialogIfShown(Duration.ofMillis(800));
        boolean cleared = becomesTrue(Duration.ofSeconds(3), () -> {
            String now = page.selectedText(REQUESTED_FROM_WAREHOUSE);
            return now.isBlank() || "اختر".equals(now);
        });
        assertTrue(cleared, "\"المخزن الطالب\" and \"المخزن المطلوب منه\" are both [" + requestedFrom + "] ("
                + page.selectedText(REQUESTED_FROM_WAREHOUSE) + ").");
    }

    // =====================================================================
    // 40–59: this screen's rules
    // =====================================================================

    @Test(priority = 40, groups = {"inventory", SCREEN, "lines"},
            description = "A request line shows the stock of the requesting warehouse and of the requested-from warehouse")
    public void lineShowsStockOfBothWarehouses() {
        ensureSupplyStock();
        openNewOrSkip();
        fillNewDocument();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.lineText(0, REQUESTER_STOCK).isBlank(), "\"رصيد المخزن الحالي\" is empty.");
        softly.assertFalse(page.lineText(0, REQUESTED_FROM_STOCK).isBlank(), "\"المتاح في المخزن المطلوب منه\" is empty.");
        softly.assertAll();
    }

    @Test(priority = 41, groups = {"inventory", SCREEN, "lines", "stock"},
            description = "Swapping the two warehouses swaps the two stock columns of the same item (each column reads its own warehouse)")
    public void stockColumnsFollowTheirWarehouse() {
        ensureSupplyStock();
        openNewOrSkip();
        selectWarehouses();
        String branchA = page.selectedText(REQUESTER_BRANCH);
        String warehouseA = page.selectedText(REQUESTER_WAREHOUSE);
        String branchB = page.selectedText(REQUESTED_FROM_BRANCH);
        String warehouseB = page.selectedText(REQUESTED_FROM_WAREHOUSE);
        page.setNote(uniqueNote());
        addSupplyItemLine();
        String item = page.lineText(0, "itemId");
        BigDecimal stockA = page.lineNumber(0, REQUESTER_STOCK);
        BigDecimal stockB = page.lineNumber(0, REQUESTED_FROM_STOCK);
        log.info("{}: {} = {} | {} = {}", item, warehouseA, stockA, warehouseB, stockB);
        discardOpenForm();

        // The same item, the warehouses the other way round.
        openNewOrSkip();
        page.selectOption(REQUESTER_BRANCH, branchB);
        page.confirmDialogIfShown(Duration.ofMillis(800));
        page.selectOption(REQUESTER_WAREHOUSE, warehouseB);
        page.confirmDialogIfShown(Duration.ofMillis(800));
        page.selectOption(REQUESTED_FROM_BRANCH, branchA);
        page.confirmDialogIfShown(Duration.ofMillis(800));
        page.selectOption(REQUESTED_FROM_WAREHOUSE, warehouseA);
        page.confirmDialogIfShown(Duration.ofMillis(800));
        page.deleteEmptyLines();
        int row = page.addLine();
        page.selectItem(row, longestWord(item), item);
        page.stopCellEditing();
        becomesTrue(Duration.ofSeconds(5), () -> !page.lineText(row, REQUESTER_STOCK).isBlank()
                && !page.lineText(row, REQUESTED_FROM_STOCK).isBlank());
        BigDecimal swappedRequester = page.lineNumber(row, REQUESTER_STOCK);
        BigDecimal swappedRequestedFrom = page.lineNumber(row, REQUESTED_FROM_STOCK);
        log.info("{} swapped: {} = {} | {} = {}", item, warehouseB, swappedRequester, warehouseA, swappedRequestedFrom);
        discardOpenForm();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(swappedRequester.compareTo(stockB), 0, "\"رصيد المخزن الحالي\" of " + item + " in "
                + warehouseB + " is " + swappedRequester + ", but \"المتاح في المخزن المطلوب منه\" showed " + stockB + ".");
        softly.assertEquals(swappedRequestedFrom.compareTo(stockA), 0, "\"المتاح في المخزن المطلوب منه\" of " + item
                + " in " + warehouseA + " is " + swappedRequestedFrom + ", but \"رصيد المخزن الحالي\" showed " + stockA + ".");
        softly.assertAll();
    }

    /** Error of a line whose required cells are not filled (QC 2026-12-07 19:24, quantity 0). */
    private static final String LINE_INCOMPLETE_MESSAGE = "تعبئة كل الحقول الضرورية";

    /** Text of the toasts shown now ("" when none). */
    private String visibleToastText() {
        Object text = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('[data-rht-toaster] > div')]"
                        + ".filter(e => e.offsetParent && e.innerText.trim()).map(e => e.innerText.trim()).join(' | ');");
        return text == null ? "" : text.toString().replace('\n', ' ').trim();
    }

    /** Quantities a line may not be saved with: none, and 0 (QC 2026-12-07: "Requested Qty: هذا الحقل مطلوب"). */
    @DataProvider(name = "invalidRequestedQuantities")
    public Object[][] invalidRequestedQuantities() {
        return new Object[][]{{""}, {"0"}};
    }

    @Test(priority = 42, groups = {"inventory", SCREEN, "validation", "lines"}, dataProvider = "invalidRequestedQuantities",
            description = "A line without \"الكمية المطلوبة\" or with 0 is refused: error on the line, nothing saved")
    public void lineWithoutValidQuantityIsRefused(String quantity) {
        ensureSupplyStock();
        openNewOrSkip();
        selectWarehouses();
        page.setNote(uniqueNote());
        int row = addItemWithoutQuantity();
        if (!quantity.isEmpty()) {
            // Typed in the cell's own editor. QC run 2026-12-07 19:10: setLineNumber could not show 0 (the
            // cell stayed empty after 3 tries) and threw before the save was tried. A cell that does not
            // keep 0 refuses it up front; the save below must refuse the line either way.
            try {
                page.typeLineNumber(row, REQUESTED_QTY, quantity);
            } catch (RuntimeException notKept) {
                log.info("\"الكمية المطلوبة\" did not keep [{}] ({}) → refused up front by the cell.", quantity,
                        notKept.getMessage());
                page.stopCellEditing();
            }
            log.info("Line {} \"الكمية المطلوبة\" shows [{}] after typing [{}].", row + 1,
                    page.lineText(row, REQUESTED_QTY), quantity);
            // QC run 2026-12-07 19:24: Enter after 0 made the grid try a new line and the screen answered
            // "لايمكن اضافة سطر جديد الا بعد تعبئة كل الحقول الضرورية" at once; that toast was then read as
            // the answer of the save. It is logged and waited away, so the save's own answer is checked.
            String early = visibleToastText();
            if (!early.isEmpty()) {
                log.info("Before the save, the screen already answered [{}] for quantity [{}].", early, quantity);
                page.waitForToastToAppearAndClear();
            }
        }
        page.stopCellEditing();
        page.deleteEmptyLines();
        String item = page.lineText(row, "itemId");
        if (!page.waitForActionEnabled(ACTION_SAVE)) {
            log.info("\"حفظ\" is disabled for a line of {} with quantity [{}] → refused up front.", item, quantity);
            return;
        }
        page.clickSave();
        Optional<DocumentForm.Toast> early = form.waitForConfirmationDialogOrToast();
        DocumentForm.Toast toast = early.orElse(null);
        if (toast == null) { // the save asked to confirm first: the error, if any, comes after
            page.confirmDialogIfShown(Duration.ofSeconds(2));
            toast = form.waitForConfirmationDialogOrToast().orElse(null);
        }
        log.info("Line of {} with quantity [{}] → {}", item, quantity, toast);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(toast != null && toast.isError(),
                "A line with quantity [" + quantity + "] was not refused: " + toast);
        if (toast != null && toast.isError()) {
            softly.assertTrue(toast.fullText().contains(REQUIRED_MESSAGE) || toast.fullText().contains(LINE_INCOMPLETE_MESSAGE),
                    "The error does not say the quantity / the line's required fields are missing: " + toast.fullText());
        }
        softly.assertTrue(form.isInMode(DocumentForm.Mode.ADD),
                "The request was saved with quantity [" + quantity + "]: " + driver.getCurrentUrl());
        softly.assertAll();
    }

    @Test(priority = 43, groups = {"inventory", SCREEN, "create"},
            description = "The number shown on a new request (TR-<year>-nnnnnn) is the number it is saved with")
    public void newRequestKeepsItsNumberOnSave() {
        ensureSupplyStock();
        openNewOrSkip();
        waitUntil("the number of the new request", Duration.ofSeconds(10), () -> page.code().startsWith("TR-"));
        String shown = page.code();
        fillNewDocument();
        String saved = saveAndVerify(statusAfterSave());
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(saved.matches("TR-" + LocalDate.now().getYear() + "-\\d{6}"),
                "Number " + saved + " is not TR-" + LocalDate.now().getYear() + "-nnnnnn.");
        softly.assertEquals(saved, shown, "The new request showed " + shown + " but was saved as " + saved + ".");
        softly.assertAll();
    }

    @Test(priority = 44, groups = {"inventory", SCREEN},
            description = "A saved request shows its requested quantity (and nothing transferred yet) in the list / API")
    public void savedRequestShowsRequestedQuantity() {
        String code = createDocumentOrSkip();
        Map<String, Object> record = page.recordWithCode(code);
        assertTrue(record != null, code + " is not in the API.");
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(number(String.valueOf(record.get("totalRequestedQty"))).compareTo(number(QUANTITY)), 0,
                "\"الكمية المطلوبة\" of " + code + ".");
        softly.assertEquals(number(String.valueOf(record.get("totalTransferredQty"))).compareTo(BigDecimal.ZERO), 0,
                "\"المحول\" of the new " + code + ".");
        softly.assertAll();
    }

    @Test(priority = 45, groups = {"inventory", SCREEN, "lines"},
            description = "A saved request line: المحول 0، المتبقي = الكمية المطلوبة، المتبقي الملغى 0; the totals row adds them up")
    public void savedRequestLineShowsRemainingQuantity() {
        String code = createDocumentOrSkip();
        page.reopenFromList();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        List<String> shown = page.lineColumnsShown();
        for (String column : SAVED_LINE_COLUMNS) {
            softly.assertTrue(shown.contains(column), "Line column [" + column + "] is missing on the saved " + code + ": " + shown);
        }
        Map<String, BigDecimal> sums = new LinkedHashMap<>();
        for (int row = 0; row < page.lineCount(); row++) {
            if (page.lineText(row, "code").isEmpty()) {
                continue;
            }
            BigDecimal requested = page.lineNumber(row, REQUESTED_QTY);
            BigDecimal transferred = page.lineNumber(row, TRANSFERRED_QTY);
            BigDecimal remaining = page.lineNumber(row, REMAINING_QTY);
            BigDecimal cancelled = page.lineNumber(row, CANCELLED_REMAINING_QTY);
            String line = code + " line " + (row + 1);
            softly.assertEquals(requested.compareTo(number(QUANTITY)), 0, "\"الكمية المطلوبة\" of " + line + ".");
            softly.assertEquals(transferred.compareTo(BigDecimal.ZERO), 0, "\"المحول\" of " + line + " before any transfer.");
            softly.assertEquals(remaining.compareTo(requested.subtract(transferred)), 0,
                    "\"المتبقي\" of " + line + " is " + remaining + ", expected الكمية المطلوبة − المحول = " + requested.subtract(transferred) + ".");
            softly.assertEquals(cancelled.compareTo(BigDecimal.ZERO), 0, "\"المتبقي الملغى\" of " + line + " before any cancel.");
            sums.merge(REQUESTED_QTY, requested, BigDecimal::add);
            sums.merge(TRANSFERRED_QTY, transferred, BigDecimal::add);
            sums.merge(REMAINING_QTY, remaining, BigDecimal::add);
            sums.merge(CANCELLED_REMAINING_QTY, cancelled, BigDecimal::add);
        }
        for (Map.Entry<String, BigDecimal> sum : sums.entrySet()) {
            String footer = page.linesFooterText(sum.getKey());
            if (footer.isEmpty()) {
                softly.fail("The totals row of " + code + " shows nothing under [" + sum.getKey() + "].");
                continue;
            }
            softly.assertEquals(number(footer).setScale(2, RoundingMode.HALF_UP), sum.getValue().setScale(2, RoundingMode.HALF_UP),
                    "Totals row [" + sum.getKey() + "] of " + code + " is [" + footer + "], the lines add up to " + sum.getValue() + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 46, groups = {"inventory", SCREEN, "lines"},
            description = "A saved request keeps \"الوحدة\" and \"العبوة\" of its lines as they were chosen")
    public void savedLineKeepsUnitAndPacking() {
        // QC 2026-12-07 (TR-2026-000009 / 000010): before save الوحدة "كيلو جرام" / العبوة "1"; after save the
        // request shows الوحدة "1" and العبوة empty.
        Map<String, String> before = new LinkedHashMap<>();
        String code = createDocumentOrSkip(() -> {
            for (int row = 0; row < page.lineCount(); row++) {
                String item = page.lineText(row, "code");
                if (!item.isEmpty()) {
                    before.put(item + " الوحدة", page.lineText(row, "uomId"));
                    before.put(item + " العبوة", page.lineText(row, "displayPackingUnit"));
                }
            }
        });
        page.reopenFromList();
        page.waitForGridToSettle();
        Map<String, String> after = new LinkedHashMap<>();
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (!item.isEmpty()) {
                after.put(item + " الوحدة", page.lineText(row, "uomId"));
                after.put(item + " العبوة", page.lineText(row, "displayPackingUnit"));
            }
        }
        log.info("{}: before save {} | after {}", code, before, after);
        assertEquals(after, before, "\"الوحدة\" / \"العبوة\" of the lines of " + code + " changed after save.");
    }

    @Test(priority = 47, groups = {"inventory", SCREEN, "approve"},
            description = "\"أنشأه\" is the user once saved and \"اعتمده\" stays empty; after approval \"اعتمده\" is the approving user")
    public void createdByAndApprovedByAreFilled() {
        String code = createDocumentOrSkip();
        page.reopenFromList();
        String createdBy = waitUntilEquals(() -> page.textValue(CREATED_BY).trim().isEmpty() ? "" : "filled", "filled");
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(createdBy, "filled", "\"أنشأه\" of the saved " + code + " is empty.");
        softly.assertTrue(page.textValue(APPROVED_BY).isBlank(), "\"اعتمده\" of the Draft " + code + " is ["
                + page.textValue(APPROVED_BY) + "].");
        String creator = page.textValue(CREATED_BY).trim();

        approveOpenRequest(code);
        String approver = waitUntilEquals(() -> page.textValue(APPROVED_BY).trim(), creator);
        softly.assertFalse(approver.isEmpty(), "\"اعتمده\" of the approved " + code + " is empty.");
        softly.assertEquals(approver, creator, "\"اعتمده\" of " + code + " (approved by the user who created it).");
        softly.assertEquals(page.textValue(CREATED_BY).trim(), creator, "\"أنشأه\" of " + code + " changed on approval.");
        softly.assertAll();
    }

    @Test(priority = 48, groups = {"inventory", SCREEN, "approve"},
            description = "An approved request offers no \"عدم اعتماد\", cannot be deleted, and \"تعديل\" leaves every field locked and \"حفظ\" disabled")
    public void approvedRequestIsReadOnly() {
        String code = createDocumentOrSkip();
        approveOpenRequest(code);
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.offersDisapproval(), "\"عدم اعتماد\" is offered on the approved " + code + ".");
        softly.assertFalse(page.hasAction(ACTION_DELETE) && page.isActionEnabled(ACTION_DELETE),
                "\"حذف\" is enabled on the approved " + code + ".");
        if (page.hasAction(ACTION_EDIT) && page.isActionEnabled(ACTION_EDIT)) {
            // QC 2026-12-07: "تعديل" is enabled on an approved request but changes nothing.
            // clickEdit() waits for an edit URL that never comes here, so the button is clicked directly.
            page.clickAction(ACTION_EDIT);
            pause(EDIT_MODE_SETTLE_MILLIS);
            log.info("\"تعديل\" clicked on the approved {} → {}", code, driver.getCurrentUrl());
            page.waitForGridToSettle();
        }
        softly.assertTrue(page.isHeaderLocked(), "A header field of the approved " + code + " can be changed.");
        softly.assertFalse(page.isActionEnabled(ACTION_SAVE), "\"حفظ\" is enabled on the approved " + code + ".");
        softly.assertAll();
    }

    @Test(priority = 49, groups = {"inventory", SCREEN, "cancel"},
            description = "Cancel an approved request: Cancelled after reload and read-only")
    public void userCanCancelApprovedRequest() {
        String code = createDocumentOrSkip();
        approveOpenRequest(code);
        cancelOpenRequest(code);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.statusLabel(), CANCELLED, "Status of " + code + " after cancelling it once approved.");
        assertToolbar(softly, toolbarRules().get(CANCELLED), code + " [" + CANCELLED + "]");
        softly.assertTrue(page.isHeaderLocked(), "A header field of the cancelled " + code + " can be changed.");
        softly.assertAll();
    }

    @Test(priority = 50, groups = {"inventory", SCREEN, "cancel", "lines"},
            description = "Cancelling an approved request moves what is left to \"المتبقي الملغى\" (rule to confirm)")
    public void cancelledRequestShowsCancelledRemainingQuantity() {
        // Expected ERP behaviour, to confirm with the business: once cancelled, nothing is left to
        // transfer, so "المتبقي" of each line goes to "المتبقي الملغى". QC 2026-12-07 (TR-2026-000009 /
        // 000010): after the cancel "المتبقي الملغى" stays 0 and "المتبقي" keeps the full quantity.
        String code = createDocumentOrSkip();
        approveOpenRequest(code);
        page.waitForGridToSettle();
        Map<String, BigDecimal> remainingBefore = new LinkedHashMap<>();
        for (int row = 0; row < page.lineCount(); row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                remainingBefore.put(page.lineText(row, "code"), page.lineNumber(row, REMAINING_QTY));
            }
        }
        cancelOpenRequest(code);
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty() || !remainingBefore.containsKey(item)) {
                continue;
            }
            BigDecimal expected = remainingBefore.get(item);
            softly.assertEquals(page.lineNumber(row, CANCELLED_REMAINING_QTY).compareTo(expected), 0,
                    "\"المتبقي الملغى\" of item " + item + " on the cancelled " + code + " is "
                            + page.lineNumber(row, CANCELLED_REMAINING_QTY) + ", expected " + expected + " (left before the cancel).");
            softly.assertEquals(page.lineNumber(row, REMAINING_QTY).compareTo(BigDecimal.ZERO), 0,
                    "\"المتبقي\" of item " + item + " on the cancelled " + code + " is " + page.lineNumber(row, REMAINING_QTY) + ".");
        }
        softly.assertAll();
    }

    /** Quantities of the request with several items: a different one per line, so a mix-up shows. */
    private static final List<String> SEVERAL_QUANTITIES = List.of("2", "3", "4");

    @Test(priority = 51, groups = {"inventory", SCREEN, "create", "lines"},
            description = "Create a request of 3 items (the supply order's, 2 / 3 / 4 each): saved as a Draft with its 3 lines, each item with its quantity, المحول 0 and المتبقي = الكمية المطلوبة; the totals row, \"عدد الأصناف\" and the API total match")
    public void userCanCreateRequestWithSeveralItems() {
        ensureSupplyStock();
        assertTrue(stock.items().size() >= SEVERAL_QUANTITIES.size(), "Supply order " + stock.code() + " has "
                + stock.items().size() + " item(s); " + SEVERAL_QUANTITIES.size() + " are needed: " + stock.items());
        Map<String, BigDecimal> expected = new LinkedHashMap<>();
        openNewOrSkip();
        selectWarehouses();
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        for (int i = 0; i < SEVERAL_QUANTITIES.size(); i++) {
            String quantity = SEVERAL_QUANTITIES.get(i);
            String code = addSupplyItemLine(stock.items().get(i), quantity);
            assertFalse(code.isEmpty(), "Item " + stock.items().get(i).name() + " did not load into line " + (i + 1) + ".");
            expected.put(code, new BigDecimal(quantity));
        }
        page.stopCellEditing();
        page.deleteEmptyLines();
        assertEquals(page.itemLineCount(), SEVERAL_QUANTITIES.size(), "Item lines of the new request before save: "
                + page.linesSnapshot() + ".");
        String request = saveAndVerify(DRAFT);
        BigDecimal total = expected.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        log.info("{} saved with {} (total {}).", request, expected, total);

        page.reopenFromList();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        Map<String, BigDecimal> shown = new LinkedHashMap<>();
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            softly.assertFalse(shown.containsKey(item), "Item " + item + " is on two lines of " + request + ".");
            BigDecimal requested = page.lineNumber(row, REQUESTED_QTY);
            BigDecimal transferred = page.lineNumber(row, TRANSFERRED_QTY);
            shown.put(item, requested);
            String line = request + " line " + (row + 1) + " (" + item + ")";
            softly.assertEquals(transferred.compareTo(BigDecimal.ZERO), 0, "\"المحول\" of " + line + ".");
            softly.assertEquals(page.lineNumber(row, REMAINING_QTY).compareTo(requested.subtract(transferred)), 0,
                    "\"المتبقي\" of " + line + " is not الكمية المطلوبة − المحول.");
            softly.assertEquals(page.lineNumber(row, CANCELLED_REMAINING_QTY).compareTo(BigDecimal.ZERO), 0,
                    "\"المتبقي الملغى\" of " + line + ".");
        }
        softly.assertEquals(shown.keySet(), expected.keySet(), "Items of " + request + " after save and reopening.");
        for (Map.Entry<String, BigDecimal> line : expected.entrySet()) {
            BigDecimal got = shown.get(line.getKey());
            softly.assertTrue(got != null && got.compareTo(line.getValue()) == 0, "\"الكمية المطلوبة\" of item "
                    + line.getKey() + " on " + request + " is " + got + ", expected " + line.getValue() + ".");
        }
        String footer = page.linesFooterText(REQUESTED_QTY);
        softly.assertEquals(number(footer).setScale(2, RoundingMode.HALF_UP), total.setScale(2, RoundingMode.HALF_UP),
                "Totals row \"الكمية المطلوبة\" of " + request + " is [" + footer + "].");
        Object count = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "const m = document.body.innerText.match(/عدد الأصناف\\s*:\\s*(\\d+)/); return m ? m[1] : '';");
        softly.assertEquals(String.valueOf(count), String.valueOf(expected.size()), "\"عدد الأصناف\" of " + request + ".");
        Map<String, Object> record = page.recordWithCode(request);
        softly.assertTrue(record != null, request + " is not in the API.");
        if (record != null) {
            softly.assertEquals(number(String.valueOf(record.get("totalRequestedQty"))).compareTo(total), 0,
                    "\"الكمية المطلوبة\" of " + request + " in the list (API) is " + record.get("totalRequestedQty")
                            + ", the lines add up to " + total + ".");
        }
        softly.assertAll();
    }

    // =====================================================================
    // 60–69: link with "تحويل مخزني على طلب"
    // =====================================================================

    @Test(priority = 60, groups = {"inventory", SCREEN, "stock-transfer", "integration"},
            description = "An approved request is offered in \"تحويل مخزني على طلب\"; its download swaps the warehouses (from = requested-from, to = requester) and brings its items with الكمية المطلوبة / المحولة سابقاً 0 / المتبقي")
    public void approvedRequestFeedsStockTransfer() {
        String code = createDocumentOrSkip();
        Map<String, String> header = page.headerValues(page.headerSelectsToFill());
        Map<String, BigDecimal> requested = new LinkedHashMap<>();
        for (int row = 0; row < page.lineCount(); row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                requested.put(page.lineText(row, "code"), page.lineNumber(row, REQUESTED_QTY));
            }
        }
        approveOpenRequest(code);

        StockTransferPage transfer = openNewStockTransfer();
        SoftAssert softly = new SoftAssert();
        String picked = transfer.pickReference(StockTransferPage.REQUEST_FIELD, code);
        assertEquals(picked, code, "The approved " + code + " is not offered in \"تحويل مخزني على طلب\".");
        becomesTrue(Duration.ofSeconds(10), () -> !transfer.selectedText("sourceId").isBlank());
        softly.assertEquals(transfer.selectedText("sourceBranchId"), header.get(REQUESTED_FROM_BRANCH), "\"من فرع\" from " + code + ".");
        softly.assertEquals(transfer.selectedText("sourceId"), header.get(REQUESTED_FROM_WAREHOUSE), "\"من مخزن\" from " + code + ".");
        softly.assertEquals(transfer.selectedText("destinationBranchId"), header.get(REQUESTER_BRANCH), "\"إلى فرع\" from " + code + ".");
        softly.assertEquals(transfer.selectedText("distentionId"), header.get(REQUESTER_WAREHOUSE), "\"إلى مخزن\" from " + code + ".");
        Map<String, BigDecimal> downloaded = new LinkedHashMap<>();
        for (int row = 0; row < transfer.lineCount(); row++) {
            String item = transfer.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            downloaded.put(item, transfer.lineNumber(row, "requestedQty"));
            softly.assertEquals(transfer.lineNumber(row, "previouslyTransferredQty").compareTo(BigDecimal.ZERO), 0,
                    "\"المحولة سابقاً\" of item " + item + " from the new " + code + ".");
            softly.assertEquals(transfer.lineNumber(row, "remainingQty").compareTo(transfer.lineNumber(row, "requestedQty")), 0,
                    "\"المتبقي\" of item " + item + " from " + code + " differs from its \"الكمية المطلوبة\".");
        }
        softly.assertEquals(downloaded.keySet(), requested.keySet(), "Items downloaded from " + code + ".");
        for (Map.Entry<String, BigDecimal> line : requested.entrySet()) {
            BigDecimal got = downloaded.get(line.getKey());
            softly.assertTrue(got != null && got.compareTo(line.getValue()) == 0, "\"الكمية المطلوبة\" of item "
                    + line.getKey() + " from " + code + " is " + got + ", the request asks " + line.getValue() + ".");
        }
        // QC request 2026-12-07: the new stock transfer is LEFT OPEN (not saved, not closed), so it can be
        // checked by hand once the test ends (keepBrowserOpen=true keeps the browser; every test opens
        // its own browser, so the next test is not affected).
        log.info("Stock transfer from {} left open, unsaved, for a check by hand: {}", code, driver.getCurrentUrl());
        softly.assertAll();
    }

    @Test(priority = 61, groups = {"inventory", SCREEN, "stock-transfer", "integration"},
            description = "A Draft request, and the same request once cancelled, are not offered in \"تحويل مخزني على طلب\"")
    public void draftAndCancelledRequestsAreNotOfferedForTransfer() {
        // QC 2026-12-07: the picker listed only the approved TR-2026-000010 (not the Draft 000008 nor the
        // cancelled 000009).
        String code = createDocumentOrSkip();
        SoftAssert softly = new SoftAssert();
        StockTransferPage transfer = openNewStockTransfer();
        try {
            softly.assertEquals(transfer.pickReference(StockTransferPage.REQUEST_FIELD, code), "",
                    "The Draft " + code + " is offered in \"تحويل مخزني على طلب\".");
        } finally {
            leaveStockTransfer(transfer);
        }
        backToRequests();
        page.searchList(code);
        page.openFromListByCode(code);
        cancelOpenRequest(code);
        transfer = openNewStockTransfer();
        try {
            softly.assertEquals(transfer.pickReference(StockTransferPage.REQUEST_FIELD, code), "",
                    "The cancelled " + code + " is offered in \"تحويل مخزني على طلب\".");
        } finally {
            leaveStockTransfer(transfer);
        }
        softly.assertAll();
    }

    // ----- more shared tests (QC request 2026-11-26) -----

    @Override
    @Test(priority = 70, groups = {"inventory", SCREEN, "add"},
            description = "\"إضافة\" on an open document opens a new, empty form, filled and saved like \"جديد\"; the new document is kept after reopening")
    public void userCanAddNewDocumentFromOpenDocument() {
        ensureSupplyStock();
        super.userCanAddNewDocumentFromOpenDocument();
    }

    @Override
    @Test(priority = 71, groups = {"inventory", SCREEN, "print"},
            description = "\"طباعة\": the preview shows the number; printed through Chrome's print dialog")
    public void userCanPrintDocument() {
        super.userCanPrintDocument();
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

    /**
     * Not the shared test, which reads each group by the status NAME on its row. QC 2026-12-07 (browser,
     * 34 requests): grouping by "الحالة" gives 4 groups, but their rows show the count only ("(9)", "(8)",
     * "(15)", "(2)") and no status name, and the list has no status column; the shared test then read
     * {=2} and timed out looking for a group name (run 20:50). Here each group is read by its row id
     * ({@code row-group-status-<code>}): its count must be the API count of that status, and the groups
     * must add up to the list total. That every group shows its status name is checked on its own, so
     * the missing names fail with a clear message.
     */
    @Override
    @Test(priority = 77, groups = {"inventory", SCREEN, "list"},
            description = "Group the list by \"الحالة\": each status group has the API count of its status, the groups add up to the list total, and each group shows its status name")
    public void userCanFilterListByStatus() {
        requireRows();
        page.waitForListReady();
        int total = page.paginationRange()[2];
        page.groupListBy(statusGroupLabel());
        Map<Integer, String[]> groups = new LinkedHashMap<>();
        waitUntil("the status groups", Duration.ofSeconds(10), () -> {
            groups.clear();
            groups.putAll(statusGroupsById());
            return !groups.isEmpty() && groups.values().stream().allMatch(g -> !g[1].isEmpty());
        });
        log.info("Status groups (code → [name, count]): {}", groups.entrySet().stream()
                .map(e -> e.getKey() + "=" + java.util.Arrays.toString(e.getValue())).toList());
        SoftAssert softly = new SoftAssert();
        int sum = 0;
        for (Map.Entry<Integer, String[]> group : groups.entrySet()) {
            int status = group.getKey();
            String label = page.statusLabels().getOrDefault(status, "status " + status);
            int shown = group.getValue()[1].isEmpty() ? -1 : Integer.parseInt(group.getValue()[1]);
            int api = page.recordsWithStatus(status).size();
            sum += Math.max(shown, 0);
            softly.assertTrue(page.statusLabels().containsKey(status),
                    "Group of status " + status + " is not a known status of " + page.screen().title() + ": " + page.statusLabels());
            softly.assertEquals(shown, api, "Group [" + label + "] (status " + status + ") shows " + shown
                    + " request(s), the API has " + api + ".");
            softly.assertTrue(group.getValue()[0].contains(label), "Group [" + label + "] (status " + status
                    + ") shows no status name on its row: [" + group.getValue()[0] + "] (only the count).");
        }
        softly.assertEquals(sum, total, "The status groups add up to " + sum + " but the list total is " + total + ".");
        softly.assertAll();
    }

    /**
     * Status groups of the grouped list: status code (from the row id {@code row-group-status-<code>}) →
     * [text shown on the row without the count, count]. The row is drawn in several containers
     * (pinned / centre), so their texts are put together.
     */
    @SuppressWarnings("unchecked")
    private Map<Integer, String[]> statusGroupsById() {
        Object raw = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "const out = {};"
                        + "document.querySelectorAll('div[role=row].ag-row-group').forEach(r => {"
                        + "  const m = (r.getAttribute('row-id') || '').match(/^row-group-status-(-?\\d+)$/);"
                        + "  if (!m) return;"
                        + "  const g = out[m[1]] || (out[m[1]] = {name: '', count: ''});"
                        + "  const text = r.textContent.replace(/\\s+/g, ' ').trim();"
                        + "  const c = text.match(/\\((\\d+)\\)/);"
                        + "  if (c) g.count = c[1];"
                        + "  const name = text.replace(/\\(\\d+\\)/, '').replace(/^\\d+$/, '').trim();"
                        + "  if (name.length > g.name.length) g.name = name;"
                        + "});"
                        + "return out;");
        Map<Integer, String[]> groups = new java.util.TreeMap<>();
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> e : map.entrySet()) {
                Map<String, Object> g = (Map<String, Object>) e.getValue();
                groups.put(Integer.parseInt(String.valueOf(e.getKey())),
                        new String[]{String.valueOf(g.get("name")), String.valueOf(g.get("count"))});
            }
        }
        return groups;
    }

    @Test(priority = 79, groups = {"inventory", SCREEN, "list", "excel"},
            description = "List \"⋮\" offers exactly \"التصدير الى Excel\" and \"طباعة\"; the export is an .xlsx with the listed requests")
    public void userCanExportListToExcel() {
        requireRows();
        page.waitForListReady();
        List<String> codes = page.visibleListCodes();
        List<String> items = page.openListMenu();
        assertEquals(items, LIST_MENU_ITEMS, "Items of the list \"⋮\".");
        java.nio.file.Path dir = page.prepareDownloadFolder("excel");
        page.clickListMenuItem(MENU_EXPORT_EXCEL);
        java.nio.file.Path xlsx = page.waitForDownloadedFile(dir, ".xlsx", Duration.ofSeconds(60));
        assertTrue(com.erp.automation.ui.Downloads.fileStartsWith(xlsx, "PK"), xlsx.getFileName() + " is not an .xlsx (zip) file.");
        String content = com.erp.automation.ui.Downloads.xlsxText(xlsx);
        SoftAssert softly = new SoftAssert();
        for (String code : codes) {
            softly.assertTrue(content.contains(code), "Request " + code + " of the list is missing in " + xlsx.getFileName() + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 80, groups = {"inventory", SCREEN, "list", "print"},
            description = "List \"⋮\" → \"طباعة\" asks the browser to print the list (Chrome's dialog is not opened)")
    public void userCanPrintList() {
        requireRows();
        page.waitForListReady();
        String listWindow = driver.getWindowHandle();
        Set<String> before = driver.getWindowHandles();
        page.interceptListPrint(); // print() recorded, no dialog
        page.clickListMenuItem(LIST_MENU_PRINT);
        try {
            List<Map<String, Object>> requests =
                    com.erp.automation.ui.BrowserPrint.waitForPrintRequest(driver, Duration.ofSeconds(20));
            log.info("List print requested (Chrome's dialog not opened): {}", requests);
            Map<String, Object> last = requests.get(requests.size() - 1);
            assertTrue(((Number) last.getOrDefault("length", 0)).intValue() > 0, "The list printout is empty: " + requests);
        } finally {
            for (String handle : driver.getWindowHandles()) {
                if (!before.contains(handle)) {
                    driver.switchTo().window(handle);
                    driver.close();
                }
            }
            driver.switchTo().window(listWindow);
        }
    }

    // =====================================================================
    // Steps
    // =====================================================================

    /**
     * One line with the supply order's item and NO quantity; returns its row. The supply order's item
     * has a cost and stock, so the quantity is the only thing missing: QC run 2026-12-07 19:29 took a
     * random item ("تست صنف لفئة") and the save was refused for another reason ("هذا الصنف تكلفته صفر").
     */
    private int addItemWithoutQuantity() {
        assertTrue(stock != null, "No supply order: ensureSupplyStock() must run before \"جديد\".");
        page.deleteEmptyLines();
        int row = page.addLine();
        page.selectItem(row, longestWord(stock.item()), stock.item());
        page.stopCellEditing();
        form.closeEmptyItemSearchDialog();
        assertFalse(page.lineText(row, "code").isEmpty(), "Item " + stock.item() + " of supply order " + stock.code()
                + " did not load into line " + (row + 1) + ".");
        log.info("Line {}: {} ({}) without quantity.", row + 1, stock.item(), page.lineText(row, "code"));
        return row;
    }

    /** "اعتماد" on the open request, then reopened from the list: معتمد. */
    private void approveOpenRequest(String code) {
        requireEnabled(ACTION_APPROVE, code);
        ActionOutcome outcome = performAndRecord(form, "approv", () -> {
            page.clickApproveOrDisapprove();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("approv"), "Approving " + code + " was refused: " + outcome);
        page.reopenFromList();
        assertEquals(waitUntilEquals(page::statusLabel, APPROVED), APPROVED, "Status of " + code + " after approval.");
    }

    /** "إلغاء" on the open request, then reopened from the list: ملغي. */
    private void cancelOpenRequest(String code) {
        requireEnabled(ACTION_CANCEL, code);
        ActionOutcome outcome = performAndRecord(form, "cancel", () -> {
            page.clickCancelDocument();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("cancel"), "Cancelling " + code + " was refused: " + outcome);
        page.reopenFromList();
        assertEquals(waitUntilEquals(page::statusLabel, CANCELLED), CANCELLED, "Status of " + code + " after cancel.");
    }

    /** Closes the open (unsaved) form and answers "تجاهل التغييرات" with yes. */
    private void discardOpenForm() {
        page.stopCellEditing();
        page.clickAction(ACTION_EXIT);
        page.confirmDialogIfShown(Duration.ofSeconds(2));
        assertBackOnList("discarding a new request");
    }

    /** تحويل مخزني على طلب → جديد; the page object of that screen. */
    private StockTransferPage openNewStockTransfer() {
        new InventoryPage(driver).open(InventoryScreen.STOCK_TRANSFER);
        StockTransferPage transfer = new StockTransferPage(driver);
        DocumentForm transferForm = new DocumentForm(driver, transfer.prefix());
        transfer.dismissInstallPrompt();
        transfer.waitForListReady();
        transfer.clickNew();
        transferForm.waitForMode(DocumentForm.Mode.ADD);
        transfer.waitForFormReady();
        return transfer;
    }

    /** Leaves the unsaved stock transfer without saving it, then opens the request list again. */
    private void leaveStockTransfer(StockTransferPage transfer) {
        try {
            if (transfer.isDialogOpen()) {
                new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
            }
            transfer.clickAction(ACTION_EXIT);
            transfer.confirmDialogIfShown(Duration.ofSeconds(2));
        } catch (RuntimeException notClosed) {
            log.warn("The new stock transfer was not closed by \"خروج\" ({}).", notClosed.getMessage());
        }
        backToRequests();
    }

    /** The request list again (through the menu; a new login when the menu fails). */
    private void backToRequests() {
        try {
            openScreen(new InventoryPage(driver));
        } catch (RuntimeException menuFailed) {
            log.warn("Back to the request list from the menu failed ({}) → login again.", menuFailed.getMessage());
            loginAndOpenScreen();
        }
    }

    /** The item search drops spaces: the longest word of a name finds it. */
    private static String longestWord(String name) {
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .max(java.util.Comparator.comparingInt(String::length)).orElse(name);
    }
}
