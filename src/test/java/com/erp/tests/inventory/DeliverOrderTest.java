package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.DeliverOrderPage;
import com.erp.automation.ui.DocumentApi;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * أمر التسليم (المخزون → العمليات → أمر التسليم).
 *
 * <p>Re-checked in QC on 2026-12-03 with the browser and the API. A delivery order is made from an
 * approved sales invoice ("المستند المرجعي*" → download ⬇); the saved order is read-only and has no
 * add / copy / edit / delete / approve / print / attachments, so no such test is declared (the
 * "إضافة", print, barcode, attachments and Excel-import tests that always skipped were removed).
 * Screen facts: {@link DeliverOrderPage}.</p>
 *
 * <p>Saving creates a real delivery order in QC (it cannot be deleted from this screen): the tests
 * that save deliver ONE unit of a line only. Priorities: 1–19 list and navigation, 20–29 new order,
 * 30–39 create, 40–59 rules of the screen, 60+ saved order and list views.</p>
 */
public class DeliverOrderTest extends InventoryDocumentBaseTest<DeliverOrderPage> {

    private static final String SCREEN = "deliver-orders";
    private static final String TYPE_FIELD = "operationTypeCategoryId";
    private static final String REFERENCE = "referenceDocument";

    @Override
    protected DeliverOrderPage createPage() {
        return new DeliverOrderPage(driver);
    }

    @Override
    protected String notePrefix() {
        return "أمر تسليم آلي ";
    }

    @Override
    protected String statusAfterApproval() {
        return null; // no approve button on this screen
    }

    @Override
    protected String statusAfterSave() {
        return null; // QC has Draft and Approved orders; how an order gets approved is not on this screen
    }

    @Override
    protected Map<String, ToolbarRule> toolbarRules() {
        // QC 2026-12-03, view/57 (مسودة) and view/51 (معتمد): the same toolbar.
        ToolbarRule saved = ToolbarRule.of(Set.of(ACTION_EXIT, ACTION_RECORD_SEARCH, "itemsPricing", ACTION_MENU),
                Set.of(ACTION_SAVE, ACTION_EDIT, ACTION_DELETE, ACTION_APPROVE, ACTION_CANCEL, ACTION_ADD, ACTION_COPY,
                        ACTION_PRINT, ACTION_ATTACHMENTS, ACTION_LOG, "printBarcode"));
        return Map.of(DRAFT, saved, APPROVED, saved);
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(MENU_EXPORT_EXCEL);
    }

    /**
     * النوع → المستند المرجعي (an approved sales invoice) + download → النوع again (the download
     * clears it, QC 2026-12-03) → "الكميه المسلمة" = 1 on every line → optional header → البيان.
     */
    @Override
    protected void fillNewDocument() {
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        if (!page.hasReferencePicker(REFERENCE) || page.pickReference(REFERENCE).isEmpty()) {
            throw new SkipException("No sales invoice is offered for a new delivery order.");
        }
        if (page.isSelectEmpty(TYPE_FIELD)) {
            log.warn("Loading the invoice cleared \"النوع\" → chosen again.");
            page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        }
        if (page.itemLineCount() == 0) {
            throw new SkipException("The chosen sales invoice brought no line (fully delivered?).");
        }
        deliverOneUnitOnEveryLine();
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        fillExtrasOnItemLines();
    }

    private void deliverOneUnitOnEveryLine() {
        for (int row = 0; row < page.lineCount(); row++) {
            if (page.lineText(row, "code").isBlank()) {
                continue;
            }
            BigDecimal open = page.lineNumber(row, DeliverOrderPage.DOCUMENT_QUANTITY);
            String delivered = open.compareTo(BigDecimal.ONE) >= 0 ? "1" : open.toPlainString();
            page.setLineNumber(row, DeliverOrderPage.DELIVERED, delivered);
        }
        page.stopCellEditing();
    }

    /** New order → "النوع" → the invoice {@code wanted} (random when null) downloaded; returns its number. */
    private String newOrderFromInvoice(String wanted) {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        String invoice = page.pickReference(REFERENCE, wanted);
        if (invoice.isEmpty()) {
            throw new SkipException("Sales invoice " + (wanted == null ? "(any)" : wanted) + " is not offered.");
        }
        page.waitForGridToSettle();
        return invoice;
    }

