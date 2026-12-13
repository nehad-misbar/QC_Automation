package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.ExchangeOrderPage;
import com.erp.automation.pages.inventory.InventoryPage;
import com.erp.automation.pages.inventory.InventoryScreen;
import com.erp.automation.pages.inventory.SupplyOrderPage;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * أمر الصرف (المخزون → العمليات → أمر الصرف).
 *
 * <p>Shared tests: {@link InventoryDocumentBaseTest}. Screen facts: {@link ExchangeOrderPage}.</p>
 *
 * <p>Coverage review 2026-11-30 against "أمر التوريد" ({@link SupplyOrderTest}): every shared test
 * is declared; added the screen tests the supply order has and this screen lacked ("تكاليف الأصناف",
 * "نسخ", approval date), complete Drafts only for the edit tests, a real check of "الرقم" beside
 * "انزال من", and the business rule of the screen: approving lowers the available quantity.</p>
 */
public class ExchangeOrderTest extends InventoryDocumentBaseTest<ExchangeOrderPage> {

    @Override
    protected ExchangeOrderPage createPage() {
        return new ExchangeOrderPage(driver);
    }

    private static final String SCREEN = "exchange-orders";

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
    @Test(priority = 19, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: every header field and every line cell change except \"اسم الصنف\"; all is kept after save and reopening")
    public void userCanEditEveryFieldOfDraft() {
        super.userCanEditEveryFieldOfDraft();
    }

