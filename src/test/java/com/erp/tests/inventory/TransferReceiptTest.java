package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.base.TransferChainBaseTest;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.StockTransferPage;
import com.erp.automation.pages.inventory.TransferReceiptPage;
import com.erp.automation.pages.inventory.TransferReceiptPage.Difference;
import com.erp.automation.pages.inventory.InventoryDocumentPage.OfferedReferences;
import com.erp.automation.ui.DocumentApi;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static com.erp.automation.pages.inventory.TransferReceiptPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * استلام التحويل (المخزون → العمليات → التحويل المخزني → استلام التحويل).
 *
 * <p>A receipt is made from an approved transfer «معتمد – تحت الاستلام» / «مستلم جزئياً» ("المستند المرجعي
 * (رقم التحويل)*" → ⬇): the warehouses and the items come from the transfer. Shared tests:
 * {@link InventoryDocumentBaseTest}. Screen facts: {@link TransferReceiptPage}.</p>
 *
 * <p>Review of 2026-12-09 (QC checked in the browser and the API), what changed:</p>
 * <ul>
 *     <li>test data: every receipt is made from a transfer the tests make and approve themselves
 *     ({@link TransferChainBaseTest}: أمر توريد → طلب تحويل → تحويل مخزني على طلب). Before, a random transfer
 *     of QC was received, so each run used up the transfers «تحت الاستلام» of QC, and the approval tests
 *     changed other people's data;</li>
 *     <li>the new receipt was filled in the wrong order: "النوع" first, then the download — which reloads
 *     the form ({@code /add/<transfer id>?origin=InternalTransfer}) and empties "النوع". Now download first;</li>
 *     <li>{@code differenceIsTransferredMinusReceived} expected "الفارق" = المحولة − المستلمة سابقاً − المستلمة
 *     الآن with its sign, but the screen shows the size and the kind: "1 (زيادة)", "2 (عجز)". Replaced by
 *     {@link #differenceFollowsTheReceivedQuantity()} and {@link #savedReceiptShowsTheDifferenceOfItsLines()}
 *     (2026-12-10: edits "الكمية المستلمة الآن" of its own Draft and checks "الفارق" on screen and in the API);</li>
 *     <li>{@code userCanCancelDraft} is declared (a Draft has "إلغاء"); {@code userCanCreateDocumentFromExcel}
 *     is not (no "⋮" on this screen, so no "الاستيراد من Excel"); the toolbar rules cover مسودة / معتمد / ملغي;</li>
 *     <li>new cases: the new form, "النوع" and its number, the picker, the download, "الفارق" and the totals
 *     row while typing, full / partial / two / excess receipts and what they do to the transfer, and the API
 *     rules of the receipts of a transfer.</li>
 * </ul>
 *
 * <p>Expected to FAIL until fixed in the application (QC 2026-12-09):</p>
 * <ul>
 *     <li>the shared {@code userCanDeleteDraft}: "حذف" is enabled on a Draft but refused, «لايمكن حذف استلام
 *     مخزني» (INTREC2612T102-000005) — delete must work, or be disabled;</li>
 *     <li>{@link #receiptShowsTheTransferDate()}: "تاريخ التحويل" stays empty (new and saved receipts);</li>
 *     <li>{@link #totalsRowFollowsTheReceivedQuantity()}: the totals row "الإجمالي" keeps the old sum after
 *     "الكمية المستلمة الآن" is changed (20.00 for a line of 30, a saved 30.00 for a line of 10);</li>
 *     <li>{@link #secondReceiptLeavesTheFirstOneAsItWas()} and {@link #receiptLinesKeepWhatWasReceivedBefore()}:
 *     "كميات تم استلامها سابقاً" of an approved receipt
 *     counts the LATER receipts of the same transfer (INTREC2612T102-000003, the first receipt of
 *     IT2612T92-000020, shows 1 = what INTREC2612T102-000004 received after it), so it shows "1 (عجز)"
 *     while its saved {@code differenceQty} is 2.</li>
 * </ul>
 *
 * <p>Priorities: 1–14 list, navigation and new form (shared), 15–30 life cycle (shared), 32–39 new form,
 * 40–49 picker, download and the lines, 50–59 receipts of a transfer, 70–77 toolbar actions, attachments,
 * list (shared), 80+ API rules.</p>
 */
public class TransferReceiptTest extends TransferChainBaseTest<TransferReceiptPage> {

    @Override
    protected TransferReceiptPage createPage() {
        return new TransferReceiptPage(driver);
    }

    private static final String SCREEN = "transfer-receipt";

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
            description = "Create a receipt of an approved transfer (transfer downloaded + النوع): saved, number given, Draft, in the API")
    public void userCanCreateDocument() {
        super.userCanCreateDocument();
    }

    /**
     * EVERY header field (label → value shown) and EVERY cell of every line, read right before "حفظ", are
     * the same after save and reopening from the list (the shared test compared "النوع" and "item ×
     * quantity" only).
     */
    @Override
    @Test(priority = 16, groups = {"inventory", SCREEN, "create", "lines"},
            description = "A new receipt shows exactly the same header fields and line cells after save and reopening as right before \"حفظ\"")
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
        becomesTrue(Duration.ofSeconds(10), () -> page.headerValues(page.headerSelectsToFill()).values().stream()
                .noneMatch(v -> v.isBlank() || v.equals("اختر")));
        // Only the saved receipt shows "الحالة" (مسودة) and a number: not compared.
        headerBefore.keySet().removeIf(SAVED_ONLY_FIELDS::contains);
        becomesTrue(Duration.ofSeconds(10), () -> withoutSavedOnly(page.headerSnapshot()).equals(headerBefore));
        Map<String, String> headerAfter = withoutSavedOnly(page.headerSnapshot());
        Map<String, String> linesAfter = page.linesFullSnapshot();
        log.info("{} reopened from the list: header {} | lines {}", code, headerAfter, linesAfter);

        SoftAssert softly = new SoftAssert();
        compareSnapshots(softly, headerBefore, headerAfter, code, "header field");
        compareSnapshots(softly, linesBefore, linesAfter, code, "line cell");
        softly.assertAll();
    }

    /** Header labels a new receipt fills only when it is saved. */
    private static final Set<String> SAVED_ONLY_FIELDS = Set.of("الحالة");

    private static Map<String, String> withoutSavedOnly(Map<String, String> header) {
        Map<String, String> kept = new LinkedHashMap<>(header);
        kept.keySet().removeIf(SAVED_ONLY_FIELDS::contains);
        return kept;
    }

    /**
     * Line "الإجمالي" = "الكمية المستلمة الآن" × "التكلفة", on an APPROVED receipt; an empty cost or total
     * fails (the shared test read an empty cell as 0 and passed with 0 = 0).
     */
    @Override
    @Test(priority = 17, groups = {"inventory", SCREEN, "lines", "calculation"},
            description = "Approved receipt: every line shows a cost and a total, and total = الكمية المستلمة الآن × التكلفة")
    public void lineTotalIsQuantityTimesCost() {
        openRandomOrSkip(r -> DocumentApi.intOf(r, "recordStatus") == 1);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> page.itemLineCount() > 0);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.itemLineCount() > 0, "The approved " + code + " shows no line.");
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            String costShown = page.lineText(row, page.costColumn()).trim();
            String totalShown = page.lineText(row, page.totalColumn()).trim();
            if (costShown.isEmpty() || totalShown.isEmpty()) {
                softly.fail("Line " + (row + 1) + " (item " + item + ") of " + code + ": \"التكلفة\" [" + costShown
                        + "], \"الإجمالي\" [" + totalShown + "] — an approved receipt must show both.");
                continue;
            }
            BigDecimal quantity = page.lineNumber(row, RECEIVED_QTY);
            BigDecimal cost = page.lineNumber(row, page.costColumn());
            BigDecimal total = page.lineNumber(row, page.totalColumn());
            softly.assertEquals(total.setScale(2, RoundingMode.HALF_UP), quantity.multiply(cost).setScale(2, RoundingMode.HALF_UP),
                    "Line " + (row + 1) + " (item " + item + ") of " + code + ": الإجمالي " + total + " ≠ " + quantity + " × " + cost + ".");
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
            description = "Edit a Draft: النوع، مركز التكلفة، امين المخزن، البيان and the line's الكمية المستلمة الآن / البيان change (not تاريخ الاستلام); all is kept after save and reopening")
    public void userCanEditEveryFieldOfDraft() {
        super.userCanEditEveryFieldOfDraft();
    }

    @Override
    @Test(priority = 21, groups = {"inventory", SCREEN, "edit"},
            description = "Edit a Draft: change النوع، مركز التكلفة، امين المخزن، البيان and the line's الكمية المستلمة الآن / البيان, then Undo: every saved value is back")
    public void undoRestoresEveryField() {
        super.undoRestoresEveryField();
    }

    @Override
    @Test(priority = 22, groups = {"inventory", SCREEN, "delete"},
            description = "Delete a Draft: success, not in the API any more, and the list searched by its number does not show it (QC 2026-12-09: refused, «لايمكن حذف استلام مخزني»)")
    public void userCanDeleteDraft() {
        super.userCanDeleteDraft();
    }

    @Override
    @Test(priority = 23, groups = {"inventory", SCREEN, "approve"},
            description = "Approve a Draft: معتمد, approval date is today, the toolbar of an approved receipt")
    public void userCanApproveDraft() {
        super.userCanApproveDraft();
    }

    @Override
    @Test(priority = 24, groups = {"inventory", SCREEN, "cancel"},
            description = "Cancel a Draft: ملغي after reload, and the receipt is read-only")
    public void userCanCancelDraft() {
        super.userCanCancelDraft();
    }

    @Override
    @Test(priority = 25, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "statusesWithRule",
            description = "Toolbar of a receipt matches its status (مسودة، معتمد، ملغي)")
    public void toolbarMatchesStatus(String label) {
        super.toolbarMatchesStatus(label);
    }

    @Override
    @Test(priority = 26, enabled = false, groups = {"inventory", SCREEN, "print"},
            description = "Print preview of a random document shows its number; save as PDF downloads a PDF")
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
            description = "Journal entry of an approved receipt is balanced: total debit = total credit > 0")
    public void journalEntryOfApprovedDocumentIsBalanced() {
        super.journalEntryOfApprovedDocumentIsBalanced();
    }

    /**
     * "الإجمالي" of an APPROVED receipt in the list (API {@code balance}) = the sum of its line totals ×
     * "التعادل", and above 0 (the shared test could pass with 0 = 0).
     */
    @Override
    @Test(priority = 30, groups = {"inventory", SCREEN, "calculation"},
            description = "Approved receipt: its total in the API = the sum of its line totals × التعادل, and is above 0")
    public void documentTotalEqualsSumOfLines() {
        Map<String, Object> record = openRandomOrSkip(r -> DocumentApi.intOf(r, "recordStatus") == 1
                && r.get(balanceField()) instanceof Number);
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
            softly.assertFalse(page.lineText(row, page.totalColumn()).trim().isEmpty(),
                    "Line " + (row + 1) + " (item " + item + ") of the approved " + code + " shows no \"الإجمالي\".");
            sum = sum.add(page.lineNumber(row, page.totalColumn()));
        }
        BigDecimal balance = new BigDecimal(String.valueOf(record.get(balanceField())));
        BigDecimal factor = record.get("currencyFactor") instanceof Number n ? new BigDecimal(String.valueOf(n)) : BigDecimal.ONE;
        softly.assertTrue(balance.compareTo(BigDecimal.ZERO) > 0, "\"الإجمالي\" of the approved " + code + " is " + balance + ".");
        softly.assertEquals(balance.setScale(2, RoundingMode.HALF_UP), sum.multiply(factor).setScale(2, RoundingMode.HALF_UP),
                "\"الإجمالي\" of " + code + " in the API (" + balance + ") ≠ sum of its line totals " + sum + " × التعادل " + factor + ".");
        softly.assertAll();
    }

    // =====================================================================
    // Screen settings for the shared tests
    // =====================================================================

    @Override
    protected String notePrefix() {
        return "استلام تحويل آلي ";
    }

    @Override
    protected String balanceField() {
        return "balance";
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        // QC 2026-12-09 (browser): INTREC2612T101-000004 (مسودة), INTREC2612T102-000003 (معتمد),
        // INTREC2612T102-000005 (ملغي). No "⋮" and no "عدم اعتماد".
        return Map.of(
                DRAFT, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_PRINT, ACTION_PRINT_BARCODE, ACTION_ITEMS_PRICING,
                                ACTION_ATTACHMENTS, ACTION_RECORD_SEARCH, ACTION_APPROVE, ACTION_CANCEL, ACTION_EXIT, ACTION_LOG),
                        Set.of(ACTION_SAVE, ACTION_JOURNAL)),
                APPROVED, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_PRINT, ACTION_PRINT_BARCODE, ACTION_ITEMS_PRICING, ACTION_ATTACHMENTS,
                                ACTION_RECORD_SEARCH, ACTION_JOURNAL, ACTION_EXIT, ACTION_LOG),
                        Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE, ACTION_APPROVE, ACTION_CANCEL)),
                CANCELLED, ToolbarRule.of(
                        Set.of(ACTION_ADD, ACTION_PRINT, ACTION_PRINT_BARCODE, ACTION_ITEMS_PRICING, ACTION_RECORD_SEARCH,
                                ACTION_EXIT, ACTION_LOG),
                        Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE, ACTION_ATTACHMENTS, ACTION_APPROVE, ACTION_CANCEL,
                                ACTION_JOURNAL)));
    }

    /**
     * Transfer (downloaded) → النوع (gives the number) → optional header → البيان → the line notes.
     * "الكمية المستلمة الآن" stays as downloaded (= what is left). The transfer is the one of
     * {@link #transferToUse} (a test that needs its own) or {@link #transferForDrafts}.
     */
    @Override
    protected void fillNewDocument() {
        ApprovedTransfer transfer = transferToUse != null ? transferToUse : transferForDrafts;
        assertTrue(transfer != null, "No approved transfer: ensureTransferForDrafts() must run before \"جديد\".");
        downloadTransfer(transfer);
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        fillExtrasOnItemLines();
        lastTransferUsed = transfer;
    }

    /** Every new receipt of the shared tests: an approved transfer first (made or checked), then the shared steps. */
    @Override
    protected String createDocumentOrSkip(Runnable beforeSave) {
        if (transferToUse == null) {
            ensureTransferForDrafts();
        }
        return super.createDocumentOrSkip(beforeSave);
    }

    /** The edit tests receive 1 of the line (a shortage): the download wrote what was left (2–4). */
    @Override
    protected String editedQuantity() {
        return "1";
    }

    /** The line cells an edit can change (QC 2026-12-09): "الكمية المستلمة الآن" and "البيان". */
    @Override
    protected List<String> lineCellsToEdit() {
        return List.of(RECEIVED_QTY, "note");
    }

    @Override
    protected void editLineCells(int row) {
        page.typeLineNumber(row, RECEIVED_QTY, editedQuantity());
        for (Map.Entry<String, String> text : page.lineTexts().entrySet()) {
            try {
                page.setLineText(row, text.getKey(), text.getValue() + EDITED_SUFFIX);
            } catch (RuntimeException locked) {
                log.warn("Line {} {} not changed: {}", row + 1, text.getKey(), locked.getMessage());
            }
        }
        page.stopCellEditing();
    }

    /** The undo test edits a Draft it makes itself (the Drafts of QC belong to other people). */
    @Override
    protected Map<String, Object> draftForUndoTest() {
        String code = createDocumentOrSkip();
        Map<String, Object> record = page.recordWithCode(code);
        assertTrue(record != null, code + " is not returned by the API.");
        return record;
    }

    // =====================================================================
    // 32–39: the new receipt
    // =====================================================================

    @Test(priority = 32, groups = {"inventory", SCREEN, "new"},
            description = "New receipt: العملة, the four warehouse fields and تاريخ التحويل are read-only, the transfer can be picked, no line and no status of a transfer")
    public void transferFieldsAreLockedOnNewReceipt() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        for (String field : LOCKED_SELECTS) {
            softly.assertTrue(page.isSelectDisabled(field), "\"" + field + "\" is editable on a new receipt.");
        }
        softly.assertFalse(page.isInputEditable(TRANSFER_DATE), "\"تاريخ التحويل\" is editable on a new receipt.");
        softly.assertFalse(page.isTransferLocked(), "\"المستند المرجعي (رقم التحويل)\" cannot be picked on a new receipt.");
        softly.assertTrue(page.hasReferencePicker(TRANSFER_FIELD), "\"المستند المرجعي (رقم التحويل)\" has no picker button.");
        softly.assertEquals(page.itemLineCount(), 0, "A new receipt shows item lines before any transfer.");
        softly.assertEquals(page.transferStatusShown(), "", "\"حالة التحويل\" of a new receipt.");
        softly.assertAll();
    }

    /**
     * "النوع" offers exactly the receipt types the system defines: the options shown are compared with the
     * lookup the form loads ({@code OperationTypeCategory/Lookup?moveId=15}), so a type added or removed in
     * the system needs no change here. Also: no option shown twice.
     */
    @Test(priority = 33, groups = {"inventory", SCREEN, "new"},
            description = "\"النوع\" offers exactly the receipt types defined in the system (OperationTypeCategory), each once")
    public void typeOffersTheReceiptTypes() {
        openNewOrSkip();
        Map<String, Integer> defined = page.typesFromApi();
        List<String> shown = new ArrayList<>(page.selectOptions(TYPE_FIELD));
        shown.removeIf(o -> o.equals("جديد") || o.equals("اختر")); // the "جديد" link under the options
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(defined.isEmpty(), "The system defines no receipt type (" + TYPE_LOOKUP + ").");
        softly.assertEquals(shown.size(), new HashSet<>(shown).size(), "An option of \"النوع\" is shown twice: " + shown);
        Set<String> missing = new TreeSet<>(defined.keySet());
        missing.removeAll(shown);
        Set<String> extra = new TreeSet<>(shown);
        extra.removeAll(defined.keySet());
        softly.assertTrue(missing.isEmpty(), "Types defined in the system but not offered by \"النوع\": " + missing);
        softly.assertTrue(extra.isEmpty(), "Options of \"النوع\" that the system does not define: " + extra);
        softly.assertAll();
    }

    /** Choosing "النوع" gives the number INTREC&lt;yyMM&gt;T&lt;id of the type&gt;-nnnnnn (QC: "استلام تحويل جزئي" 102 → INTREC2612T102-000005). */
    @Test(priority = 34, groups = {"inventory", SCREEN, "new"},
            description = "Choosing \"النوع\" gives the receipt its number: INTREC<yyMM>T<id of the type>-nnnnnn")
    public void typeGivesTheReceiptNumber() {
        openNewOrSkip();
        Map<String, Integer> defined = page.typesFromApi();
        assertFalse(defined.isEmpty(), "The system defines no receipt type (" + TYPE_LOOKUP + ").");
        assertTrue(page.code().isBlank(), "A new receipt has a number before \"النوع\": " + page.code());
        String type = page.selectRandomOption(TYPE_FIELD, defined::containsKey);
        becomesTrue(Duration.ofSeconds(10), () -> page.code().matches(CODE_PATTERN));
        String code = page.code();
        String expectedStart = "INTREC" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMM")) + "T" + defined.get(type) + "-";
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(code.matches(CODE_PATTERN), "Number after \"النوع\" = " + type + ": [" + code + "].");
        softly.assertTrue(code.startsWith(expectedStart), "Number " + code + " for \"" + type + "\" (id " + defined.get(type)
                + ") does not start with " + expectedStart + ".");
        softly.assertAll();
    }

    @Test(priority = 35, groups = {"inventory", SCREEN, "new", "validation"},
            description = "A receipt with its transfer downloaded but no \"النوع\" is not saved: \"هذا الحقل مطلوب\" on النوع, still in Add mode")
    public void typeIsRequiredToSave() {
        ensureTransferForDrafts();
        openNewOrSkip();
        downloadTransfer(transferForDrafts);
        page.setNote(uniqueNote());
        page.stopCellEditing();
        assertTrue(page.waitForActionEnabled(ACTION_SAVE), "\"حفظ\" stayed disabled with the transfer downloaded.");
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
    // 40–49: the transfer picker, the download and the lines
    // =====================================================================

    /**
     * The picker is opened ONCE and every transfer it offers (all its pages) is checked against the API:
     * each one is a transfer on request (transferKind 1) whose transferCycleStatus is 1 «معتمد – تحت الاستلام»
     * or 2 «مستلم جزئياً». Also: every page was read (as many numbers as the pager total) and every such
     * transfer of the API is offered. QC 2026-12-09: 16 offered, exactly those.
     *
     * <p>2026-12-09: rewritten for speed — the old version opened the picker and searched once per status
     * (six samples).</p>
     */
    @Test(priority = 40, groups = {"inventory", SCREEN, "integration", "stock-transfer"},
            description = "Every transfer the picker offers is on request and «معتمد – تحت الاستلام» or «مستلم جزئياً» (API), and every such transfer is offered")
    public void transferPickerOffersOnlyTransfersUnderReceipt() {
        openNewOrSkip();
        OfferedReferences offered = page.transfersOffered();
        Map<String, Map<String, Object>> transfers = new LinkedHashMap<>();
        transferApi().findAll().forEach(t -> transfers.put(DocumentApi.textOf(t, "code"), t));
        Set<String> awaiting = new TreeSet<>();
        transfers.forEach((code, t) -> {
            if (DocumentApi.intOf(t, StockTransferPage.TRANSFER_KIND) == 1 && isAwaitingReceipt(t)) {
                awaiting.add(code);
            }
        });
        log.info("Offered by the picker: {} | awaiting a receipt in the API: {}", offered.numbers(), awaiting);
        if (offered.numbers().isEmpty() && awaiting.isEmpty()) {
            throw new SkipException("QC has no transfer «معتمد – تحت الاستلام» / «مستلم جزئياً».");
        }

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(offered.numbers().size(), offered.total(), "Transfers read from the picker " + offered.numbers().size()
                + " ≠ its pager total " + offered.total() + " (not every page was read).");
        for (String code : offered.numbers()) {
            Map<String, Object> transfer = transfers.get(code);
            if (transfer == null) {
                softly.fail("The picker offers " + code + ", which the transfer API does not return.");
                continue;
            }
            int kind = DocumentApi.intOf(transfer, StockTransferPage.TRANSFER_KIND);
            int status = DocumentApi.intOf(transfer, "transferCycleStatus");
            softly.assertEquals(kind, 1, "The picker offers " + code + ", a transfer of kind " + kind + " (1 = على طلب).");
            softly.assertTrue(isAwaitingReceipt(transfer), "The picker offers " + code + " whose status is "
                    + TRANSFER_STATUSES.getOrDefault(status, String.valueOf(status)) + " (" + status + ").");
        }
        Set<String> missing = new TreeSet<>(awaiting);
        missing.removeAll(offered.numbers());
        softly.assertTrue(missing.isEmpty(), "Transfers «معتمد – تحت الاستلام» / «مستلم جزئياً» not offered by the picker: " + missing);
        softly.assertAll();
    }

    /** Status (transferCycleStatus) → label, for the messages. */
    private static final Map<Integer, String> TRANSFER_STATUSES = Map.of(
            StockTransferPage.STATUS_DRAFT, "مسودة",
            StockTransferPage.STATUS_UNDER_RECEIPT, StockTransferPage.UNDER_RECEIPT,
            StockTransferPage.STATUS_PARTLY_RECEIVED, StockTransferPage.PARTLY_RECEIVED,
            StockTransferPage.STATUS_CLOSED, "مغلق",
            StockTransferPage.STATUS_RETURNED, "مرتجع",
            StockTransferPage.STATUS_CANCELLED, "ملغي");

    /** True when transfer {@code t} (API record) is «معتمد – تحت الاستلام» or «مستلم جزئياً». */
    private static boolean isAwaitingReceipt(Map<String, Object> t) {
        int status = DocumentApi.intOf(t, "transferCycleStatus");
        return status == StockTransferPage.STATUS_UNDER_RECEIPT || status == StockTransferPage.STATUS_PARTLY_RECEIVED;
    }

    @Test(priority = 41, groups = {"inventory", SCREEN, "integration", "stock-transfer", "lines"},
            description = "Download of an approved transfer: its warehouses (locked), «معتمد – تحت الاستلام»; its items with الكمية المحولة, سابقاً 0, الكمية المستلمة الآن = المحولة, الفارق 0, its costs; totals row; transfer locked")
    public void downloadBringsTheTransferWarehousesAndLines() {
        ApprovedTransfer transfer = createApprovedTransfer();
        if (transferForDrafts == null) {
            transferForDrafts = transfer; // not received by this test: the next Drafts can use it
        }
        Map<String, BigDecimal> costs = new LinkedHashMap<>();
        shipmentLines(shipmentById(transfer.id())).forEach(l -> costs.put(DocumentApi.textOf(l, "code"), number(DocumentApi.textOf(l, "costPrice"))));
        openNewOrSkip();
        downloadTransfer(transfer);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.selectedText(FROM_BRANCH), transfer.fromBranch(), "\"من فرع\" from " + transfer.code() + ".");
        softly.assertEquals(page.selectedText(FROM_WAREHOUSE), transfer.fromWarehouse(), "\"من مخزن\" from " + transfer.code() + ".");
        softly.assertEquals(page.selectedText(TO_BRANCH), transfer.toBranch(), "\"إلى فرع\" from " + transfer.code() + ".");
        softly.assertEquals(page.selectedText(TO_WAREHOUSE), transfer.toWarehouse(), "\"إلى مخزن\" from " + transfer.code() + ".");
        for (String field : LOCKED_SELECTS) {
            softly.assertTrue(page.isSelectDisabled(field), "\"" + field + "\" can be changed after the download.");
        }
        softly.assertTrue(page.isTransferLocked(), "The transfer can still be changed after its download.");
        softly.assertEquals(page.transferStatusShown(), StockTransferPage.UNDER_RECEIPT, "\"حالة التحويل\" after the download of " + transfer.code() + ".");

        Map<String, BigDecimal> transferred = new LinkedHashMap<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            BigDecimal sent = page.lineNumber(row, TRANSFERRED_QTY);
            transferred.put(item, sent);
            sum = sum.add(sent);
            softly.assertEquals(page.lineNumber(row, PREVIOUSLY_RECEIVED_QTY).compareTo(BigDecimal.ZERO), 0,
                    "\"كميات تم استلامها سابقاً\" of item " + item + " from the new " + transfer.code() + ".");
            softly.assertEquals(page.lineNumber(row, RECEIVED_QTY).compareTo(sent), 0,
                    "\"الكمية المستلمة الآن\" of item " + item + " is not \"الكمية المحولة\" " + sent + " after the download.");
            softly.assertEquals(page.differenceAt(row).quantity().compareTo(BigDecimal.ZERO), 0,
                    "\"الفارق\" of item " + item + " after the download: " + page.differenceAt(row) + ".");
            BigDecimal cost = costs.get(item);
            softly.assertTrue(cost != null && page.lineNumber(row, page.costColumn()).compareTo(cost) == 0, "\"التكلفة\" of item "
                    + item + " is " + page.lineNumber(row, page.costColumn()) + ", the transfer's is " + cost + ".");
        }
        softly.assertEquals(transferred.keySet(), transfer.quantities().keySet(), "Items downloaded from " + transfer.code() + ".");
        for (Map.Entry<String, BigDecimal> line : transfer.quantities().entrySet()) {
            BigDecimal got = transferred.get(line.getKey());
            softly.assertTrue(got != null && got.compareTo(line.getValue()) == 0, "\"الكمية المحولة\" of item " + line.getKey()
                    + " is " + got + ", the transfer sent " + line.getValue() + ".");
        }
        softly.assertEquals(number(page.linesFooterText(TRANSFERRED_QTY)).compareTo(sum), 0,
                "Totals row \"الكمية المحولة\" [" + page.linesFooterText(TRANSFERRED_QTY) + "], lines " + sum + ".");
        softly.assertEquals(number(page.linesFooterText(RECEIVED_QTY)).compareTo(sum), 0,
                "Totals row \"الكمية المستلمة الآن\" [" + page.linesFooterText(RECEIVED_QTY) + "], lines " + sum + ".");
        softly.assertAll();
    }

    /**
     * "الفارق" follows "الكمية المستلمة الآن" as it is typed (QC 2026-12-09: 3 typed for 2 sent shows
     * "1 (زيادة)"): one less → "1 (عجز)", one more → "1 (زيادة)", what is left → 0. Nothing is saved.
     */
    @Test(priority = 42, groups = {"inventory", SCREEN, "lines", "calculation"},
            description = "\"الفارق\" while typing الكمية المستلمة الآن: one less → \"1 (عجز)\", one more → \"1 (زيادة)\", what is left → 0")
    public void differenceFollowsTheReceivedQuantity() {
        ensureTransferForDrafts();
        openNewOrSkip();
        downloadTransfer(transferForDrafts);
        int row = firstItemRow();
        assertTrue(row >= 0, "Transfer " + transferForDrafts.code() + " brought no line.");
        String item = page.lineText(row, "code");
        BigDecimal left = page.lineNumber(row, TRANSFERRED_QTY).subtract(page.lineNumber(row, PREVIOUSLY_RECEIVED_QTY));
        SoftAssert softly = new SoftAssert();
        Map<BigDecimal, Difference> cases = new LinkedHashMap<>();
        cases.put(left.subtract(BigDecimal.ONE), new Difference(BigDecimal.ONE, SHORTAGE));
        cases.put(left.add(BigDecimal.ONE), new Difference(BigDecimal.ONE, EXCESS));
        cases.put(left, new Difference(BigDecimal.ZERO, ""));
        for (Map.Entry<BigDecimal, Difference> typed : cases.entrySet()) {
            page.typeLineNumber(row, RECEIVED_QTY, typed.getKey().toPlainString());
            page.stopCellEditing();
            Difference expected = typed.getValue();
            becomesTrue(Duration.ofSeconds(5), () -> sameDifference(differenceOrNull(row), expected));
            Difference shown = page.differenceAt(row);
            log.info("Item {}: {} received of {} left → الفارق [{}]", item, typed.getKey(), left, shown);
            softly.assertTrue(sameDifference(shown, expected), "\"الفارق\" of item " + item + " with " + typed.getKey()
                    + " received of " + left + " left: [" + shown + "], expected [" + expected + "].");
        }
        softly.assertAll();
    }

    private static boolean sameDifference(Difference shown, Difference expected) {
        return shown != null && expected != null && shown.quantity().compareTo(expected.quantity()) == 0
                && shown.kind().equals(expected.kind());
    }

    /** "الفارق" of line {@code row}, or null while the cell shows something else (it is being recalculated). */
    private Difference differenceOrNull(int row) {
        try {
            return page.differenceAt(row);
        } catch (IllegalStateException notYet) {
            return null;
        }
    }

    /**
     * After "الكمية المستلمة الآن" of a line is changed, the totals row shows the new sums of "الكمية المستلمة
     * الآن" and "الإجمالي". QC 2026-12-09: the quantity sum follows, "الإجمالي" keeps the old sum (20.00 for
     * a line of 3 × 10 = 30; a saved 30.00 for a line edited to 1 × 10).
     */
    @Test(priority = 43, groups = {"inventory", SCREEN, "lines", "calculation"},
            description = "Totals row after changing الكمية المستلمة الآن: its الكمية المستلمة الآن and الإجمالي = the sums of the lines")
    public void totalsRowFollowsTheReceivedQuantity() {
        ensureTransferForDrafts();
        openNewOrSkip();
        downloadTransfer(transferForDrafts);
        int row = firstItemRow();
        assertTrue(row >= 0, "Transfer " + transferForDrafts.code() + " brought no line.");
        page.typeLineNumber(row, RECEIVED_QTY, "1");
        page.stopCellEditing();
        page.waitForGridToSettle();
        BigDecimal quantities = BigDecimal.ZERO;
        BigDecimal totals = BigDecimal.ZERO;
        for (int r = 0; r < page.lineCount(); r++) {
            if (!page.lineText(r, "code").isEmpty()) {
                quantities = quantities.add(page.lineNumber(r, RECEIVED_QTY));
                totals = totals.add(page.lineNumber(r, page.totalColumn()));
            }
        }
        BigDecimal sumQuantities = quantities;
        BigDecimal sumTotals = totals;
        becomesTrue(Duration.ofSeconds(5), () -> number(page.linesFooterText(page.totalColumn())).compareTo(sumTotals) == 0);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(number(page.linesFooterText(RECEIVED_QTY)).compareTo(sumQuantities), 0, "Totals row \"الكمية المستلمة الآن\" ["
                + page.linesFooterText(RECEIVED_QTY) + "], lines " + sumQuantities + ".");
        softly.assertEquals(number(page.linesFooterText(page.totalColumn())).setScale(2, RoundingMode.HALF_UP),
                sumTotals.setScale(2, RoundingMode.HALF_UP), "Totals row \"الإجمالي\" [" + page.linesFooterText(page.totalColumn())
                        + "], lines " + sumTotals + " (line 1 received 1).");
        softly.assertAll();
    }

    @Test(priority = 44, groups = {"inventory", SCREEN, "integration", "stock-transfer"},
            description = "A saved receipt shows its transfer in \"المستند المرجعي (رقم التحويل)\" and in the API (referenceDocument)")
    public void savedReceiptShowsItsTransfer() {
        String code = createDocumentOrSkip();
        String transfer = lastTransferUsed.code();
        page.reopenFromList();
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> !page.transferShown().isBlank());
        Map<String, Object> record = page.recordWithCode(code);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.transferShown(), transfer, "\"المستند المرجعي (رقم التحويل)\" of the saved " + code + ".");
        softly.assertEquals(record == null ? null : DocumentApi.textOf(record, "referenceDocument"), transfer,
                "\"referenceDocument\" of " + code + " in the API.");
        softly.assertAll();
    }

    /**
     * "الكمية المستلمة الآن" edited in a Draft, and "الفارق" checked on screen and in the API. A receipt of a
     * transfer this test makes (nothing received before it) is saved as downloaded (الفارق 0), then edited:
     * <ul>
     *     <li>1st line: one less than sent → "1 (عجز)";</li>
     *     <li>2nd line: two more than sent → "2 (زيادة)";</li>
     *     <li>3rd line: one more, then back to what was sent → "1 (زيادة)", then 0.</li>
     * </ul>
     * After each typing "الفارق" must show |المحولة − المستلمة سابقاً − المستلمة الآن| with its kind; the same
     * after save and reopening, and after approval; and the approved receipt saves differenceQty =
     * المحولة − سابقاً − الآن with differenceType 1 (عجز) / 2 (زيادة) / 0 ({@code GET ShipmentV/<id>}).
     *
     * <p>2026-12-10 (QC request): rewritten — it read a random approved receipt of QC; now it edits the
     * quantity itself.</p>
     */
    @Test(priority = 45, groups = {"inventory", SCREEN, "lines", "calculation", "edit", "api"},
            description = "Edit الكمية المستلمة الآن of a Draft (one less, two more, back to what was sent): الفارق shows \"1 (عجز)\" / \"2 (زيادة)\" / 0 while typing, after save, after approval, and the API saves the same difference")
    public void savedReceiptShowsTheDifferenceOfItsLines() {
        ApprovedTransfer transfer = createApprovedTransfer();
        String code = createReceiptOf(transfer, () -> { });
        SoftAssert softly = new SoftAssert();
        for (int row = 0; row < page.lineCount(); row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                softly.assertTrue(sameDifference(differenceOrNull(row), new Difference(BigDecimal.ZERO, "")), "\"الفارق\" of item "
                        + page.lineText(row, "code") + " of the saved " + code + " (as downloaded): [" + differenceOrNull(row) + "].");
            }
        }

        requireEnabled(ACTION_EDIT, code);
        page.clickEdit();
        waitForEditMode();
        Map<String, BigDecimal> received = new LinkedHashMap<>();
        int itemNo = 0;
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            BigDecimal sent = page.lineNumber(row, TRANSFERRED_QTY);
            List<BigDecimal> typed = switch (itemNo++ % 3) {
                case 0 -> List.of(sent.subtract(BigDecimal.ONE));
                case 1 -> List.of(sent.add(BigDecimal.TWO));
                default -> List.of(sent.add(BigDecimal.ONE), sent);
            };
            for (BigDecimal quantity : typed) {
                typeAndCheckDifference(softly, row, item, quantity, code + " (edit mode)");
            }
            received.put(item, typed.get(typed.size() - 1));
        }
        log.info("{}: \"الكمية المستلمة الآن\" edited to {}", code, received);

        saveAndVerify(DRAFT);
        page.reopenFromList();
        page.waitForGridToSettle();
        checkShownDifferences(softly, code + " saved and reopened", received);

        approveOpenReceipt(code);
        checkShownDifferences(softly, code + " approved", received);
        Map<String, Object> record = page.recordWithCode(code);
        softly.assertNotNull(record, code + " is not returned by the API.");
        if (record != null) {
            for (Map<String, Object> line : shipmentLines(shipmentById(DocumentApi.intOf(record, "id")))) {
                String item = DocumentApi.textOf(line, "code");
                BigDecimal expected = number(DocumentApi.textOf(line, TRANSFERRED_QTY))
                        .subtract(number(DocumentApi.textOf(line, PREVIOUSLY_RECEIVED_QTY)))
                        .subtract(received.getOrDefault(item, BigDecimal.ZERO));
                softly.assertEquals(number(DocumentApi.textOf(line, RECEIVED_QTY)).compareTo(received.getOrDefault(item, BigDecimal.ZERO)), 0,
                        code + ", item " + item + ": API quantity " + line.get(RECEIVED_QTY) + ", edited to " + received.get(item) + ".");
                softly.assertEquals(number(DocumentApi.textOf(line, "differenceQty")).compareTo(expected), 0,
                        code + ", item " + item + ": API differenceQty " + line.get("differenceQty") + ", expected " + expected + ".");
                int type = expected.signum() > 0 ? 1 : expected.signum() < 0 ? 2 : 0;
                softly.assertEquals(DocumentApi.intOf(line, "differenceType"), type, code + ", item " + item
                        + ": API differenceType for a difference of " + expected + " (1 عجز, 2 زيادة, 0 none).");
            }
        }
        softly.assertAll();
    }

    /**
     * Types {@code quantity} in "الكمية المستلمة الآن" of {@code row}, then checks "الفارق": it is
     * |المحولة − سابقاً − الآن| with "عجز" / "زيادة" (computed from the quantities, and from the cells shown).
     */
    private void typeAndCheckDifference(SoftAssert softly, int row, String item, BigDecimal quantity, String where) {
        page.typeLineNumber(row, RECEIVED_QTY, quantity.toPlainString());
        page.stopCellEditing();
        BigDecimal left = page.lineNumber(row, TRANSFERRED_QTY).subtract(page.lineNumber(row, PREVIOUSLY_RECEIVED_QTY)).subtract(quantity);
        Difference expected = new Difference(left.abs(), left.signum() > 0 ? SHORTAGE : left.signum() < 0 ? EXCESS : "");
        becomesTrue(Duration.ofSeconds(5), () -> sameDifference(differenceOrNull(row), expected));
        Difference shown = differenceOrNull(row);
        log.info("{}, item {}: {} received → الفارق [{}]", where, item, quantity, shown);
        softly.assertEquals(page.lineNumber(row, RECEIVED_QTY).compareTo(quantity), 0, where + ", item " + item
                + ": \"الكمية المستلمة الآن\" shows " + page.lineNumber(row, RECEIVED_QTY) + " after typing " + quantity + ".");
        softly.assertTrue(sameDifference(shown, expected), where + ", item " + item + ": \"الفارق\" [" + shown + "] with "
                + quantity + " received, expected [" + expected + "].");
        softly.assertTrue(sameDifference(shown, page.expectedDifferenceAt(row)), where + ", item " + item + ": \"الفارق\" [" + shown
                + "] does not match the quantities shown (" + page.expectedDifferenceAt(row) + ").");
    }

    /** "الفارق" of every item line shown = |المحولة − سابقاً − {@code received}| with its kind. */
    private void checkShownDifferences(SoftAssert softly, String where, Map<String, BigDecimal> received) {
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            BigDecimal now = received.getOrDefault(item, BigDecimal.ZERO);
            BigDecimal left = page.lineNumber(row, TRANSFERRED_QTY).subtract(page.lineNumber(row, PREVIOUSLY_RECEIVED_QTY)).subtract(now);
            Difference expected = new Difference(left.abs(), left.signum() > 0 ? SHORTAGE : left.signum() < 0 ? EXCESS : "");
            Difference shown = differenceOrNull(row);
            softly.assertEquals(page.lineNumber(row, RECEIVED_QTY).compareTo(now), 0, where + ", item " + item
                    + ": \"الكمية المستلمة الآن\" " + page.lineNumber(row, RECEIVED_QTY) + ", edited to " + now + ".");
            softly.assertTrue(sameDifference(shown, expected), where + ", item " + item + ": \"الفارق\" [" + shown + "], expected ["
                    + expected + "].");
        }
    }

    /** "تاريخ التحويل" of a receipt is the date of its transfer: after the download and once saved. QC 2026-12-09: empty. */
    @Test(priority = 46, groups = {"inventory", SCREEN, "integration", "stock-transfer"},
            description = "\"تاريخ التحويل\" shows the date of the transfer, after the download and on the saved receipt (QC 2026-12-09: empty)")
    public void receiptShowsTheTransferDate() {
        String[] afterDownload = new String[1];
        String code = createDocumentOrSkip(() -> afterDownload[0] = page.textValue(TRANSFER_DATE).trim());
        String expected = lastTransferUsed.date();
        page.reopenFromList();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(expected.isBlank(), "Transfer " + lastTransferUsed.code() + " shows no date.");
        softly.assertTrue(!afterDownload[0].isEmpty() && afterDownload[0].startsWith(expected), "\"تاريخ التحويل\" after the download of "
                + lastTransferUsed.code() + ": [" + afterDownload[0] + "], expected " + expected + ".");
        String saved = page.textValue(TRANSFER_DATE).trim();
        softly.assertTrue(!saved.isEmpty() && saved.startsWith(expected), "\"تاريخ التحويل\" of the saved " + code + ": [" + saved
                + "], expected " + expected + ".");
        softly.assertAll();
    }

    // =====================================================================
    // 50–59: receipts of a transfer (each test makes its own transfer)
    // =====================================================================

    @Test(priority = 50, groups = {"inventory", SCREEN, "integration", "stock-transfer", "approve"},
            description = "Full receipt approved: no difference (API 0), the transfer is مغلق and no longer offered by the picker")
    public void fullReceiptClosesTheTransfer() {
        ApprovedTransfer transfer = createApprovedTransfer();
        String code = createReceiptOf(transfer, () -> { });
        approveOpenReceipt(code);
        SoftAssert softly = new SoftAssert();
        assertReceiptLines(softly, code, transfer, BigDecimal.ZERO, transfer.quantities());
        becomesTrue(Duration.ofSeconds(10), () -> transferStatusOf(transfer.code()) == StockTransferPage.STATUS_CLOSED);
        softly.assertEquals(transferStatusOf(transfer.code()), StockTransferPage.STATUS_CLOSED,
                "transferCycleStatus of " + transfer.code() + " after the full receipt " + code + " (3 = مغلق).");
        backToScreen();
        openNewOrSkip();
        softly.assertFalse(page.isTransferOffered(transfer.code()), "Transfer " + transfer.code()
                + " is still offered after the full receipt " + code + ".");
        softly.assertAll();
    }

    @Test(priority = 51, groups = {"inventory", SCREEN, "integration", "stock-transfer", "approve"},
            description = "Partial receipt (1 of each item) approved: \"n (عجز)\" saved, the transfer is مستلم جزئياً and still offered; its next download shows سابقاً 1 and the rest to receive")
    public void partialReceiptKeepsTheTransferOpen() {
        ApprovedTransfer transfer = createApprovedTransfer();
        String code = createReceiptOf(transfer, this::receiveOneOfEachItem);
        approveOpenReceipt(code);
        SoftAssert softly = new SoftAssert();
        assertReceiptLines(softly, code, transfer, BigDecimal.ZERO, ones(transfer));
        becomesTrue(Duration.ofSeconds(10), () -> transferStatusOf(transfer.code()) == StockTransferPage.STATUS_PARTLY_RECEIVED);
        softly.assertEquals(transferStatusOf(transfer.code()), StockTransferPage.STATUS_PARTLY_RECEIVED,
                "transferCycleStatus of " + transfer.code() + " after the partial receipt " + code + " (2 = مستلم جزئياً).");
        backToScreen();
        openNewOrSkip();
        softly.assertTrue(page.isTransferOffered(transfer.code()), "Transfer " + transfer.code()
                + " is no longer offered after the partial receipt " + code + ".");
        downloadTransfer(transfer);
        softly.assertEquals(page.transferStatusShown(), StockTransferPage.PARTLY_RECEIVED, "\"حالة التحويل\" of " + transfer.code() + ".");
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            BigDecimal sent = transfer.quantities().getOrDefault(item, BigDecimal.ZERO);
            softly.assertEquals(page.lineNumber(row, PREVIOUSLY_RECEIVED_QTY).compareTo(BigDecimal.ONE), 0,
                    "\"كميات تم استلامها سابقاً\" of item " + item + " after " + code + ".");
            softly.assertEquals(page.lineNumber(row, RECEIVED_QTY).compareTo(sent.subtract(BigDecimal.ONE)), 0,
                    "\"الكمية المستلمة الآن\" of item " + item + " after " + code + " (sent " + sent + ").");
            softly.assertEquals(page.differenceAt(row).quantity().compareTo(BigDecimal.ZERO), 0,
                    "\"الفارق\" of item " + item + " in the next download: " + page.differenceAt(row) + ".");
        }
        softly.assertAll();
    }

    /**
     * Two receipts of one transfer: 1 of each item, then the rest. The second closes the transfer, and the
     * FIRST receipt still shows what it showed when it was approved: "كميات تم استلامها سابقاً" 0 and "الفارق"
     * = المحولة − 1 (عجز), as saved. QC 2026-12-09 (IT2612T92-000020): the first receipt then shows the
     * second receipt's quantity as received before it.
     */
    @Test(priority = 52, groups = {"inventory", SCREEN, "integration", "stock-transfer", "approve"},
            description = "Second receipt (the rest) after a partial one: سابقاً 1, the transfer is مغلق; the FIRST receipt still shows سابقاً 0 and its saved الفارق")
    public void secondReceiptLeavesTheFirstOneAsItWas() {
        ApprovedTransfer transfer = createApprovedTransfer();
        String first = createReceiptOf(transfer, this::receiveOneOfEachItem);
        approveOpenReceipt(first);
        backToScreen();
        String second = createReceiptOf(transfer, () -> { });
        approveOpenReceipt(second);
        Map<String, BigDecimal> rest = new LinkedHashMap<>();
        transfer.quantities().forEach((item, sent) -> rest.put(item, sent.subtract(BigDecimal.ONE)));

        SoftAssert softly = new SoftAssert();
        assertReceiptLines(softly, second, transfer, BigDecimal.ONE, rest);
        becomesTrue(Duration.ofSeconds(10), () -> transferStatusOf(transfer.code()) == StockTransferPage.STATUS_CLOSED);
        softly.assertEquals(transferStatusOf(transfer.code()), StockTransferPage.STATUS_CLOSED,
                "transferCycleStatus of " + transfer.code() + " after " + first + " and " + second + " (3 = مغلق).");
        backToScreen();
        page.searchList(first);
        page.openFromListByCode(first);
        page.waitForDocumentLoaded();
        page.waitForGridToSettle();
        for (int row = 0; row < page.lineCount(); row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            BigDecimal sent = transfer.quantities().getOrDefault(item, BigDecimal.ZERO);
            softly.assertEquals(page.lineNumber(row, PREVIOUSLY_RECEIVED_QTY).compareTo(BigDecimal.ZERO), 0,
                    "\"كميات تم استلامها سابقاً\" of item " + item + " of the first receipt " + first + " after " + second
                            + ": " + page.lineNumber(row, PREVIOUSLY_RECEIVED_QTY) + ".");
            Difference shown = page.differenceAt(row);
            Difference expected = new Difference(sent.subtract(BigDecimal.ONE), SHORTAGE);
            softly.assertTrue(sameDifference(shown, expected), "\"الفارق\" of item " + item + " of " + first + " after " + second
                    + ": [" + shown + "], it was [" + expected + "] when approved.");
        }
        softly.assertAll();
    }

    /**
     * One item received one above what was sent: the receipt is saved (no refusal, QC 2026-12-09) and
     * approved; that line saves "زيادة" 1 (API differenceQty −1, differenceType 2) and the transfer is مغلق.
     */
    @Test(priority = 53, groups = {"inventory", SCREEN, "integration", "stock-transfer", "approve"},
            description = "Receipt of one more than sent approved: that line shows and saves \"1 (زيادة)\" (API −1 / type 2), the transfer is مغلق")
    public void excessReceiptClosesTheTransfer() {
        ApprovedTransfer transfer = createApprovedTransfer();
        String[] item = new String[1];
        String code = createReceiptOf(transfer, () -> {
            int row = firstItemRow();
            item[0] = page.lineText(row, "code");
            page.typeLineNumber(row, RECEIVED_QTY, transfer.quantities().get(item[0]).add(BigDecimal.ONE).toPlainString());
            page.stopCellEditing();
        });
        approveOpenReceipt(code);
        Map<String, BigDecimal> received = new LinkedHashMap<>(transfer.quantities());
        received.put(item[0], received.get(item[0]).add(BigDecimal.ONE));
        SoftAssert softly = new SoftAssert();
        assertReceiptLines(softly, code, transfer, BigDecimal.ZERO, received);
        int row = page.rowOfItem(item[0]);
        softly.assertTrue(row >= 0 && sameDifference(page.differenceAt(row), new Difference(BigDecimal.ONE, EXCESS)),
                "\"الفارق\" of item " + item[0] + " of " + code + ": [" + (row < 0 ? "no line" : page.differenceAt(row)) + "], expected [1 (زيادة)].");
        becomesTrue(Duration.ofSeconds(10), () -> transferStatusOf(transfer.code()) == StockTransferPage.STATUS_CLOSED);
        softly.assertEquals(transferStatusOf(transfer.code()), StockTransferPage.STATUS_CLOSED,
                "transferCycleStatus of " + transfer.code() + " after the receipt " + code + " (3 = مغلق).");
        softly.assertAll();
    }

    // ----- more shared tests (QC request 2026-11-26) -----

    @Override
    @Test(priority = 70, groups = {"inventory", SCREEN, "add"},
            description = "\"إضافة\" on an open receipt opens a new, empty form, filled from a transfer and saved like \"جديد\"; kept after reopening")
    public void userCanAddNewDocumentFromOpenDocument() {
        ensureTransferForDrafts(); // before the receipt is opened: making a transfer leaves this screen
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

    // =====================================================================
    // 80+: API rules of the receipts
    // =====================================================================

    @Test(priority = 80, groups = {"inventory", SCREEN, "api"},
            description = "Every receipt: number INTREC…, refers to a transfer on request that the API returns, from its warehouses, and into another warehouse")
    public void receiptsReferToTransfers() {
        List<Map<String, Object>> records = page.api().findAll();
        if (records.isEmpty()) {
            throw new SkipException("QC has no transfer receipt.");
        }
        Map<String, Map<String, Object>> transfers = new LinkedHashMap<>();
        transferApi().findAll().forEach(t -> transfers.put(DocumentApi.textOf(t, "code"), t));
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> r : records) {
            String code = DocumentApi.textOf(r, "code");
            String reference = DocumentApi.textOf(r, "referenceDocument");
            softly.assertTrue(code.matches(CODE_PATTERN), "Receipt number [" + code + "] is not INTREC<yyMM>T<type>-nnnnnn.");
            softly.assertFalse(reference.isBlank(), "Receipt " + code + " has no transfer number.");
            softly.assertNotEquals(DocumentApi.textOf(r, "sourceName"), DocumentApi.textOf(r, "distinationName"),
                    "Receipt " + code + " has the same source and destination warehouse.");
            Map<String, Object> transfer = transfers.get(reference);
            if (transfer == null) {
                softly.fail("Receipt " + code + " refers to [" + reference + "], not a transfer the API returns.");
                continue;
            }
            softly.assertEquals(DocumentApi.textOf(r, "sourceName"), DocumentApi.textOf(transfer, "sourceName"),
                    "\"من مخزن\" of " + code + " and of its transfer " + reference + ".");
            softly.assertEquals(DocumentApi.textOf(r, "distinationName"), DocumentApi.textOf(transfer, "distinationName"),
                    "\"إلى مخزن\" of " + code + " and of its transfer " + reference + ".");
        }
        softly.assertAll();
    }

    /**
     * The approved receipts of each transfer, in the order they were made (id): every line saves
     * "كميات تم استلامها سابقاً" = what the EARLIER approved receipts of that transfer received of the item,
     * and differenceQty = المحولة − سابقاً − الآن with differenceType 1 / 2 / 0 (lines saved before the
     * difference was, differenceType empty — QC: up to INTREC2610T25-000009 —, are checked for "سابقاً" only).
     * QC 2026-12-09: the first receipt of IT2612T92-000020 (INTREC2612T102-000003) has سابقاً 1, the quantity
     * of the receipt after it.
     */
    @Test(priority = 81, groups = {"inventory", SCREEN, "api", "calculation"},
            description = "API: each approved receipt line saves سابقاً = what the earlier approved receipts of its transfer received, and الفارق = المحولة − سابقاً − الآن (type 1 / 2 / 0)")
    public void receiptLinesKeepWhatWasReceivedBefore() {
        Map<String, List<Map<String, Object>>> byTransfer = approvedReceiptsByTransfer();
        if (byTransfer.isEmpty()) {
            throw new SkipException("QC has no approved transfer receipt.");
        }
        Set<String> legacy = new java.util.TreeSet<>();
        SoftAssert softly = new SoftAssert();
        for (Map.Entry<String, List<Map<String, Object>>> transfer : byTransfer.entrySet()) {
            Map<String, BigDecimal> receivedBefore = new LinkedHashMap<>();
            for (Map<String, Object> receipt : transfer.getValue()) {
                String code = DocumentApi.textOf(receipt, "code");
                for (Map<String, Object> line : shipmentLines(shipmentById(DocumentApi.intOf(receipt, "id")))) {
                    String item = DocumentApi.textOf(line, "code");
                    BigDecimal before = receivedBefore.getOrDefault(item, BigDecimal.ZERO);
                    BigDecimal previously = number(DocumentApi.textOf(line, PREVIOUSLY_RECEIVED_QTY));
                    BigDecimal now = number(DocumentApi.textOf(line, RECEIVED_QTY));
                    BigDecimal expectedDifference = number(DocumentApi.textOf(line, TRANSFERRED_QTY)).subtract(before).subtract(now);
                    softly.assertEquals(previously.compareTo(before), 0, code + " (" + transfer.getKey() + "), item " + item
                            + ": سابقاً " + previously + ", the earlier receipts received " + before + ".");
                    receivedBefore.merge(item, now, BigDecimal::add);
                    if (line.get("differenceType") == null) {
                        legacy.add(code);
                        continue; // made before the difference was saved (QC: the receipts up to INTREC2610T25-000009)
                    }
                    softly.assertEquals(number(DocumentApi.textOf(line, "differenceQty")).compareTo(expectedDifference), 0,
                            code + " (" + transfer.getKey() + "), item " + item + ": differenceQty " + line.get("differenceQty")
                                    + ", expected " + expectedDifference + ".");
                    int type = expectedDifference.signum() > 0 ? 1 : expectedDifference.signum() < 0 ? 2 : 0;
                    softly.assertEquals(DocumentApi.intOf(line, "differenceType"), type, code + ", item " + item
                            + ": differenceType for a difference of " + expectedDifference + ".");
                }
            }
        }
        if (!legacy.isEmpty()) {
            log.info("Receipts without a saved difference (made before it was saved), difference not checked: {}", legacy);
        }
        softly.assertAll();
    }

    /**
     * Each transfer with approved receipts: its lines' "previouslyReceivedQty" = the sum its approved
     * receipts received of the item (Drafts and cancelled receipts do not count), and its status is مغلق
     * (3) when EVERY item is settled — received in full, or the shortage processed: received + the quantity
     * of the APPROVED عكسي transfers (kind 2) made for one of its receipts ≥ sent (e.g. IT2611T0-000005, 2
     * of ITM1324, for INTREC2611T0-000002) —, مستلم جزئياً (2) otherwise. A «مرتجع» transfer is left out.
     *
     * <p>2026-12-10: the shortage is counted item by item. The rule was "any approved عكسي / إضافي transfer
     * of a receipt closes the transfer", which failed on IT2612T92-000020: its عكسي IT2612T92-000023
     * settled item 55 only, so مستلم جزئياً is right.</p>
     */
    @Test(priority = 82, groups = {"inventory", SCREEN, "api", "integration", "stock-transfer"},
            description = "API: a transfer's received quantities = the sum of its approved receipts; it is مغلق when every item is received or its shortage processed (approved عكسي), مستلم جزئياً otherwise")
    public void transferReceivedQuantitiesMatchItsReceipts() {
        Map<String, List<Map<String, Object>>> byTransfer = approvedReceiptsByTransfer();
        if (byTransfer.isEmpty()) {
            throw new SkipException("QC has no approved transfer receipt.");
        }
        Map<String, Map<String, Object>> transfers = new LinkedHashMap<>();
        transferApi().findAll().forEach(t -> transfers.put(DocumentApi.textOf(t, "code"), t));
        SoftAssert softly = new SoftAssert();
        for (Map.Entry<String, List<Map<String, Object>>> entry : byTransfer.entrySet()) {
            Map<String, Object> transfer = transfers.get(entry.getKey());
            if (transfer == null || DocumentApi.intOf(transfer, StockTransferPage.TRANSFER_KIND) != 1) {
                continue; // an old transfer without "النوع": not on the list
            }
            int status = DocumentApi.intOf(transfer, "transferCycleStatus");
            if (status == StockTransferPage.STATUS_RETURNED) {
                continue;
            }
            Map<String, BigDecimal> received = new LinkedHashMap<>();
            for (Map<String, Object> receipt : entry.getValue()) {
                for (Map<String, Object> line : shipmentLines(shipmentById(DocumentApi.intOf(receipt, "id")))) {
                    received.merge(DocumentApi.textOf(line, "code"), number(DocumentApi.textOf(line, RECEIVED_QTY)), BigDecimal::add);
                }
            }
            // Shortages processed: item → quantity of the APPROVED عكسي transfers (kind 2) made for one of its
            // receipts ("معالجة فروقات التحويلات"). Item by item: IT2612T92-000023 settled item 55 of
            // INTREC2612T102-000004 only, so IT2612T92-000020 stays مستلم جزئياً (QC 2026-12-10).
            Set<String> receiptCodes = new HashSet<>();
            entry.getValue().forEach(r -> receiptCodes.add(DocumentApi.textOf(r, "code")));
            Map<String, BigDecimal> processed = new LinkedHashMap<>();
            for (Map<String, Object> reverse : transfers.values()) {
                if (DocumentApi.intOf(reverse, "recordStatus") == 1 && DocumentApi.intOf(reverse, StockTransferPage.TRANSFER_KIND) == 2
                        && receiptCodes.contains(DocumentApi.textOf(reverse, "referenceDocument"))) {
                    for (Map<String, Object> line : shipmentLines(shipmentById(DocumentApi.intOf(reverse, "id")))) {
                        processed.merge(DocumentApi.textOf(line, "code"), number(DocumentApi.textOf(line, RECEIVED_QTY)), BigDecimal::add);
                    }
                }
            }
            boolean all = true;
            List<String> open = new ArrayList<>();
            for (Map<String, Object> line : shipmentLines(shipmentById(DocumentApi.intOf(transfer, "id")))) {
                String item = DocumentApi.textOf(line, "code");
                BigDecimal got = received.getOrDefault(item, BigDecimal.ZERO);
                BigDecimal sent = number(DocumentApi.textOf(line, RECEIVED_QTY));
                softly.assertEquals(number(DocumentApi.textOf(line, PREVIOUSLY_RECEIVED_QTY)).compareTo(got), 0, entry.getKey()
                        + ", item " + item + ": received " + line.get(PREVIOUSLY_RECEIVED_QTY) + ", its approved receipts received " + got + ".");
                BigDecimal settled = got.add(processed.getOrDefault(item, BigDecimal.ZERO));
                if (settled.compareTo(sent) < 0) {
                    all = false;
                    open.add(item + " (sent " + sent + ", received " + got + ", processed " + processed.getOrDefault(item, BigDecimal.ZERO) + ")");
                }
            }
            int expected = all ? StockTransferPage.STATUS_CLOSED : StockTransferPage.STATUS_PARTLY_RECEIVED;
            softly.assertEquals(status, expected, entry.getKey() + " (receipts " + entry.getValue().stream()
                    .map(r -> DocumentApi.textOf(r, "code")).toList() + "): transferCycleStatus; items not settled: " + open + ".");
        }
        softly.assertAll();
    }

    /** Approved receipts (API list) by transfer number, oldest first (id). */
    private Map<String, List<Map<String, Object>>> approvedReceiptsByTransfer() {
        Map<String, List<Map<String, Object>>> byTransfer = new LinkedHashMap<>();
        page.api().find(r -> DocumentApi.intOf(r, "recordStatus") == 1).stream()
                .sorted(Comparator.comparingInt(r -> DocumentApi.intOf(r, "id")))
                .forEach(r -> byTransfer.computeIfAbsent(DocumentApi.textOf(r, "referenceDocument"), k -> new ArrayList<>()).add(r));
        byTransfer.remove("");
        return byTransfer;
    }

    // =====================================================================
    // Test data: approved transfers made by TransferChainBaseTest
    // =====================================================================

    /** The transfer the Drafts of the shared tests are made from, while it still waits for a receipt. */
    private ApprovedTransfer transferForDrafts;
    /** Set by a test that receives a transfer of its own ({@link #createReceiptOf}). */
    private ApprovedTransfer transferToUse;
    /** The transfer of the last receipt filled by {@link #fillNewDocument()}. */
    private ApprovedTransfer lastTransferUsed;

    /**
     * {@link #transferForDrafts} made (or made again once it is received in full / no longer offered:
     * the shared approval test receives it). Leaves the receipt list open.
     */
    private void ensureTransferForDrafts() {
        if (transferForDrafts != null) {
            int status = transferStatusOf(transferForDrafts.code());
            if (status != StockTransferPage.STATUS_UNDER_RECEIPT && status != StockTransferPage.STATUS_PARTLY_RECEIVED) {
                log.info("Transfer {} no longer waits for a receipt (transferCycleStatus {}) → a new one.", transferForDrafts.code(), status);
                transferForDrafts = null;
            }
        }
        if (transferForDrafts == null) {
            transferForDrafts = createApprovedTransfer();
        }
    }

    /** A new receipt of {@code transfer}, {@code beforeSave} run once it is filled; saved as a Draft and left open. */
    private String createReceiptOf(ApprovedTransfer transfer, Runnable beforeSave) {
        transferToUse = transfer;
        try {
            return createDocumentOrSkip(beforeSave);
        } finally {
            transferToUse = null;
        }
    }

    /** Picks {@code transfer} in "المستند المرجعي (رقم التحويل)" and downloads it; FAILS when it is not offered or brings no line. */
    private void downloadTransfer(ApprovedTransfer transfer) {
        String picked = page.pickReference(TRANSFER_FIELD, transfer.code());
        if (!transfer.code().equals(picked)) {
            if (transfer == transferForDrafts) {
                transferForDrafts = null; // the next test makes a new one
            }
            fail("The approved transfer " + transfer.code() + " is not offered in \"المستند المرجعي (رقم التحويل)\" (picked ["
                    + picked + "]).");
        }
        becomesTrue(Duration.ofSeconds(10), () -> !page.selectedText(FROM_WAREHOUSE).isBlank() && page.itemLineCount() > 0);
        assertTrue(page.itemLineCount() > 0, "Transfer " + transfer.code() + " brought no line.");
        log.info("Transfer {} downloaded: {} → {}, lines {}", transfer.code(), page.selectedText(FROM_WAREHOUSE),
                page.selectedText(TO_WAREHOUSE), page.lineNumbersByItem(RECEIVED_QTY));
    }

    /** "الكمية المستلمة الآن" = 1 on every item line of the open new receipt. */
    private void receiveOneOfEachItem() {
        for (int row = 0; row < page.lineCount(); row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                page.typeLineNumber(row, RECEIVED_QTY, "1");
            }
        }
        page.stopCellEditing();
    }

    /** Item → 1, for every item of {@code transfer}. */
    private static Map<String, BigDecimal> ones(ApprovedTransfer transfer) {
        Map<String, BigDecimal> ones = new LinkedHashMap<>();
        transfer.quantities().keySet().forEach(item -> ones.put(item, BigDecimal.ONE));
        return ones;
    }

    /** "اعتماد" on the open receipt {@code code}, then reopened: معتمد. */
    private void approveOpenReceipt(String code) {
        requireEnabled(ACTION_APPROVE, code);
        ActionOutcome outcome = performAndRecord(form, "approv", () -> {
            page.clickApproveOrDisapprove();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("approv"), "Approving " + code + " was refused: " + outcome);
        page.reopenFromList();
        assertEquals(waitUntilEquals(page::statusLabel, APPROVED), APPROVED, "Status of " + code + " after approval.");
        page.waitForGridToSettle();
        log.info("{} approved.", code);
    }

    /**
     * The approved receipt {@code code} (API {@code GET ShipmentV/<id>}): one line per item of
     * {@code transfer}, "الكمية المستلمة الآن" = {@code received}, "سابقاً" = {@code before}, and
     * differenceQty / differenceType = المحولة − سابقاً − الآن.
     */
    private void assertReceiptLines(SoftAssert softly, String code, ApprovedTransfer transfer, BigDecimal before,
                                    Map<String, BigDecimal> received) {
        Map<String, Object> record = page.recordWithCode(code);
        softly.assertNotNull(record, code + " is not returned by the API.");
        if (record == null) {
            return;
        }
        softly.assertEquals(DocumentApi.textOf(record, "referenceDocument"), transfer.code(), "Transfer of " + code + ".");
        Set<String> items = new HashSet<>();
        for (Map<String, Object> line : shipmentLines(shipmentById(DocumentApi.intOf(record, "id")))) {
            String item = DocumentApi.textOf(line, "code");
            items.add(item);
            BigDecimal sent = transfer.quantities().getOrDefault(item, BigDecimal.ZERO);
            BigDecimal now = number(DocumentApi.textOf(line, RECEIVED_QTY));
            BigDecimal expectedNow = received.getOrDefault(item, BigDecimal.ZERO);
            softly.assertEquals(now.compareTo(expectedNow), 0, code + ", item " + item + ": received " + now + ", expected " + expectedNow + ".");
            softly.assertEquals(number(DocumentApi.textOf(line, PREVIOUSLY_RECEIVED_QTY)).compareTo(before), 0,
                    code + ", item " + item + ": سابقاً " + line.get(PREVIOUSLY_RECEIVED_QTY) + ", expected " + before + ".");
            BigDecimal difference = sent.subtract(before).subtract(expectedNow);
            softly.assertEquals(number(DocumentApi.textOf(line, "differenceQty")).compareTo(difference), 0,
                    code + ", item " + item + ": differenceQty " + line.get("differenceQty") + ", expected " + difference + ".");
            int type = difference.signum() > 0 ? 1 : difference.signum() < 0 ? 2 : 0;
            softly.assertEquals(DocumentApi.intOf(line, "differenceType"), type, code + ", item " + item + ": differenceType.");
        }
        softly.assertEquals(items, transfer.quantities().keySet(), "Items of " + code + " (transfer " + transfer.code() + ").");
    }
}