    /** Leaves a new, unsaved order (confirms the discard question). */
    private void discardNewOrder() {
        if (page.isFormOpen()) {
            page.closeForm();
        }
    }

    // =====================================================================
    // 1–19: shared list and navigation tests (steps in InventoryDocumentBaseTest)
    // =====================================================================

    @Override
    @Test(priority = 1, groups = {"inventory", SCREEN, "navigation"},
            description = "المخزون → العمليات → أمر التسليم opens the list, with \"جديد\"")
    public void menuLinkOpensList() {
        super.menuLinkOpensList();
    }

    @Override
    @Test(priority = 2, groups = {"inventory", SCREEN, "list"},
            description = "The list shows its 17 columns (الرقم المرجعي … البيان)")
    public void listShowsExpectedColumns() {
        super.listShowsExpectedColumns();
    }

    @Override
    @Test(priority = 3, groups = {"inventory", SCREEN, "list"},
            description = "The list total (pager) equals the number of delivery orders in the API")
    public void listTotalMatchesApi() {
        super.listTotalMatchesApi();
    }

    @Override
    @Test(priority = 4, groups = {"inventory", SCREEN, "navigation", "list"},
            description = "List row ⋯ → \"عرض\" opens that order")
    public void userCanOpenDocumentFromListRowActions() {
        super.userCanOpenDocumentFromListRowActions();
    }

    @Override
    @Test(priority = 5, groups = {"inventory", SCREEN, "navigation", "list"},
            description = "Double-click on a list row opens that order")
    public void userCanOpenDocumentByDoubleClickOnListRow() {
        super.userCanOpenDocumentByDoubleClickOnListRow();
    }

    @Override
    @Test(priority = 6, groups = {"inventory", SCREEN, "search"},
            description = "List search by number shows that order")
    public void userCanSearchListByCode() {
        super.userCanSearchListByCode();
    }

    @Override
    @Test(priority = 7, groups = {"inventory", SCREEN, "search"},
            description = "List search for a text no order has shows no rows")
    public void listSearchWithoutMatchShowsNoRows() {
        super.listSearchWithoutMatchShowsNoRows();
    }

    @Override
    @Test(priority = 8, groups = {"inventory", SCREEN, "search"},
            description = "Record search (magnifier) in the form opens the order typed")
    public void userCanOpenDocumentFromRecordSearch() {
        super.userCanOpenDocumentFromRecordSearch();
    }

    @Override
    @Test(priority = 9, groups = {"inventory", SCREEN, "navigation"},
            description = "Record navigation: first / −10 / back / next / +10 / last open the expected order, its position and the button states")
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
    @Test(priority = 11, groups = {"inventory", SCREEN, "list"},
            description = "Filter (group) the list by status: each group holds its status only and matches the API count")
    public void userCanFilterListByStatus() {
        super.userCanFilterListByStatus();
    }

    @Override
    @Test(priority = 12, groups = {"inventory", SCREEN, "list"},
            description = "List → Kanban: same orders and statuses as the list page; a card opens its order; back to the list")
    public void userCanSwitchListToKanbanAndBack() {
        super.userCanSwitchListToKanbanAndBack();
    }

    // =====================================================================
    // 20–29: new order
    // =====================================================================

    @Override
    @Test(priority = 20, groups = {"inventory", SCREEN, "new"},
            description = "\"جديد\" opens an empty order in Add mode: today's date, no approval date, no edit / delete / approve")
    public void newButtonOpensEmptyDocument() {
        super.newButtonOpensEmptyDocument();
    }

    @Override
    @Test(priority = 21, groups = {"inventory", SCREEN, "new", "validation"},
            description = "A new order marks النوع، المستند المرجعي، العميل / المورد، الفرع، المخزن with *")
    public void newDocumentMarksRequiredFields() {
        super.newDocumentMarksRequiredFields();
    }