    @Override
    @Test(priority = 19, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: change every header field and line cell, then Undo: every saved value is back")
    public void undoRestoresEveryField() {
        super.undoRestoresEveryField();
    }

    @Override
    @Test(priority = 20, groups = {"inventory", SCREEN, "delete"},
            description = "Delete a Draft: success, not in the API any more, and the list searched by its number does not show it")
    public void userCanDeleteDraft() {
        super.userCanDeleteDraft();
    }

    @Override
    @Test(priority = 21, groups = {"inventory", SCREEN, "approve"},
            description = "Approve a Draft: status changes, approval date is today, edit/delete follow the approved rule")
    public void userCanApproveDraft() {
        super.userCanApproveDraft();
    }

    @Override
    @Test(priority = 22, groups = {"inventory", SCREEN, "approve"},
            description = "Disapprove an Approved document: back to Draft")
    public void userCanDisapproveApproved() {
        super.userCanDisapproveApproved();
    }

    @Override
    @Test(priority = 23, groups = {"inventory", SCREEN, "cancel"},
            description = "Cancel a Draft: Cancelled after reload, and the document is read-only")
    public void userCanCancelDraft() {
        super.userCanCancelDraft();
    }

    @Override
    @Test(priority = 24, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "statusesWithRule",
            description = "Toolbar of a document matches its status (enabled / disabled actions observed in QC)")
    public void toolbarMatchesStatus(String label) {
        super.toolbarMatchesStatus(label);
    }

    @Override
    @Test(priority = 25, groups = {"inventory", SCREEN, "menu"},
            description = "\"⋮\" of a saved document offers the expected items")
    public void formMenuOffersExpectedItems() {
        super.formMenuOffersExpectedItems();
    }

    @Override
    @Test(priority = 26, groups = {"inventory", SCREEN, "excel"},
            description = "⋮ → التصدير الى Excel: an .xlsx with the document's items is downloaded")
    public void userCanExportDocumentToExcel() {
        super.userCanExportDocumentToExcel();
    }

    @Override
    @Test(priority = 27, enabled = false, groups = {"inventory", SCREEN, "print"},
            description = "Print preview of a random document shows its number; save as PDF downloads a PDF")
    public void userCanPrintDocumentAsPdf() {
        super.userCanPrintDocumentAsPdf();
    }

    @Override
    @Test(priority = 28, groups = {"inventory", SCREEN, "log"},
            description = "Transaction log: the first entry is the creation")
    public void userCanViewTransactionLog() {
        super.userCanViewTransactionLog();
    }

    @Override
    @Test(priority = 29, groups = {"inventory", SCREEN, "exit"},
            description = "Close a viewed document, a Draft (view and edit mode) and a new one: each returns to the list")
    public void userCanExitDocument() {
        super.userCanExitDocument();
    }

    @Override
    @Test(priority = 30, groups = {"inventory", SCREEN, "journal"},
            description = "Journal entry of an approved document is balanced: total debit = total credit > 0")
    public void journalEntryOfApprovedDocumentIsBalanced() {
        super.journalEntryOfApprovedDocumentIsBalanced();
    }

    @Override
    @Test(priority = 31, groups = {"inventory", SCREEN, "calculation"},
            description = "The document total in the list (API) equals the sum of its line totals")
    public void documentTotalEqualsSumOfLines() {
        super.documentTotalEqualsSumOfLines();
    }

    @Override
    protected String notePrefix() {
        return "أمر صرف آلي ";
    }

    @Override
    protected boolean linesNeedStock() {
        return true;
    }

    /**
     * Stocked items per "branch / warehouse", read once per run ({@link ExchangeOrderPage#findStock}),
     * each used in turn. Static: TestNG keeps one instance per class, but the run may make several.
     */
    private static final Map<String, java.util.Deque<String>> STOCKED_ITEMS = new java.util.concurrent.ConcurrentHashMap<>();

    private static String locationKey(String branch, String warehouse) {
        return branch.trim() + " / " + warehouse.trim();
    }

    // =====================================================================
    // Stock for the exchange orders (QC request 2026-11-30: pass on every run)
    // =====================================================================

    /**
     * Branch / warehouse every exchange order of this class issues from. QC 2026-11-30: stock is
     * scarce (3 of 389 items in "مخزن1-مص"), so a random warehouse often had nothing to issue.
     */
    static final String STOCK_BRANCH = "فرع1-مص";
    static final String STOCK_WAREHOUSE = "مخزن1-مص";
    /** How many items are kept in stock there (the copy test needs an item not on the order). */
    static final int STOCK_ITEMS = 3;
    /** An item is used while it has at least this quantity; below, a new item is put in stock... */
    static final double STOCK_KEEP = 50;
    /** ...by an approved "أمر التوريد" of this quantity. */
    static final String STOCK_TOP_UP = "100";

    /** Set once per run by {@link #prepareStock(InventoryPage)}: where to issue and which items. */
    private static volatile ExchangeOrderPage.StockLocation stockLocation;

    /** Start of "البيان" of the supply orders made by {@link #createApprovedSupplyOrder}. */
    static final String STOCK_SUPPLY_NOTE = "تعويض رصيد آلي لأمر الصرف ";

    /**
     * Before the exchange-order screen is opened, once per run: the stock is prepared
     * ({@link #prepareStock}), then the screen is opened as usual.
     */
    @Override
    protected void openScreen(InventoryPage inventoryPage) {
        if (stockLocation == null) {
            prepareStock(inventoryPage);
        }
        super.openScreen(inventoryPage);
    }

    /**
     * Makes sure {@link #STOCK_WAREHOUSE} has {@link #STOCK_ITEMS} plain items (no expiry dates, not
     * a variant) with at least {@link #STOCK_KEEP} each:
     * <ol>
     *     <li>"أمر التوريد" is opened (its list loads the API, used to read the stock);</li>
     *     <li>the stock of the warehouse is read; the plain items with at least {@link #STOCK_KEEP}
     *     are used (the most first);</li>
     *     <li>when fewer than {@link #STOCK_ITEMS}: as many items WITHOUT previous movements (QC team
     *     2026-11-30) get one "أمر التوريد" of {@link #STOCK_TOP_UP} each line, saved and approved;</li>
     *     <li>their stock is read again and must be {@link #STOCK_TOP_UP}.</li>
     * </ol>
     * A failure here stops the class with the reason (no exchange test could issue without stock).
     */
    private synchronized void prepareStock(InventoryPage inventoryPage) {
        if (stockLocation != null) {
            return;
        }
        inventoryPage.open(InventoryScreen.SUPPLY_ORDERS);
        SupplyOrderPage supply = new SupplyOrderPage(driver);
        supply.dismissInstallPrompt();
        supply.waitForListReady();
        ExchangeOrderPage stock = new ExchangeOrderPage(driver); // reads the stock through the API only

        List<ExchangeOrderPage.ItemStock> all = stock.warehouseStock(STOCK_BRANCH, STOCK_WAREHOUSE)
                .orElseThrow(() -> new IllegalStateException("The stock location " + STOCK_BRANCH + " / " + STOCK_WAREHOUSE
                        + " is not in QC (renamed or disabled?): change STOCK_BRANCH / STOCK_WAREHOUSE in ExchangeOrderTest."));
        // Items already in stock from an earlier top-up (≥ STOCK_KEEP), the most first.
        List<String> names = new java.util.ArrayList<>(all.stream().filter(ExchangeOrderPage.ItemStock::plain)
                .filter(i -> i.qty() >= STOCK_KEEP)
                .sorted(java.util.Comparator.comparingDouble(ExchangeOrderPage.ItemStock::qty).reversed())
                .limit(STOCK_ITEMS).map(ExchangeOrderPage.ItemStock::name).toList());
        log.info("Items with stock ≥ {} in {} / {}: {}.", STOCK_KEEP, STOCK_BRANCH, STOCK_WAREHOUSE, names);

        // QC team 2026-11-30: the missing ones are items WITHOUT previous movements, put in stock
        // by one approved "أمر التوريد" (an item with movements was refused: RO not saved).
        int missing = STOCK_ITEMS - names.size();
        if (missing > 0) {
            List<String> fresh = stock.freshPlainItems(missing, names);
            if (fresh.size() < missing) {
                throw new IllegalStateException("Only " + fresh.size() + " item(s) without previous movements in QC, "
                        + missing + " needed to put in stock for the exchange orders.");
            }
            String code = createApprovedSupplyOrder(supply, fresh);
            double topUp = Double.parseDouble(STOCK_TOP_UP);
            for (String item : fresh) {
                boolean grown = becomesTrue(java.time.Duration.ofSeconds(15),
                        () -> stock.itemStock(STOCK_BRANCH, STOCK_WAREHOUSE, item) >= topUp - 0.0001);
                double now = stock.itemStock(STOCK_BRANCH, STOCK_WAREHOUSE, item);
                if (!grown) {
                    throw new IllegalStateException("Supply order " + code + " was approved but the stock of " + item
                            + " in " + STOCK_WAREHOUSE + " is " + now + ", expected " + STOCK_TOP_UP + ".");
                }
                log.info("{}: stock {} in {} after {}.", item, now, STOCK_WAREHOUSE, code);
            }
            names.addAll(fresh);
        }
        stockLocation = new ExchangeOrderPage.StockLocation(STOCK_BRANCH, STOCK_WAREHOUSE, names);
        STOCKED_ITEMS.put(locationKey(STOCK_BRANCH, STOCK_WAREHOUSE), new java.util.ArrayDeque<>(names));
    }

    /**
     * "أمر التوريد" → "جديد": required header (then {@link #STOCK_BRANCH} / {@link #STOCK_WAREHOUSE}),
     * one line of {@link #STOCK_TOP_UP} per item, saved and approved. Returns its number.
     */
    private String createApprovedSupplyOrder(SupplyOrderPage supply, List<String> items) {
        supply.clickNew();
        DocumentForm supplyForm = new DocumentForm(driver, supply.prefix());
        supplyForm.waitForMode(DocumentForm.Mode.ADD);
        supply.waitForFormReady();
        supply.fillSelectsInOrder(supply.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        supply.selectOption("branchId", STOCK_BRANCH);
        supply.confirmDialogIfShown(java.time.Duration.ofMillis(800));
        supply.selectOption("sourceId", STOCK_WAREHOUSE);
        supply.confirmDialogIfShown(java.time.Duration.ofMillis(800));
        supply.fillRequiredEmptySelects();
        supply.setNote(STOCK_SUPPLY_NOTE + java.time.LocalDateTime.now().format(STAMP));
        for (String item : items) {
            supply.deleteEmptyLines();
            int row = supply.addLine();
            supply.selectItem(row, longestWordOf(item), item);
            supply.setLineNumber(row, supply.quantityColumn(), STOCK_TOP_UP);
            try {
                supply.setLineNumber(row, supply.costColumn(), COST);
            } catch (RuntimeException locked) {
                log.info("Cost of {} is not editable ({}) → kept.", item, locked.getMessage());
            }
            supply.stopCellEditing();
        }
        supply.deleteEmptyLines();
        supply.deleteDuplicateItemLines();

        // Save: the confirmation, then the answer of the system (its message is kept for the report).
        supply.clickSave();
        String answer = "";
        try {
            java.util.Optional<DocumentForm.Toast> refused = supplyForm.waitForConfirmationDialogOrToast();
            if (refused.isPresent()) {
                answer = refused.get().fullText();
            } else {
                supply.confirmDialog();
                answer = supplyForm.waitForToast().fullText();
            }
        } catch (RuntimeException noAnswer) {
            answer = "no message (" + noAnswer.getClass().getSimpleName() + ")";
        }
        log.info("Supply order for {}: the system answered [{}].", items, answer.replace('\n', ' '));
        if (!becomesTrue(java.time.Duration.ofSeconds(30), () -> !driver.getCurrentUrl().contains("/add") && !supply.code().isBlank())) {
            throw new IllegalStateException("The supply order putting " + items + " in stock was not saved: ["
                    + answer.replace('\n', ' ') + "] (still " + driver.getCurrentUrl() + ").");
        }
        String code = supply.waitForCode();
        if (!supply.waitForActionEnabled(ACTION_APPROVE)) {
            throw new IllegalStateException("\"اعتماد\" is not enabled on supply order " + code + ".");
        }
        supply.clickApproveOrDisapprove();
        supply.confirmDialog();
        log.info("Supply order {} saved and approved: {} × {} in {} / {}.", code, items, STOCK_TOP_UP, STOCK_BRANCH, STOCK_WAREHOUSE);
        return code;
    }

    /**
     * After the header is filled: the branch and warehouse are set to the prepared stock location
     * ({@link #STOCK_BRANCH} / {@link #STOCK_WAREHOUSE}) when the form shows another one.
     */
    protected void ensureStockLocation() {
        ExchangeOrderPage.StockLocation location = stockLocation;
        if (location == null) {
            throw new SkipException("The stock for the exchange orders was not prepared (see the first test's log).");
        }
        String key = locationKey(page.selectedText("branchId"), page.selectedText("sourceId"));
        String target = locationKey(location.branch(), location.warehouse());
        if (!target.equals(key)) {
            log.info("Issue from the prepared stock: {} → {}.", key, target);
            page.selectOption("branchId", location.branch());
            page.confirmDialogIfShown(java.time.Duration.ofMillis(800));
            page.selectOption("sourceId", location.warehouse());
            page.confirmDialogIfShown(java.time.Duration.ofMillis(800));
            page.waitForGridToSettle();
        }
    }

    /**
     * QC team 2026-11-30 (run 12:47, userCanEditEveryFieldOfDraft): the edit tests do NOT change
     * "الفرع" / "المخزن". Changing the branch of an exchange order deletes its lines ("سيتم حذف جميع
     * الأصناف المضافة عند تغيير الفرع"), and the new warehouse had no item to issue. The lines keep the
     * items of the created order (from the prepared stock); only their cells are edited.
     * Used by the edit, undo and copy tests ({@code editEveryHeaderField()}).
     */
    @Override
    protected List<String> editableHeaderSelects() {
        List<String> fields = new java.util.ArrayList<>(super.editableHeaderSelects());
        fields.removeAll(List.of("branchId", "sourceId"));
        return fields;
    }

    /**
     * Every header field as the shared step changes it, then every required select left empty.
     * QC run 2026-11-30 12:55 (userCanEditEveryFieldOfDraft, DO2611T9-000032): the new "الحساب"
     * (2101 - الموردون) made "الحساب التحليلي" required; it stayed empty, save showed "هذا الحقل
     * مطلوب" and nothing was saved. Used by the edit, undo and copy tests.
     */
    @Override
    protected void editEveryHeaderField() {
        super.editEveryHeaderField();
        Map<String, String> filled = page.fillRequiredEmptySelects();
        if (!filled.isEmpty()) {
            log.info("Required fields left empty by the edit, filled: {}", filled);
        }
    }

    /**
     * QC request 2026-11-30: the edit / undo tests check every header field and every line cell.
     * QC 2026-11-30 (browser, DO2611T69-000001): "امين المخزن" shows "ساره" in view mode and is
     * EMPTY right after "تعديل"; after an edit + "تراجع" "الرقم المرجعي" showed DO2611T69-000002
     * instead of DO2611T69-000001. Both are now reported by these checks.
     */
    @Override
    protected boolean checksWholeForm() {
        return true;
    }

    /** The shared list, and "التاريخ": the exchange-order tests keep it ({@link ExchangeOrderPage#headerDates()}). */
    @Override
    protected Set<String> keptByEdit() {
        Set<String> kept = new java.util.HashSet<>(super.keptByEdit());
        kept.add("التاريخ");
        return kept;
    }

    /**
     * QC team 2026-11-30: the undo test edits a NEW Draft (created like "جديد": quantity 2, cost 10,
     * "سطر آلي"), opened again from the list. An existing Draft could already hold the values the
     * edit writes (quantity 1, cost 15, "سطر آلي معدل" — saved by an earlier edit run, e.g.
     * DO2611T69-000001), so its cells did not change before "تراجع".
     */
    @Override
    protected Map<String, Object> draftForUndoTest() {
        String code = createDocumentOrSkip();
        page.reopenFromList();
        page.waitForGridToSettle();
        Map<String, Object> record = page.recordWithCode(code);
        if (record == null) {
            throw new AssertionError("The new Draft " + code + " is not in the API.");
        }
        log.info("Undo test on the new Draft {}.", code);
        return record;
    }

    /** Pause before the values of an opened exchange order are read (before "تعديل"). */
    static final long SETTLE_BEFORE_READING_MILLIS = 2000;

    /**
     * QC request 2026-11-30 (undoRestoresEveryField): before the saved values are read and "تعديل"
     * is clicked, the form gets time to load them: a pause, then the values (header, line) and the
     * lines are read until two reads in a row are the same (at most 10 s).
     */
    @Override
    protected void waitBeforeReadingSavedValues(String code) {
        pause(SETTLE_BEFORE_READING_MILLIS);
        page.waitForGridToSettle();
        long end = System.currentTimeMillis() + 10_000;
        Map<String, String> last = editableValues();
        List<String> lastLines = page.linesSnapshot();
        while (System.currentTimeMillis() < end) {
            pause(700);
            Map<String, String> now = editableValues();
            List<String> nowLines = page.linesSnapshot();
            if (now.equals(last) && nowLines.equals(lastLines)) {
                log.info("{}: values settled before \"تعديل\": {}", code, now);
                return;
            }
            log.info("{}: values still changing before \"تعديل\" → waiting.", code);
            last = now;
            lastLines = nowLines;
        }
        log.warn("{}: values still changing after 10 s; read as they are: {}", code, last);
    }

    /** Like the shared steps, with a warehouse that has stock before the line is added. */
    @Override
    protected void fillNewDocument() {
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        ensureStockLocation();
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        addItemLine();
    }

    /**
     * An item in stock in the warehouse of the form, each in turn (a stocked item used up by an
     * earlier test is refused by {@code addItemLine()} on "الكمية المتوفرة" and the next one taken);
     * the stock is read again once all were used. A random item only when the warehouse has none.
     */
    @Override
    protected String selectLineItem(int row) {
        String key = locationKey(page.selectedText("branchId"), page.selectedText("sourceId"));
        java.util.Deque<String> items = STOCKED_ITEMS.get(key);
        if (items == null || items.isEmpty()) {
            items = page.findStock(page.selectedText("branchId"), page.selectedText("sourceId"), Double.parseDouble(QUANTITY), false)
                    .map(l -> new java.util.ArrayDeque<>(l.items())).orElseGet(java.util.ArrayDeque::new);
            STOCKED_ITEMS.put(key, items);
        }
        // Each stocked item in turn; one the item search does not offer (e.g. a variant name) is skipped.
        for (int tried = 0, size = items.size(); tried < size; tried++) {
            String name = items.poll();
            items.addLast(name); // used again by later tests while it has stock
            try {
                return page.selectItem(row, longestWordOf(name), name);
            } catch (RuntimeException notOffered) {
                log.warn("Item in stock [{}] could not be chosen ({}) → the next one.", name, notOffered.getMessage());
                page.stopCellEditing();
            }
        }
        log.warn("{} has no item in stock that could be chosen → a random item.", key);
        return page.selectRandomItem(row);
    }

    @Override
    protected String balanceField() {
        return "balance";
    }

    /**
     * QC 2026-11-30 (API ShipmentV/filter/2): "balance" is the total in the local currency
     * (= "forignBalance" × "currencyFactor"), "forignBalance" the total in the document currency,
     * the one the line totals add up to (DO2611T9-000029: 20 × 11 = 220).
     */
    @Override
    protected String foreignBalanceField() {
        return "forignBalance";
    }

    /**
     * Same header as "أمر التوريد" (QC run 2026-11-29 13:58 there: a Draft without "الفرع" /
     * "المخزن" cannot be saved again). Only Drafts with "الحساب"، "الفرع" and "المخزن" are opened
     * for editing.
     */
    @Override
    protected java.util.function.Predicate<Map<String, Object>> savableDraft() {
        return r -> hasValue(r, "accountName") && hasValue(r, "branchName") && hasValue(r, "sourceName");
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        return Map.of(
                DRAFT, ToolbarRule.of(Set.of(ACTION_COPY, ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_APPROVE, ACTION_CANCEL),
                        Set.of(ACTION_SAVE, ACTION_JOURNAL)),
                APPROVED, ToolbarRule.of(Set.of(ACTION_EDIT, ACTION_APPROVE, ACTION_CANCEL, ACTION_JOURNAL),
                        Set.of(ACTION_DELETE, ACTION_SAVE)),
                CANCELLED, ToolbarRule.of(Set.of(ACTION_ADD),
                        Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE, ACTION_ATTACHMENTS, ACTION_APPROVE, ACTION_CANCEL,
                                ACTION_JOURNAL)));
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(MENU_EXPORT_EXCEL);
    }

    @Test(priority = 32, groups = {"inventory", SCREEN},
            description = "New exchange order, before the required header: \"انزال من\" and \"الرقم\" are disabled (test 39: enabled once it is filled)")
    public void downloadFromIsDisabledOnNewOrder() {
        openNewOrSkip();
        // isSelectDisabled / isInputEditable also answer "disabled" for a field that is not on the
        // form, so both fields are first found (2026-11-30: "referenceField" was never checked).
        assertTrue(page.hasField("downloadFrom", java.time.Duration.ofSeconds(3)),
                "\"انزال من\" (downloadFrom) is not on a new exchange order.");
        String numberField = page.downloadNumberField();
        assertTrue(!numberField.isEmpty(), "\"الرقم\" beside \"انزال من\" was not found on a new exchange order.");
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.isSelectDisabled("downloadFrom"), "\"انزال من\" must be disabled on a new exchange order.");
        softly.assertFalse(page.isInputEditable(numberField), "\"الرقم\" (" + numberField + ") must be disabled on a new exchange order.");
        softly.assertAll();
    }

