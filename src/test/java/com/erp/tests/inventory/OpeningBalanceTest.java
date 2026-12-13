package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.inventory.OpeningBalancePage;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * بضاعة اول مدة (المخزون → العمليات → بضاعة اول مدة).
 *
 * <p>Shared tests: {@link InventoryDocumentBaseTest}. Screen facts: {@link OpeningBalancePage}.</p>
 */
public class OpeningBalanceTest extends InventoryDocumentBaseTest<OpeningBalancePage> {

    @Override
    protected OpeningBalancePage createPage() {
        return new OpeningBalancePage(driver);
    }

    private static final String SCREEN = "opening-balance";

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
    @Test(priority = 27, groups = {"inventory", SCREEN, "print"},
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

    /** Line dates written by the generic fill (see InventoryDocumentPage#lineDates). */
    private static final java.time.LocalDate PRODUCTION_DATE = com.erp.automation.pages.inventory.InventoryDocumentPage.PRODUCTION_DATE;
    private static final java.time.LocalDate EXPIRY_DATE = com.erp.automation.pages.inventory.InventoryDocumentPage.EXPIRY_DATE;

    /** An opening balance needs an item that never had a movement (see recoverFromSaveError). */
    @Override
    protected boolean needsItemWithoutMovements() {
        return true;
    }

    /**
     * Item defined by the QC team for opening balances (2026-11-26): it has no movement in any
     * branch or warehouse. Used first on every new line; when the server refuses it, the line gets
     * an item read as "without movements" instead (see recoverFromSaveError).
     */
    public static final String OPENING_BALANCE_ITEM = "صنف لبضاعة اول مدة";

    /** Second item defined by the QC team (2026-11-26), used by {@link #backDatedDocumentKeepsItsDate()}. */
    public static final String SECOND_OPENING_BALANCE_ITEM = "صنف لبضاعة ثاني مدة";

    /** Item of the test being run when it is not {@link #OPENING_BALANCE_ITEM}; null = that one. */
    private String itemOfThisTest;

    @Override
    protected String preferredItem() {
        return itemOfThisTest != null ? itemOfThisTest : OPENING_BALANCE_ITEM;
    }

    /** QC request 2026-11-26: every run uses "صنف لبضاعة اول مدة" only. */
    @Override
    protected boolean onlyPreferredItem() {
        return true;
    }

    /**
     * Fills the editable cells of every downloaded line, keeping its item and quantity: "التكلفة"
     * when empty or 0, "تاريخ الإنتاج" / "تاريخ الانتهاء" when empty (from the calendar),
     * "المخزن" when empty, and "البيان". A cell the line does not let change is logged and kept.
     */
    private void fillDownloadedLines() {
        int lines = page.lineCount();
        for (int row = 0; row < lines; row++) {
            String item = page.lineText(row, "code");
            if (item.isEmpty()) {
                continue;
            }
            String cost = page.lineText(row, "cost").trim();
            if (cost.isEmpty() || page.lineNumber(row, "cost").signum() == 0) {
                try {
                    page.setLineNumber(row, "cost", COST);
                } catch (RuntimeException locked) {
                    log.warn("Line {} cost not set: {}", row + 1, locked.getMessage());
                }
            }
            for (Map.Entry<String, java.time.LocalDate> date : page.lineDates().entrySet()) {
                if (!page.lineText(row, date.getKey()).isBlank()) {
                    log.info("Line {} {} kept from the count: {}", row + 1, date.getKey(), page.lineText(row, date.getKey()));
                    continue;
                }
                try {
                    page.setLineDate(row, date.getKey(), date.getValue());
                } catch (RuntimeException locked) {
                    log.warn("Line {} {} not set: {}", row + 1, date.getKey(), locked.getMessage());
                }
            }
            if (page.lineText(row, "warehouseId").isBlank()) {
                try {
                    log.info("Line {} warehouseId = {}", row + 1, page.setLineOption(row, "warehouseId"));
                } catch (RuntimeException locked) {
                    log.warn("Line {} warehouseId not set: {}", row + 1, locked.getMessage());
                }
            }
            for (Map.Entry<String, String> text : page.lineTexts().entrySet()) {
                try {
                    page.setLineText(row, text.getKey(), text.getValue());
                } catch (RuntimeException locked) {
                    log.warn("Line {} {} not set: {}", row + 1, text.getKey(), locked.getMessage());
                }
            }
            page.stopCellEditing();
            log.info("Line {} ({}) filled: cost {}, {} → {}", row + 1, item, page.lineText(row, "cost"),
                    page.lineText(row, "productionDate"), page.lineText(row, "expireDate"));
        }
        // Committing the last cell can leave an empty / repeated line (QC run 16:24): only the downloaded ones stay.
        page.deleteEmptyLines();
    }

    /** True while a document made from a count is saved: no warehouse / item change on a refusal. */
    private boolean keepDownloadedLines;

    /** Server refusal when the item already has movements in the warehouse (QC run 2026-11-26 15:17). */
    private static final String PREVIOUS_MOVEMENTS = "حركات سابقة";

    /**
     * "لايمكن اتمام العملية هناك حركات سابقة": the item already has movements in this warehouse,
     * so it cannot get an opening balance there. The document gets another warehouse; the line
     * keeps "صنف لبضاعة اول مدة".
     */
    @Override
    protected boolean recoverFromSaveError(com.erp.automation.pages.components.DocumentForm.Toast toast, int attempt) {
        if (!toast.fullText().contains(PREVIOUS_MOVEMENTS) || keepDownloadedLines) {
            return false; // a document made from a count keeps its warehouse and lines: the refusal is reported
        }
        // The item is fixed ("صنف لبضاعة اول مدة"): it can already have an opening balance in this
        // warehouse (an earlier run), so the document gets another warehouse, same item.
        String before = page.selectedText("warehouseId");
        page.selectRandomOtherOption("warehouseId");
        page.confirmDialogIfShown(Duration.ofMillis(800));
        if (page.selectedText("warehouseId").equals(before)) {
            page.selectRandomOtherOption("branchId");
            page.confirmDialogIfShown(Duration.ofMillis(800));
            page.fillSelectsInOrder(List.of("warehouseId"), MAX_DEPENDENT_ATTEMPTS);
        }
        log.info("Another warehouse for [{}]: {} / {}", preferredItem(),
                page.selectedText("branchId"), page.selectedText("warehouseId"));
        if (!page.deleteAllLines()) {
            log.warn("Some lines could not be deleted: {}", page.linesSnapshot());
        }
        addItemLine();
        if (reapplyLineEdits != null) {
            reapplyLineEdits.run(); // the new line gets the edited cells again
        }
        return true;
    }

    @Override
    protected String notePrefix() {
        return "بضاعة اول مدة آلي ";
    }

    @Override
    protected String balanceField() {
        return "balance";
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        return Map.of(
                DRAFT, ToolbarRule.of(Set.of(ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_PRINT, ACTION_APPROVE, ACTION_CANCEL),
                        Set.of(ACTION_SAVE, ACTION_JOURNAL)),
                APPROVED, ToolbarRule.of(Set.of(ACTION_ADD, ACTION_PRINT, ACTION_APPROVE, ACTION_CANCEL, ACTION_JOURNAL),
                        Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE)),
                CANCELLED, ToolbarRule.of(Set.of(ACTION_ADD, ACTION_PRINT),
                        Set.of(ACTION_EDIT, ACTION_DELETE, ACTION_SAVE, ACTION_ATTACHMENTS, ACTION_APPROVE, ACTION_CANCEL,
                                ACTION_JOURNAL)));
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(MENU_EXPORT_EXCEL);
    }

