package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.base.TransferChainBaseTest;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.InventoryScreen;
import com.erp.automation.pages.inventory.StockTransferPage;
import com.erp.automation.pages.inventory.TransferReceiptPage;
import com.erp.automation.ui.DocumentApi;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static com.erp.automation.pages.inventory.StockTransferPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * تحويل مخزني على طلب (المخزون → العمليات → التحويل المخزني → تحويل مخزني على طلب).
 *
 * <p>A transfer is made from an APPROVED transfer request ("المستند المرجعي (طلب التحويل)*" → ⬇): the
 * warehouses and the items come from the request. Shared tests: {@link InventoryDocumentBaseTest}.
 * Screen facts: {@link StockTransferPage}.</p>
 *
 * <p>Review of 2026-12-08 (QC checked in the browser and the API), what changed:</p>
 * <ul>
 *     <li>the API reader keeps only {@code transferKind >= 1}, as the list does (19 transfers, not 57):
 *     the list total, the random documents and the status counts now match what the list shows;</li>
 *     <li>the status is read from {@code transferCycleStatus}: an approved transfer shows «معتمد – تحت
 *     الاستلام» (not «معتمد»), then مستلم جزئياً / مغلق / مرتجع; the toolbar rules cover every status
 *     (QC 2026-12-08: IT2612T92-000010 / 000008, IT2612T12-000023, IT2610T11-000023, IT2611T11-000029);</li>
 *     <li>test data: every new transfer is made from a transfer request the tests create and approve
 *     themselves, asking a warehouse that an approved "أمر توريد" of this run has just filled
 *     ({@link #SUPPLY_QUANTITY} of {@link #SUPPLY_ITEMS} items). Before, a random request of QC was used
 *     and the tests skipped when QC had none, or failed when its warehouse had no stock;</li>
 *     <li>new cases: the new form (نوع التحويل / warehouses locked, the hint, "النوع" options and the
 *     number it gives, "النوع" required), the picker (only approved requests), the download (warehouses
 *     swapped, lines, quantities, totals row, request locked), the refusal above "المتبقي", a 0 line
 *     dropped, the request shown on a saved transfer, partial and full transfers of a request, "⋮" per
 *     status, "استلام التحويل المخزني", "مرتجع تحويل", the list's "النوع" and reference rules;</li>
 *     <li>{@code userCanCreateDocumentFromExcel} is not declared: "⋮" of this screen has no "الاستيراد من
 *     Excel" (only استلام التحويل المخزني / مرتجع تحويل, QC 2026-12-08).</li>
 * </ul>
 *
 * <p>Expected to FAIL until fixed in the application (QC 2026-12-08): {@link #savedTransferShowsItsRequest()}
 * (the saved transfer shows no request) and the shared {@code userCanFilterListByStatus} (the group rows
 * of "تجميع حسب الحالة" show no status name).</p>
 *
 * <p>Priorities: 1–14 list, navigation and new form (shared), 15–31 life cycle (shared), 32–39 new form,
 * 40–49 request picker and download, 50–59 transfers of a request, 60–69 "⋮", 70–79 toolbar actions,
 * attachments, list (shared), 80+ list rules.</p>
 */
public class StockTransferTest extends TransferChainBaseTest<StockTransferPage> {

    @Override
    protected StockTransferPage createPage() {
        return new StockTransferPage(driver);
    }

    private static final String SCREEN = "stock-transfer";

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
            description = "The list total (pager) equals the number of transfers the API gives the list (transferKind >= 1)")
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

    /**
     * List search by number shows that document ONLY (one row). Two numbers are searched: one of the
     * list page, and one that another transfer refers to (a transfer with its «مرتجع», عكسي or إضافي),
     * when QC has one. QC 2026-12-08: searching IT2611T11-000029 shows 2 rows, it and its return
     * IT2611T11-000030 ("المستند المرجعي" = IT2611T11-000029); the shared test only checked that the
     * number was among the rows, so it passed.
     */
    @Override
    @Test(priority = 6, groups = {"inventory", SCREEN, "search"},
            description = "List search by number shows exactly one row: that document (also for a transfer another transfer refers to)")
    public void userCanSearchListByCode() {
        requireRows();
        List<String> codes = new ArrayList<>();
        codes.add(randomVisibleCode());
        Set<String> listed = new HashSet<>();
        page.listRecords().forEach(r -> listed.add(DocumentApi.textOf(r, "code")));
        page.listRecords().stream()
                .map(r -> DocumentApi.textOf(r, "referenceDocument"))
                .filter(ref -> listed.contains(ref) && !codes.contains(ref))
                .findFirst()
                .ifPresentOrElse(codes::add, () -> log.info("No transfer of the list is referred to by another one."));
        SoftAssert softly = new SoftAssert();
        for (String code : codes) {
            page.searchList(code);
            assertTrue(page.waitUntilListShows(code), "Searching for " + code + " did not show it: " + page.visibleListCodes());
            page.waitForGridToSettle();
            pause(1000); // a late answer of the search would change the rows
            List<String> shown = page.visibleListCodes();
            log.info("List searched for {}: {}", code, shown);
            softly.assertEquals(shown, List.of(code), "Searching the list for " + code + " shows " + shown.size()
                    + " row(s) " + shown + ", expected only " + code + ".");
        }
        softly.assertAll();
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
            description = "\"جديد\" opens an empty document in Add mode: today's date, no approval date, the actions of a saved document disabled")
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
            description = "Create a transfer from an approved request (النوع + request downloaded): saved, number given, Draft, in the API")
    public void userCanCreateDocument() {
        super.userCanCreateDocument();
    }

    /**
     * EVERY header field (label → value shown) and EVERY cell of every line, read right before "حفظ",
     * are the same after save and reopening from the list. QC request 2026-12-08: the shared test only
     * compared "النوع" and "item × quantity" of each line, so it passed although the saved transfer
     * shows other values than before the save (e.g. "المستند المرجعي (طلب التحويل)" empty, see
     * {@link #savedTransferShowsItsRequest()}). Every difference is reported, with both values.
     */
    @Override
    @Test(priority = 16, groups = {"inventory", SCREEN, "create", "lines"},
            description = "A new transfer shows exactly the same header fields and line cells after save and reopening as right before \"حفظ\"")
    public void savedDocumentKeepsHeaderAndLines() {
        Map<String, String> headerBefore = new LinkedHashMap<>();
        Map<String, String> linesBefore = new LinkedHashMap<>();
        String code = createDocumentOrSkip(() -> {
            page.stopCellEditing();
            headerBefore.putAll(page.headerSnapshot());
            linesBefore.putAll(page.linesFullSnapshot());
        });
        log.info("{} right before \"حفظ\": header {} | lines {}", code, headerBefore, linesBefore);
        page.reopenFromList();
        page.waitForGridToSettle();
        // The selects of a reopened document fill in after their lookups: wait (max 10 s).
        becomesTrue(Duration.ofSeconds(10), () -> page.headerValues(page.headerSelectsToFill()).values().stream()
                .noneMatch(v -> v.isBlank() || v.equals("اختر")));
        becomesTrue(Duration.ofSeconds(10), () -> page.headerSnapshot().equals(headerBefore));
        Map<String, String> headerAfter = page.headerSnapshot();
        Map<String, String> linesAfter = page.linesFullSnapshot();
        log.info("{} reopened from the list: header {} | lines {}", code, headerAfter, linesAfter);

        SoftAssert softly = new SoftAssert();
        compareSnapshots(softly, headerBefore, headerAfter, code, "header field");
        compareSnapshots(softly, linesBefore, linesAfter, code, "line cell");
        softly.assertAll();
    }


    /**
     * Line "الإجمالي" = "الكمية المحولة" × "التكلفة", on an APPROVED transfer (from a request): only an
     * approved transfer has a cost; a Draft or a cancelled one shows both cells empty (QC 2026-12-08:
     * IT2612T12-000024, IT2612T92-000008). QC run 2026-12-08 15:45: the shared test opened the cancelled
     * IT2612T92-000008, read the empty cells as 0, compared 2 × 0 with 0 and PASSED without checking any
     * total. Now an empty cost or total fails.
     */
    @Override
    @Test(priority = 17, groups = {"inventory", SCREEN, "lines", "calculation"},
            description = "Approved transfer: every line shows a cost and a total, and total = الكمية المحولة × التكلفة")
    public void lineTotalIsQuantityTimesCost() {
        openRandomOrSkip(r -> DocumentApi.intOf(r, "recordStatus") == 1 && DocumentApi.intOf(r, TRANSFER_KIND) == 1);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> page.itemLineCount() > 0);
        int lines = page.lineCount();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.itemLineCount() > 0, "The approved " + code + " shows no line.");
        for (int row = 0; row < lines; row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            String costShown = page.lineText(row, page.costColumn()).trim();
            String totalShown = page.lineText(row, page.totalColumn()).trim();
            if (costShown.isEmpty() || totalShown.isEmpty()) {
                softly.fail("Line " + (row + 1) + " (item " + item + ") of the approved " + code + ": \"التكلفة\" ["
                        + costShown + "], \"الإجمالي\" [" + totalShown + "] — an approved transfer must show both.");
                continue;
            }
            BigDecimal quantity = page.lineNumber(row, TRANSFERRED_QTY);
            BigDecimal cost = page.lineNumber(row, page.costColumn());
            BigDecimal total = page.lineNumber(row, page.totalColumn());
            softly.assertTrue(cost.compareTo(BigDecimal.ZERO) > 0, "Line " + (row + 1) + " (item " + item + ") of "
                    + code + ": \"التكلفة\" is " + cost + ".");
            softly.assertEquals(total.setScale(2, java.math.RoundingMode.HALF_UP),
                    quantity.multiply(cost).setScale(2, java.math.RoundingMode.HALF_UP),
                    "Line " + (row + 1) + " (item " + item + ") of " + code + ": الإجمالي " + total + " ≠ " + quantity
                            + " × " + cost + ".");
            log.info("{} line {}: {} × {} = {} (shown {})", code, row + 1, quantity, cost, quantity.multiply(cost), total);
        }
        softly.assertAll();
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
            description = "Edit a Draft: النوع، العملة، مركز التكلفة، امين المخزن، البيان and the line cells change (not تاريخ التحويل); all is kept after save and reopening")
    public void userCanEditEveryFieldOfDraft() {
        super.userCanEditEveryFieldOfDraft();
    }

    @Override
    @Test(priority = 21, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: change النوع، العملة، مركز التكلفة، امين المخزن، البيان and the line cells (not تاريخ التحويل), then Undo: every saved value is back")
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
            description = "Approve a Draft: «معتمد – تحت الاستلام», approval date is today, the toolbar of an approved transfer")
    public void userCanApproveDraft() {
        super.userCanApproveDraft();
    }

    @Override
    @Test(priority = 24, groups = {"inventory", SCREEN, "cancel"},
            description = "Cancel a Draft: ملغي after reload, and the transfer is read-only")
    public void userCanCancelDraft() {
        super.userCanCancelDraft();
    }

    @Override
    @Test(priority = 25, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "statusesWithRule",
            description = "Toolbar of a transfer matches its status (مسودة، معتمد – تحت الاستلام، مستلم جزئياً، مغلق، مرتجع، ملغي)")
    public void toolbarMatchesStatus(String label) {
        super.toolbarMatchesStatus(label);
    }

    @Override
    @Test(priority = 26, groups = {"inventory", SCREEN, "menu"},
            description = "\"⋮\" of a saved transfer offers استلام التحويل المخزني and مرتجع تحويل")
    public void formMenuOffersExpectedItems() {
        super.formMenuOffersExpectedItems();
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
            description = "Journal entry of an approved transfer is balanced: total debit = total credit > 0")
    public void journalEntryOfApprovedDocumentIsBalanced() {
        super.journalEntryOfApprovedDocumentIsBalanced();
    }

    /**
     * "الإجمالي" of an APPROVED transfer in the list (API {@code balance}) = the sum of its line totals ×
     * its "التعادل" (currencyFactor). Like {@link #lineTotalIsQuantityTimesCost()}: the shared test could
     * pick a Draft / cancelled transfer (total 0, empty line totals) and pass with 0 = 0. An empty line
     * total or a total of 0 fails.
     */
    @Override
    @Test(priority = 31, groups = {"inventory", SCREEN, "calculation"},
            description = "Approved transfer: its total in the list (API) = the sum of its line totals × التعادل, and is above 0")
    public void documentTotalEqualsSumOfLines() {
        Map<String, Object> record = openRandomOrSkip(r -> DocumentApi.intOf(r, "recordStatus") == 1
                && DocumentApi.intOf(r, TRANSFER_KIND) == 1 && r.get(balanceField()) instanceof Number);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> page.itemLineCount() > 0);
        SoftAssert softly = new SoftAssert();
        BigDecimal sum = BigDecimal.ZERO;
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            String totalShown = page.lineText(row, page.totalColumn()).trim();
            softly.assertFalse(totalShown.isEmpty(), "Line " + (row + 1) + " (item " + item + ") of the approved "
                    + code + " shows no \"الإجمالي\".");
            sum = sum.add(page.lineNumber(row, page.totalColumn()));
        }
        BigDecimal balance = new BigDecimal(String.valueOf(record.get(balanceField())));
        BigDecimal factor = record.get("currencyFactor") instanceof Number n ? new BigDecimal(String.valueOf(n)) : BigDecimal.ONE;
        softly.assertTrue(balance.compareTo(BigDecimal.ZERO) > 0, "\"الإجمالي\" of the approved " + code + " is " + balance + ".");
        softly.assertEquals(balance.setScale(2, java.math.RoundingMode.HALF_UP),
                sum.multiply(factor).setScale(2, java.math.RoundingMode.HALF_UP),
                "\"الإجمالي\" of " + code + " in the list (" + balance + ") ≠ sum of its line totals " + sum + " × التعادل " + factor + ".");
        log.info("{}: lines {} × {} = {}; list {}", code, sum, factor, sum.multiply(factor), balance);
        softly.assertAll();
    }

    // =====================================================================
    // Screen settings for the shared tests
    // =====================================================================

    @Override
    protected String notePrefix() {
        return "تحويل على طلب آلي ";
    }

    @Override
    protected String balanceField() {
        return "balance";
    }

    /** An approved transfer shows «معتمد – تحت الاستلام» (transferCycleStatus 1). */
    @Override
    protected String statusAfterApproval() {
        return UNDER_RECEIPT;
    }

    /** The lines move stock out of "من مخزن": the edit tests write 1 (the download writes المتبقي, 2–4). */
    @Override
    protected boolean linesNeedStock() {
        return true;
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        // QC 2026-12-08 (browser): IT2612T12-000024 (مسودة), IT2612T92-000010 (معتمد – تحت الاستلام),
        // IT2610T11-000023 (مستلم جزئياً), IT2612T12-000023 (مغلق), IT2611T11-000029 (مرتجع),
        // IT2612T92-000008 (ملغي). Every approved status has the same toolbar; there is no "عدم اعتماد".
        ToolbarRule approved = ToolbarRule.of(
                Set.of(ACTION_ADD, ACTION_PRINT, ACTION_PRINT_BARCODE, ACTION_ITEMS_PRICING, ACTION_ATTACHMENTS,
                        ACTION_RECORD_SEARCH, ACTION_JOURNAL, ACTION_MENU, ACTION_EXIT, ACTION_LOG),
                Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE, ACTION_APPROVE, ACTION_CANCEL));
        return Map.of(
                DRAFT, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_PRINT, ACTION_PRINT_BARCODE, ACTION_ITEMS_PRICING,
                                ACTION_ATTACHMENTS, ACTION_RECORD_SEARCH, ACTION_APPROVE, ACTION_CANCEL, ACTION_MENU, ACTION_EXIT,
                                ACTION_LOG),
                        Set.of(ACTION_SAVE, ACTION_JOURNAL)),
                UNDER_RECEIPT, approved,
                PARTLY_RECEIVED, approved,
                CLOSED, approved,
                RETURNED, approved,
                CANCELLED, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_PRINT, ACTION_PRINT_BARCODE, ACTION_ITEMS_PRICING, ACTION_RECORD_SEARCH,
                                ACTION_MENU, ACTION_EXIT, ACTION_LOG),
                        Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE, ACTION_ATTACHMENTS, ACTION_APPROVE, ACTION_CANCEL,
                                ACTION_JOURNAL)));
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(MENU_RECEIVE_TRANSFER, MENU_TRANSFER_RETURN);
    }

    /**
     * Request (picked, downloaded) → النوع (gives the number) → optional header → البيان → the extra cells
     * of the downloaded lines. "الكمية المحولة" stays as downloaded (= المتبقي). The request is the one of
     * {@link #requestToUse} (a test that needs its own) or {@link #requestForDrafts} (made once and reused
     * while it is still approved). QC 2026-12-08: the request is downloaded first; the download reloads
     * the form ({@code /add/<request id>?origin=TransferRequest}).
     */
    @Override
    protected void fillNewDocument() {
        ApprovedRequest request = requestToUse != null ? requestToUse : requestForDrafts;
        assertTrue(request != null, "No approved request: ensureRequestForDrafts() must run before \"جديد\".");
        downloadRequest(request);
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        fillExtrasOnItemLines();
        lastRequestUsed = request;
    }

    /** Every new transfer of the shared tests: an approved request first (made or checked), then the shared steps. */
    @Override
    protected String createDocumentOrSkip(Runnable beforeSave) {
        if (requestToUse == null) {
            ensureRequestForDrafts();
        }
        return super.createDocumentOrSkip(beforeSave);
    }

    /**
     * The line cells the edit tests change: "الكمية المحولة" (typed in its own editor, as on "طلب التحويل")
     * and "البيان". Not the unit: it is the unit of the request line, and the remaining quantity is in
     * that unit. Not the cost (not typed on this screen) nor the dates ({@link StockTransferPage#lineDates()}).
     */
    @Override
    protected void editLineCells(int row) {
        page.typeLineNumber(row, TRANSFERRED_QTY, editedQuantity());
        for (Map.Entry<String, String> text : page.lineTexts().entrySet()) {
            try {
                page.setLineText(row, text.getKey(), text.getValue() + EDITED_SUFFIX);
            } catch (RuntimeException locked) {
                log.warn("Line {} {} not changed: {}", row + 1, text.getKey(), locked.getMessage());
            }
        }
        page.stopCellEditing();
    }

    /** The undo test edits a Draft it makes itself (the Drafts of QC are عكسي / إضافي transfers of receipts). */
    @Override
    protected Map<String, Object> draftForUndoTest() {
        String code = createDocumentOrSkip();
        Map<String, Object> record = page.recordWithCode(code);
        assertTrue(record != null, code + " is not returned by the API.");
        return record;
    }

    @Override
    @Test(priority = 70, groups = {"inventory", SCREEN, "add"},
            description = "\"إضافة\" on an open transfer opens a new, empty form, filled from a request and saved like \"جديد\"; kept after reopening")
    public void userCanAddNewDocumentFromOpenDocument() {
        ensureRequestForDrafts(); // before the transfer is opened: making a request leaves this screen
        super.userCanAddNewDocumentFromOpenDocument();
    }

    // =====================================================================
    // 32–39: the new transfer
    // =====================================================================

    @Test(priority = 32, groups = {"inventory", SCREEN, "new"},
            description = "New transfer: \"نوع التحويل\" is \"عادي\" and read-only, the four warehouse fields are read-only, the request can be picked")
    public void kindAndWarehousesAreLockedOnNewTransfer() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.selectedText(TRANSFER_KIND), KIND_NORMAL, "\"نوع التحويل\" of a new transfer.");
        for (String field : LOCKED_FIELDS) {
            softly.assertTrue(page.isSelectDisabled(field), "\"" + field + "\" is editable on a new transfer.");
        }
        softly.assertFalse(page.isRequestLocked(), "\"المستند المرجعي (طلب التحويل)\" cannot be picked on a new transfer.");
        softly.assertTrue(page.hasReferencePicker(REQUEST_FIELD), "\"المستند المرجعي (طلب التحويل)\" has no picker button.");
        softly.assertAll();
    }

    @Test(priority = 33, groups = {"inventory", SCREEN, "new", "lines"},
            description = "New transfer: no line and no way to add one before a request is downloaded; the form says the items come from the request; status مسودة")
    public void newTransferHasNoLineBeforeTheRequest() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.itemLineCount(), 0, "A new transfer shows item lines before any request.");
        softly.assertTrue(page.showsLinesFromRequestHint(), "The form does not say [" + LINES_FROM_REQUEST_HINT + "].");
        softly.assertEquals(page.statusLabel(), DRAFT, "Status shown on a new transfer.");
        softly.assertAll();
    }

    /**
     * "النوع" offers exactly the transfer types the system defines: the options shown are compared with the
     * lookup the form loads ({@link StockTransferPage#TYPE_LOOKUP}), not with a list written here, so an
     * 8th or 9th type added (or one removed) in the system still passes when the dropdown follows it.
     * Also: at least one type, and no option shown twice.
     */
    @Test(priority = 34, groups = {"inventory", SCREEN, "new"},
            description = "\"النوع\" offers exactly the transfer types defined in the system (OperationTypeCategory), each once")
    public void typeOffersTheTransferTypes() {
        openNewOrSkip();
        Map<String, Integer> defined = page.typesFromApi();
        List<String> shown = new ArrayList<>(page.selectOptions(TYPE_FIELD));
        shown.removeIf(o -> o.equals("جديد") || o.equals("اختر")); // the "جديد" link under the options
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(defined.isEmpty(), "The system defines no transfer type (" + StockTransferPage.TYPE_LOOKUP + ").");
        softly.assertEquals(shown.size(), new HashSet<>(shown).size(), "An option of \"النوع\" is shown twice: " + shown);
        Set<String> missing = new java.util.TreeSet<>(defined.keySet());
        missing.removeAll(shown);
        Set<String> extra = new java.util.TreeSet<>(shown);
        extra.removeAll(defined.keySet());
        softly.assertTrue(missing.isEmpty(), "Types defined in the system but not offered by \"النوع\": " + missing);
        softly.assertTrue(extra.isEmpty(), "Options of \"النوع\" that the system does not define: " + extra);
        softly.assertAll();
    }

    /**
     * Choosing "النوع" gives the number IT&lt;yyMM&gt;T&lt;id of the chosen type&gt;-nnnnnn (QC 2026-12-08:
     * "تحويل مؤكد" id 12 → IT2612T12-000024). The type is any option shown; its id comes from the system.
     */
    @Test(priority = 35, groups = {"inventory", SCREEN, "new"},
            description = "Choosing \"النوع\" gives the transfer its number: IT<yyMM>T<id of the type>-nnnnnn")
    public void typeGivesTheTransferNumber() {
        openNewOrSkip();
        Map<String, Integer> defined = page.typesFromApi();
        assertFalse(defined.isEmpty(), "The system defines no transfer type (" + StockTransferPage.TYPE_LOOKUP + ").");
        assertTrue(page.code().isBlank(), "A new transfer has a number before \"النوع\": " + page.code());
        String type = page.selectRandomOption(TYPE_FIELD, defined::containsKey);
        becomesTrue(Duration.ofSeconds(10), () -> page.code().matches(CODE_PATTERN));
        String code = page.code();
        String expectedStart = "IT" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMM")) + "T" + defined.get(type) + "-";
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(code.matches(CODE_PATTERN), "Number after \"النوع\" = " + type + ": [" + code + "].");
        softly.assertTrue(code.startsWith(expectedStart), "Number " + code + " for \"" + type + "\" (id " + defined.get(type)
                + ") does not start with " + expectedStart + ".");
        softly.assertAll();
    }

    @Test(priority = 36, groups = {"inventory", SCREEN, "new", "validation"},
            description = "A transfer with its request downloaded but no \"النوع\" is not saved: \"هذا الحقل مطلوب\" on النوع, still in Add mode")
    public void typeIsRequiredToSave() {
        ensureRequestForDrafts();
        openNewOrSkip();
        downloadRequest(requestForDrafts);
        page.setNote(uniqueNote());
        page.stopCellEditing();
        assertTrue(page.waitForActionEnabled(ACTION_SAVE), "\"حفظ\" stayed disabled with the request downloaded.");
        page.clickSave();
        Optional<DocumentForm.Toast> answer = Optional.empty();
        boolean asked = false;
        try {
            answer = form.waitForConfirmationDialogOrToast();
            asked = answer.isEmpty();
        } catch (org.openqa.selenium.TimeoutException none) {
            log.info("No dialog and no toast after \"حفظ\" without \"النوع\".");
        }
        if (asked) {
            page.cancelOpenDialog();
            fail("Save without \"النوع\" asked to confirm (it would have been saved).");
        }
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(form.fieldsWithRequiredError().contains(TYPE_FIELD),
                "\"النوع\" is not marked \"هذا الحقل مطلوب\": " + form.fieldsWithRequiredError());
        softly.assertFalse(answer.isPresent() && answer.get().isSuccess(), "Saved without \"النوع\": " + answer);
        softly.assertTrue(form.isInMode(DocumentForm.Mode.ADD), "The form left Add mode.");
        softly.assertAll();
    }

    // =====================================================================
    // 40–49: the request picker and the download
    // =====================================================================

    @Test(priority = 40, groups = {"inventory", SCREEN, "integration", "transfer-request"},
            description = "The request picker offers an approved request, not a Draft, a request transferred in full nor a cancelled one")
    public void requestPickerOffersOnlyApprovedRequests() {
        List<Map<String, Object>> requests = requestApi().findAll();
        String today = LocalDate.now().toString();
        Map<Integer, String> samples = new LinkedHashMap<>();
        for (int status : List.of(REQUEST_APPROVED, REQUEST_DRAFT, REQUEST_FULLY_TRANSFERRED, REQUEST_CANCELLED)) {
            // newest first; an approved one must not have expired (it might be left out for that reason)
            requests.stream()
                    .filter(r -> DocumentApi.intOf(r, "status") == status)
                    .filter(r -> status != REQUEST_APPROVED || DocumentApi.textOf(r, "expiryDate").compareTo(today) >= 0)
                    .max(java.util.Comparator.comparingInt(r -> DocumentApi.intOf(r, "id")))
                    .ifPresent(r -> samples.put(status, DocumentApi.textOf(r, "code")));
        }
        log.info("Requests looked for in the picker (status → number): {}", samples);
        if (samples.isEmpty()) {
            throw new SkipException("QC has no transfer request.");
        }
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        for (Map.Entry<Integer, String> sample : samples.entrySet()) {
            boolean offered = page.isRequestOffered(sample.getValue());
            boolean expected = sample.getKey() == REQUEST_APPROVED;
            softly.assertEquals(offered, expected, "Request " + sample.getValue() + " (status " + sample.getKey() + ") "
                    + (offered ? "is" : "is not") + " offered by the picker.");
        }
        softly.assertAll();
    }

    @Test(priority = 41, groups = {"inventory", SCREEN, "integration", "transfer-request", "lines"},
            description = "Download of an approved request: من = requested-from, إلى = requester (locked); its items with الكمية المطلوبة, المحولة سابقاً 0, المتبقي = المطلوبة, الكمية المحولة = المتبقي; totals row; request locked")
    public void downloadBringsTheRequestWarehousesAndLines() {
        ApprovedRequest request = createApprovedRequest();
        if (requestForDrafts == null) {
            requestForDrafts = request; // not transferred by this test: the next Drafts can use it
        }
        openNewOrSkip();
        downloadRequest(request);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.selectedText(FROM_BRANCH), request.fromBranch(), "\"من فرع\" from " + request.code() + ".");
        softly.assertEquals(page.selectedText(FROM_WAREHOUSE), request.fromWarehouse(), "\"من مخزن\" from " + request.code() + ".");
        softly.assertEquals(page.selectedText(TO_BRANCH), request.toBranch(), "\"إلى فرع\" from " + request.code() + ".");
        softly.assertEquals(page.selectedText(TO_WAREHOUSE), request.toWarehouse(), "\"إلى مخزن\" from " + request.code() + ".");
        for (String field : LOCKED_FIELDS) {
            softly.assertTrue(page.isSelectDisabled(field), "\"" + field + "\" can be changed after the download.");
        }
        softly.assertTrue(page.isRequestLocked(), "The request can still be changed after its download.");

        Map<String, BigDecimal> requested = new LinkedHashMap<>();
        BigDecimal sumRequested = BigDecimal.ZERO;
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            BigDecimal asked = page.lineNumber(row, REQUESTED_QTY);
            requested.put(item, asked);
            sumRequested = sumRequested.add(asked);
            softly.assertEquals(page.lineNumber(row, PREVIOUSLY_TRANSFERRED_QTY).compareTo(BigDecimal.ZERO), 0,
                    "\"المحولة سابقاً\" of item " + item + " from the new " + request.code() + ".");
            softly.assertEquals(page.lineNumber(row, REMAINING_QTY).compareTo(asked), 0,
                    "\"المتبقي\" of item " + item + " ≠ its \"الكمية المطلوبة\" " + asked + ".");
            softly.assertEquals(page.lineNumber(row, TRANSFERRED_QTY).compareTo(page.lineNumber(row, REMAINING_QTY)), 0,
                    "\"الكمية المحولة\" of item " + item + " is not \"المتبقي\" after the download.");
            softly.assertTrue(page.lineNumber(row, AVAILABLE_QTY).compareTo(asked) >= 0, "\"الكمية المتوفرة\" of item " + item
                    + " in " + request.fromWarehouse() + " is " + page.lineNumber(row, AVAILABLE_QTY) + ", below " + asked + ".");
        }
        softly.assertEquals(requested.keySet(), request.quantities().keySet(), "Items downloaded from " + request.code() + ".");
        for (Map.Entry<String, BigDecimal> line : request.quantities().entrySet()) {
            BigDecimal got = requested.get(line.getKey());
            softly.assertTrue(got != null && got.compareTo(line.getValue()) == 0, "\"الكمية المطلوبة\" of item "
                    + line.getKey() + " is " + got + ", the request asks " + line.getValue() + ".");
        }
        softly.assertEquals(number(page.linesFooterText(REQUESTED_QTY)).compareTo(sumRequested), 0,
                "Totals row \"الكمية المطلوبة\" [" + page.linesFooterText(REQUESTED_QTY) + "], lines " + sumRequested + ".");
        softly.assertEquals(number(page.linesFooterText(TRANSFERRED_QTY)).compareTo(sumRequested), 0,
                "Totals row \"الكمية المحولة\" [" + page.linesFooterText(TRANSFERRED_QTY) + "], lines " + sumRequested + ".");
        softly.assertAll();
    }

    @Test(priority = 42, groups = {"inventory", SCREEN, "validation", "lines"},
            description = "\"الكمية المحولة\" above \"المتبقي\" is refused on save (\"الكمية المحولة يجب ألا تزيد عن المتبقي في الطلب\"); nothing is saved")
    public void quantityAboveRemainingIsRefused() {
        ensureRequestForDrafts();
        openNewOrSkip();
        downloadRequest(requestForDrafts);
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        String note = uniqueNote();
        page.setNote(note);
        int row = firstItemRow();
        assertTrue(row >= 0, "The request " + requestForDrafts.code() + " brought no line.");
        BigDecimal above = page.lineNumber(row, REMAINING_QTY).add(BigDecimal.ONE);
        page.typeLineNumber(row, TRANSFERRED_QTY, above.toPlainString());
        page.stopCellEditing();
        page.clickSave();
        Optional<DocumentForm.Toast> answer = form.waitForConfirmationDialogOrToast();
        if (answer.isEmpty()) {
            page.cancelOpenDialog();
            fail("A line with \"الكمية المحولة\" " + above + " above \"المتبقي\" was accepted (the save asked to confirm).");
        }
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(answer.get().isError(), "The save was not refused: " + answer.get());
        softly.assertTrue(answer.get().fullText().contains(ABOVE_REMAINING_MESSAGE), "Refusal message: " + answer.get());
        softly.assertTrue(form.isInMode(DocumentForm.Mode.ADD), "The form left Add mode.");
        softly.assertTrue(page.api().find(r -> note.equals(String.valueOf(r.get("note")))).isEmpty(),
                "A transfer with \"البيان\" " + note + " was saved.");
        softly.assertAll();
    }

    @Test(priority = 43, groups = {"inventory", SCREEN, "lines"},
            description = "A downloaded line set to \"الكمية المحولة\" 0 is not saved; the other lines are")
    public void zeroQuantityLineIsNotSaved() {
        List<String> kept = new ArrayList<>();
        String[] dropped = new String[1];
        String code = createDocumentOrSkip(() -> {
            int row = firstItemRow();
            assertTrue(page.itemLineCount() >= 2, "The request brought fewer than 2 lines.");
            dropped[0] = page.lineText(row, "code");
            page.typeLineNumber(row, TRANSFERRED_QTY, "0");
            page.stopCellEditing();
            page.transferredQuantities().keySet().stream().filter(item -> !item.equals(dropped[0])).forEach(kept::add);
        });
        page.reopenFromList();
        page.waitForGridToSettle();
        Set<String> saved = page.transferredQuantities().keySet();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(saved.contains(dropped[0]), "The line of item " + dropped[0] + " with 0 is saved in " + code + ".");
        softly.assertEquals(new HashSet<>(saved), new HashSet<>(kept), "Lines saved in " + code + ".");
        softly.assertAll();
    }

    @Test(priority = 44, groups = {"inventory", SCREEN, "integration", "transfer-request"},
            description = "A saved transfer shows its request in \"المستند المرجعي (طلب التحويل)\" (QC 2026-12-08: empty)")
    public void savedTransferShowsItsRequest() {
        String code = createDocumentOrSkip();
        String request = lastRequestUsed.code();
        page.reopenFromList();
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> !page.requestShown().isBlank());
        Map<String, Object> record = page.recordWithCode(code);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.requestShown(), request, "\"المستند المرجعي (طلب التحويل)\" of the saved " + code + ".");
        softly.assertEquals(record == null ? null : DocumentApi.textOf(record, "referenceDocument"), request,
                "\"referenceDocument\" of " + code + " in the list (API).");
        softly.assertAll();
    }

    @Test(priority = 45, groups = {"inventory", SCREEN, "calculation"},
            description = "Every line of a transfer: \"المتبقي\" = الكمية المطلوبة − المحولة سابقاً")
    public void remainingIsRequestedMinusPreviouslyTransferred() {
        openRandomOrSkip(r -> DocumentApi.intOf(r, TRANSFER_KIND) == 1);
        page.waitForGridToSettle();
        int lines = page.lineCount();
        if (lines == 0) {
            throw new SkipException(page.code() + " has no line.");
        }
        SoftAssert softly = new SoftAssert();
        for (int row = 0; row < lines; row++) {
            if (page.lineText(row, "code").isEmpty()) {
                continue;
            }
            BigDecimal expected = page.lineNumber(row, REQUESTED_QTY).subtract(page.lineNumber(row, PREVIOUSLY_TRANSFERRED_QTY));
            softly.assertEquals(page.lineNumber(row, REMAINING_QTY).compareTo(expected), 0,
                    "Line " + (row + 1) + " of " + page.code() + ": المتبقي ≠ " + expected + ".");
        }
        softly.assertAll();
    }

    // =====================================================================
    // 50–59: transfers of a request
    // =====================================================================

    @Test(priority = 50, groups = {"inventory", SCREEN, "approve"},
            description = "An approved transfer (transferCycleStatus 1) shows «معتمد – تحت الاستلام», its approval date and its lines")
    public void approvedTransferShowsStatusAndLines() {
        page.openRandomWithStatus(STATUS_UNDER_RECEIPT).orElseThrow(() -> new SkipException("QC has no transfer «معتمد – تحت الاستلام»."));
        String code = page.waitForCode();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(waitUntilEquals(page::statusLabel, UNDER_RECEIPT), UNDER_RECEIPT, "Status shown on the approved " + code + ".");
        softly.assertFalse(page.approvalDate().isEmpty(), "The approved " + code + " shows no approval date.");
        softly.assertTrue(page.itemLineCount() > 0, "The approved " + code + " shows no line.");
        softly.assertAll();
    }

    @Test(priority = 51, groups = {"inventory", SCREEN, "integration", "transfer-request", "approve"},
            description = "Partial transfer: 1 of each item approved → the request is still offered; its next download shows المحولة سابقاً 1 and المتبقي = المطلوبة − 1")
    public void partialTransferKeepsTheRequestOpen() {
        ApprovedRequest request = createApprovedRequest();
        String code = createTransferOf(request, () -> {
            for (int row = 0; row < page.lineCount(); row++) {
                if (!page.lineText(row, "code").isEmpty()) {
                    page.typeLineNumber(row, TRANSFERRED_QTY, "1");
                }
            }
            page.stopCellEditing();
        });
        approveOpenTransfer(code);

        Map<String, Object> requestRecord = requestApi().byCode(request.code());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(requestRecord, "Request " + request.code() + " is not in the API.");
        if (requestRecord != null) {
            softly.assertNotEquals(DocumentApi.intOf(requestRecord, "status"), REQUEST_FULLY_TRANSFERRED,
                    "Request " + request.code() + " is \"منفذ بالكامل\" after a partial transfer.");
            softly.assertEquals(number(DocumentApi.textOf(requestRecord, "totalTransferredQty")).compareTo(
                    BigDecimal.valueOf(request.quantities().size())), 0, "\"المحول\" of " + request.code() + " after " + code + ".");
        }
        backToScreen(); // the approved transfer is still open: "جديد" is on the list only (QC run 2026-12-08 19:03: skipped)
        openNewOrSkip();
        softly.assertTrue(page.isRequestOffered(request.code()), "Request " + request.code()
                + " is no longer offered after the partial transfer " + code + ".");
        downloadRequest(request);
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            BigDecimal asked = request.quantities().getOrDefault(item, BigDecimal.ZERO);
            softly.assertEquals(page.lineNumber(row, PREVIOUSLY_TRANSFERRED_QTY).compareTo(BigDecimal.ONE), 0,
                    "\"المحولة سابقاً\" of item " + item + " after " + code + ".");
            softly.assertEquals(page.lineNumber(row, REMAINING_QTY).compareTo(asked.subtract(BigDecimal.ONE)), 0,
                    "\"المتبقي\" of item " + item + " after " + code + " (asked " + asked + ").");
        }
        softly.assertAll();
    }

    @Test(priority = 52, groups = {"inventory", SCREEN, "integration", "transfer-request", "approve"},
            description = "Full transfer: the whole request approved → the request is \"منفذ بالكامل\" (المحول = المطلوب) and no longer offered")
    public void fullTransferClosesTheRequest() {
        ApprovedRequest request = createApprovedRequest();
        String code = createTransferOf(request, () -> { });
        approveOpenTransfer(code);

        BigDecimal asked = request.quantities().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        SoftAssert softly = new SoftAssert();
        becomesTrue(Duration.ofSeconds(10), () -> {
            Map<String, Object> r = requestApi().byCode(request.code());
            return r != null && DocumentApi.intOf(r, "status") == REQUEST_FULLY_TRANSFERRED;
        });
        Map<String, Object> requestRecord = requestApi().byCode(request.code());
        softly.assertNotNull(requestRecord, "Request " + request.code() + " is not in the API.");
        if (requestRecord != null) {
            softly.assertEquals(DocumentApi.intOf(requestRecord, "status"), REQUEST_FULLY_TRANSFERRED,
                    "Status of " + request.code() + " after the full transfer " + code + ".");
            softly.assertEquals(number(DocumentApi.textOf(requestRecord, "totalTransferredQty")).compareTo(asked), 0,
                    "\"المحول\" of " + request.code() + " after " + code + " (asked " + asked + ").");
        }
        backToScreen(); // the approved transfer is still open: "جديد" is on the list only (QC run 2026-12-08 19:03: skipped)
        openNewOrSkip();
        softly.assertFalse(page.isRequestOffered(request.code()), "Request " + request.code()
                + " is still offered after the full transfer " + code + ".");
        softly.assertAll();
    }

    /**
     * Partial transfers of 1 per item, approved one after the other, until "المتبقي" of every item is 0
     * (QC request 2026-12-08). Request {@link #REQUEST_QUANTITIES} (2 / 3 / 4) → 4 rounds. Each round:
     * <ul>
     *     <li>the request is still offered and its download shows, per item, "المحولة سابقاً" = what the
     *     earlier rounds transferred and "المتبقي" = المطلوبة − المحولة سابقاً;</li>
     *     <li>1 is transferred of every item whose "المتبقي" is above 0 (an item already transferred in full
     *     keeps its 0, and a 0 line is not saved);</li>
     *     <li>after the approval, "المحول" of the request = everything transferred so far, and the request
     *     is not "منفذ بالكامل" while something remains.</li>
     * </ul>
     * At the end the request is "منفذ بالكامل" (المحول = المطلوب) and the picker no longer offers it.
     */
    @Test(priority = 53, groups = {"inventory", SCREEN, "integration", "transfer-request", "approve"},
            description = "Partial transfers of 1 per item, approved one after the other until المتبقي of every item is 0: each download shows المحولة سابقاً / المتبقي so far; at the end the request is منفذ بالكامل and no longer offered")
    public void partialTransfersUntilNothingRemains() {
        ApprovedRequest request = createApprovedRequest();
        Map<String, BigDecimal> done = new LinkedHashMap<>();
        request.quantities().keySet().forEach(item -> done.put(item, BigDecimal.ZERO));
        BigDecimal totalAsked = request.quantities().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        int maxRounds = request.quantities().values().stream().mapToInt(BigDecimal::intValue).max().orElse(0);
        SoftAssert softly = new SoftAssert();
        List<String> transfers = new ArrayList<>();

        for (int round = 1; remainingOf(request, done).compareTo(BigDecimal.ZERO) > 0; round++) {
            assertTrue(round <= maxRounds, "Request " + request.code() + " still has " + remainingOf(request, done)
                    + " to transfer after " + maxRounds + " rounds " + transfers + ".");
            int r = round;
            Map<String, BigDecimal> sentNow = new LinkedHashMap<>();
            backToScreen(); // "جديد" is on the list only
            String code = createTransferOf(request, () -> {
                for (int row = 0; row < page.lineCount(); row++) {
                    String item = page.lineText(row, "code");
                    if (item.isEmpty()) {
                        continue;
                    }
                    BigDecimal asked = request.quantities().getOrDefault(item, BigDecimal.ZERO);
                    BigDecimal before = done.getOrDefault(item, BigDecimal.ZERO);
                    BigDecimal remaining = page.lineNumber(row, REMAINING_QTY);
                    softly.assertEquals(page.lineNumber(row, PREVIOUSLY_TRANSFERRED_QTY).compareTo(before), 0,
                            "Round " + r + ", item " + item + ": \"المحولة سابقاً\" " + page.lineNumber(row, PREVIOUSLY_TRANSFERRED_QTY)
                                    + ", transferred so far " + before + ".");
                    softly.assertEquals(remaining.compareTo(asked.subtract(before)), 0, "Round " + r + ", item " + item
                            + ": \"المتبقي\" " + remaining + ", expected " + asked + " − " + before + ".");
                    if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                        page.typeLineNumber(row, TRANSFERRED_QTY, "1");
                        sentNow.put(item, BigDecimal.ONE);
                    } else {
                        page.typeLineNumber(row, TRANSFERRED_QTY, "0"); // transferred in full: nothing more
                    }
                }
                page.stopCellEditing();
                log.info("Round {} of {}: 1 of {} (done before: {})", r, request.code(), sentNow.keySet(), done);
            });
            approveOpenTransfer(code);
            transfers.add(code);
            sentNow.forEach((item, qty) -> done.merge(item, qty, BigDecimal::add));

            BigDecimal transferredSoFar = done.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            boolean finished = remainingOf(request, done).compareTo(BigDecimal.ZERO) == 0;
            if (finished) {
                becomesTrue(Duration.ofSeconds(10), () -> {
                    Map<String, Object> rec = requestApi().byCode(request.code());
                    return rec != null && DocumentApi.intOf(rec, "status") == REQUEST_FULLY_TRANSFERRED;
                });
            }
            Map<String, Object> requestRecord = requestApi().byCode(request.code());
            softly.assertNotNull(requestRecord, "Request " + request.code() + " is not in the API (round " + r + ").");
            if (requestRecord != null) {
                softly.assertEquals(number(DocumentApi.textOf(requestRecord, "totalTransferredQty")).compareTo(transferredSoFar), 0,
                        "Round " + r + " (" + code + "): \"المحول\" of " + request.code() + " is "
                                + DocumentApi.textOf(requestRecord, "totalTransferredQty") + ", transferred so far " + transferredSoFar + ".");
                int status = DocumentApi.intOf(requestRecord, "status");
                if (finished) {
                    softly.assertEquals(status, REQUEST_FULLY_TRANSFERRED, "Status of " + request.code() + " after the last round "
                            + r + " (" + code + ").");
                } else {
                    softly.assertNotEquals(status, REQUEST_FULLY_TRANSFERRED, "Request " + request.code()
                            + " is \"منفذ بالكامل\" after round " + r + " (" + code + ") although " + remainingOf(request, done) + " remains.");
                }
            }
            log.info("Round {} done ({}): transferred {} of {} → remaining {}", r, code, transferredSoFar, totalAsked,
                    remainingOf(request, done));
        }

        backToScreen();
        openNewOrSkip();
        softly.assertFalse(page.isRequestOffered(request.code()), "Request " + request.code() + " is still offered after "
                + transfers.size() + " transfers " + transfers + " took everything.");
        log.info("Request {} transferred in full in {} round(s): {}", request.code(), transfers.size(), transfers);
        softly.assertAll();
    }

    /** What is left to transfer of {@code request} once {@code done} is transferred (sum over the items). */
    private static BigDecimal remainingOf(ApprovedRequest request, Map<String, BigDecimal> done) {
        return request.quantities().entrySet().stream()
                .map(e -> e.getValue().subtract(done.getOrDefault(e.getKey(), BigDecimal.ZERO)).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    // =====================================================================
    // 60–69: "⋮" (استلام التحويل المخزني، مرتجع تحويل)
    // =====================================================================

    @Test(priority = 60, groups = {"inventory", SCREEN, "menu"},
            description = "Draft transfer: \"استلام التحويل المخزني\" and \"مرتجع تحويل\" are disabled")
    public void receiveAndReturnAreDisabledOnDraft() {
        page.openRandomWithStatus(STATUS_DRAFT).orElseThrow(() -> new SkipException("QC has no Draft transfer."));
        assertMenuItems(false, page.waitForCode() + " [" + DRAFT + "]");
    }

    @Test(priority = 61, groups = {"inventory", SCREEN, "menu"},
            description = "Transfer «معتمد – تحت الاستلام»: \"استلام التحويل المخزني\" and \"مرتجع تحويل\" are enabled")
    public void receiveAndReturnAreEnabledUnderReceipt() {
        page.openRandomWithStatus(STATUS_UNDER_RECEIPT)
                .orElseThrow(() -> new SkipException("QC has no transfer «معتمد – تحت الاستلام»."));
        assertMenuItems(true, page.waitForCode() + " [" + UNDER_RECEIPT + "]");
    }

    @Test(priority = 62, groups = {"inventory", SCREEN, "menu"},
            description = "Closed (مغلق) and cancelled (ملغي) transfers: \"استلام التحويل المخزني\" and \"مرتجع تحويل\" are disabled")
    public void receiveAndReturnAreDisabledWhenClosedOrCancelled() {
        int checked = 0;
        for (int status : List.of(STATUS_CLOSED, STATUS_CANCELLED)) {
            if (page.recordsWithStatus(status).isEmpty()) {
                log.info("QC has no transfer [{}].", page.statusLabels().get(status));
                continue;
            }
            backToScreen();
            page.openRandomWithStatus(status).orElseThrow();
            assertMenuItems(false, page.waitForCode() + " [" + page.statusLabels().get(status) + "]");
            checked++;
        }
        if (checked == 0) {
            throw new SkipException("QC has no closed and no cancelled transfer.");
        }
    }

    @Test(priority = 63, groups = {"inventory", SCREEN, "menu", "integration", "transfer-receipt"},
            description = "\"⋮ → استلام التحويل المخزني\" opens a new \"استلام التحويل\" of this transfer: its number, both warehouses, its items and quantities (not saved)")
    public void receiveOpensTransferReceiptOfTheTransfer() {
        Map<String, Object> record = page.openRandomWithStatus(STATUS_UNDER_RECEIPT)
                .orElseThrow(() -> new SkipException("QC has no transfer «معتمد – تحت الاستلام»."));
        String code = page.waitForCode();
        page.waitForGridToSettle();
        String from = page.selectedText(FROM_WAREHOUSE);
        String to = page.selectedText(TO_WAREHOUSE);
        Map<String, BigDecimal> transferred = page.transferredQuantities();
        page.clickMenuItem(MENU_RECEIVE_TRANSFER);
        waitUntil("the new transfer receipt", Duration.ofSeconds(20),
                () -> driver.getCurrentUrl().contains(InventoryScreen.TRANSFER_RECEIPT.path() + "/add"));

        TransferReceiptPage receipt = new TransferReceiptPage(driver);
        receipt.waitForFormReady();
        becomesTrue(Duration.ofSeconds(15), () -> !receipt.textValue(TransferReceiptPage.TRANSFER_FIELD).isBlank()
                && receipt.itemLineCount() > 0);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(driver.getCurrentUrl().contains("transferId=" + DocumentApi.intOf(record, "id")),
                "The receipt was not opened for transfer id " + record.get("id") + ": " + driver.getCurrentUrl());
        softly.assertEquals(receipt.textValue(TransferReceiptPage.TRANSFER_FIELD).trim(), code,
                "\"المستند المرجعي (رقم التحويل)\" of the receipt.");
        softly.assertEquals(receipt.selectedText(FROM_WAREHOUSE), from, "\"من مخزن\" of the receipt of " + code + ".");
        softly.assertEquals(receipt.selectedText(TO_WAREHOUSE), to, "\"إلى مخزن\" of the receipt of " + code + ".");
        Map<String, BigDecimal> offered = new LinkedHashMap<>();
        for (int row = 0; row < receipt.lineCount(); row++) {
            String item = receipt.lineText(row, "code");
            if (!item.isEmpty()) {
                offered.put(item, receipt.lineNumber(row, "transferredQty"));
            }
        }
        softly.assertEquals(offered.keySet(), transferred.keySet(), "Items of the receipt of " + code + ".");
        for (Map.Entry<String, BigDecimal> line : transferred.entrySet()) {
            BigDecimal got = offered.get(line.getKey());
            softly.assertTrue(got != null && got.compareTo(line.getValue()) == 0, "\"الكمية المحولة\" of item " + line.getKey()
                    + " in the receipt is " + got + ", the transfer " + code + " has " + line.getValue() + ".");
        }
        log.info("Transfer receipt of {} left unsaved: {}", code, driver.getCurrentUrl());
        softly.assertAll();
    }

    @Test(priority = 64, groups = {"inventory", SCREEN, "menu", "return"},
            description = "\"⋮ → مرتجع تحويل\" asks first (a Draft «مرتجع» with the whole pending quantity); \"إلغاء\" makes nothing")
    public void transferReturnAsksFirstAndCancelMakesNothing() {
        page.openRandomWithStatus(STATUS_UNDER_RECEIPT)
                .orElseThrow(() -> new SkipException("QC has no transfer «معتمد – تحت الاستلام»."));
        String code = page.waitForCode();
        int returnsBefore = returnsOf(code).size();
        page.clickMenuItem(MENU_TRANSFER_RETURN);
        waitUntil("the question of \"مرتجع تحويل\"", Duration.ofSeconds(10), page::isDialogOpen);
        String question = page.openDialogText();
        page.cancelOpenDialog();
        pause(2000);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(question.contains(RETURN_QUESTION), "Question of \"مرتجع تحويل\": [" + question + "].");
        softly.assertEquals(returnsOf(code).size(), returnsBefore, "\"إلغاء\" made a return of " + code + ".");
        softly.assertEquals(page.statusLabel(), UNDER_RECEIPT, "Status of " + code + " after \"إلغاء\".");
        softly.assertAll();
    }

    @Test(priority = 65, groups = {"inventory", SCREEN, "menu", "return", "integration"},
            description = "\"⋮ → مرتجع تحويل\" → \"نعم\": a Draft «مرتجع» of the transfer with its items and quantities; once approved, the transfer is \"مرتجع\"")
    public void transferReturnMakesADraftReturn() {
        ApprovedRequest request = createApprovedRequest();
        String code = createTransferOf(request, () -> { });
        Map<String, BigDecimal> transferred = page.transferredQuantities();
        approveOpenTransfer(code);

        requireEnabled(ACTION_MENU, code);
        page.clickMenuItem(MENU_TRANSFER_RETURN);
        page.confirmDialog();
        waitUntil("the return of " + code + " in the API", Duration.ofSeconds(20), () -> !returnsOf(code).isEmpty());
        List<Map<String, Object>> returns = returnsOf(code);
        assertEquals(returns.size(), 1, "Returns of " + code + ": " + returns);
        Map<String, Object> returned = returns.get(0);
        String returnCode = DocumentApi.textOf(returned, "code");

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.statusCode(returned), STATUS_DRAFT, "Status of the return " + returnCode + " of " + code + ".");
        backToScreen();
        page.searchList(returnCode);
        page.openFromListByCode(returnCode);
        page.waitForDocumentLoaded();
        page.waitForGridToSettle();
        softly.assertEquals(page.selectedText(TRANSFER_KIND), TRANSFER_KINDS.get(4), "\"نوع التحويل\" of " + returnCode + ".");
        softly.assertEquals(page.statusLabel(), DRAFT, "Status shown on " + returnCode + ".");
        Map<String, BigDecimal> back = page.transferredQuantities();
        softly.assertEquals(back.keySet(), transferred.keySet(), "Items of the return " + returnCode + " of " + code + ".");
        for (Map.Entry<String, BigDecimal> line : transferred.entrySet()) {
            BigDecimal got = back.get(line.getKey());
            softly.assertTrue(got != null && got.compareTo(line.getValue()) == 0, "Quantity of item " + line.getKey()
                    + " in " + returnCode + " is " + got + ", " + code + " transferred " + line.getValue() + ".");
        }

        approveOpenTransferAs(returnCode, null);
        becomesTrue(Duration.ofSeconds(10), () -> {
            Map<String, Object> r = page.recordWithCode(code);
            return r != null && page.statusCode(r) == STATUS_RETURNED;
        });
        Map<String, Object> original = page.recordWithCode(code);
        Object originalStatus = original == null ? "not in the API" : Integer.valueOf(page.statusCode(original));
        softly.assertEquals(originalStatus, Integer.valueOf(STATUS_RETURNED),
                "Status of " + code + " once its return " + returnCode + " is approved.");
        softly.assertAll();
    }

    // ----- more shared tests (QC request 2026-11-26) -----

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
            description = "Group the list by status: each group holds its status only and matches the API count (QC 2026-12-08: the group rows show no status name)")
    public void userCanFilterListByStatus() {
        super.userCanFilterListByStatus();
    }

    // =====================================================================
    // 80+: list rules
    // =====================================================================

    @Test(priority = 80, groups = {"inventory", SCREEN, "list"},
            description = "The list's \"النوع\" of every transfer on the page is its transferKind: عادي / عكسي / إضافي / مرتجع")
    public void listShowsTheTransferKind() {
        requireRows();
        page.waitForListReady();
        Map<String, String> shown = page.listColumnByCode(TRANSFER_KIND);
        if (shown.isEmpty()) {
            throw new SkipException("No list row was read.");
        }
        SoftAssert softly = new SoftAssert();
        for (Map.Entry<String, String> row : shown.entrySet()) {
            Map<String, Object> record = page.recordWithCode(row.getKey());
            softly.assertNotNull(record, row.getKey() + " is listed but not returned by the API.");
            if (record != null) {
                softly.assertEquals(row.getValue(), TRANSFER_KINDS.get(DocumentApi.intOf(record, TRANSFER_KIND)),
                        "\"النوع\" of " + row.getKey() + " (transferKind " + record.get(TRANSFER_KIND) + ").");
            }
        }
        softly.assertAll();
    }

    @Test(priority = 81, groups = {"inventory", SCREEN, "list", "api"},
            description = "Reference of every transfer by its kind: عادي → a request TR-, عكسي / إضافي → a receipt INTREC, مرتجع → a transfer IT")
    public void referenceDocumentMatchesTheTransferKind() {
        List<Map<String, Object>> records = page.listRecords();
        if (records.isEmpty()) {
            throw new SkipException("QC has no transfer.");
        }
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> record : records) {
            int kind = DocumentApi.intOf(record, TRANSFER_KIND);
            String reference = DocumentApi.textOf(record, "referenceDocument");
            String code = DocumentApi.textOf(record, "code");
            softly.assertTrue(TRANSFER_KINDS.containsKey(kind), code + " has an unknown transferKind " + kind + ".");
            String expectedStart = switch (kind) {
                case 1 -> "TR-";
                case 2, 3 -> "INTREC";
                case 4 -> "IT";
                default -> "";
            };
            softly.assertTrue(!expectedStart.isEmpty() && reference.startsWith(expectedStart), code + " ("
                    + TRANSFER_KINDS.get(kind) + ") refers to [" + reference + "], expected " + expectedStart + "….");
            if (kind == 1) {
                softly.assertTrue(DocumentApi.intOf(record, "transferRequestId") > 0, code + " has no transferRequestId.");
            }
        }
        softly.assertAll();
    }

    @Test(priority = 82, groups = {"inventory", SCREEN, "list"},
            description = "An old transfer without \"النوع\" (transferKind empty, e.g. IT2608T11-000001) is not listed: the list searched by its number shows nothing")
    public void transferWithoutKindIsNotListed() {
        List<Map<String, Object>> old = page.api().findAllUnfiltered().stream()
                .filter(r -> DocumentApi.intOf(r, TRANSFER_KIND) < 1).toList();
        if (old.isEmpty()) {
            throw new SkipException("QC has no transfer without \"النوع\".");
        }
        String code = DocumentApi.textOf(old.get(new java.util.Random().nextInt(old.size())), "code");
        page.waitForListReady();
        page.searchList(code);
        page.waitForGridToSettle();
        pause(1000);
        assertFalse(page.visibleListCodes().contains(code), code + " (no \"النوع\") is listed: " + page.visibleListCodes());
    }

    // =====================================================================
    // Test data: the approved supply order and transfer requests are made by TransferChainBaseTest
    // (QC request 2026-12-08: the tests make their own requests)
    // =====================================================================

    /** The request the Drafts of the shared tests are made from, while it is approved; {@code null} until made. */
    private ApprovedRequest requestForDrafts;
    /** Set by a test that makes its transfer from a request of its own ({@link #createTransferOf}). */
    private ApprovedRequest requestToUse;
    /** The request of the last transfer filled by {@link #fillNewDocument()}. */
    private ApprovedRequest lastRequestUsed;

    /** {@link #requestForDrafts} made (or made again when it is no longer approved). Leaves the transfer list open. */
    private void ensureRequestForDrafts() {
        if (requestForDrafts != null) {
            Map<String, Object> record = requestApi().byCode(requestForDrafts.code());
            if (record == null || DocumentApi.intOf(record, "status") != REQUEST_APPROVED) {
                log.info("Request {} is no longer approved (status {}) → a new one.", requestForDrafts.code(),
                        record == null ? "?" : record.get("status"));
                requestForDrafts = null;
            }
        }
        if (requestForDrafts == null) {
            requestForDrafts = createApprovedRequest();
        }
    }

    /** A new transfer of {@code request}, {@code beforeSave} run once it is filled; saved as a Draft and left open. */
    private String createTransferOf(ApprovedRequest request, Runnable beforeSave) {
        requestToUse = request;
        try {
            return createDocumentOrSkip(beforeSave);
        } finally {
            requestToUse = null;
        }
    }

    /** Picks {@code request} in "المستند المرجعي (طلب التحويل)" and downloads it; FAILS when it is not offered or brings no line. */
    private void downloadRequest(ApprovedRequest request) {
        String picked = page.pickReference(REQUEST_FIELD, request.code());
        if (!request.code().equals(picked)) {
            if (request == requestForDrafts) {
                requestForDrafts = null; // the next test makes a new one
            }
            fail("The approved request " + request.code() + " is not offered in \"المستند المرجعي (طلب التحويل)\" (picked ["
                    + picked + "]).");
        }
        becomesTrue(Duration.ofSeconds(10), () -> !page.selectedText(FROM_WAREHOUSE).isBlank() && page.itemLineCount() > 0);
        assertTrue(page.itemLineCount() > 0, "Request " + request.code() + " brought no line.");
        log.info("Request {} downloaded: {} → {}, lines {}", request.code(), page.selectedText(FROM_WAREHOUSE),
                page.selectedText(TO_WAREHOUSE), page.transferredQuantities());
    }

    /** "اعتماد" on the open transfer {@code code}, then reopened: «معتمد – تحت الاستلام» with today's approval date. */
    private void approveOpenTransfer(String code) {
        approveOpenTransferAs(code, UNDER_RECEIPT);
    }

    /** "اعتماد" on the open transfer {@code code}; {@code expected} = status after reopening (null: not checked). */
    private void approveOpenTransferAs(String code, String expected) {
        requireEnabled(ACTION_APPROVE, code);
        ActionOutcome outcome = performAndRecord(form, "approv", () -> {
            page.clickApproveOrDisapprove();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("approv"), "Approving " + code + " was refused: " + outcome);
        page.reopenFromList();
        if (expected != null) {
            assertEquals(waitUntilEquals(page::statusLabel, expected), expected, "Status of " + code + " after approval.");
        }
        log.info("{} approved [{}].", code, page.statusLabel());
    }

    /** "مرتجع" transfers (transferKind 4) of transfer {@code code}, from the API. */
    private List<Map<String, Object>> returnsOf(String code) {
        return page.api().find(r -> DocumentApi.intOf(r, TRANSFER_KIND) == 4
                && code.equals(DocumentApi.textOf(r, "referenceDocument")));
    }

    /** Both "⋮" items are enabled ({@code enabled}) or disabled on the open transfer. */
    private void assertMenuItems(boolean enabled, String what) {
        Map<String, Boolean> items = page.menuItemStates();
        SoftAssert softly = new SoftAssert();
        for (String item : List.of(MENU_RECEIVE_TRANSFER, MENU_TRANSFER_RETURN)) {
            softly.assertEquals(items.get(item), Boolean.valueOf(enabled), "\"" + item + "\" on " + what + ": " + items);
        }
        softly.assertAll();
    }

}
