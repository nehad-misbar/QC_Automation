package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.inventory.InitialInventoryPage;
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
 * الجرد الأولي (المخزون → العمليات → الجرد الأولي).
 *
 * <p>No approval: a count is "غير مُستخدَم" until a "جرد الأصناف" is made from it, then
 * "مُستخدَم". A new count gets its lines from "انزال" (the warehouse's items). Shared tests:
 * {@link InventoryDocumentBaseTest}. Screen facts: {@link InitialInventoryPage}.</p>
 */
public class InitialInventoryTest extends InventoryDocumentBaseTest<InitialInventoryPage> {

    @Override
    protected InitialInventoryPage createPage() {
        return new InitialInventoryPage(driver);
    }

    private static final String SCREEN = "initial-inventory";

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
    @Test(priority = 17, groups = {"inventory", SCREEN, "delete"},
            description = "Delete a Draft: success, not in the API any more, and the list searched by its number does not show it")
    public void userCanDeleteDraft() {
        super.userCanDeleteDraft();
    }

    @Override
    @Test(priority = 18, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "statusesWithRule",
            description = "Toolbar of a document matches its status (enabled / disabled actions observed in QC)")
    public void toolbarMatchesStatus(String label) {
        super.toolbarMatchesStatus(label);
    }

    @Override
    @Test(priority = 19, groups = {"inventory", SCREEN, "menu"},
            description = "\"⋮\" of a saved document offers the expected items")
    public void formMenuOffersExpectedItems() {
        super.formMenuOffersExpectedItems();
    }

    @Override
    @Test(priority = 20, groups = {"inventory", SCREEN, "excel"},
            description = "⋮ → التصدير الى Excel: an .xlsx with the document's items is downloaded")
    public void userCanExportDocumentToExcel() {
        super.userCanExportDocumentToExcel();
    }

    @Override
    @Test(priority = 21, groups = {"inventory", SCREEN, "print"},
            description = "Print preview of a random document shows its number; save as PDF downloads a PDF")
    public void userCanPrintDocumentAsPdf() {
        super.userCanPrintDocumentAsPdf();
    }

    @Override
    @Test(priority = 22, groups = {"inventory", SCREEN, "log"},
            description = "Transaction log: the first entry is the creation")
    public void userCanViewTransactionLog() {
        super.userCanViewTransactionLog();
    }

    @Override
    @Test(priority = 23, groups = {"inventory", SCREEN, "exit"},
            description = "Close a viewed document, a Draft (view and edit mode) and a new one: each returns to the list")
    public void userCanExitDocument() {
        super.userCanExitDocument();
    }

    @Override
    protected String notePrefix() {
        return "جرد أولي آلي ";
    }

    @Override
    protected String statusAfterSave() {
        return InitialInventoryPage.UNUSED;
    }

    @Override
    protected String statusAfterApproval() {
        return null;
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        return Map.of(
                InitialInventoryPage.UNUSED, ToolbarRule.of(Set.of(ACTION_ADD, ACTION_EDIT, ACTION_DELETE, ACTION_PRINT), Set.of(ACTION_SAVE)),
                InitialInventoryPage.USED, ToolbarRule.of(Set.of(ACTION_ADD, ACTION_PRINT), Set.of(ACTION_DELETE, ACTION_SAVE)));
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(InitialInventoryPage.MENU_CREATE_ITEMS_COUNT, MENU_EXPORT_EXCEL);
    }

    /** الفرع → المخزن → "انزال" (the warehouse's items) → the counted quantity of line 1. */
    @Override
    protected void fillNewDocument() {
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        page.downloadItems();
        if (page.itemLineCount() == 0) {
            addItemLine();
        } else {
            page.setLineNumber(0, page.quantityColumn(), QUANTITY);
            page.fillLineExtras(0);
        }
    }

    /** A count is deleted while "غير مُستخدَم"; that is its "Draft". */
    @Override
    protected String draftForDestructiveTest() {
        return createDocumentOrSkip();
    }

    @Test(priority = 24, groups = {"inventory", SCREEN},
            description = "New count: \"الكمية الافتراضية\" = 0, \"جرد سنوي\" off, status shown only after save")
    public void newCountDefaults() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(number(page.textValue("defaultQuantity")).signum(), 0, "\"الكمية الافتراضية\" of a new count.");
        softly.assertTrue(page.isActionEnabled("isYearlyCounting"), "\"جرد سنوي\" must be editable on a new count.");
        softly.assertAll();
    }

    @Test(priority = 25, groups = {"inventory", SCREEN, "lines"},
            description = "\"انزال\" loads the warehouse's items; each line shows its available quantity")
    public void downloadLoadsWarehouseItems() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.downloadItems();
        int lines = page.itemLineCount();
        if (lines == 0) {
            throw new SkipException("The chosen warehouse [" + page.selectedText("warehouseId") + "] has no item.");
        }
        SoftAssert softly = new SoftAssert();
        for (int row = 0; row < Math.min(lines, 10); row++) {
            softly.assertFalse(page.lineText(row, "availableQty").isBlank(), "Line " + (row + 1) + " has no available quantity.");
        }
        softly.assertAll();
    }

    @Test(priority = 26, groups = {"inventory", SCREEN, "menu"},
            description = "\"انشاء جرد اصناف\" is enabled on an unused count and disabled on a used one")
    public void createItemsCountOnlyFromUnusedCount() {
        SoftAssert softly = new SoftAssert();
        if (page.openRandomWithStatus(0).isPresent()) {
            softly.assertEquals(page.menuItemStates().get(InitialInventoryPage.MENU_CREATE_ITEMS_COUNT), Boolean.TRUE,
                    "\"انشاء جرد اصناف\" on the unused " + page.code() + ".");
        }
        if (page.openRandomWithStatus(1).isPresent()) {
            softly.assertEquals(page.menuItemStates().get(InitialInventoryPage.MENU_CREATE_ITEMS_COUNT), Boolean.FALSE,
                    "\"انشاء جرد اصناف\" on the used " + page.code() + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 27, groups = {"inventory", SCREEN},
            description = "Saved count: date, \"جرد سنوي\" and \"إنزال الأصناف بكافة الوحدات\" are locked")
    public void savedCountLocksDateAndSwitches() {
        openRandomOrSkip(r -> true);
        SoftAssert softly = new SoftAssert();
        for (String id : List.of("dateAndTime-calendar-button", "isYearlyCounting", "downloadWithAllUoMs")) {
            softly.assertFalse(page.isActionEnabled(id), "\"" + id + "\" is enabled on the saved " + page.code() + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 28, groups = {"inventory", SCREEN},
            description = "The status column of the list matches the API (0 غير مُستخدَم, 1 مُستخدَم)")
    public void listStatusMatchesApi() {
        Map<String, Map<String, String>> rows = page.readListRows(List.of("code", "status"));
        SoftAssert softly = new SoftAssert();
        rows.values().forEach(row -> {
            Map<String, Object> record = page.recordWithCode(row.getOrDefault("code", ""));
            if (record != null) {
                softly.assertEquals(row.get("status"), page.statusLabelOf(record), "Status of " + row.get("code") + ".");
            }
        });
        softly.assertAll();
        assertTrue(!rows.isEmpty(), "The list shows no row.");
    }

    @Test(priority = 29, groups = {"inventory", SCREEN},
            description = "A new count is \"غير مُستخدَم\" and its counted quantity is kept after reload")
    public void newCountKeepsCountedQuantity() {
        String code = createDocumentOrSkip();
        page.reopenFromList();
        page.waitForGridToSettle();
        assertEquals(page.lineNumber(0, page.quantityColumn()).compareTo(number(QUANTITY)), 0,
                "\"الكمية المجرودة\" of line 1 of " + code + ".");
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