    @Test(priority = 32, groups = {"inventory", SCREEN},
            description = "New opening balance: التعادل is read-only and 1 for the default currency")
    public void currencyRateIsReadOnlyOnNewDocument() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.isInputEditable("currencyFactor"), "\"التعادل\" must be read-only.");
        softly.assertEquals(number(page.textValue("currencyFactor")).compareTo(java.math.BigDecimal.ONE), 0,
                "\"التعادل\" of a new document is " + page.textValue("currencyFactor") + ", expected 1.");
        softly.assertAll();
    }

    @Test(priority = 33, groups = {"inventory", SCREEN},
            description = "\"المخزن\" offers warehouses once \"الفرع\" is chosen")
    public void warehouseIsOfferedAfterBranch() {
        openNewOrSkip();
        Map<String, String> chosen = page.fillSelectsInOrder(List.of("branchId", "warehouseId"), MAX_DEPENDENT_ATTEMPTS);
        assertFalse(chosen.getOrDefault("warehouseId", "").isBlank(),
                "No branch offered a warehouse after " + MAX_DEPENDENT_ATTEMPTS + " attempts: " + chosen);
    }

    @Test(priority = 34, groups = {"inventory", SCREEN, "validation"},
            description = "Saving a document with a header but no item line is refused")
    public void cannotSaveWithoutLines() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.setNote(uniqueNote());
        page.deleteEmptyLines();
        if (!page.waitForActionEnabled(ACTION_SAVE)) {
            return; // "حفظ" disabled without lines: nothing can be saved
        }
        ActionOutcome outcome = performAndRecord(form, "OpeningBalance", () -> {
            page.clickSave();
            page.confirmDialogIfShown(Duration.ofSeconds(3));
        });
        assertTrue(outcome.toast() == null || !outcome.toast().isSuccess(),
                "A document without lines was saved: " + outcome);
        assertTrue(form.isInMode(com.erp.automation.pages.components.DocumentForm.Mode.ADD), "The form left Add mode.");
    }

    @Test(priority = 35, groups = {"inventory", SCREEN},
            description = "List status labels match the API: 0 مسودة, 1 معتمد, 2 ملغي")
    public void listStatusesMatchApi() {
        Map<String, String> statusByCode = page.statusesOnCurrentPage();
        SoftAssert softly = new SoftAssert();
        statusByCode.forEach((code, label) -> {
            Map<String, Object> record = page.recordWithCode(code);
            if (record != null) {
                softly.assertEquals(label, page.statusLabelOf(record), "Status of " + code + " in the list vs API.");
            }
        });
        softly.assertAll();
        assertEquals(statusByCode.isEmpty(), false, "The list shows no status.");
    }

    @Test(priority = 36, groups = {"inventory", SCREEN, "lines"},
            description = "A new line takes the header's warehouse in its \"المخزن\" column")
    public void newLineTakesHeaderWarehouse() {
        openNewOrSkip();
        Map<String, String> header = page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        addItemLine();
        String warehouse = header.getOrDefault("warehouseId", "").trim();
        assertEquals(page.lineText(0, "warehouseId").trim(), warehouse,
                "\"المخزن\" of the new line differs from the header warehouse.");
    }

    @Test(priority = 37, groups = {"inventory", SCREEN, "currency"},
            description = "A foreign currency fills \"التعادل\" with a rate greater than 0 and different from 1")
    public void foreignCurrencyFillsExchangeRate() {
        openNewOrSkip();
        String local = page.selectedText("currencyId");
        String foreign = page.selectRandomOption("currencyId", o -> !o.isBlank() && !o.equals(local));
        page.confirmDialogIfShown(Duration.ofMillis(800));
        if (foreign.isBlank() || foreign.equals(local)) {
            throw new org.testng.SkipException("No foreign currency is offered.");
        }
        java.math.BigDecimal rate = number(waitUntilEquals(() -> page.textValue("currencyFactor"), "never"));
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(rate.signum() > 0, "\"التعادل\" of " + foreign + " is " + rate + ".");
        softly.assertNotEquals(rate.compareTo(java.math.BigDecimal.ONE), 0, "\"التعادل\" of " + foreign + " stayed 1.");
        softly.assertAll();
    }

    @Test(priority = 38, groups = {"inventory", SCREEN, "create"},
            description = "A document dated yesterday keeps its date after save and reload")
    public void backDatedDocumentKeepsItsDate() {
        openNewOrSkip();
        java.time.LocalDate yesterday = java.time.LocalDate.now().minusDays(1);
        itemOfThisTest = SECOND_OPENING_BALANCE_ITEM; // QC request 2026-11-26
        String code;
        try {
            fillNewDocument();
            page.setDate("date", yesterday); // after the fill, which sets today
            code = saveAndVerify(DRAFT);
        } finally {
            itemOfThisTest = null;
        }
        page.reopenFromList();
        assertTrue(page.textValue("date").startsWith(yesterday.toString()),
                "Date of " + code + " is " + page.textValue("date") + ", expected " + yesterday + ".");
    }

    @Test(priority = 39, groups = {"inventory", SCREEN, "lines", "validation"},
            description = "A line with quantity 0 is refused: the grid does not keep 0, and the document is not saved")
    public void lineWithZeroQuantityIsRefused() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.setNote(uniqueNote());
        addItemLine();
        // QC run 2026-11-26 18:56: the grid does not keep a typed 0 — "الكمية" is left EMPTY.
        // That is the first refusal; the save is then tried with what the line shows.
        String shown;
        try {
            page.setLineNumber(0, "quantity", "0");
            shown = "0";
        } catch (IllegalStateException notKept) {
            shown = page.lineText(0, "quantity").trim();
            log.info("Typing 0 in \"الكمية\": the grid shows [{}] ({}).", shown, notKept.getMessage());
        }
        page.stopCellEditing();
        if (!shown.isEmpty() && page.lineNumber(0, "quantity").signum() != 0) {
            log.info("The grid kept quantity {} instead of 0 → 0 refused by the line.", shown);
            return;
        }
        log.info("\"الكمية\" of line 1 is [{}] → the save must be refused.", shown);
        if (!page.waitForActionEnabled(ACTION_SAVE)) {
            log.info("\"حفظ\" stays disabled with quantity [{}] → refused.", shown);
            return;
        }
        ActionOutcome outcome = performAndRecord(form, "OpeningBalance", () -> {
            page.clickSave();
            page.confirmDialogIfShown(Duration.ofSeconds(3));
        });
        assertTrue(outcome.toast() == null || !outcome.toast().isSuccess(),
                "An opening balance with quantity [" + shown + "] was saved: " + outcome);
    }

    @Test(priority = 40, groups = {"inventory", SCREEN, "lines", "calculation"},
            description = "\"فترة الصلاحية\" of a line = days from \"تاريخ الإنتاج\" to \"تاريخ الانتهاء\"")
    public void validityPeriodIsDaysBetweenDates() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        addItemLine();
        long days = java.time.temporal.ChronoUnit.DAYS.between(PRODUCTION_DATE, EXPIRY_DATE);
        assertEquals(page.lineNumber(0, "period").longValue(), days,
                "\"فترة الصلاحية\" for " + PRODUCTION_DATE + " → " + EXPIRY_DATE + " (checked by hand: 2026-01-15 → 2027-06-30 = 531).");
    }

    @Test(priority = 41, groups = {"inventory", SCREEN, "lines"},
            description = "A new line gets the item's unit and packing, and the header's warehouse; every typed cell is kept after save")
    public void savedLineKeepsEveryCell() {
        String code = createDocumentOrSkip();
        page.reopenFromList();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.lineText(0, "uomId").isBlank(), "\"الوحدة\" of line 1 of " + code + " is empty.");
        softly.assertFalse(page.lineText(0, "displayPackingUnit").isBlank(), "\"العبوة\" of line 1 of " + code + " is empty.");
        softly.assertFalse(page.lineText(0, "warehouseId").isBlank(), "\"المخزن\" of line 1 of " + code + " is empty.");
        softly.assertEquals(page.lineNumber(0, "quantity").compareTo(number(QUANTITY)), 0, "\"الكمية\" of line 1.");
        softly.assertEquals(page.lineNumber(0, "cost").compareTo(number(COST)), 0, "\"التكلفة\" of line 1.");
        softly.assertTrue(page.lineText(0, "productionDate").startsWith(PRODUCTION_DATE.toString()), "\"تاريخ الإنتاج\" of line 1.");
        softly.assertTrue(page.lineText(0, "expireDate").startsWith(EXPIRY_DATE.toString()), "\"تاريخ الانتهاء\" of line 1.");
        softly.assertEquals(page.lineText(0, "note"), "سطر آلي", "\"البيان\" of line 1.");
        softly.assertFalse(page.selectedText("costCenterId").isBlank(), "\"مركز التكلفة\" of " + code + " is empty.");
        softly.assertAll();
    }

    @Test(priority = 42, groups = {"inventory", SCREEN, "download"},
            description = "\"الجرد\": an unused items count is chosen and downloaded (الفرع / المخزن / lines from the count), then the document is saved and keeps them")
    public void downloadLinesFromInventoryCount() {
        openNewOrSkip();
        assertTrue(page.hasReferencePicker("stockItemId"), "\"الجرد\" has no picker on a new opening balance.");
        String count = page.pickReference("stockItemId");
        if (count.isEmpty()) {
            throw new org.testng.SkipException("No unused \"جرد الأصناف\" is offered in \"الجرد\".");
        }
        page.waitForGridToSettle();
        // The header selects fill in after their lookups: wait (max 10 s) for "الفرع" and "المخزن".
        becomesTrue(Duration.ofSeconds(10), () -> List.of("branchId", "warehouseId").stream()
                .map(f -> page.selectedText(f).trim()).noneMatch(v -> v.isEmpty() || v.equals("اختر")));
        log.info("After downloading {}: الفرع [{}], المخزن [{}], {} line(s)", count,
                page.selectedText("branchId"), page.selectedText("warehouseId"), page.itemLineCount());
        Map<String, Object> source = new com.erp.automation.ui.DocumentApi(driver,
                com.erp.automation.pages.inventory.InventoryCountPage.API_RESOURCE)
                .find(r -> count.equals(String.valueOf(r.get("code")))).stream().findFirst().orElse(null);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(driver.getCurrentUrl().contains("origin=StockItemsOperation"),
                "The form does not say it was made from a count: " + driver.getCurrentUrl());
        softly.assertTrue(page.itemLineCount() > 0, "Count " + count + " brought no line.");
        for (int row = 0; row < page.lineCount(); row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                softly.assertTrue(page.lineNumber(row, "quantity").signum() > 0,
                        "Line " + (row + 1) + " (" + page.lineText(row, "code") + ") of count " + count + " has no quantity.");
            }
        }
        if (source == null) {
            softly.fail("Count " + count + " is not returned by the API " + com.erp.automation.pages.inventory.InventoryCountPage.API_RESOURCE + ".");
        } else {
            softly.assertEquals(page.selectedText("branchId").trim(), String.valueOf(source.get("branchName")).trim(),
                    "\"الفرع\" after downloading count " + count + ".");
            softly.assertEquals(page.selectedText("warehouseId").trim(), String.valueOf(source.get("warehouseName")).trim(),
                    "\"المخزن\" after downloading count " + count + ".");
        }
        softly.assertAll();

        // Complete the document and save it (QC request 2026-11-26): the downloaded items and
        // quantities are kept; every other editable cell is filled (QC run 19:25: "الصف 2 - التكلفة:
        // هذا الحقل مطلوب").
        List<String> downloaded = page.linesSnapshot();
        int downloadedLines = page.itemLineCount();
        fillDownloadedLines();
        if (page.itemLineCount() > downloadedLines) {
            page.deleteDuplicateItemLines(); // the copy left by committing "البيان" (QC run 16:24)
        }
        String branch = page.selectedText("branchId").trim();
        String warehouse = page.selectedText("warehouseId").trim();
        page.setNote(uniqueNote());
        String code;
        keepDownloadedLines = true;
        try {
            code = saveAndVerify(DRAFT);
        } finally {
            keepDownloadedLines = false;
        }
        log.info("{} saved from count {} with {} line(s).", code, count, downloaded.size());

        page.reopenFromList();
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> List.of("branchId", "warehouseId").stream()
                .map(f -> page.selectedText(f).trim()).noneMatch(v -> v.isEmpty() || v.equals("اختر")));
        SoftAssert saved = new SoftAssert();
        saved.assertEquals(page.textValue("stockItemId").trim(), count, "\"الجرد\" of " + code + " after save.");
        saved.assertEquals(page.selectedText("branchId").trim(), branch, "\"الفرع\" of " + code + " after save.");
        saved.assertEquals(page.selectedText("warehouseId").trim(), warehouse, "\"المخزن\" of " + code + " after save.");
        saved.assertEquals(page.linesSnapshot(), downloaded, "Lines of " + code + " differ from the ones downloaded from count " + count + ".");
        saved.assertAll();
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
