package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.InventoryDocumentPage;
import com.erp.automation.pages.inventory.SupplyOrderPage;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * أمر التوريد (المخزون → العمليات → أمر التوريد).
 *
 * <p>Shared tests: {@link InventoryDocumentBaseTest}. Screen facts: {@link SupplyOrderPage}.</p>
 */
public class SupplyOrderTest extends InventoryDocumentBaseTest<SupplyOrderPage> {

    @Override
    protected SupplyOrderPage createPage() {
        return new SupplyOrderPage(driver);
    }

    private static final String SCREEN = "supply-orders";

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
        return "أمر توريد آلي ";
    }

    @Override
    protected String balanceField() {
        return "balance";
    }

    /**
     * QC 2026-11-30 (API ShipmentV/filter/1, 150 supply orders): "balance" is the total in the local
     * currency (= "forignBalance" × "currencyFactor"), "forignBalance" the total in the document
     * currency, the one the line totals add up to (RO2611T74-000001: 20 × 11 = 220). Given only for a
     * foreign currency.
     */
    @Override
    protected String foreignBalanceField() {
        return "forignBalance";
    }

    /**
     * QC run 2026-11-29 13:58: Draft RO2610T7-000046 has no "الفرع" / "المخزن", so it cannot be
     * saved again. Only Drafts with "الحساب"، "الفرع" and "المخزن" are opened for editing.
     */
    @Override
    protected java.util.function.Predicate<Map<String, Object>> savableDraft() {
        return r -> hasValue(r, "accountName") && hasValue(r, "branchName") && hasValue(r, "sourceName");
    }

    /**
     * QC 2026-11-25: an Approved order keeps delete enabled and a Cancelled one too
     * (SO view 46 / 55). Whether that is intended needs confirmation, so "delete" is not
     * part of those two rules.
     */
    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        return Map.of(
                DRAFT, ToolbarRule.of(Set.of(ACTION_COPY, ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_APPROVE, ACTION_CANCEL),
                        Set.of(ACTION_SAVE, ACTION_JOURNAL)),
                APPROVED, ToolbarRule.of(Set.of(ACTION_COPY, ACTION_ADD, ACTION_APPROVE, ACTION_CANCEL, ACTION_JOURNAL),
                        Set.of(ACTION_SAVE)),
                CANCELLED, ToolbarRule.of(Set.of(ACTION_COPY, ACTION_ADD),
                        Set.of(ACTION_EDIT, ACTION_SAVE, ACTION_ATTACHMENTS, ACTION_APPROVE, ACTION_CANCEL, ACTION_JOURNAL)));
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(MENU_EXPORT_EXCEL);
    }

    @Test(priority = 32, groups = {"inventory", SCREEN},
            description = "\"تكاليف الأصناف\" offers: متوسط التكلفة، آخر سعر توريد، أقل سعر شراء، سعر المورد")
    public void itemCostMethodsAreOffered() {
        openNewOrSkip();
        String chosen = page.selectRandomOption("itemsCostsMethode");
        assertTrue(SupplyOrderPage.COST_METHODS.contains(chosen), "Unexpected cost method [" + chosen + "].");
    }

    /** How many "انزال من" sources are tried before giving up when their lists are empty. */
    private static final int MAX_SOURCE_ATTEMPTS = 4;

    /**
     * Optional fixed "انزال من" source and document, with the branch and warehouse to choose first.
     * null (default) = a random source and document, as before. QC 2026-11-29 used
     * "التسويات المخزنية" / "IA2608T0-000006" / "فرع1-حأ" / "مخزن1-حأ" (64 lines, different items)
     * to find why editing lines changed their items; back to random after that run passed (QC request).
     */
    private static final String PINNED_SOURCE = null;
    private static final String PINNED_NUMBER = null;
    private static final String PINNED_BRANCH = null;
    private static final String PINNED_WAREHOUSE = null;

    /**
     * QC request 2026-11-29: "انزال من" is not only checked, the order is completed like "جديد" and
     * saved. Steps: "جديد" → required header → "انزال من" (one of the inventory sources) → "الرقم":
     * a source document from its picker, then download → every other field filled like "جديد" →
     * empty cells of the downloaded lines filled (their items kept) → one line added by hand
     * ("اضافة سطر", QC request 2026-11-29) → save → reopened from the list with the same lines.
     */
    @Test(priority = 33, groups = {"inventory", SCREEN, "download"},
            description = "\"انزال من\": an inventory source and one of its documents are downloaded, the order is completed like \"جديد\" with one more line and saved; it keeps its lines after reopening")
    public void downloadFromOffersEveryInventorySource() {
        openNewOrSkip();
        if (page.isSelectDisabled("downloadFrom")) {
            throw new SkipException("\"انزال من\" is disabled on a new supply order.");
        }
        // 1. The required header, like "جديد".
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        if (PINNED_BRANCH != null) {
            page.selectOption("branchId", PINNED_BRANCH);
            page.confirmDialogIfShown(java.time.Duration.ofMillis(800));
            page.selectOption("sourceId", PINNED_WAREHOUSE);
            page.confirmDialogIfShown(java.time.Duration.ofMillis(800));
            log.info("Pinned header: الفرع [{}], المخزن [{}].", page.selectedText("branchId"), page.selectedText("sourceId"));
        }

        // 2. "انزال من" + "الرقم": another source when the chosen one offers no document.
        String numberField = page.downloadNumberField();
        assertTrue(!numberField.isEmpty(), "\"الرقم\" beside \"انزال من\" was not found on a new supply order.");
        Set<String> tried = new java.util.LinkedHashSet<>();
        String source = "";
        String number = "";
        int sourceAttempts = PINNED_SOURCE == null ? MAX_SOURCE_ATTEMPTS : 1;
        for (int attempt = 1; attempt <= sourceAttempts && number.isEmpty(); attempt++) {
            source = PINNED_SOURCE != null
                    ? page.selectOption("downloadFrom", PINNED_SOURCE)
                    : page.selectRandomOption("downloadFrom", o -> !o.isBlank() && !o.equals("اختر") && !tried.contains(o));
            page.confirmDialogIfShown(java.time.Duration.ofMillis(800));
            assertTrue(InventoryDocumentPage.DOWNLOAD_SOURCES.contains(source), "Unexpected source [" + source + "].");
            if (!tried.add(source)) {
                break; // every offered source was tried
            }
            if (!becomesTrue(java.time.Duration.ofSeconds(5), () -> page.hasReferencePicker(numberField))) {
                log.warn("\"الرقم\" has no picker after \"انزال من\" = [{}] ({}/{}).", source, attempt, MAX_SOURCE_ATTEMPTS);
                continue;
            }
            number = page.pickReference(numberField, PINNED_NUMBER);
            if (number.isEmpty()) {
                log.warn("\"انزال من\" = [{}] offers no document → another source ({}/{}).", source, attempt, MAX_SOURCE_ATTEMPTS);
            }
        }
        if (number.isEmpty() && PINNED_NUMBER != null) {
            org.testng.Assert.fail("\"انزال من\" = [" + PINNED_SOURCE + "]: document " + PINNED_NUMBER + " could not be chosen in \"الرقم\".");
        }
        if (number.isEmpty()) {
            throw new SkipException("No \"انزال من\" source offered a document to download (tried " + tried + ").");
        }
        page.waitForGridToSettle();
        becomesTrue(java.time.Duration.ofSeconds(10), () -> page.itemLineCount() > 0);
        int downloaded = page.itemLineCount();
        log.info("\"انزال من\" = [{}], \"الرقم\" = [{}]: {} line(s) downloaded.", source, number, downloaded);
        assertTrue(downloaded > 0, source + " " + number + " brought no line.");
        // The item of every downloaded line, to check that editing / adding lines never changes it
        // (QC run 2026-11-29 16:38: after the edits every line showed the same item, so the clean-up
        // took 63 of the 64 lines for repeats and deleted them).
        List<String> downloadedByRow = itemsByRow(downloaded);
        log.info("Downloaded items: {}", downloadedByRow);

        // 3. The rest of the document, like "جديد": header fields still empty, optional header
        //    (with any required select still empty, e.g. "الحساب التحليلي"), "البيان", then the lines.
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.fillOptionalHeader();
        page.waitForGridToSettle();
        fillDownloadedLines();
        assertSameItems(downloadedByRow, "after filling the downloaded lines");
        // QC run 2026-11-29 16:14: committing "البيان" of the downloaded line left a copy of it (same
        // item) that was not rendered yet, so it was not removed and "اضافة سطر" was counted wrong.
        settleLines();

        // 4. One more line added by hand ("اضافة سطر"), like "جديد": an item that is not one of the
        //    downloaded ones (a repeated item would be removed on save), every editable cell filled.
        Set<String> downloadedItems = itemCodes();
        int before = page.itemLineCount();
        List<String> beforeAdd = itemsByRow(before);
        String added = "";
        for (int attempt = 1; attempt <= MAX_SOURCE_ATTEMPTS && added.isEmpty(); attempt++) {
            String item = addItemLine();
            page.stopCellEditing();
            page.waitForGridToSettle();
            assertSameItems(beforeAdd, "after \"اضافة سطر\" with item " + item);
            settleLines();
            if (downloadedItems.contains(item)) {
                log.warn("Added item {} is already a downloaded line → removed, another item ({}/{}).", item, attempt, MAX_SOURCE_ATTEMPTS);
            } else {
                added = item;
            }
        }
        assertTrue(!added.isEmpty(), "No item other than the downloaded ones could be added after " + MAX_SOURCE_ATTEMPTS + " attempts.");
        // Lines as they will be saved (QC run 2026-11-29 16:14: right after "اضافة سطر" the grid held
        // 3 lines — committing the last cell leaves a copy line, as on "جديد" — and the check failed).
        Set<String> items = itemCodes();
        log.info("Lines before save: {} (items {}).", page.itemLineCount(), items);
        assertTrue(items.contains(added), "The added item " + added + " is not in the lines before save: " + items + ".");
        assertEquals(page.itemLineCount(), before + 1, "\"اضافة سطر\" with item " + added + ": lines " + items + ".");
        page.setNote(uniqueNote());

        // 5. Save and check it like "جديد": success, number, Draft, in the API.
        String code = saveAndVerify(DRAFT);
        page.waitForGridToSettle();
        List<String> lines = page.linesSnapshot();
        log.info("{} saved from {} {} with {} line(s), item {} added by hand.", code, source, number, lines.size(), added);

        page.reopenFromList();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.itemLineCount(), before + 1, "Lines of " + code + " after reopening: the downloaded ones + 1 added.");
        softly.assertTrue(itemCodes().contains(added), "The added item " + added + " is not in " + code + " after reopening.");
        softly.assertEquals(page.linesSnapshot(), lines, "Lines of " + code + " (from " + source + " " + number + ") after reopening.");
        softly.assertAll();
    }

    /**
     * The lines as "جديد" saves them: editing stopped, the grid settled, then the empty lines and
     * the copies of a line (same item) left by committing its last cell are removed.
     */
    private void settleLines() {
        page.stopCellEditing();
        page.waitForGridToSettle();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
        page.waitForGridToSettle();
    }

    /**
     * "رمز الصنف / اسم الصنف" of line {@code row}. Both are checked: QC team 2026-11-29 17:20, the
     * NAMES became the same on every line while the checks read only the code.
     */
    private String itemOf(int row) {
        return page.lineText(row, "code").trim() + " / " + page.lineText(row, "itemId").trim();
    }

    /** "رمز الصنف / اسم الصنف" of each of the first {@code count} lines, in order. */
    private List<String> itemsByRow(int count) {
        List<String> codes = new java.util.ArrayList<>();
        for (int row = 0; row < count; row++) {
            codes.add(itemOf(row));
        }
        return codes;
    }

    /**
     * Fails (before any clean-up deletes lines) when one of the lines no longer has the item it had:
     * {@code expected} = item of each line, in order.
     */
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
        log.info("Items of the {} line(s) unchanged {}.", expected.size(), when);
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

    /**
     * Fills the empty cells of every downloaded line, keeping its item: "الكمية" when 0, "التكلفة"
     * when empty or 0, the dates when empty (from the calendar); "البيان" is left as downloaded (see
     * below). A cell the line does not let change is logged and kept.
     */
    private void fillDownloadedLines() {
        int lines = page.lineCount();
        for (int row = 0; row < lines; row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            String next = row + 1 < lines ? itemOf(row + 1) : null;
            String itemBefore = itemOf(row);
            for (Map.Entry<String, String> number : Map.of(page.quantityColumn(), QUANTITY, page.costColumn(), COST).entrySet()) {
                String shown = page.lineText(row, number.getKey()).trim();
                if (shown.isEmpty() || page.lineNumber(row, number.getKey()).signum() == 0) {
                    try {
                        page.setLineNumber(row, number.getKey(), number.getValue());
                    } catch (RuntimeException locked) {
                        log.warn("Line {} {} not set: {}", row + 1, number.getKey(), locked.getMessage());
                    }
                }
            }
            for (Map.Entry<String, java.time.LocalDate> date : page.lineDates().entrySet()) {
                if (!page.lineText(row, date.getKey()).isBlank()) {
                    continue;
                }
                try {
                    page.setLineDate(row, date.getKey(), date.getValue());
                } catch (RuntimeException locked) {
                    log.warn("Line {} {} not set: {}", row + 1, date.getKey(), locked.getMessage());
                }
            }
            // "البيان" (the last cell) is NOT written on a downloaded line. QC runs 2026-11-29 16:14 and
            // 16:18: committing it adds a copy row that gets the downloaded item only seconds later; it
            // looked empty, was not removed, and the item chosen next by "اضافة سطر" went into it and
            // was replaced by the downloaded item (adding a line by hand works, QC team 2026-11-29).
            page.stopCellEditing();
            // Which edit changes the items (QC run 2026-11-29 16:38): this line and the next one.
            String itemNow = itemOf(row);
            String nextNow = next == null ? null : itemOf(row + 1);
            if (!itemNow.equals(itemBefore) || (next != null && !next.equals(nextNow))) {
                org.testng.Assert.fail("Editing line " + (row + 1) + " (quantity / cost / dates) changed the items: line "
                        + (row + 1) + " " + itemBefore + " → " + itemNow + (next == null ? "" : ", line " + (row + 2) + " " + next + " → " + nextNow) + ".");
            }
            log.info("Line {} ({}) filled: quantity {}, cost {}", row + 1, item,
                    page.lineText(row, page.quantityColumn()), page.lineText(row, page.costColumn()));
        }
        // Committing the last cell can leave an empty / repeated line (QC run 2026-11-26 16:24).
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
    }

    /**
     * "نسخ", then (QC request 2026-11-29) the copy is completed like "جديد" and saved:
     * <ol>
     *     <li>a random supply order → "نسخ": Add mode, another number, the same lines;</li>
     *     <li>every header field changes (all selects, "الفرع" / "المخزن" too, dates, texts,
     *     "البيان"), then any required field left empty is filled;</li>
     *     <li>every cell of EVERY line changes except "اسم الصنف" (unit, quantity, cost, dates,
     *     "البيان"); the item of each line must stay;</li>
     *     <li>one line is added by hand ("اضافة سطر") with an item not on the order;</li>
     *     <li>save → reopened from the list: the edits and the new line are kept;</li>
     *     <li>the source order is reopened: same status and same lines as before "نسخ".</li>
     * </ol>
     */
    @Test(priority = 34, groups = {"inventory", SCREEN, "copy"},
            description = "\"نسخ\": the copy has the lines of the source; every header field and every line cell are changed, one line is added, it is saved and kept after reopening; the source is unchanged")
    public void copyOpensUnsavedDocumentWithSameLines() {
        Map<String, Object> source = openRandomOrSkip(r -> true);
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

        // 2. Every header field of the copy changes; a field emptied by another is filled again.
        Map<String, String> copied = editableValues();
        log.info("Copy of {}: {} line(s), {}", code, page.itemLineCount(), copied);
        editEveryHeaderField();
        // QC run 2026-11-29 18:16: the new "الفرع" (فرع تقارير موردين) has no warehouse, so "المخزن"
        // stayed empty and "اضافة سطر" was not shown. Like "جديد": a required field left empty makes
        // the one before it change (another branch) until it has an option.
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.fillRequiredEmptySelects();
        page.waitForGridToSettle();
        log.info("Copy header after the edit: {}", page.headerValues(page.headerSelectsToFill()));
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
            log.info("Copy line {} ({}) edited: quantity {}, cost {}", row + 1, item,
                    page.lineText(row, page.quantityColumn()), page.lineText(row, page.costColumn()));
        }
        assertSameItems(itemsBefore, "after editing every line of the copy");
        settleLines();

        // 4. One more line, with an item not on the order.
        Set<String> itemsOnCopy = itemCodes();
        String added = "";
        for (int attempt = 1; attempt <= MAX_SOURCE_ATTEMPTS && added.isEmpty(); attempt++) {
            String item = addItemLine();
            page.stopCellEditing();
            page.waitForGridToSettle();
            assertSameItems(itemsBefore, "after \"اضافة سطر\" with item " + item + " on the copy");
            settleLines();
            if (itemsOnCopy.contains(item)) {
                log.warn("Item {} is already on the copy → removed, another item ({}/{}).", item, attempt, MAX_SOURCE_ATTEMPTS);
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
            kept.assertEquals(page.lineNumber(row, page.quantityColumn()).compareTo(new java.math.BigDecimal(editedQuantity())), 0,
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

    @Test(priority = 35, groups = {"inventory", SCREEN},
            description = "An approved supply order has an approval date")
    public void approvedOrderHasApprovalDate() {
        page.openRandomWithStatus(1).orElseThrow(() -> new SkipException("QC has no approved supply order."));
        assertEquals(page.statusLabel(), APPROVED);
        assertTrue(!page.approvalDate().isBlank(), "Approved order " + page.code() + " has no approval date.");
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