    @Test(priority = 33, groups = {"inventory", SCREEN, "lines"},
            description = "A new line shows the item's available quantity once the item is chosen")
    public void newLineShowsAvailableQuantity() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        int row = page.addLine();
        page.selectRandomItem(row);
        assertTrue(page.lineColumnsShown().contains("availableQty"), "No \"الكمية المتوفرة\" column.");
        assertTrue(!page.lineText(row, "availableQty").isBlank(), "\"الكمية المتوفرة\" is empty for " + page.lineText(row, "code") + ".");
    }

    @Test(priority = 34, groups = {"inventory", SCREEN, "validation"},
            description = "Issuing more than the available quantity is refused (rule to confirm: no negative stock)")
    public void cannotIssueMoreThanAvailable() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.setNote(uniqueNote());
        int row = page.addLine();
        page.selectRandomItem(row);
        BigDecimal available = page.lineNumber(row, "availableQty");
        String tooMuch = available.max(BigDecimal.ZERO).add(new BigDecimal("1000")).toPlainString();
        page.setLineNumber(row, "quantity", tooMuch);
        page.stopCellEditing();
        if (!page.waitForActionEnabled(ACTION_SAVE)) {
            return; // refused before saving
        }
        ActionOutcome outcome = performAndRecord(form, "Shipment", () -> {
            page.clickSave();
            page.confirmDialogIfShown(java.time.Duration.ofSeconds(3));
        });
        if (outcome.toast() == null && outcome.apiCalls().isEmpty()) {
            throw new SkipException("Nothing was sent; the screen did not answer the save.");
        }
        assertTrue(outcome.toast() == null || !outcome.toast().isSuccess(),
                "An exchange of " + tooMuch + " (available " + available + ") was saved: " + outcome);
    }

    @Test(priority = 35, groups = {"inventory", SCREEN},
            description = "\"تكاليف الأصناف\" offers: متوسط التكلفة، آخر سعر توريد، أقل سعر شراء، سعر المورد")
    public void itemCostMethodsAreOffered() {
        openNewOrSkip();
        if (!page.hasField("itemsCostsMethode", java.time.Duration.ofSeconds(2))) {
            throw new SkipException("\"تكاليف الأصناف\" is not on a new exchange order.");
        }
        String chosen = page.selectRandomOption("itemsCostsMethode");
        assertTrue(ExchangeOrderPage.COST_METHODS.contains(chosen), "Unexpected cost method [" + chosen + "].");
    }

    /** How many items are tried when the one added by hand is already on the order. */
    private static final int MAX_ADD_ATTEMPTS = 4;

    /**
     * "نسخ", completed like "جديد" and saved (same scenario as "أمر التوريد"):
     * <ol>
     *     <li>a complete exchange order → "نسخ": Add mode, another number, the same lines;</li>
     *     <li>every header field changes, then any required field left empty is filled;</li>
     *     <li>every cell of every line changes except "اسم الصنف" (quantity = 1, as the lines need
     *     stock); the item of each line must stay;</li>
     *     <li>one line is added by hand with an item not on the order (enough stock);</li>
     *     <li>save → reopened from the list: the edits and the new line are kept;</li>
     *     <li>the source order is reopened: same status and same lines as before "نسخ".</li>
     * </ol>
     */
    @Test(priority = 36, groups = {"inventory", SCREEN, "copy"},
            description = "\"نسخ\": the copy has the lines of the source; every header field and every line cell are changed, one line is added, it is saved and kept after reopening; the source is unchanged")
    public void copyOpensUnsavedDocumentWithSameLines() {
        // A source in the prepared stock warehouse: moving a copy to another branch would delete its
        // lines (QC 2026-11-30), and the copy keeps "الفرع" / "المخزن" ({@link #editableHeaderSelects()}).
        Map<String, Object> source = openRandomOrSkip(savableDraft().and(r -> STOCK_BRANCH.equals(String.valueOf(r.get("branchName")).trim())
                && STOCK_WAREHOUSE.equals(String.valueOf(r.get("sourceName")).trim())));
        String code = page.waitForCode();
        page.waitForGridToSettle();
        List<String> lines = page.linesSnapshot();
        if (!page.isActionEnabled(ACTION_COPY)) {
            throw new SkipException("\"نسخ\" is disabled on " + code + ".");
        }
        page.clickCopy();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(form.isInMode(DocumentForm.Mode.ADD), "\"نسخ\" did not open Add mode.");
        softly.assertNotEquals(page.code(), code, "The copy shows the source number " + code + ".");
        page.waitForGridToSettle();
        softly.assertEquals(page.linesSnapshot(), lines, "The copy does not have the lines of " + code + ".");
        softly.assertEquals(page.statusLabelOf(page.recordWithCode(code)), page.statusLabelOf(source),
                "The status of the source " + code + " changed.");
        softly.assertAll();

        // 2. Every header field of the copy; a required field emptied by another is filled again.
        Map<String, String> copied = editableValues();
        log.info("Copy of {}: {} line(s), {}", code, page.itemLineCount(), copied);
        editEveryHeaderField();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.fillRequiredEmptySelects();
        ensureStockLocation(); // the new warehouse must have stock for the line added below
        page.waitForGridToSettle();
        assertTrue(page.headerValues(page.headerSelectsToFill()).values().stream().noneMatch(v -> v.isBlank() || v.equals("اختر")),
                "A required header field of the copy is empty after the edit: " + page.headerValues(page.headerSelectsToFill()) + ".");
        int copiedLines = page.itemLineCount();
        if (copiedLines == 0 && !lines.isEmpty()) {
            log.warn("The header changes (الفرع / المخزن) cleared the copied lines of {}.", code);
        }

        // 3. Every cell of every line, except "اسم الصنف"; the items must stay.
        List<String> itemsBefore = itemsByRow(copiedLines);
        for (int row = 0; row < copiedLines; row++) {
            String item = itemOf(row);
            String next = row + 1 < copiedLines ? itemOf(row + 1) : null;
            editLineCells(row);
            String itemNow = itemOf(row);
            String nextNow = next == null ? null : itemOf(row + 1);
            if (!itemNow.equals(item) || (next != null && !next.equals(nextNow))) {
                org.testng.Assert.fail("Editing the cells of line " + (row + 1) + " of the copy changed the items: line "
                        + (row + 1) + " " + item + " → " + itemNow + (next == null ? "" : ", line " + (row + 2) + " " + next + " → " + nextNow) + ".");
            }
        }
        assertSameItems(itemsBefore, "after editing every line of the copy");
        settleLines();

        // 4. One more line, with an item not on the order.
        Set<String> itemsOnCopy = itemCodes();
        String added = "";
        for (int attempt = 1; attempt <= MAX_ADD_ATTEMPTS && added.isEmpty(); attempt++) {
            String item = addItemLine();
            page.stopCellEditing();
            page.waitForGridToSettle();
            assertSameItems(itemsBefore, "after \"اضافة سطر\" with item " + item + " on the copy");
            settleLines();
            if (itemsOnCopy.contains(item)) {
                log.warn("Item {} is already on the copy → removed, another item ({}/{}).", item, attempt, MAX_ADD_ATTEMPTS);
            } else {
                added = item;
            }
        }
        assertTrue(!added.isEmpty(), "No item other than the ones of the copy could be added.");
        assertEquals(page.itemLineCount(), copiedLines + 1, "\"اضافة سطر\" on the copy with item " + added + ": lines " + itemCodes() + ".");

        // 5. Save, then reopen from the list: the edits and the new line are kept.
        String copyCode = saveAndVerify(DRAFT);
        page.waitForGridToSettle();
        Map<String, String> saved = editableValues();
        List<String> savedLines = page.linesSnapshot();
        log.info("Copy {} of {} saved: {} line(s), {}", copyCode, code, savedLines.size(), saved);

        page.reopenFromList();
        page.waitForGridToSettle();
        becomesTrue(java.time.Duration.ofSeconds(10), () -> page.headerValues(page.headerSelectsToFill()).values().stream()
                .noneMatch(v -> v.isBlank() || v.equals("اختر")));
        Map<String, String> reopened = editableValues();
        SoftAssert kept = new SoftAssert();
        kept.assertNotEquals(copyCode, code, "The copy was saved with the source number " + code + ".");
        kept.assertNotEquals(reopened.get("note"), copied.get("note"), "\"البيان\" of the copy " + copyCode + " did not change.");
        for (Map.Entry<String, String> field : saved.entrySet()) {
            kept.assertEquals(reopened.get(field.getKey()), field.getValue(),
                    "\"" + field.getKey() + "\" of the copy " + copyCode + " after save and reopening.");
        }
        for (int row = 0; row < copiedLines; row++) {
            kept.assertEquals(page.lineNumber(row, page.quantityColumn()).compareTo(new BigDecimal(editedQuantity())), 0,
                    "\"الكمية\" of line " + (row + 1) + " of the copy " + copyCode + " (edited to " + editedQuantity() + ").");
        }
        kept.assertEquals(page.itemLineCount(), copiedLines + 1, "Lines of the copy " + copyCode + ": the copied ones + 1 added.");
        kept.assertTrue(itemCodes().contains(added), "The added item " + added + " is not in the copy " + copyCode + " after reopening.");
        kept.assertEquals(page.linesSnapshot(), savedLines, "Lines of the copy " + copyCode + " after save and reopening.");

        // 6. The source order is unchanged.
        page.openRandom(r -> code.equals(String.valueOf(r.get("code"))))
                .orElseThrow(() -> new AssertionError("The source " + code + " is not in the list any more."));
        page.waitForGridToSettle();
        kept.assertEquals(page.waitForCode(), code, "The source " + code + " did not open.");
        kept.assertEquals(page.statusLabelOf(page.recordWithCode(code)), page.statusLabelOf(source),
                "The status of the source " + code + " changed after saving its copy.");
        kept.assertEquals(page.linesSnapshot(), lines, "The lines of the source " + code + " changed after saving its copy " + copyCode + ".");
        kept.assertAll();
    }

    @Test(priority = 37, groups = {"inventory", SCREEN},
            description = "An approved exchange order has an approval date")
    public void approvedOrderHasApprovalDate() {
        page.openRandomWithStatus(1).orElseThrow(() -> new SkipException("QC has no approved exchange order."));
        assertEquals(page.statusLabel(), APPROVED);
        assertTrue(!page.approvalDate().isBlank(), "Approved order " + page.code() + " has no approval date.");
    }

    /**
     * The business rule of "أمر الصرف": approving it issues the stock. A new order is created
     * (random header, one item with enough stock), its "الكمية المتوفرة" and "الكمية" are read,
     * it is saved and approved; then "إضافة" → the same branch, warehouse and item: the available
     * quantity must be lower by the issued quantity. Another movement of that item in QC at the same
     * moment would change it too (the message says which numbers were read).
     */
    @Test(priority = 38, groups = {"inventory", SCREEN, "approve", "stock"},
            description = "Approving an exchange order lowers the item's \"الكمية المتوفرة\" in that warehouse by the issued quantity")
    public void approvingReducesAvailableQuantity() {
        if (statusAfterApproval() == null) {
            throw new SkipException(page.screen().title() + " has no approval.");
        }
        // 1. A new order, read before save.
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        ensureStockLocation();
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        String branch = page.selectedText("branchId");
        String warehouse = page.selectedText("sourceId");
        String itemCode = addItemLine();
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
        int row = rowOfItem(itemCode);
        assertTrue(row >= 0, "Item " + itemCode + " is not in the lines of the new exchange order.");
        String itemName = page.lineText(row, "itemId").trim();
        BigDecimal before = page.lineNumber(row, "availableQty");
        BigDecimal issued = page.lineNumber(row, page.quantityColumn());
        log.info("{} [{}] in {} / {}: available {}, issued {}.", itemCode, itemName, branch, warehouse, before, issued);

        // 2. Save and approve.
        String code = saveAndVerify(statusAfterSave());
        requireEnabled(ACTION_APPROVE, code);
        ActionOutcome outcome = performAndRecord(form, "approv", () -> {
            page.clickApproveOrDisapprove();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("approv"), "Approving " + code + " was refused: " + outcome);
        page.reopenFromList();
        assertEquals(waitUntilEquals(page::statusLabel, statusAfterApproval()), statusAfterApproval(),
                "Status of " + code + " after approval.");

        // 3. A new order in the same branch / warehouse with the same item: its available quantity.
        requireOffered(ACTION_ADD, "إضافة", code);
        page.clickAdd();
        form.waitForMode(DocumentForm.Mode.ADD);
        page.waitForFormReady();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.selectOption("branchId", branch);
        page.confirmDialogIfShown(java.time.Duration.ofMillis(800));
        page.selectOption("sourceId", warehouse);
        page.confirmDialogIfShown(java.time.Duration.ofMillis(800));
        int newRow = page.addLine();
        page.selectItem(newRow, longestWordOf(itemName), itemName);
        assertEquals(page.lineText(newRow, "code").trim(), itemCode.trim(), "Another item was chosen on the new line.");
        BigDecimal after = page.lineNumber(newRow, "availableQty");
        BigDecimal expected = before.subtract(issued);
        log.info("{} in {} after approving {}: available {} (expected {}).", itemCode, warehouse, code, after, expected);
        assertEquals(after.compareTo(expected), 0, "\"الكمية المتوفرة\" of " + itemCode + " in " + warehouse + " after approving "
                + code + ": " + after + ", expected " + before + " − " + issued + " = " + expected + ".");
    }

    /** How many "انزال من" sources are tried when the chosen one offers no document. */
    private static final int MAX_DOWNLOAD_SOURCES = 4;

    /**
     * QC request 2026-11-30: create an exchange order with "انزال من" (a RANDOM source) and "الرقم".
     * <ol>
     *     <li>"جديد" → the required header in {@link #STOCK_BRANCH} / {@link #STOCK_WAREHOUSE}: then
     *     "انزال من" and "الرقم" are enabled (on an empty order they are not, test 32);</li>
     *     <li>"انزال من" = a random source (another one when it offers no document, at most
     *     {@link #MAX_DOWNLOAD_SOURCES}), "الرقم" = a random document of it from the list, download;</li>
     *     <li>each downloaded line: its "الكمية المتوفرة" = the stock of the order's warehouse (API); its
     *     "المخزن" is not checked (it keeps the source document's warehouse);</li>
     *     <li>an exchange order issues only what is in stock: the downloaded lines whose item has less
     *     than {@code QUANTITY} in the warehouse are deleted (the list of documents is not filtered by
     *     warehouse); when none is left, one line is added by hand from the prepared stock;</li>
     *     <li>"الكمية" = {@code QUANTITY} on each line, the optional header, "البيان", save: Draft;</li>
     *     <li>reopened from the list: the same lines, and "المستند المرجعي" = the downloaded document
     *     (when lines of it were saved; a saved order no longer shows "انزال من" / "الرقم").</li>
     * </ol>
     * QC 2026-11-30 (browser, أوامر التوريد RO2611T7-000059): the downloaded lines showed "الكمية
     * المتوفرة" 0 while the warehouse held 96–98 of each, and save was refused per line ("الكمية لا توجد
     * كمية متوفرة لهذا الصنف في المخزن المحدد"). Steps 3 and 5 report it.
     */
    @Test(priority = 39, groups = {"inventory", SCREEN, "create", "download"},
            description = "Create an exchange order with a random \"انزال من\" source and one of its documents in \"الرقم\": the downloaded lines show the warehouse stock; the lines in stock are saved, kept after reopening, with the document in \"المستند المرجعي\"")
    public void userCanCreateOrderByDownloadingFromRandomSource() {
        openNewOrSkip();

        // 1. The required header, in the warehouse of the prepared stock.
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        ensureStockLocation();
        page.fillRequiredEmptySelects();
        String numberField = page.downloadNumberField();
        assertTrue(!numberField.isEmpty(), "\"الرقم\" beside \"انزال من\" was not found.");
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.isSelectDisabled("downloadFrom"), "\"انزال من\" is still disabled once the required header is filled.");
        softly.assertTrue(page.isInputEditable(numberField), "\"الرقم\" is still disabled once the required header is filled.");

        // 2. A random source and a random document of it; another source when it offers none.
        Set<String> tried = new java.util.LinkedHashSet<>();
        String source = "";
        String number = "";
        for (int attempt = 1; attempt <= MAX_DOWNLOAD_SOURCES && number.isEmpty(); attempt++) {
            source = page.selectRandomOption("downloadFrom",
                    o -> !o.isBlank() && !o.equals("اختر") && !o.equals("محتوى") && !tried.contains(o));
            page.confirmDialogIfShown(java.time.Duration.ofMillis(800));
            softly.assertTrue(ExchangeOrderPage.DOWNLOAD_SOURCES.contains(source), "Unexpected \"انزال من\" source [" + source + "].");
            if (!tried.add(source)) {
                break; // every offered source was tried
            }
            if (!becomesTrue(java.time.Duration.ofSeconds(5), () -> page.hasReferencePicker(numberField))) {
                log.warn("\"الرقم\" has no list after \"انزال من\" = [{}] ({}/{}).", source, attempt, MAX_DOWNLOAD_SOURCES);
                continue;
            }
            number = page.pickReference(numberField);
            if (number.isEmpty()) {
                log.warn("\"انزال من\" = [{}] offers no document → another source ({}/{}).", source, attempt, MAX_DOWNLOAD_SOURCES);
            }
        }
        if (number.isEmpty()) {
            throw new SkipException("No \"انزال من\" source offered a document to download (tried " + tried + ").");
        }
        page.waitForGridToSettle();
        becomesTrue(java.time.Duration.ofSeconds(10), () -> page.itemLineCount() > 0);
        page.deleteEmptyLines();
        int downloaded = page.itemLineCount();
        assertTrue(downloaded > 0, "\"انزال من\" " + source + " " + number + " brought no line.");
        log.info("\"انزال من\" = [{}], \"الرقم\" = [{}]: {} line(s): {}", source, number, downloaded, page.linesSnapshot());

        // 3. Each downloaded line: in the order's warehouse, its available quantity = the stock.
        String branch = page.selectedText("branchId");
        String warehouse = page.selectedText("sourceId");
        double needed = Double.parseDouble(QUANTITY);
        List<Integer> withoutStock = new java.util.ArrayList<>();
        for (int row = 0; row < page.lineCount(); row++) {
            if (page.lineText(row, "code").isEmpty()) {
                continue;
            }
            String item = page.lineText(row, "itemId").trim();
            // "المخزن" of the line is NOT checked: it keeps the warehouse of the source document
            // (QC run 2026-11-30 17:24: مخزن الرياض from OBO2608-000007; QC team: as designed).
            double stock;
            try {
                stock = page.itemStock(branch, warehouse, item);
            } catch (RuntimeException unknown) {
                log.warn("Stock of {} not read ({}) → taken as 0.", item, unknown.getMessage());
                stock = 0;
            }
            BigDecimal shown = page.lineNumber(row, "availableQty");
            log.info("Line {} ({}): \"الكمية المتوفرة\" shows {}, stock in {} is {}.", row + 1, item, shown, warehouse, stock);
            softly.assertEquals(shown.compareTo(BigDecimal.valueOf(stock)), 0, "\"الكمية المتوفرة\" of downloaded line "
                    + (row + 1) + " (" + item + ") shows " + shown + ", the stock of " + warehouse + " is " + stock + ".");
            if (stock < needed) {
                withoutStock.add(row);
            }
        }

        // 4. Only what is in stock is issued: the other downloaded lines go; none left → one by hand.
        for (int i = withoutStock.size() - 1; i >= 0; i--) {
            int row = withoutStock.get(i);
            log.info("Line {} ({}) has less than {} in {} → deleted.", row + 1, page.lineText(row, "itemId").trim(), QUANTITY, warehouse);
            page.deleteLine(row);
        }
        page.waitForGridToSettle();
        page.deleteEmptyLines();
        int kept = page.itemLineCount();
        for (int row = 0; row < page.lineCount(); row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                page.setLineNumber(row, page.quantityColumn(), QUANTITY);
            }
        }
        page.stopCellEditing();
        if (kept == 0) {
            log.info("No downloaded line has stock in {} → one line added by hand.", warehouse);
            addItemLine();
        }
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
        log.info("{} of {} downloaded line(s) kept (in stock), {} line(s) to save.", kept, downloaded, page.itemLineCount());

        // 5. The rest of the header, save.
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        List<String> before = page.linesSnapshot();
        String code;
        try {
            code = saveAndVerify(DRAFT);
        } catch (AssertionError | RuntimeException refused) {
            softly.fail("The exchange order downloaded from " + source + " " + number + " was not saved: " + refused.getMessage());
            softly.assertAll();
            throw refused;
        }

        // 6. Reopened from the list: the same lines, and the source document in "المستند المرجعي".
        // QC 2026-11-30 (DO2611T9-000026 from RO2611T7-000052): a saved order no longer shows "انزال من"
        // / "الرقم"; the source is kept in "المستند المرجعي" (API referenceDocument) — when lines of it
        // were saved (run 17:24: the downloaded line had no stock, was deleted, and the field stayed empty).
        page.reopenFromList();
        page.waitForGridToSettle();
        softly.assertEquals(page.linesSnapshot(), before, "Lines of " + code + " (downloaded from " + source + " " + number + ") after reopening.");
        String referenceDocument = page.headerSnapshot().getOrDefault("المستند المرجعي", "");
        if (kept > 0) {
            softly.assertEquals(referenceDocument, number, "\"المستند المرجعي\" of " + code + " (downloaded from " + source + ").");
        } else {
            log.info("{}: no downloaded line was saved → \"المستند المرجعي\" not required (shows [{}]).", code, referenceDocument);
        }
        log.info("{} created from {} {}: {}", code, source, number, page.linesSnapshot());
        softly.assertAll();
    }

    // ----- helpers of the copy / stock tests (same as SupplyOrderTest) -----

    /** First line whose "رمز الصنف" is {@code itemCode}, or -1. */
    private int rowOfItem(String itemCode) {
        for (int row = 0; row < page.lineCount(); row++) {
            if (page.lineText(row, "code").trim().equals(itemCode.trim())) {
                return row;
            }
        }
        return -1;
    }

    /** The item search drops spaces: the longest word of a name finds it. */
    private static String longestWordOf(String name) {
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .max(java.util.Comparator.comparingInt(String::length)).orElse(name);
    }

    /** Editing stopped, the grid settled, then the empty lines and the copies of a line removed. */
    private void settleLines() {
        page.stopCellEditing();
        page.waitForGridToSettle();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
        page.waitForGridToSettle();
    }

    /** "رمز الصنف / اسم الصنف" of line {@code row}. */
    private String itemOf(int row) {
        return page.lineText(row, "code").trim() + " / " + page.lineText(row, "itemId").trim();
    }

    /** "رمز الصنف / اسم الصنف" of each of the first {@code count} lines, in order. */
    private List<String> itemsByRow(int count) {
        List<String> items = new java.util.ArrayList<>();
        for (int row = 0; row < count; row++) {
            items.add(itemOf(row));
        }
        return items;
    }

    /** Fails when one of the lines no longer has the item it had ({@code expected}, in order). */
    private void assertSameItems(List<String> expected, String when) {
        page.stopCellEditing();
        page.waitForGridToSettle();
        List<String> changed = new java.util.ArrayList<>();
        for (int row = 0; row < expected.size(); row++) {
            String now = itemOf(row);
            if (!now.equals(expected.get(row))) {
                changed.add("line " + (row + 1) + ": " + expected.get(row) + " → " + now);
            }
        }
        if (!changed.isEmpty()) {
            org.testng.Assert.fail("The item of " + changed.size() + " of " + expected.size() + " line(s) changed " + when + ": "
                    + changed.subList(0, Math.min(10, changed.size())) + (changed.size() > 10 ? " …" : "") + ".");
        }
    }

    /** Item codes ("رمز الصنف") of the lines that have an item. */
    private Set<String> itemCodes() {
        Set<String> codes = new java.util.LinkedHashSet<>();
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code").trim();
            if (!item.isEmpty()) {
                codes.add(item);
            }
        }
        return codes;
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
    @Test(priority = 78, groups = {"inventory", SCREEN, "excel"},
            description = "\"الاستيراد من Excel\" with the screen's template: the item and quantity are imported, the rest is filled by the system; saved and kept")
    public void userCanCreateDocumentFromExcel() {
        super.userCanCreateDocumentFromExcel();
    }
}
