package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.ui.ApiRecorder;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.DirectTransferPage;
import com.erp.automation.pages.inventory.InventoryPage;
import com.erp.automation.pages.inventory.InventoryScreen;
import com.erp.automation.pages.inventory.SupplyOrderPage;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * التحويل المخزني المباشر (المخزون → العمليات → التحويل المخزني → التحويل المخزني المباشر).
 *
 * <p>Shared tests: {@link InventoryDocumentBaseTest}. Screen facts: {@link DirectTransferPage}.</p>
 *
 * <p>Test data (QC request 2026-12-06): before the first test, an approved "أمر توريد" of
 * {@link #SUPPLY_QUANTITY} pieces of one item is created ({@link #ensureSupplyStock()}), only when a
 * test fills a new transfer.
 * Every new transfer ("جديد" and "إضافة") then moves that item from the supply order's branch
 * and warehouse, so it never fails for lack of stock. When the supply order cannot be made, the
 * transfers fall back to a random warehouse and an item with stock (as before), and the log says why.</p>
 */
public class DirectTransferTest extends InventoryDocumentBaseTest<DirectTransferPage> {

    @Override
    protected DirectTransferPage createPage() {
        return new DirectTransferPage(driver);
    }

    private static final String SCREEN = "direct-transfer";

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
    @Test(priority = 17, groups = {"inventory", SCREEN, "lines", "calculation"},
            description = "Line total = quantity × cost")
    public void lineTotalIsQuantityTimesCost() {
        super.lineTotalIsQuantityTimesCost();
    }

    @Override
    @Test(priority = 18, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: a new \"البيان\" is saved and shown after reload")
    public void userCanEditDraftDescription() {
        super.userCanEditDraftDescription();
    }

    @Override
    @Test(priority = 19, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft, change \"البيان\", then Undo: the saved value is back")
    public void undoRestoresSavedValues() {
        super.undoRestoresSavedValues();
    }

    @Override
    @Test(priority = 20, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: every header field and every line cell change except \"اسم الصنف\"; all is kept after save and reopening")
    public void userCanEditEveryFieldOfDraft() {
        super.userCanEditEveryFieldOfDraft();
    }

    @Override
    @Test(priority = 21, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: change every header field and line cell, then Undo: every saved value is back")
    public void undoRestoresEveryField() {
        super.undoRestoresEveryField();
    }

    @Override
    @Test(priority = 22, groups = {"inventory", SCREEN, "delete"},
            description = "Delete a Draft: success, not in the API any more, and the list searched by its number does not show it")
    public void userCanDeleteDraft() {
        super.userCanDeleteDraft();
    }

    @Override
    @Test(priority = 23, groups = {"inventory", SCREEN, "approve"},
            description = "Approve a Draft: status changes, approval date is today, edit/delete follow the approved rule")
    public void userCanApproveDraft() {
        super.userCanApproveDraft();
    }

    @Override
    @Test(priority = 24, groups = {"inventory", SCREEN, "cancel"},
            description = "Cancel a Draft: Cancelled after reload, and the document is read-only")
    public void userCanCancelDraft() {
        super.userCanCancelDraft();
    }

    @Override
    @Test(priority = 25, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "statusesWithRule",
            description = "Toolbar of a document matches its status (enabled / disabled actions observed in QC)")
    public void toolbarMatchesStatus(String label) {
        super.toolbarMatchesStatus(label);
    }


    @Override
    @Test(priority = 26, enabled = false, groups = {"inventory", SCREEN, "print"},
            description = "\"طباعة\" (template \"الافتراضي\"): the preview of a random document shows its number; save as PDF downloads a PDF")
    public void userCanPrintDocumentAsPdf() {
        super.userCanPrintDocumentAsPdf();
    }

    @Override
    @Test(priority = 27, groups = {"inventory", SCREEN, "log"},
            description = "Transaction log: the first entry is the creation")
    public void userCanViewTransactionLog() {
        super.userCanViewTransactionLog();
    }

    @Override
    @Test(priority = 28, groups = {"inventory", SCREEN, "exit"},
            description = "Close a viewed document, a Draft (view and edit mode) and a new one: each returns to the list")
    public void userCanExitDocument() {
        super.userCanExitDocument();
    }

    @Override
    @Test(priority = 29, groups = {"inventory", SCREEN, "journal"},
            description = "Journal entry of an approved document is balanced: total debit = total credit > 0")
    public void journalEntryOfApprovedDocumentIsBalanced() {
        super.journalEntryOfApprovedDocumentIsBalanced();
    }

    @Override
    @Test(priority = 30, groups = {"inventory", SCREEN, "calculation"},
            description = "The document total in the list (API) and the totals row under the lines equal the sum of its line totals")
    public void documentTotalEqualsSumOfLines() {
        super.documentTotalEqualsSumOfLines();
        // The shared test compares the list total with the line totals only. QC 2026-12-06
        // (IT2612T12-000020): the totals row under the lines showed الإجمالي 0.00 for a line of 13.22,
        // so the totals row of the same document is checked too.
        String code = page.waitForCode();
        BigDecimal quantity = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        int lines = page.lineCount();
        for (int row = 0; row < lines; row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                quantity = quantity.add(page.lineNumber(row, page.quantityColumn()));
                total = total.add(page.lineNumber(row, page.totalColumn()));
            }
        }
        String footerQuantity = page.linesFooterText(page.quantityColumn());
        String footerTotal = page.linesFooterText(page.totalColumn());
        log.info("{}: lines الكمية {} الإجمالي {} | totals row الكمية [{}] الإجمالي [{}]", code, quantity, total,
                footerQuantity, footerTotal);
        if (footerQuantity.isEmpty() && footerTotal.isEmpty()) {
            throw new SkipException(code + " shows no totals row under its lines.");
        }
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(number(footerQuantity).setScale(2, java.math.RoundingMode.HALF_UP),
                quantity.setScale(2, java.math.RoundingMode.HALF_UP),
                "\"الكمية\" in the totals row of " + code + " differs from the sum of its lines.");
        softly.assertEquals(number(footerTotal).setScale(2, java.math.RoundingMode.HALF_UP),
                total.setScale(2, java.math.RoundingMode.HALF_UP),
                "\"الإجمالي\" in the totals row of " + code + " is [" + footerTotal + "], the sum of its line totals is "
                        + total + ".");
        softly.assertAll();
    }

    @Override
    protected String notePrefix() {
        return "تحويل مباشر آلي ";
    }

    @Override
    protected boolean linesNeedStock() {
        return true;
    }

    @Override
    protected String balanceField() {
        return "balance";
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        // QC 2026-12-06 (browser). A button the screen does not have ("نسخ", "⋮") counts as
        // disabled, so listing it under "disabled" checks it is not offered.
        return Map.of(
                DRAFT, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_APPROVE, ACTION_CANCEL, ACTION_ATTACHMENTS,
                                ACTION_RECORD_SEARCH, ACTION_LOG, ACTION_EXIT, ACTION_PRINT, DirectTransferPage.ACTION_PRINT_BARCODE,
                                DirectTransferPage.ACTION_ITEMS_PRICING),
                        Set.of(ACTION_SAVE, ACTION_JOURNAL, ACTION_COPY, ACTION_MENU)),
                APPROVED, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_JOURNAL, ACTION_PRINT, ACTION_ATTACHMENTS, ACTION_RECORD_SEARCH, ACTION_LOG,
                                ACTION_EXIT, DirectTransferPage.ACTION_PRINT_BARCODE, DirectTransferPage.ACTION_ITEMS_PRICING),
                        Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE, ACTION_CANCEL, ACTION_APPROVE,
                                ACTION_COPY, ACTION_MENU)),
                // QC 2026-12-06, IT2612T11-000035 (browser): read-only, no attachments, no journal entry.
                CANCELLED, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_PRINT, ACTION_RECORD_SEARCH, ACTION_LOG, ACTION_EXIT,
                                DirectTransferPage.ACTION_PRINT_BARCODE, DirectTransferPage.ACTION_ITEMS_PRICING),
                        Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE, ACTION_ATTACHMENTS, ACTION_APPROVE, ACTION_CANCEL,
                                ACTION_JOURNAL, ACTION_COPY, ACTION_MENU)));
    }

    // =====================================================================
    // Test data: an approved supply order (أمر توريد) the transfers take their stock from
    // =====================================================================

    /** Quantity received by the supply order: enough for every transfer of one run (2 each). */
    private static final String SUPPLY_QUANTITY = "100";
    private static final String SUPPLY_NOTE_PREFIX = "أمر توريد للتحويل المباشر آلي ";

    /** What the approved supply order put in stock. */
    /** Items received by the supply order (one line each, {@link #SUPPLY_QUANTITY} of each). */
    private static final int SUPPLY_ITEMS = 3;

    /** One supply line: item name, code, and its "تاريخ الانتهاء" (yyyy-MM-dd, "" when none). */
    private record SupplyItem(String name, String code, String expiry) {
    }

    /**
     * {@code item} / {@code itemCode} / {@code expiry}: the first supply line (used by every new transfer);
     * {@code items}: every supply line (used by the transfer of several items).
     */
    private record SupplyStock(String code, String branch, String warehouse, String item, String itemCode, String expiry,
                               List<SupplyItem> items) {
    }

    /** The supply order of this run; {@code null} when it could not be made (fallback: random stock). */
    private SupplyStock stock;
    private boolean supplyOrderTried;

    /** "الكمية المتوفرة" of the supply item on the last new transfer, before it was saved; null = other item. */
    private BigDecimal availableBefore;

    /**
     * Creates and approves the supply order the first time a test needs stock, then opens the
     * transfer list again. Called only by the tests that fill a new transfer (through
     * {@link #createDocumentOrSkip(Runnable)}, "إضافة" and this screen's own tests), so list,
     * search and navigation tests such as {@code menuLinkOpensList} create nothing. A failure is
     * logged, not thrown: the transfer then uses a random warehouse and an item with stock.
     */
    private void ensureSupplyStock() {
        if (stock != null || supplyOrderTried) {
            return;
        }
        supplyOrderTried = true;
        try {
            stock = createApprovedSupplyOrder();
            log.info("Transfers will use supply order {}: {} / {} → {} × {} each.", stock.code(), stock.branch(),
                    stock.warehouse(), stock.items(), SUPPLY_QUANTITY);
        } catch (RuntimeException | AssertionError failed) {
            log.warn("No supply order for the transfers ({}) → random warehouse and item with stock.",
                    failed.getMessage());
        } finally {
            try {
                openScreen(new InventoryPage(driver));
            } catch (RuntimeException menuFailed) {
                log.warn("Back to the transfer list from the menu failed ({}) → login again.", menuFailed.getMessage());
                loginAndOpenScreen();
            }
        }
    }

    /** Every new transfer of the shared tests: the supply order first (once), then the shared steps. */
    @Override
    protected String createDocumentOrSkip(Runnable beforeSave) {
        ensureSupplyStock();
        return super.createDocumentOrSkip(beforeSave);
    }

    /** أمر التوريد → جديد → required header + one item line → save → اعتماد; returns what is now in stock. */
    private SupplyStock createApprovedSupplyOrder() {
        new InventoryPage(driver).open(InventoryScreen.SUPPLY_ORDERS);
        SupplyOrderPage supply = new SupplyOrderPage(driver);
        DocumentForm supplyForm = new DocumentForm(driver, supply.prefix());
        supply.dismissInstallPrompt();
        supply.waitForListReady();
        supply.clickNew();
        supplyForm.waitForMode(DocumentForm.Mode.ADD);
        supply.waitForFormReady();

        // Required header only: no other currency or cost method, so the cost stays simple.
        supply.fillSelectsInOrder(supply.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        supply.confirmDialogIfShown(Duration.ofMillis(800));
        supply.fillRequiredEmptySelects(); // e.g. "الحساب التحليلي" after some accounts
        String note = SUPPLY_NOTE_PREFIX + LocalDateTime.now().format(STAMP);
        supply.setNote(note);

        // QC run 2026-12-06 11:57: an expiry date written for an item without expiry dates ("صنف غير
        // مرغوب 1", كيس) put its 100 out of reach of the transfer ("الكمية المتوفرة" 0, no dialog). So
        // only "تاريخ الإنتاج" and the line note are filled; "تاريخ الانتهاء" only when the save asks for it.
        List<String> names = new java.util.ArrayList<>();
        List<Integer> rows = new java.util.ArrayList<>();
        for (int n = 1; n <= SUPPLY_ITEMS; n++) {
            supply.deleteEmptyLines();
            int row = supply.addLine();
            String item = null;
            for (int attempt = 1; attempt <= MAX_ITEM_ATTEMPTS && item == null; attempt++) {
                String chosen = supply.selectRandomItem(row);
                if (supply.lineText(row, "code").isEmpty() || supply.lineText(row, "uomId").isEmpty()) {
                    supplyForm.closeEmptyItemSearchDialog();
                    log.warn("Supply order line {}: item {} did not load → another item ({}/{}).", n, chosen, attempt, MAX_ITEM_ATTEMPTS);
                    continue;
                }
                if (names.contains(chosen)) {
                    log.info("Supply order line {}: {} is already on the order → another item.", n, chosen);
                    continue;
                }
                item = chosen;
            }
            if (item == null) {
                assertTrue(n > 1, "Supply order: no item could be chosen after " + MAX_ITEM_ATTEMPTS + " attempts.");
                log.warn("Supply order: no other item for line {} → {} line(s) only.", n, n - 1);
                supply.stopCellEditing();
                supply.deleteEmptyLines();
                break;
            }
            names.add(item);
            rows.add(row);
            supply.setLineNumber(row, "quantity", SUPPLY_QUANTITY);
            try {
                supply.setLineNumber(row, supply.costColumn(), COST);
            } catch (RuntimeException locked) {
                log.info("Supply order: cost of line {} not editable ({}) → kept.", n, locked.getMessage());
            }
            try {
                supply.setLineDate(row, "productionDate", PRODUCTION_DATE);
            } catch (RuntimeException locked) {
                log.warn("Supply order: productionDate of line {} not set: {}", n, locked.getMessage());
            }
            try {
                supply.setLineText(row, "note", LINE_NOTE);
            } catch (RuntimeException locked) {
                log.warn("Supply order: note of line {} not set: {}", n, locked.getMessage());
            }
            supply.stopCellEditing();
        }
        supply.deleteEmptyLines();

        DocumentForm.Toast saved = saveSupplyOrder(supply, supplyForm);
        if (saved.isError()) {
            // The message does not say which line needs it: every line gets the date.
            log.warn("Supply order refused without an expiry date [{}] → \"تاريخ الانتهاء\" = {} on every line, saving again.",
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
            int row = rows.get(i);
            items.add(new SupplyItem(names.get(i), supply.lineText(row, "code"), supply.lineText(row, "expireDate").trim()));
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
        assertTrue(APPROVED.equals(waitUntilEquals(supply::statusLabel, APPROVED)),
                "Supply order " + code + " is [" + supply.statusLabel() + "] after approval.");
        SupplyItem first = items.get(0);
        return new SupplyStock(code, branch, warehouse, first.name(), first.code(), first.expiry(), List.copyOf(items));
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
     * "النوع", then "من فرع" / "من مخزن" = the supply order's branch and warehouse.
     *
     * @return false when there is no supply order or its branch / warehouse is not offered.
     */
    private boolean selectSupplySource() {
        if (stock == null) {
            return false;
        }
        try {
            page.fillSelectsInOrder(List.of("operationTypeCategoryId"), MAX_DEPENDENT_ATTEMPTS);
            page.selectOption("sourceBranchId", stock.branch());
            page.confirmDialogIfShown(Duration.ofMillis(800));
            page.selectOption("sourceId", stock.warehouse());
            page.confirmDialogIfShown(Duration.ofMillis(800));
            return true;
        } catch (RuntimeException notOffered) {
            log.warn("Source {} / {} of supply order {} not offered ({}) → random source.", stock.branch(),
                    stock.warehouse(), stock.code(), notOffered.getMessage());
            return false;
        }
    }

    /**
     * One line with the supply order's item × {@code QUANTITY}, remembering its "الكمية المتوفرة";
     * any other item with stock when it cannot be used.
     */
    private String addSupplyItemLine() {
        String code = addSupplyItemLine(firstSupplyItem());
        if (code == null) {
            page.stopCellEditing();
            page.deleteAllLines();
            return addItemLine();
        }
        return code;
    }

    private SupplyItem firstSupplyItem() {
        return new SupplyItem(stock.item(), stock.itemCode(), stock.expiry());
    }

    /**
     * One more line with supply item {@code item} × {@code QUANTITY} (its expiry date chosen when
     * asked), remembering its "الكمية المتوفرة" in {@link #availableBefore}. Returns the item code,
     * or null when the item cannot be used (not offered, or not enough stock): that line is removed
     * and the other lines are kept.
     */
    private String addSupplyItemLine(SupplyItem item) {
        page.deleteEmptyLines();
        int row = page.addLine();
        try {
            page.selectItem(row, longestWord(item.name()), item.name());
        } catch (RuntimeException notOffered) {
            log.warn("Supply item [{}] not offered ({}).", item.name(), notOffered.getMessage());
            page.stopCellEditing();
            page.deleteEmptyLines();
            return null;
        }
        BigDecimal available = availableAfterChoosingExpiry(row, item);
        String code = page.lineText(row, "code");
        if (code.isEmpty() || available.compareTo(new BigDecimal(QUANTITY)) < 0) {
            log.warn("Supply item [{}] has {} left in {} (line unit [{}], expiry [{}], supply expiry [{}]) → line removed.",
                    item.name(), available, stock.warehouse(), page.lineText(row, "uomId"),
                    page.lineText(row, "expireDate"), item.expiry());
            page.closeExpiryDialogIfShown();
            form.closeEmptyItemSearchDialog();
            page.stopCellEditing();
            if (!code.isEmpty()) {
                page.deleteLine(row);
            }
            page.deleteEmptyLines();
            return null;
        }
        page.waitForLineToSettle(row, Duration.ofSeconds(5)); // no item search left open before the quantity
        fillLine(row);
        page.stopCellEditing();
        availableBefore = available;
        log.info("Line {}: supply item {} ({}) × {}, {} available before.", row + 1, item.name(), code, QUANTITY, available);
        return code;
    }

    /**
     * Once the supply item is chosen on {@code row}: picks the supply order's expiry date in
     * "تواريخ انتهاء الصنف" when the item has expiry dates (QC run 2026-12-06 11:32: without it
     * "الكمية المتوفرة" stays 0), then waits (max 10 s) for "الكمية المتوفرة" to reach the quantity.
     *
     * @return "الكمية المتوفرة" of the line.
     */
    private BigDecimal availableAfterChoosingExpiry(int row, SupplyItem item) {
        page.chooseExpiryDateIfShown(item.expiry(), Duration.ofSeconds(3));
        BigDecimal needed = new BigDecimal(QUANTITY);
        becomesTrue(Duration.ofSeconds(10), () -> page.lineNumber(row, "availableQty").compareTo(needed) >= 0);
        return page.lineNumber(row, "availableQty");
    }

    /**
     * A new line ("جديد" / "إضافة", QC request 2026-12-06): "الكمية"، "تاريخ الإنتاج" and the line's "البيان".
     * "التكلفة" is never filled or changed (not editable; the system gives it). "تاريخ الانتهاء" ({@code expireDate}) and "فترة الصلاحية"
     * ({@code period}) are left empty on purpose. Columns checked in QC 2026-12-06: code, itemId,
     * itemSupplierCode, uomId, displayPackingUnit, availableQty, quantity, costPrice, total,
     * productionDate, expireDate, period, note. For an item with expiry dates the system fills
     * "تاريخ الانتهاء" itself from the date chosen in "تواريخ انتهاء الصنف" (the supply order's).
     */
    @Override
    protected void fillLine(int row) {
        page.typeLineNumber(row, page.quantityColumn(), QUANTITY);
        // "التكلفة" is not touched: it is not editable here, the system gives it (QC 2026-12-06).
        try {
            page.setLineDate(row, "productionDate", PRODUCTION_DATE);
        } catch (RuntimeException locked) {
            log.warn("Line {} productionDate not set: {}", row + 1, locked.getMessage());
        }
        try {
            page.setLineText(row, "note", LINE_NOTE);
        } catch (RuntimeException locked) {
            log.warn("Line {} note not set: {}", row + 1, locked.getMessage());
        }
        page.stopCellEditing();
        assertEquals(page.lineText(row, "quantity").replaceAll("[^0-9.]", "").replaceAll("\\.0+$", ""), QUANTITY,
                "\"الكمية\" of line " + (row + 1) + ".");
        // Not typed by the test; the system may still fill them from the item's settings: logged only.
        log.info("Line {} left by the test: تاريخ الانتهاء [{}], فترة الصلاحية [{}].", row + 1,
                page.lineText(row, "expireDate"), page.lineText(row, "period"));
    }

    /** The item search drops spaces: the longest word of a name finds it. */
    private static String longestWord(String name) {
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .max(java.util.Comparator.comparingInt(String::length)).orElse(name);
    }

    /**
     * من فرع / من مخزن = the supply order's (else random) → إلى فرع → إلى مخزن (another warehouse
     * than the source) → optional header → البيان → one line of the supply order's item.
     */
    @Override
    protected void fillNewDocument() {
        availableBefore = null;
        boolean fromSupply = selectSupplySource();
        if (!fromSupply) {
            page.fillSelectsInOrder(List.of("operationTypeCategoryId", "sourceBranchId", "sourceId"), MAX_DEPENDENT_ATTEMPTS);
        }
        String source = page.selectedText("sourceId");
        selectDestination(source);
        page.fillOptionalHeader();
        fillCostCenterIfEditable();
        page.setNote(uniqueNote());
        if (fromSupply) {
            addSupplyItemLine();
        } else {
            addItemLine();
        }
    }

    /**
     * "إلى فرع" then "إلى مخزن" (a warehouse other than {@code source}). Some branches have no
     * warehouse (QC run 2026-12-06 13:00: "فرع تقارير موردين" → "إلى مخزن" empty, so "اضافة سطر"
     * never appeared): another branch is tried, up to {@code MAX_DEPENDENT_ATTEMPTS} times.
     */
    private void selectDestination(String source) {
        selectDestination(source, Set.of());
    }

    /** Like {@link #selectDestination(String)}, never choosing a branch of {@code excluded}. */
    private void selectDestination(String source, Set<String> excluded) {
        // fillSelectsInOrder keeps a field that already has a value (QC run 2026-12-06 13:05: the same
        // branch 5 times), so each attempt picks a branch not tried yet.
        Set<String> tried = new java.util.HashSet<>(excluded);
        for (int attempt = 1; attempt <= MAX_DEPENDENT_ATTEMPTS; attempt++) {
            try {
                page.selectRandomOption("destinationBranchId", o -> !o.isBlank() && !tried.contains(o));
            } catch (RuntimeException noBranchLeft) {
                log.warn("No other \"إلى فرع\" to try ({}).", noBranchLeft.getMessage());
                break;
            }
            page.confirmDialogIfShown(Duration.ofMillis(800));
            String branch = page.selectedText("destinationBranchId");
            tried.add(branch);
            try {
                page.selectRandomOption("distentionId", o -> !o.isBlank() && !o.equals(source));
            } catch (RuntimeException noWarehouse) {
                log.warn("إلى مخزن not chosen for {}: {}", branch, noWarehouse.getMessage());
            }
            page.confirmDialogIfShown(Duration.ofMillis(800));
            String warehouse = page.selectedText("distentionId");
            if (!warehouse.isBlank() && !warehouse.equals(source)) {
                return;
            }
            log.warn("إلى فرع [{}] offers no warehouse other than [{}] → another branch ({}/{}).", branch, source,
                    attempt, MAX_DEPENDENT_ATTEMPTS);
        }
        fail("No \"إلى فرع\" with a warehouse other than [" + source + "]; tried " + tried + ".");
    }

    // =====================================================================
    // A clear reason in the report when a save fails (QC request 2026-12-06)
    // =====================================================================

    /** Server codes seen in QC, in words for the report. */
    private static final Map<String, String> KNOWN_SAVE_ERRORS = Map.of(
            "Shipment.Validation.CurrencyRequired",
            "السيرفر طلب العملة، وشاشة التحويل المخزني المباشر ليس فيها حقل عملة: خطأ في النظام عند الحفظ،"
                    + " وليس في بيانات الاختبار (الإنشاء بنفس البيانات حُفظ).");

    /**
     * The shared save and its checks; when they fail, the report shows WHY in one message: what the
     * server answered to the save (status, code, message), the toast, the required fields marked,
     * a dialog left open, and the mode / URL of the form.
     */
    @Override
    protected String saveAndVerify(String expectedStatus) {
        ApiRecorder recorder = new ApiRecorder(driver);
        recorder.startRecordingApiCalls();
        try {
            return super.saveAndVerify(expectedStatus);
        } catch (AssertionError | RuntimeException failed) {
            String reason = explainSaveFailure(recorder.getRecordedApiCalls(), failed);
            log.error(reason);
            throw new AssertionError(reason, failed);
        }
    }

    private String explainSaveFailure(List<String> calls, Throwable failed) {
        List<String> saves = calls.stream()
                .filter(c -> c.contains("ShipmentV") && (c.startsWith("POST") || c.startsWith("PUT"))
                        && !c.toLowerCase().contains("filter"))
                .toList();
        StringBuilder why = new StringBuilder("سبب فشل الحفظ: ");
        if (saves.isEmpty()) {
            why.append("لم يُرسَل أي طلب حفظ للسيرفر بعد الضغط على \"حفظ\" (الزر لم يستجب أو منعته الشاشة).");
        } else {
            String last = saves.get(saves.size() - 1);
            String known = KNOWN_SAVE_ERRORS.entrySet().stream().filter(e -> last.contains(e.getKey()))
                    .map(e -> e.getValue() + " [" + e.getKey() + "]").findFirst().orElse(null);
            java.util.regex.Matcher status = java.util.regex.Pattern.compile("-> (\\d{3})").matcher(last);
            String code = status.find() ? status.group(1) : "?";
            if (known != null) {
                why.append(known);
            } else if (code.startsWith("2") && !last.contains("\"status\":\"0\"")) {
                why.append("السيرفر قبل الحفظ (").append(code).append(") لكن الشاشة لم تنتقل لوضع العرض.");
            } else {
                why.append("السيرفر رفض الحفظ (").append(code).append(").");
            }
            why.append("\nرد السيرفر: ").append(last.length() > 600 ? last.substring(0, 600) + " …" : last);
        }
        why.append("\nالرسالة الظاهرة: ").append(visibleToastText());
        try {
            String required = String.valueOf(form.fieldsWithRequiredError());
            if (!required.isBlank() && !"[]".equals(required) && !"{}".equals(required)) {
                why.append("\nحقول عليها \"مطلوب\": ").append(required);
            }
        } catch (RuntimeException ignored) {
            // the form may be gone
        }
        if (page.isDialogOpen()) {
            why.append("\nنافذة مفتوحة: ").append(page.openDialogTitle());
        }
        why.append("\nالشاشة: ").append(driver.getCurrentUrl())
                .append("\nالخطوة التي فشلت: ").append(failed.getMessage());
        return why.toString();
    }

    /** Text of the toasts on the page now ("" when none). */
    private String visibleToastText() {
        Object text = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('[role=alert],[role=status],.Toastify__toast,[data-sonner-toast]')]"
                        + ".filter(e => e.offsetParent).map(e => e.innerText.trim()).filter(Boolean).join(' | ');");
        return text == null || text.toString().isBlank() ? "لا توجد" : text.toString().replace('\n', ' ');
    }

    // =====================================================================
    // Edit tests (QC request 2026-12-06): every header field and line cell changes, except
    // "من فرع", "من مخزن" (they hold the supply order's stock), "اسم الصنف", "الوحدة", "تاريخ الانتهاء",
    // "فترة الصلاحية" and "التكلفة" (not editable). Used by userCanEditEveryFieldOfDraft and
    // undoRestoresEveryField; userCanEditDraftDescription / undoRestoresSavedValues change "البيان" only.
    // =====================================================================

    /** Header selects the edit tests change and then check, in form order. */
    @Override
    protected List<String> editableHeaderSelects() {
        List<String> fields = new java.util.ArrayList<>(List.of("operationTypeCategoryId", "destinationBranchId",
                "distentionId", "responsibleId"));
        if (!page.isSelectReadOnly(DirectTransferPage.COST_CENTER)) {
            fields.add(DirectTransferPage.COST_CENTER);
        }
        return fields;
    }

    /** Line cells the edit tests change and then check. */
    @Override
    protected List<String> lineCellsToEdit() {
        return List.of(page.quantityColumn(), "productionDate", "note");
    }

    /**
     * التاريخ، النوع، إلى فرع / إلى مخزن (another branch with a warehouse other than the source)،
     * امين المخزن، مركز التكلفة (when editable)، الرقم المرجعي، البيان. "من فرع" / "من مخزن" kept.
     */
    @Override
    protected void editEveryHeaderField() {
        String dateField = page.dateField();
        try {
            if (page.isInputEditable(dateField)) {
                java.time.LocalDate value = editedHeaderDate(dateField, java.time.LocalDate.now());
                page.setDate(dateField, value);
                log.info("{} → {}", dateField, value);
            }
        } catch (RuntimeException locked) {
            log.warn("Header date {} not changed: {}", dateField, locked.getMessage());
        }
        changeSelect("operationTypeCategoryId");
        String source = page.selectedText("sourceId");
        String branchBefore = page.selectedText("destinationBranchId");
        String warehouseBefore = page.selectedText("distentionId");
        selectDestination(source, Set.of(branchBefore));
        log.info("إلى فرع / إلى مخزن: [{} / {}] → [{} / {}]", branchBefore, warehouseBefore,
                page.selectedText("destinationBranchId"), page.selectedText("distentionId"));
        changeSelect("responsibleId");
        if (!page.isSelectReadOnly(DirectTransferPage.COST_CENTER)) {
            changeSelect(DirectTransferPage.COST_CENTER);
        } else {
            log.info("مركز التكلفة is read-only → kept [{}].", page.selectedText(DirectTransferPage.COST_CENTER));
        }
        try {
            String before = page.textValue("referenceDocument");
            String base = before == null || before.isBlank() ? "REF-AUTO" : before.trim();
            page.typeTextInput("referenceDocument", base.endsWith(EDITED_SUFFIX.trim()) ? base + " 2" : base + EDITED_SUFFIX);
        } catch (RuntimeException locked) {
            log.warn("referenceDocument not changed: {}", locked.getMessage());
        }
        page.typeNote(uniqueNote()); // typed: a value set from script does not enable "تراجع"
    }

    /** Another option of select {@code field} (any option when it is empty); logged, kept when locked. */
    private void changeSelect(String field) {
        try {
            if (!page.waitForSelectEnabled(field, Duration.ofSeconds(1))) {
                log.info("{} is locked in edit mode → kept [{}].", field, page.selectedText(field));
                return;
            }
            String before = page.selectedText(field);
            if (before.isBlank() || "اختر".equals(before)) {
                page.selectRandomOption(field, o -> !o.isBlank() && !"اختر".equals(o));
            } else {
                page.selectRandomOtherOption(field);
            }
            page.confirmDialogIfShown(Duration.ofMillis(800));
            log.info("{}: [{}] → [{}]", field, before, page.selectedText(field));
        } catch (RuntimeException locked) {
            log.warn("Header field {} not changed: {}", field, locked.getMessage());
        }
    }

    /** الكمية، تاريخ الإنتاج، البيان of line {@code row}; "اسم الصنف"، "الوحدة"، "تاريخ الانتهاء"، "فترة الصلاحية"، "التكلفة" kept. */
    @Override
    protected void editLineCells(int row) {
        // "الوحدة" is kept: the supply order's stock is in one unit only, another unit may lack stock.
        page.typeLineNumber(row, page.quantityColumn(), editedQuantity());
        try {
            page.setLineDate(row, "productionDate", editedLineDate(PRODUCTION_DATE));
        } catch (RuntimeException locked) {
            log.warn("Line {} productionDate not changed: {}", row + 1, locked.getMessage());
        }
        try {
            page.setLineText(row, "note", LINE_NOTE + EDITED_SUFFIX);
        } catch (RuntimeException locked) {
            log.warn("Line {} note not changed: {}", row + 1, locked.getMessage());
        }
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
    }

    /**
     * "مركز التكلفة": a random option when the form lets it change and it is still empty; otherwise
     * kept as the system filled it from "من مخزن" (read-only in QC 2026-12-06).
     */
    private void fillCostCenterIfEditable() {
        String id = DirectTransferPage.COST_CENTER;
        if (page.isSelectReadOnly(id)) {
            log.info("مركز التكلفة is read-only → kept [{}].", page.selectedText(id));
            return;
        }
        if (!page.selectedText(id).isBlank()) {
            log.info("مركز التكلفة already [{}] → kept.", page.selectedText(id));
            return;
        }
        try {
            page.selectRandomOption(id, o -> !o.isBlank());
            page.confirmDialogIfShown(Duration.ofMillis(800));
            log.info("مركز التكلفة = {}", page.selectedText(id));
        } catch (RuntimeException noOption) {
            log.warn("مركز التكلفة not filled: {}", noOption.getMessage());
        }
    }

    @Test(priority = 31, groups = {"inventory", SCREEN},
            description = "Every saved direct transfer moves stock between two different warehouses")
    public void savedTransfersUseDifferentWarehouses() {
        List<Map<String, Object>> records = page.api().findAll();
        if (records.isEmpty()) {
            throw new SkipException("QC has no direct transfer.");
        }
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> r : records) {
            softly.assertNotEquals(String.valueOf(r.get("sourceName")).trim(), String.valueOf(r.get("distinationName")).trim(),
                    "Transfer " + r.get("code") + " has the same source and destination warehouse.");
        }
        softly.assertAll();
    }

    @Test(priority = 32, groups = {"inventory", SCREEN, "validation"},
            description = "A transfer to the same warehouse is refused (rule to confirm)")
    public void cannotTransferToSameWarehouse() {
        ensureSupplyStock();
        openNewOrSkip();
        availableBefore = null;
        boolean fromSupply = selectSupplySource();
        if (!fromSupply) {
            page.fillSelectsInOrder(List.of("operationTypeCategoryId", "sourceBranchId", "sourceId"), MAX_DEPENDENT_ATTEMPTS);
        }
        String branch = page.selectedText("sourceBranchId");
        String warehouse = page.selectedText("sourceId");
        page.selectOption("destinationBranchId", branch);
        page.confirmDialogIfShown(Duration.ofMillis(800));
        boolean offered;
        try {
            page.selectOption("distentionId", warehouse);
            offered = true;
        } catch (RuntimeException notOffered) {
            offered = false;
        }
        if (!offered) {
            return; // the source warehouse is not offered as destination: refused up front
        }
        page.setNote(uniqueNote());
        if (fromSupply) {
            addSupplyItemLine();
        } else {
            addItemLine();
        }
        ActionOutcome outcome = performAndRecord(form, "Shipment", () -> {
            page.clickSave();
            page.confirmDialogIfShown(Duration.ofSeconds(3));
        });
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(outcome.toast() == null || !outcome.toast().isSuccess(),
                "A transfer from " + warehouse + " to the same warehouse was saved: " + outcome);
        // No toast at all must not hide a save: the form must still be a new, unsaved document.
        softly.assertFalse(form.isInMode(DocumentForm.Mode.VIEW),
                "The form went to view mode (saved) for a transfer from " + warehouse + " to itself: " + outcome);
        softly.assertAll();
    }

    @Test(priority = 34, groups = {"inventory", SCREEN, "approve", "stock"},
            description = "Approving a transfer of the supply order's item lowers \"الكمية المتوفرة\" of the source warehouse by the quantity transferred")
    public void approvedTransferLowersSourceStock() {
        ensureSupplyStock();
        if (stock == null) {
            throw new SkipException("No approved supply order to transfer from (see the log of ensureSupplyStock).");
        }
        String code = createDocumentOrSkip();
        if (availableBefore == null) {
            throw new SkipException("Transfer " + code + " does not use the supply order's item (see the log).");
        }
        BigDecimal before = availableBefore;
        BigDecimal expected = before.subtract(new BigDecimal(QUANTITY));
        requireEnabled(ACTION_APPROVE, code);
        ActionOutcome outcome = performAndRecord(form, "approv", () -> {
            page.clickApproveOrDisapprove();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("approv"), "Approving " + code + " was refused: " + outcome);

        // A new transfer from the same warehouse shows the stock left.
        openScreen(new InventoryPage(driver));
        openNewOrSkip();
        assertTrue(selectSupplySource(), "Source " + stock.warehouse() + " is not offered any more.");
        // "اضافة سطر" shows only once "إلى مخزن" is chosen (QC run 2026-12-06 15:32).
        selectDestination(page.selectedText("sourceId"));
        page.deleteEmptyLines();
        int row = page.addLine();
        page.selectItem(row, longestWord(stock.item()), stock.item());
        page.chooseExpiryDateIfShown(stock.expiry(), Duration.ofSeconds(3));
        boolean lowered = becomesTrue(Duration.ofSeconds(10),
                () -> page.lineNumber(row, "availableQty").compareTo(expected) == 0);
        assertTrue(lowered, "\"الكمية المتوفرة\" of " + stock.item() + " in " + stock.warehouse() + ": " + before
                + " before " + code + " (" + QUANTITY + " transferred), now " + page.lineNumber(row, "availableQty")
                + ", expected " + expected + ".");
    }

    @Test(priority = 33, groups = {"inventory", SCREEN},
            description = "\"إلى مخزن\" offers warehouses once \"إلى فرع\" is chosen")
    public void destinationWarehouseFollowsDestinationBranch() {
        openNewOrSkip();
        Map<String, String> chosen = page.fillSelectsInOrder(List.of("destinationBranchId", "distentionId"), MAX_DEPENDENT_ATTEMPTS);
        assertTrue(!chosen.getOrDefault("distentionId", "").isBlank(), "No destination warehouse offered: " + chosen);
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

    /** Closes the attachments window; Escape when its close button cannot be clicked (empty list). */
    private void closeAttachments() {
        try {
            page.closeAttachments();
        } catch (RuntimeException notClosed) {
            log.warn("Attachments window not closed by its button ({}) → Escape.", notClosed.getMessage());
            new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
        }
    }

    // Attachments (QC 2026-12-06), added to a NEW transfer before its one save:
    // - through "تعديل" the save is refused by the server (Shipment.Validation.CurrencyRequired, 16:07);
    // - in view mode the files upload ("تمت إضافة الملفات") but "حفظ" stays disabled and they are gone
    //   after reopening (16:14, 16:56);
    // - on a new transfer "المرفقات" is enabled (browser check), so: fill → attachments → save.

    /** Number of attachments listed when the new transfer was saved. */
    private int attachmentsAtSave;

    @Override
    @Test(priority = 74, groups = {"inventory", SCREEN, "attachments"},
            description = "New transfer: filled, attachments added, then saved; the attachments are kept after reopening")
    public void userCanAddAttachments() {
        String code = createDocumentOrSkip(() -> {
            if (!page.hasAction(ACTION_ATTACHMENTS) || !page.isActionEnabled(ACTION_ATTACHMENTS)) {
                fail("\"المرفقات\" is not enabled on a new direct transfer.");
            }
            page.openAttachments();
            int before = page.attachmentCount();
            int files = page.countAttachmentFiles();
            page.addAttachmentFiles(ATTACHMENT_TITLE, ATTACHMENT_DESCRIPTION);
            assertEquals(page.waitForAttachmentCount(before + files), before + files, "The added files are not listed on the new transfer.");
            attachmentsAtSave = before + files;
            closeAttachments();
        });
        page.reopenFromList();
        page.openAttachments();
        List<String> rows = page.attachmentRowsWhenLoaded();
        closeAttachments();
        log.info("Attachments of {} after save and reopening: {}", code, rows);
        assertEquals(rows.size(), attachmentsAtSave, "Attachments of " + code + " were not kept after save: " + rows);
    }

    @Override
    @Test(priority = 75, groups = {"inventory", SCREEN, "attachments"},
            description = "New transfer: attachments added, one deleted, then saved; after reopening the deleted one is not listed")
    public void userCanDeleteAttachment() {
        String[] deleted = new String[1];
        String code = createDocumentOrSkip(() -> {
            if (!page.hasAction(ACTION_ATTACHMENTS) || !page.isActionEnabled(ACTION_ATTACHMENTS)) {
                fail("\"المرفقات\" is not enabled on a new direct transfer.");
            }
            page.openAttachments();
            int files = page.countAttachmentFiles();
            page.addAttachmentFiles(ATTACHMENT_TITLE, ATTACHMENT_DESCRIPTION);
            int added = page.waitForAttachmentCount(files);
            deleted[0] = page.deleteLastAttachment();
            assertEquals(page.waitForAttachmentCount(added - 1), added - 1, "The deleted attachment is still listed on the new transfer.");
            attachmentsAtSave = added - 1;
            closeAttachments();
            page.waitForToastToAppearAndClear();
        });
        page.reopenFromList();
        page.openAttachments();
        List<String> after = page.attachmentRowsWhenLoaded();
        closeAttachments();
        log.info("Attachments of {} after save and reopening: {} (deleted [{}])", code, after, deleted[0]);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(after.size(), attachmentsAtSave, "Attachments of " + code + " after save: " + after);
        softly.assertFalse(com.erp.automation.pages.purchasing.PurchasingDocumentPage.isAttachmentListed(after, deleted[0]),
                "Attachment [" + deleted[0] + "] deleted before saving " + code + " is listed after save.");
        softly.assertAll();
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

    // ----- this screen's own cases, checked in QC 2026-12-06 -----

    @Test(priority = 36, groups = {"inventory", SCREEN, "create", "lines"},
            description = "Transfer of several items: one line per supply order item; saved with every line, item, quantity and line total, and the list total is their sum")
    public void userCanTransferSeveralItems() {
        ensureSupplyStock();
        if (stock == null || stock.items().size() < 2) {
            throw new SkipException("The supply order of this run has fewer than 2 items (see the log of ensureSupplyStock).");
        }
        List<String> codes = new java.util.ArrayList<>();
        String transfer = createDocumentOrSkip(() -> {
            // fillNewDocument() put the first item on line 1; the others follow, one line each.
            for (int i = 0; i < page.lineCount(); i++) {
                String code = page.lineText(i, "code");
                if (!code.isEmpty()) {
                    codes.add(code);
                }
            }
            for (SupplyItem item : stock.items().subList(1, stock.items().size())) {
                String code = addSupplyItemLine(item);
                if (code != null) {
                    codes.add(code);
                }
            }
            if (codes.size() < 2) {
                throw new SkipException("Only " + codes.size() + " supply item could be put on the transfer (see the log).");
            }
            page.stopCellEditing();
            page.deleteEmptyLines();
        });
        log.info("{} saved with items {}.", transfer, codes);

        page.reopenFromList();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        List<String> shown = new java.util.ArrayList<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (int row = 0; row < page.lineCount(); row++) {
            String code = page.lineText(row, "code");
            if (code.isEmpty()) {
                continue;
            }
            shown.add(code);
            BigDecimal quantity = page.lineNumber(row, page.quantityColumn());
            BigDecimal total = page.lineNumber(row, page.totalColumn());
            sum = sum.add(total);
            softly.assertEquals(quantity.compareTo(new BigDecimal(QUANTITY)), 0,
                    "\"الكمية\" of item " + code + " on " + transfer + " is " + quantity + ", expected " + QUANTITY + ".");
            softly.assertEquals(total.setScale(2, java.math.RoundingMode.HALF_UP),
                    page.expectedLineTotal(row).setScale(2, java.math.RoundingMode.HALF_UP),
                    "\"الإجمالي\" of item " + code + " on " + transfer + " is not الكمية × التكلفة.");
        }
        softly.assertEquals(new java.util.HashSet<>(shown), new java.util.HashSet<>(codes),
                "Items of " + transfer + " after save: " + shown + ", expected " + codes + ".");
        softly.assertEquals(shown.size(), codes.size(), "Lines of " + transfer + " after save: " + shown + ".");
        Object balance = page.recordWithCode(transfer).get(balanceField());
        if (balance instanceof Number number) {
            softly.assertEquals(new BigDecimal(String.valueOf(number)).setScale(2, java.math.RoundingMode.HALF_UP),
                    sum.setScale(2, java.math.RoundingMode.HALF_UP),
                    "Total of " + transfer + " in the list differs from the sum of its " + shown.size() + " line totals.");
        }
        softly.assertAll();
    }

    @Test(priority = 35, groups = {"inventory", SCREEN, "new"},
            description = "\"مركز التكلفة\" after \"من مخزن\": filled and locked when the warehouse has one, otherwise empty and editable")
    public void costCenterFollowsSourceWarehouse() {
        // QC 2026-12-06: "مخزن الرياض" fills it (مركز تكلفة الدمام) and locks it; "مخزن 1 تقرير أعمار
        // الذمم" and "مخزن اختبار الدمام" leave it empty and editable. Either state is right; a filled
        // but editable field, or an empty but locked one, is not.
        ensureSupplyStock();
        openNewOrSkip();
        if (!selectSupplySource()) {
            page.fillSelectsInOrder(List.of("operationTypeCategoryId", "sourceBranchId", "sourceId"), MAX_DEPENDENT_ATTEMPTS);
        }
        String warehouse = page.selectedText("sourceId");
        String id = DirectTransferPage.COST_CENTER;
        becomesTrue(Duration.ofSeconds(3), () -> !page.selectedText(id).isBlank()); // filled after a moment, if at all
        String costCenter = page.selectedText(id).trim();
        boolean filled = !costCenter.isEmpty() && !"اختر".equals(costCenter);
        boolean locked = page.isSelectReadOnly(id);
        log.info("من مخزن [{}] → مركز التكلفة [{}], {}.", warehouse, costCenter, locked ? "locked" : "editable");
        SoftAssert softly = new SoftAssert();
        if (filled) {
            softly.assertTrue(locked, "\"مركز التكلفة\" [" + costCenter + "] was filled from " + warehouse
                    + " but can still be changed by hand.");
        } else {
            softly.assertFalse(locked, "\"مركز التكلفة\" is empty after " + warehouse + " and cannot be chosen (locked).");
            try {
                page.selectRandomOption(id, o -> !o.isBlank() && !"اختر".equals(o));
                softly.assertFalse(page.selectedText(id).isBlank(), "\"مركز التكلفة\" could not be chosen for " + warehouse + ".");
            } catch (RuntimeException noOption) {
                softly.fail("\"مركز التكلفة\" offers no option for " + warehouse + ": " + noOption.getMessage());
            }
        }
        softly.assertAll();
    }

    @Test(priority = 79, groups = {"inventory", SCREEN, "list", "excel"},
            description = "List \"⋮\" offers exactly \"التصدير الى Excel\" and \"طباعة\" (no import); the export is an .xlsx with the listed documents")
    public void userCanExportListToExcel() {
        requireRows();
        page.waitForListReady();
        List<String> codes = page.visibleListCodes();
        List<String> items = page.openListMenu();
        assertEquals(items, DirectTransferPage.LIST_MENU_ITEMS, "Items of the list \"⋮\".");
        java.nio.file.Path dir = page.prepareDownloadFolder("excel");
        page.clickListMenuItem(MENU_EXPORT_EXCEL);
        java.nio.file.Path xlsx = page.waitForDownloadedFile(dir, ".xlsx", Duration.ofSeconds(60));
        assertTrue(com.erp.automation.ui.Downloads.fileStartsWith(xlsx, "PK"), xlsx.getFileName() + " is not an .xlsx (zip) file.");
        String content = com.erp.automation.ui.Downloads.xlsxText(xlsx);
        SoftAssert softly = new SoftAssert();
        for (String code : codes) {
            softly.assertTrue(content.contains(code), "Transfer " + code + " of the list is missing in " + xlsx.getFileName() + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 80, groups = {"inventory", SCREEN, "list", "print"},
            description = "List \"⋮\" → \"طباعة\" asks the browser to print the list (Chrome's dialog is not opened)")
    public void userCanPrintList() {
        requireRows();
        page.waitForListReady();
        List<String> codes = page.visibleListCodes();
        String listWindow = driver.getWindowHandle();
        Set<String> before = driver.getWindowHandles();
        page.interceptListPrint(); // same method as the document print: print() recorded, no dialog
        page.clickListMenuItem(DirectTransferPage.LIST_MENU_PRINT);
        try {
            List<Map<String, Object>> requests =
                    com.erp.automation.ui.BrowserPrint.waitForPrintRequest(driver, Duration.ofSeconds(20));
            log.info("List print requested (Chrome's dialog not opened): {}", requests);
            Map<String, Object> last = requests.get(requests.size() - 1);
            String text = String.valueOf(last.getOrDefault("text", ""));
            assertTrue(((Number) last.getOrDefault("length", 0)).intValue() > 0,
                    "The list printout is empty: " + requests);
            if (!text.isBlank() && !codes.isEmpty()) {
                log.info("Start of the list printout: {}", text);
            }
        } finally {
            // A new window opened by "طباعة" is closed; the list window is used again.
            for (String handle : driver.getWindowHandles()) {
                if (!before.contains(handle)) {
                    driver.switchTo().window(handle);
                    driver.close();
                }
            }
            driver.switchTo().window(listWindow);
        }
    }
}
