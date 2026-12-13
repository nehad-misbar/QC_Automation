package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.inventory.AssemblyPage;
import com.erp.automation.pages.inventory.DisassemblyPage;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static org.testng.Assert.assertTrue;

/**
 * التفكيك (المخزون → العمليات → التفكيك).
 *
 * <p>Statuses: 0 مسودة → "اعتماد" → 1 قيد المعالجة → "⋮ انهاء عملية التفكيك" → 2 مكتمل. The
 * form shows no status label on a Draft (QC 2026-11-25), so the status after save is not
 * checked. Shared tests: {@link InventoryDocumentBaseTest}. Screen facts: {@link DisassemblyPage}.</p>
 */
public class DisassemblyTest extends InventoryDocumentBaseTest<DisassemblyPage> {

    @Override
    protected DisassemblyPage createPage() {
        return new DisassemblyPage(driver);
    }

    private static final String SCREEN = "disassembly";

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
    @Test(priority = 25, groups = {"inventory", SCREEN, "print"},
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
    @Test(priority = 28, groups = {"inventory", SCREEN, "journal"},
            description = "Journal entry of an approved document is balanced: total debit = total credit > 0")
    public void journalEntryOfApprovedDocumentIsBalanced() {
        super.journalEntryOfApprovedDocumentIsBalanced();
    }

    @Override
    protected String notePrefix() {
        return "تفكيك آلي ";
    }

    @Override
    protected String statusAfterSave() {
        return null;
    }

    @Override
    protected String statusAfterApproval() {
        return AssemblyPage.IN_PROGRESS;
    }

    @Override
    protected boolean linesNeedStock() {
        return true;
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        return Map.of(
                DRAFT, ToolbarRule.of(Set.of(ACTION_COPY, ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_APPROVE),
                        Set.of(ACTION_SAVE, ACTION_JOURNAL)),
                AssemblyPage.IN_PROGRESS, ToolbarRule.of(Set.of(ACTION_COPY, ACTION_ADD, ACTION_JOURNAL), Set.of(ACTION_SAVE)),
                AssemblyPage.COMPLETED, ToolbarRule.of(Set.of(ACTION_COPY, ACTION_ADD, ACTION_JOURNAL), Set.of(ACTION_SAVE)));
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(MENU_EXPORT_EXCEL, page.finishMenuItem());
    }

    /** الصنف (the item taken apart) → الفرع → مخزن الاخراج → مخزن الادخال; components: those it brings, else one line. */
    @Override
    protected void fillNewDocument() {
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        page.waitForGridToSettle();
        if (page.itemLineCount() == 0) {
            addItemLine();
        } else {
            fillExtrasOnItemLines();
        }
    }

    @Test(priority = 29, groups = {"inventory", SCREEN},
            description = "New operation: \"الكمية\" = 1, \"مصاريف اضافية\" = 0, تاريخ الاعتماد / الانهاء empty")
    public void newOperationDefaults() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(number(page.textValue("itemQuanity")).intValue(), 1, "\"الكمية\" of a new operation.");
        softly.assertEquals(number(page.textValue("additionalExpensesValue")).signum(), 0, "\"مصاريف اضافية\".");
        softly.assertTrue(page.textValue("finlizedDate").isBlank(), "\"تاريخ الانهاء\" of a new operation.");
        softly.assertAll();
    }

    @Test(priority = 30, groups = {"inventory", SCREEN},
            description = "\"مصاريف اضافية\" offers قيمة / نسبة")
    public void expenseTypesAreOffered() {
        openNewOrSkip();
        assertTrue(AssemblyPage.EXPENSE_TYPES.contains(page.selectRandomOption("isAdditionalExpensesRatio")),
                "Unexpected expense type.");
    }

    @Test(priority = 31, groups = {"inventory", SCREEN, "menu"},
            description = "\"انهاء العملية\" is enabled only while the operation is \"قيد المعالجة\"")
    public void finishIsEnabledOnlyWhileInProgress() {
        SoftAssert softly = new SoftAssert();
        int checked = 0;
        for (int status : List.of(0, 1, 2)) {
            if (page.openRandomWithStatus(status).isEmpty()) {
                continue;
            }
            checked++;
            boolean enabled = page.menuItemStates().getOrDefault(page.finishMenuItem(), false);
            softly.assertEquals(enabled, status == 1, "\"" + page.finishMenuItem() + "\" on " + page.code()
                    + " [" + page.statusLabels().get(status) + "].");
        }
        if (checked == 0) {
            throw new SkipException("QC has no operation on " + page.screen().title() + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 32, groups = {"inventory", SCREEN},
            description = "A completed operation has an approval date and a finish date")
    public void completedOperationHasApprovalAndFinishDates() {
        page.openRandomWithStatus(2).orElseThrow(() -> new SkipException("QC has no completed operation."));
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.approvalDate().isBlank(), "No approval date on the completed " + page.code() + ".");
        softly.assertFalse(page.textValue("finlizedDate").isBlank(), "No finish date on the completed " + page.code() + ".");
        softly.assertAll();
    }

    @Test(priority = 34, groups = {"inventory", SCREEN},
            description = "\"آلية احتساب التكلفة\" offers تكلفة الأصناف المفككة / إدخال يدوي")
    public void costMethodsAreOffered() {
        openNewOrSkip();
        assertTrue(DisassemblyPage.COST_METHODS.contains(page.selectRandomOption("isManulCalculate")), "Unexpected cost method.");
    }

    @Test(priority = 35, groups = {"inventory", SCREEN},
            description = "\"آلية التوزيع\" is disabled while there are no additional expenses")
    public void distributionIsDisabledWithoutExpenses() {
        openNewOrSkip();
        assertTrue(page.isSelectDisabled("expensessDistrbuteType"), "\"آلية التوزيع\" is enabled without expenses.");
    }

    @Test(priority = 33, groups = {"inventory", SCREEN},
            description = "Saved operations take from one warehouse and put into another (rule to confirm)")
    public void sourceAndDestinationWarehousesAreSet() {
        List<Map<String, Object>> records = page.api().findAll();
        if (records.isEmpty()) {
            throw new SkipException("QC has no operation.");
        }
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> r : records) {
            softly.assertNotNull(r.get("sourceName"), r.get("code") + " has no \"مخزن الاخراج\".");
            softly.assertNotNull(r.get("distinationName"), r.get("code") + " has no \"مخزن الادخال\".");
        }
        softly.assertAll();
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