    @Override
    @Test(priority = 22, groups = {"inventory", SCREEN, "new"},
            description = "A new order shows the line columns (الكمية، الكميه المسلمة، الفارق، التواريخ …)")
    public void newDocumentShowsLineColumns() {
        super.newDocumentShowsLineColumns();
    }

    @Override
    @Test(priority = 23, groups = {"inventory", SCREEN, "new", "validation"},
            description = "An empty order cannot be saved: save disabled, or an error and the required fields marked")
    public void userCannotSaveEmptyDocument() {
        super.userCannotSaveEmptyDocument();
    }

    @Test(priority = 24, groups = {"inventory", SCREEN, "new"},
            description = "New order: المخزن, رقم الفاتورة and تاريخ التسليم are read-only; تسعير الأصناف is disabled")
    public void sourceFieldsAreLockedOnNewOrder() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.isSelectDisabled("sourceId"), "\"المخزن\" is editable on a new delivery order.");
        softly.assertFalse(page.isInputEditable("vendorInvoiceCode"), "\"رقم الفاتورة\" is editable.");
        softly.assertFalse(page.isInputEditable("deadline"), "\"تاريخ التسليم\" is editable.");
        softly.assertFalse(page.isActionEnabled("itemsPricing"), "\"تسعير الأصناف\" is enabled on an empty order.");
        softly.assertTrue(page.isActionEnabled(ACTION_EXIT), "\"خروج\" is disabled.");
        softly.assertAll();
    }

    @Test(priority = 25, groups = {"inventory", SCREEN, "new"},
            description = "\"النوع\" offers امر تسليم جديد، تسليم عميل، تسليم فرع، تسليم مشروع، تسليم موظف، تسليم متنوع")
    public void typeOffersTheDeliveryTypes() {
        openNewOrSkip();
        List<String> options = page.selectOptions(TYPE_FIELD);
        assertEquals(Set.copyOf(options), Set.copyOf(DeliverOrderPage.TYPES), "Options of \"النوع\".");
    }

    @Test(priority = 26, groups = {"inventory", SCREEN, "new"},
            description = "The number is empty on a new order and given once \"النوع\" is chosen: DETA<yyMM>…")
    public void numberIsGivenWhenTypeIsChosen() {
        openNewOrSkip();
        assertTrue(page.code().isBlank(), "A new order shows a number before \"النوع\": " + page.code());
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        String start = DeliverOrderPage.NUMBER_START + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMM"));
        String number = waitUntilEquals(() -> page.code().startsWith(start) ? start : page.code(), start);
        assertEquals(number, start, "Number after choosing \"النوع\" [" + page.selectedText(TYPE_FIELD) + "]: " + page.code());
    }

    @Test(priority = 27, groups = {"inventory", SCREEN, "new", "source"},
            description = "The \"المستند المرجعي\" picker offers approved sales invoices (SI…) only")
    public void pickerOffersApprovedSalesInvoices() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        List<Map<String, String>> rows = page.referencePickerRows();
        log.info("Picker rows (page 1): {}", rows);
        assertFalse(rows.isEmpty(), "The picker of \"المستند المرجعي\" offers no document.");
        SoftAssert softly = new SoftAssert();
        for (Map<String, String> row : rows) {
            softly.assertTrue(row.getOrDefault("invoiceCode", "").startsWith("SI"), "Not a sales invoice: " + row);
            softly.assertEquals(row.getOrDefault("invoiceStatus", ""), APPROVED, "Not an approved invoice: " + row);
        }
        softly.assertAll();
    }

    /**
     * QC 2026-12-03 (SI2608-000001 and SI2608-000002): after the download العميل / المورد, العملة and
     * الفرع are filled from the invoice and locked, but "المخزن*" stays EMPTY and locked, although the
     * invoice has a warehouse and the saved orders of SI2608-000001 show "مخزن اختبار الدمام".
     */
    @Test(priority = 28, groups = {"inventory", SCREEN, "new", "source"},
            description = "After loading a sales invoice: العميل / المورد، العملة، الفرع and المخزن are filled from it and locked; its lines are loaded")
    public void invoiceFillsHeaderAndLines() {
        String invoice = newOrderFromInvoice(null);
        try {
            SoftAssert softly = new SoftAssert();
            for (Map.Entry<String, String> field : DeliverOrderPage.FIELDS_FROM_INVOICE.entrySet()) {
                boolean filled = becomesTrue(Duration.ofSeconds(10), () -> !page.isSelectEmpty(field.getKey()));
                softly.assertTrue(filled, "\"" + field.getValue() + "\" is empty after loading " + invoice + ".");
                softly.assertTrue(page.isSelectDisabled(field.getKey()), "\"" + field.getValue() + "\" can be changed after loading " + invoice + ".");
            }
            softly.assertFalse(page.isInputEditable(REFERENCE), "\"المستند المرجعي\" can be typed after loading " + invoice + ".");
            softly.assertTrue(page.itemLineCount() > 0, invoice + " brought no line.");
            softly.assertAll();
        } finally {
            discardNewOrder();
        }
    }

    /** QC 2026-12-03: "امر تسليم جديد" was chosen, then the download of SI2608-000002 emptied it (and the number). */
    @Test(priority = 29, groups = {"inventory", SCREEN, "new", "source"},
            description = "Loading the sales invoice keeps the chosen \"النوع\" and the number")
    public void loadingInvoiceKeepsTypeAndNumber() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        String type = page.selectedText(TYPE_FIELD);
        becomesTrue(Duration.ofSeconds(10), () -> !page.code().isBlank());
        String number = page.code();
        try {
            if (page.pickReference(REFERENCE).isEmpty()) {
                throw new SkipException("No sales invoice is offered.");
            }
            SoftAssert softly = new SoftAssert();
            softly.assertEquals(page.selectedText(TYPE_FIELD), type, "\"النوع\" after loading the invoice.");
            softly.assertEquals(page.code(), number, "Number after loading the invoice.");
            softly.assertAll();
        } finally {
            discardNewOrder();
        }
    }

    // =====================================================================
    // 30–39: create (saves a real order: one unit per line)
    // =====================================================================

    @Override
    @Test(priority = 30, groups = {"inventory", SCREEN, "create"},
            description = "Create an order from a sales invoice (one unit per line): saved, number given, in the API")
    public void userCanCreateDocument() {
        super.userCanCreateDocument();
    }

    @Override
    @Test(priority = 31, groups = {"inventory", SCREEN, "create", "lines"},
            description = "A new order keeps its header and lines after save and reload")
    public void savedDocumentKeepsHeaderAndLines() {
        super.savedDocumentKeepsHeaderAndLines();
    }

    // =====================================================================
    // 40–59: rules of the screen
    // =====================================================================

    @Test(priority = 40, groups = {"inventory", SCREEN, "calculation"},
            description = "Saved orders: line \"الفارق\" = الكمية − الكميه المسلمة")
    public void lineDifferenceIsDocumentMinusDelivered() {
        openRandomOrSkip(r -> true);
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        int checked = 0;
        for (int row = 0; row < page.lineCount(); row++) {
            if (page.lineText(row, "code").isEmpty()) {
                continue;
            }
            BigDecimal expected = page.lineNumber(row, DeliverOrderPage.DOCUMENT_QUANTITY)
                    .subtract(page.lineNumber(row, DeliverOrderPage.DELIVERED));
            softly.assertEquals(page.lineNumber(row, DeliverOrderPage.DIFFERENCE).compareTo(expected), 0,
                    "Line " + (row + 1) + " of " + page.code() + ": الفارق " + page.lineText(row, DeliverOrderPage.DIFFERENCE)
                            + " ≠ " + expected + ".");
            checked++;
        }
        assertTrue(checked > 0, page.code() + " has no item line.");
        softly.assertAll();
    }

    @Test(priority = 41, groups = {"inventory", SCREEN, "calculation"},
            description = "New order: typing \"الكميه المسلمة\" updates \"الفارق\" = الكمية − المسلمة (not saved)")
    public void differenceFollowsTypedDeliveredQuantity() {
        String invoice = newOrderFromInvoice(null);
        try {
            int row = firstItemRow();
            assertTrue(row >= 0, invoice + " brought no line.");
            BigDecimal open = page.lineNumber(row, DeliverOrderPage.DOCUMENT_QUANTITY);
            BigDecimal typed = open.compareTo(BigDecimal.ONE) > 0 ? BigDecimal.ONE : open;
            page.setLineNumber(row, DeliverOrderPage.DELIVERED, typed.toPlainString());
            page.stopCellEditing();
            BigDecimal expected = open.subtract(typed);
            boolean ok = becomesTrue(Duration.ofSeconds(5),
                    () -> page.lineNumber(row, DeliverOrderPage.DIFFERENCE).compareTo(expected) == 0);
            assertTrue(ok, invoice + ": الفارق shows " + page.lineText(row, DeliverOrderPage.DIFFERENCE)
                    + " after delivering " + typed + " of " + open + " (expected " + expected + ").");
        } finally {
            discardNewOrder();
        }
    }

    /**
     * QC 2026-12-03, SI2608-000001: the invoice has 2; DETA2608T20-000001 (معتمد) delivered 1, so a
     * new order offers 1. The Draft DETA2608T20-000002 (1) is NOT deducted.
     */
    @Test(priority = 42, groups = {"inventory", SCREEN, "source", "calculation"},
            description = "\"الكمية\" of a new order = quantity of the sales invoice − what its APPROVED delivery orders delivered")
    public void newOrderOffersQuantityStillToDeliver() {
        Map<String, List<Map<String, Object>>> byInvoice = page.api().findAll().stream()
                .filter(r -> DocumentApi.textOf(r, REFERENCE).startsWith("SI"))
                .collect(Collectors.groupingBy(r -> DocumentApi.textOf(r, REFERENCE)));
        String invoice = byInvoice.entrySet().stream()
                .filter(e -> e.getValue().stream().anyMatch(r -> DocumentApi.intOf(r, "recordStatus") == 1))
                .map(Map.Entry::getKey).findFirst()
                .orElseThrow(() -> new SkipException("No sales invoice has an approved delivery order in QC."));

        // Delivered by the approved orders of that invoice, per item name.
        Map<String, BigDecimal> delivered = new HashMap<>();
        for (Map<String, Object> order : byInvoice.get(invoice)) {
            if (DocumentApi.intOf(order, "recordStatus") != 1) {
                continue;
            }
            page.openDocument(order.get("id"));
            page.waitForGridToSettle();
            for (int row = 0; row < page.lineCount(); row++) {
                String item = page.lineText(row, "itemId").trim();
                if (!item.isEmpty()) {
                    delivered.merge(item, page.lineNumber(row, DeliverOrderPage.DELIVERED), BigDecimal::add);
                }
            }
        }
        page.closeForm();
        log.info("{}: delivered by approved orders {}", invoice, delivered);

        newOrderFromInvoice(invoice);
        try {
            String invoiceId = page.sourceInvoiceId();
            assertFalse(invoiceId.isEmpty(), "The URL does not name the sales invoice: " + driver.getCurrentUrl());
            Map<String, BigDecimal> invoiced = new HashMap<>();
            for (Map<String, Object> line : DeliverOrderPage.invoiceLines(page.saleInvoice(invoiceId))) {
                invoiced.merge(DocumentApi.textOf(line, "itemName").trim(),
                        new BigDecimal(String.valueOf(line.get("quantity"))), BigDecimal::add);
            }
            SoftAssert softly = new SoftAssert();
            int checked = 0;
            for (int row = 0; row < page.lineCount(); row++) {
                String item = page.lineText(row, "itemId").trim();
                if (item.isEmpty() || !invoiced.containsKey(item)) {
                    continue;
                }
                BigDecimal expected = invoiced.get(item).subtract(delivered.getOrDefault(item, BigDecimal.ZERO));
                softly.assertEquals(page.lineNumber(row, DeliverOrderPage.DOCUMENT_QUANTITY).compareTo(expected), 0,
                        invoice + " / " + item + ": \"الكمية\" " + page.lineText(row, DeliverOrderPage.DOCUMENT_QUANTITY)
                                + ", invoice " + invoiced.get(item) + " − delivered " + delivered.getOrDefault(item, BigDecimal.ZERO) + ".");
                checked++;
            }
            softly.assertTrue(checked > 0, "No line of " + invoice + " could be compared with the invoice " + invoiced + ".");
            softly.assertAll();
        } finally {
            discardNewOrder();
        }
    }

    /**
     * NEEDS CONFIRMATION (rule expected in an ERP, not seen in QC): QC 2026-12-03 accepted 5 typed on a
     * line offering 1 ("الفارق" −4) without a message; the save was not tried by hand. SKIPS when
     * "المخزن" is empty (the save would be refused for that reason, not for the quantity). If the
     * save is accepted, a delivery order of more than the invoice is left in QC and the test FAILS.
     */
    @Test(priority = 43, groups = {"inventory", SCREEN, "validation", "needs-confirmation"},
            description = "(Needs confirmation) Delivering more than \"الكمية\" is refused on save")
    public void deliveringMoreThanRemainingIsRefused() {
        String invoice = newOrderFromInvoice(null);
        try {
            if (page.isSelectEmpty(TYPE_FIELD)) {
                page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
            }
            if (page.isSelectEmpty("sourceId")) {
                throw new SkipException("\"المخزن\" is empty after loading " + invoice
                        + " (see invoiceFillsHeaderAndLines): the save cannot be judged for the quantity.");
            }
            int row = firstItemRow();
            assertTrue(row >= 0, invoice + " brought no line.");
            BigDecimal open = page.lineNumber(row, DeliverOrderPage.DOCUMENT_QUANTITY);
            page.setLineNumber(row, DeliverOrderPage.DELIVERED, open.add(BigDecimal.ONE).toPlainString());
            page.stopCellEditing();
            page.setNote(uniqueNote());
            page.clickSave();
            DocumentForm.Toast toast;
            try {
                toast = form.waitForToast();
            } catch (org.openqa.selenium.TimeoutException none) {
                toast = null;
            }
            log.info("Save with {} delivered of {} → {}", open.add(BigDecimal.ONE), open, toast);
            assertFalse(toast != null && toast.isSuccess(), "A delivery of " + open.add(BigDecimal.ONE) + " of " + open
                    + " (" + invoice + ") was saved: " + toast + " — " + page.code());
            assertTrue(form.isInMode(DocumentForm.Mode.ADD), "The form left Add mode after the refused save.");
        } finally {
            discardNewOrder();
        }
    }

    @Test(priority = 44, groups = {"inventory", SCREEN, "source"},
            description = "Every delivery order refers to an approved sales invoice (SI…)")
    public void deliveryOrdersReferToSalesInvoices() {
        List<Map<String, Object>> records = page.api().findAll();
        if (records.isEmpty()) {
            throw new SkipException("QC has no delivery order.");
        }
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> r : records) {
            softly.assertTrue(DocumentApi.textOf(r, REFERENCE).startsWith("SI"),
                    r.get("code") + " refers to [" + r.get(REFERENCE) + "].");
            softly.assertTrue(DocumentApi.textOf(r, "code").startsWith(DeliverOrderPage.NUMBER_START),
                    "Number " + r.get("code") + " does not start with " + DeliverOrderPage.NUMBER_START + ".");
        }
        softly.assertAll();
    }

    // =====================================================================
    // 60+: saved order
    // =====================================================================

    @Test(priority = 60, groups = {"inventory", SCREEN, "form"},
            description = "A saved order (Draft or Approved) is read-only: every header field locked, no edit / delete")
    public void savedOrderIsReadOnly() {
        openRandomOrSkip(r -> true);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.editableHeaderInputs(), List.of(), "Editable text fields on " + code + ".");
        softly.assertEquals(page.enabledHeaderSelects(), List.of(), "Enabled lists on " + code + ".");
        softly.assertFalse(page.hasAction(ACTION_EDIT) && page.isActionEnabled(ACTION_EDIT), "\"تعديل\" is offered on " + code + ".");
        softly.assertFalse(page.hasAction(ACTION_DELETE) && page.isActionEnabled(ACTION_DELETE), "\"حذف\" is offered on " + code + ".");
        softly.assertAll();
    }

    /**
     * QC 2026-12-03: DETA2608T20-000001 and -000002 show "العميل / المورد*" EMPTY in the form, while
     * the list shows the account (عملاء الفرع 1) and a new order from the same invoice fills it.
     */
    @Test(priority = 61, groups = {"inventory", SCREEN, "form"},
            description = "A saved order shows its النوع، المستند المرجعي، العميل / المورد، الفرع and المخزن (as in the list)")
    public void savedOrderShowsItsRequiredHeader() {
        Map<String, Object> record = openRandomOrSkip(r -> true);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.textValue(REFERENCE).trim(), DocumentApi.textOf(record, REFERENCE).trim(), "\"المستند المرجعي\" of " + code + ".");
        for (String field : List.of(TYPE_FIELD, "partnerId", "branchId", "sourceId")) {
            boolean filled = becomesTrue(Duration.ofSeconds(10), () -> !page.isSelectEmpty(field));
            softly.assertTrue(filled, "Required \"" + field + "\" is empty on " + code + ".");
        }
        String branch = DocumentApi.textOf(record, "branchName").trim();
        if (!branch.isEmpty()) {
            softly.assertEquals(page.selectedText("branchId"), branch, "\"الفرع\" of " + code + ".");
        }
        String warehouse = DocumentApi.textOf(record, "sourceName").trim();
        if (!warehouse.isEmpty()) {
            softly.assertEquals(page.selectedText("sourceId"), warehouse, "\"المخزن\" of " + code + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 62, groups = {"inventory", SCREEN, "form"},
            description = "Status and \"تاريخ الاعتماد\" of the form match the list (API): an approved order has its approval date, a Draft none")
    public void statusAndApprovalDateMatchApi() {
        Map<String, Object> record = openRandomOrSkip(r -> true);
        String code = page.waitForCode();
        String expected = page.statusLabelOf(record);
        String approval = DocumentApi.textOf(record, "approvalDate");
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(waitUntilEquals(page::statusLabel, expected), expected, "Status of " + code + ".");
        if (APPROVED.equals(expected)) {
            softly.assertTrue(approval.length() >= 10, code + " is approved but has no approval date in the API.");
            if (approval.length() >= 10) {
                softly.assertEquals(page.approvalDate(), approval.substring(0, 10), "\"تاريخ الاعتماد\" of " + code + ".");
            }
        } else {
            softly.assertTrue(page.approvalDate().isBlank(), "Draft " + code + " shows approval date " + page.approvalDate() + ".");
        }
        softly.assertAll();
    }

    @Override
    @Test(priority = 63, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "statusesWithRule",
            description = "Toolbar of a Draft / an Approved order: تسعير الأصناف، بحث السجل، ⋮، خروج enabled; save disabled; no add / copy / edit / delete / approve / cancel / print / attachments")
    public void toolbarMatchesStatus(String label) {
        super.toolbarMatchesStatus(label);
    }

    @Override
    @Test(priority = 64, groups = {"inventory", SCREEN, "menu"},
            description = "\"⋮\" of a saved order offers \"التصدير الى Excel\"")
    public void formMenuOffersExpectedItems() {
        super.formMenuOffersExpectedItems();
    }

    @Override
    @Test(priority = 65, groups = {"inventory", SCREEN, "excel"},
            description = "⋮ → التصدير الى Excel: an .xlsx with the order's items is downloaded")
    public void userCanExportDocumentToExcel() {
        super.userCanExportDocumentToExcel();
    }

    @Override
    @Test(priority = 66, groups = {"inventory", SCREEN, "pricing"},
            description = "\"تسعير الأصناف\": Sales → Pricing opens with the order's items")
    public void userCanOpenItemsPricing() {
        super.userCanOpenItemsPricing();
    }

    @Override
    @Test(priority = 67, groups = {"inventory", SCREEN, "exit"},
            description = "Close a viewed order, a Draft and a new order: each returns to the list")
    public void userCanExitDocument() {
        super.userCanExitDocument();
    }
}
