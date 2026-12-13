package com.erp.tests.inventory;

import com.erp.automation.base.InventoryDocumentBaseTest;
import com.erp.automation.pages.inventory.ReceivedNotificationPage;
import com.erp.automation.ui.DocumentApi;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_APPROVE;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_ATTACHMENTS;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_SAVE;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.APPROVED;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.DRAFT;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.MENU_EXPORT_EXCEL;
import static com.erp.automation.pages.inventory.ReceivedNotificationPage.RECEIVE_ORDER_COLUMN;
import static com.erp.automation.pages.inventory.ReceivedNotificationPage.TYPE_COLUMN;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * إشعارات اوامر الاستلام (المخزون → العمليات → إشعارات اوامر الاستلام).
 *
 * <p>Re-checked in QC on 2026-12-03 with the browser and the API (26 notifications, 5 types,
 * 11 Draft / 15 Approved). Notifications are made by an approved receive order, never on this
 * screen, so no "جديد" / "إضافة" / edit / delete / Excel-import test is
 * declared; attachments are added and deleted from the 📎 icon in view mode (56–57). The list has no number column: {@link ReceivedNotificationPage} rebuilds each row's
 * number ({@code <receive order>-<type>}), so the shared list tests check real rows. The list
 * API has no status; the status (مسودة / معتمد) comes from {@code GET …/<id>}.</p>
 *
 * <p>Priorities: 1–19 shared list and navigation, 20–39 list / API rules of the screen,
 * 40–59 the opened notification, 60–69 Kanban, 70+ approval (changes QC data, reverted).</p>
 */
public class ReceivedNotificationTest extends InventoryDocumentBaseTest<ReceivedNotificationPage> {

    private static final String SCREEN = "received-notification";
    private final Random random = new Random();

    @Override
    protected ReceivedNotificationPage createPage() {
        return new ReceivedNotificationPage(driver);
    }

    @Override
    protected String statusAfterApproval() {
        return null; // the list "status" is the type; approval is checked by the tests 70+
    }

    @Override
    protected String statusGroupLabel() {
        return "نوع الإشعار";
    }

    @Override
    protected List<String> expectedMenuItems() {
        return List.of(MENU_EXPORT_EXCEL);
    }

    // =====================================================================
    // 1–19: shared list and navigation tests (steps in InventoryDocumentBaseTest)
    // =====================================================================

    @Override
    @Test(priority = 1, groups = {"inventory", SCREEN, "navigation"},
            description = "المخزون → العمليات → إشعارات اوامر الاستلام opens the list")
    public void menuLinkOpensList() {
        super.menuLinkOpensList();
    }

    @Override
    @Test(priority = 2, groups = {"inventory", SCREEN, "list"},
            description = "The list shows its 9 columns (نوع الإشعار … الملاحظات)")
    public void listShowsExpectedColumns() {
        super.listShowsExpectedColumns();
    }

    @Override
    @Test(priority = 3, groups = {"inventory", SCREEN, "list"},
            description = "The list total (pager) equals the number of notifications in the API")
    public void listTotalMatchesApi() {
        super.listTotalMatchesApi();
    }

    @Override
    @Test(priority = 4, groups = {"inventory", SCREEN, "list"},
            description = "Row ⋯ offers \"عرض\", which opens that notification")
    public void userCanOpenDocumentFromListRowActions() {
        super.userCanOpenDocumentFromListRowActions();
    }

    @Override
    @Test(priority = 5, groups = {"inventory", SCREEN, "list"},
            description = "Double-click on a list row opens that notification")
    public void userCanOpenDocumentByDoubleClickOnListRow() {
        super.userCanOpenDocumentByDoubleClickOnListRow();
    }

    @Override
    @Test(priority = 6, groups = {"inventory", SCREEN, "search"},
            description = "List search by the full notification number (e.g. PURCHDR…-Quantity) shows that notification")
    public void userCanSearchListByCode() {
        super.userCanSearchListByCode();
    }

    @Override
    @Test(priority = 7, groups = {"inventory", SCREEN, "search"},
            description = "List search for a text no notification has shows no rows")
    public void listSearchWithoutMatchShowsNoRows() {
        super.listSearchWithoutMatchShowsNoRows();
        assertEquals(page.listRowCount(), 0, "Rows are still shown for a text no notification has.");
    }

    @Override
    @Test(priority = 8, groups = {"inventory", SCREEN, "search"},
            description = "Record search (magnifier) in the form opens the notification typed")
    public void userCanOpenDocumentFromRecordSearch() {
        super.userCanOpenDocumentFromRecordSearch();
    }

    @Override
    @Test(priority = 9, groups = {"inventory", SCREEN, "navigation"},
            description = "Record navigation: first / −10 / back / next / +10 / last open the expected notification, its position and the button states")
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
            description = "التصفيات → تجميع حسب \"نوع الإشعار\": each group holds its type only and matches the API count")
    public void userCanFilterListByStatus() {
        super.userCanFilterListByStatus();
    }

    // =====================================================================
    // 20–39: list and API rules of the screen
    // =====================================================================

    @Test(priority = 20, groups = {"inventory", SCREEN, "list"},
            description = "The list has no \"جديد\": notifications are created by a receive order")
    public void listHasNoNewButton() {
        assertFalse(page.isNewButtonShown(), "\"جديد\" is shown on the notifications list.");
    }

    @Test(priority = 21, groups = {"inventory", SCREEN, "search"},
            description = "List search by a receive-order number shows exactly the notifications of that order")
    public void listSearchByReceiveOrderShowsItsNotifications() {
        List<Map<String, Object>> records = page.api().findAll();
        if (records.isEmpty()) {
            throw new SkipException("QC has no notification.");
        }
        String order = DocumentApi.textOf(records.get(random.nextInt(records.size())), RECEIVE_ORDER_COLUMN);
        Set<String> expected = records.stream().filter(r -> order.equals(DocumentApi.textOf(r, RECEIVE_ORDER_COLUMN)))
                .map(ReceivedNotificationPage::expectedNumber).collect(Collectors.toSet());
        page.searchList(order);
        waitUntil("the notifications of " + order, Duration.ofSeconds(10),
                () -> new HashSet<>(page.visibleListCodes()).equals(expected));
    }

    @Test(priority = 22, groups = {"inventory", SCREEN, "list"},
            description = "\"نوع الإشعار\" of every list row (all pages) is the label of its API type")
    public void notificationTypesInListMatchApi() {
        requireRows();
        Map<String, Map<String, Object>> byId = new HashMap<>();
        page.api().findAll().forEach(r -> byId.put(String.valueOf(r.get("id")), r));
        page.goToFirstListPage();
        SoftAssert softly = new SoftAssert();
        Set<String> seen = new HashSet<>();
        for (int listPage = 1; listPage <= 20; listPage++) {
            Map<String, Map<String, String>> rows = page.readListRows(List.of(TYPE_COLUMN, RECEIVE_ORDER_COLUMN));
            for (Map.Entry<String, Map<String, String>> row : rows.entrySet()) {
                Map<String, Object> record = byId.get(row.getKey());
                if (record == null) {
                    softly.fail("List row " + row.getKey() + " " + row.getValue() + " is not in the API.");
                    continue;
                }
                seen.add(row.getKey());
                String expected = ReceivedNotificationPage.TYPES.getOrDefault(DocumentApi.intOf(record, TYPE_COLUMN),
                        "type " + record.get(TYPE_COLUMN));
                softly.assertEquals(row.getValue().getOrDefault(TYPE_COLUMN, ""), expected,
                        "\"نوع الإشعار\" of " + ReceivedNotificationPage.expectedNumber(record) + ".");
            }
            if (!page.isListNextPageEnabled()) {
                break;
            }
            page.goToNextPage();
        }
        softly.assertEquals(seen.size(), byId.size(), "Rows read on all list pages.");
        softly.assertAll();
    }

    @Test(priority = 23, groups = {"inventory", SCREEN, "api"},
            description = "Every notification type in QC is one of the 5 known types (الكمية، السعر، الخصم، الاصناف الغير مرغوبة، خصومات الاصناف)")
    public void everyNotificationTypeIsKnown() {
        Set<Integer> types = page.api().findAll().stream().map(r -> DocumentApi.intOf(r, TYPE_COLUMN))
                .collect(Collectors.toCollection(java.util.TreeSet::new));
        log.info("Notification types in QC: {}", types);
        Set<Integer> unknown = new HashSet<>(types);
        unknown.removeAll(ReceivedNotificationPage.TYPES.keySet());
        assertTrue(unknown.isEmpty(), "Unknown notification type(s) " + unknown + ": add them to ReceivedNotificationPage.TYPES.");
    }

    @Test(priority = 24, groups = {"inventory", SCREEN, "api"},
            description = "The number of every notification is <receive order>-<type> (-Quantity, -Cost, -Discount, -Items, -ItemDiscount)")
    public void notificationNumberIsReceiveOrderAndType() {
        List<Map<String, Object>> records = page.api().findAll();
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> r : records) {
            softly.assertEquals(DocumentApi.textOf(r, "code"), ReceivedNotificationPage.expectedNumber(r),
                    "Number of notification id " + r.get("id") + " (type " + r.get(TYPE_COLUMN) + ").");
        }
        softly.assertAll();
    }

    @Test(priority = 25, groups = {"inventory", SCREEN, "api"},
            description = "A receive order has at most one notification of each type")
    public void oneNotificationPerTypeForEachReceiveOrder() {
        Map<String, List<Object>> byOrderAndType = new LinkedHashMap<>();
        for (Map<String, Object> r : page.api().findAll()) {
            byOrderAndType.computeIfAbsent(DocumentApi.textOf(r, RECEIVE_ORDER_COLUMN) + " / type " + r.get(TYPE_COLUMN),
                    k -> new ArrayList<>()).add(r.get("id"));
        }
        Map<String, List<Object>> duplicates = byOrderAndType.entrySet().stream().filter(e -> e.getValue().size() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        assertTrue(duplicates.isEmpty(), "Receive orders with the same notification type twice (ids): " + duplicates);
    }

    @Test(priority = 26, groups = {"inventory", SCREEN, "api"},
            description = "Every notification belongs to an existing, APPROVED receive order")
    public void notificationsBelongToApprovedReceiveOrders() {
        Map<Object, Map<String, Object>> orders = page.receiveOrdersById();
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> r : page.api().findAll()) {
            Map<String, Object> order = orders.get(String.valueOf(r.get("purchaseReceivedId")));
            if (order == null) {
                softly.fail(r.get("code") + ": receive order id " + r.get("purchaseReceivedId") + " is not in the API.");
                continue;
            }
            softly.assertEquals(DocumentApi.textOf(order, "code"), DocumentApi.textOf(r, RECEIVE_ORDER_COLUMN),
                    r.get("code") + ": number of its receive order.");
            softly.assertEquals(DocumentApi.intOf(order, "recordStatus"), 1,
                    r.get("code") + ": its receive order " + order.get("code") + " is not approved.");
        }
        softly.assertAll();
    }

    @Test(priority = 27, groups = {"inventory", SCREEN, "api"},
            description = "Supplier, representative, warehouse, branch, cost center and purchase order of a notification are those of its receive order")
    public void notificationHeaderMatchesItsReceiveOrder() {
        Map<Object, Map<String, Object>> orders = page.receiveOrdersById();
        List<String> fields = List.of("vendorName", "representitiveName", "warehouseName", "branchName",
                "costCenterName", "purchaseOrderCode");
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> r : page.api().findAll()) {
            Map<String, Object> order = orders.get(String.valueOf(r.get("purchaseReceivedId")));
            if (order == null) {
                continue; // reported by notificationsBelongToApprovedReceiveOrders
            }
            for (String field : fields) {
                softly.assertEquals(DocumentApi.textOf(r, field).trim(), DocumentApi.textOf(order, field).trim(),
                        r.get("code") + ": \"" + field + "\" differs from its receive order " + order.get("code") + ".");
            }
        }
        softly.assertAll();
    }

    /**
     * QC 2026-12-03: PURCHDR2608-000015 refers to PO2608-000041 ("المستند المرجعي") but its
     * "purchaseOrderCode" is empty, so its two notifications show no "كود أمر الشراء" in the list.
     */
    @Test(priority = 28, groups = {"inventory", SCREEN, "api"},
            description = "\"كود أمر الشراء\" of a notification is the purchase order its receive order refers to (المستند المرجعي)")
    public void purchaseOrderIsTheReceiveOrderReference() {
        Map<Object, Map<String, Object>> orders = page.receiveOrdersById();
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> r : page.api().findAll()) {
            Map<String, Object> order = orders.get(String.valueOf(r.get("purchaseReceivedId")));
            if (order == null) {
                continue;
            }
            String reference = DocumentApi.textOf(order, "referenceDocument").trim();
            if (reference.startsWith("PO")) {
                softly.assertEquals(DocumentApi.textOf(r, "purchaseOrderCode").trim(), reference,
                        r.get("code") + ": \"كود أمر الشراء\" (its receive order " + order.get("code") + " refers to " + reference + ").");
            }
        }
        softly.assertAll();
    }

    @Test(priority = 29, groups = {"inventory", SCREEN, "api"},
            description = "\"allNotificationPosted\" of a receive order is true exactly when all its notifications are approved")
    public void receiveOrderFlagMatchesApprovalOfItsNotifications() {
        Map<Object, Map<String, Object>> orders = page.receiveOrdersById();
        Map<String, List<Integer>> statusesByOrder = new LinkedHashMap<>();
        for (Map<String, Object> details : page.allDetails()) {
            statusesByOrder.computeIfAbsent(String.valueOf(details.get("purchaseReceivedId")), k -> new ArrayList<>())
                    .add(ReceivedNotificationPage.recordStatus(details));
        }
        SoftAssert softly = new SoftAssert();
        for (Map.Entry<String, List<Integer>> entry : statusesByOrder.entrySet()) {
            Map<String, Object> order = orders.get(entry.getKey());
            if (order == null) {
                continue;
            }
            boolean allApproved = entry.getValue().stream().allMatch(s -> s == 1);
            softly.assertEquals(DocumentApi.isTrue(order, "allNotificationPosted"), allApproved,
                    order.get("code") + ": allNotificationPosted vs. the statuses of its notifications " + entry.getValue() + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 30, groups = {"inventory", SCREEN, "api", "lines"},
            description = "Every line of every notification: |الفارق| = |الكمية في الفاتورة − الكمية المستلمة|")
    public void differenceIsBetweenInvoiceAndReceivedQuantity() {
        SoftAssert softly = new SoftAssert();
        int checked = 0;
        for (Map<String, Object> details : page.allDetails()) {
            for (Map<String, Object> line : ReceivedNotificationPage.lines(details)) {
                BigDecimal invoice = decimal(line.get("quantity"));
                BigDecimal received = decimal(line.get("receivedQty"));
                BigDecimal difference = decimal(line.get("differenceQty"));
                softly.assertEquals(difference.abs().compareTo(invoice.subtract(received).abs()), 0,
                        details.get("code") + " / " + line.get("itemName") + ": الفارق " + difference
                                + ", الكمية في الفاتورة " + invoice + ", المستلمة " + received + ".");
                checked++;
            }
        }
        log.info("{} notification lines checked.", checked);
        softly.assertAll();
    }

    @Test(priority = 31, groups = {"inventory", SCREEN, "api", "lines"},
            description = "A quantity notification lists only items whose received quantity differs from the invoice quantity")
    public void quantityNotificationListsOnlyItemsWithDifference() {
        SoftAssert softly = new SoftAssert();
        boolean any = false;
        for (Map<String, Object> details : page.allDetails()) {
            if (DocumentApi.intOf(details, TYPE_COLUMN) != ReceivedNotificationPage.TYPE_QUANTITY) {
                continue;
            }
            any = true;
            List<Map<String, Object>> lines = ReceivedNotificationPage.lines(details);
            softly.assertFalse(lines.isEmpty(), details.get("code") + " has no line.");
            for (Map<String, Object> line : lines) {
                softly.assertNotEquals(decimal(line.get("differenceQty")).signum(), 0,
                        details.get("code") + " lists " + line.get("itemName") + " with no quantity difference.");
            }
        }
        if (!any) {
            throw new SkipException("QC has no quantity notification.");
        }
        softly.assertAll();
    }

    /**
     * Notifications created before this date are not checked by {@link #differenceIsReceivedMinusInvoiced()}:
     * QC 2026-12-03, all 17 notifications created 2026-08-12 … 2026-08-19 use the opposite sign
     * (الفاتورة − المستلمة, e.g. PURCHDR2608-000002-Quantity: 100 / 90 → +10), all 9 created from
     * 2026-10-21 on use المستلمة − الفاتورة; none was created in between. Kept as old data by decision
     * of 2026-12-03.
     */
    private static final LocalDate DIFFERENCE_SIGN_FROM = LocalDate.of(2026, 8, 20);

    /**
     * الفارق = الكمية المستلمة − الكمية في الفاتورة (confirmed 2026-12-03): negative = received less,
     * positive = received more. Only notifications created on or after {@link #DIFFERENCE_SIGN_FROM}.
     */
    @Test(priority = 32, groups = {"inventory", SCREEN, "api", "lines"},
            description = "الفارق = الكمية المستلمة − الكمية في الفاتورة (− نقص، + زيادة); notifications created from 2026-08-20")
    public void differenceIsReceivedMinusInvoiced() {
        SoftAssert softly = new SoftAssert();
        int checked = 0;
        List<String> skipped = new ArrayList<>();
        for (Map<String, Object> details : page.allDetails()) {
            String created = DocumentApi.textOf(details, "createDate");
            if (created.length() < 10 || LocalDate.parse(created.substring(0, 10)).isBefore(DIFFERENCE_SIGN_FROM)) {
                skipped.add(String.valueOf(details.get("code")));
                continue;
            }
            for (Map<String, Object> line : ReceivedNotificationPage.lines(details)) {
                BigDecimal expected = decimal(line.get("receivedQty")).subtract(decimal(line.get("quantity")));
                softly.assertEquals(decimal(line.get("differenceQty")).compareTo(expected), 0,
                        details.get("code") + " / " + line.get("itemName") + ": الفارق " + line.get("differenceQty")
                                + ", expected " + expected + " (المستلمة " + line.get("receivedQty")
                                + " − الفاتورة " + line.get("quantity") + ").");
                checked++;
            }
        }
        log.info("{} lines checked; {} notification(s) created before {} not checked: {}",
                checked, skipped.size(), DIFFERENCE_SIGN_FROM, skipped);
        if (checked == 0) {
            throw new SkipException("No notification line created from " + DIFFERENCE_SIGN_FROM + ".");
        }
        softly.assertAll();
    }

    // =====================================================================
    // 40–59: the opened notification
    // =====================================================================

    @Test(priority = 40, groups = {"inventory", SCREEN, "form"},
            description = "A notification opens with its number, its receive order as \"المستند المرجعي\" and its type")
    public void notificationShowsItsReceiveOrderAndType() {
        Map<String, Object> record = openRandomOrSkip(r -> r.get(RECEIVE_ORDER_COLUMN) != null);
        String expected = ReceivedNotificationPage.expectedNumber(record);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.waitForCode(), expected, "Number of notification id " + record.get("id") + ".");
        softly.assertEquals(page.textValue("referenceDocument").trim(), DocumentApi.textOf(record, RECEIVE_ORDER_COLUMN),
                "\"المستند المرجعي\" of " + expected + ".");
        softly.assertFalse(page.textValue("notificationType").isBlank(), "\"نوع الإشعار\" of " + expected + " is empty.");
        softly.assertAll();
    }

    /** Was bug 3 of the docs (view/1: supplier, branch and warehouse empty in the form). */
    @Test(priority = 41, groups = {"inventory", SCREEN, "form"},
            description = "The form shows the supplier, branch, warehouse, cost center and representative of the list")
    public void formHeaderMatchesList() {
        Map<String, Object> record = openRandomOrSkip(r -> true);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        Map<String, String> fields = Map.of(
                "vendorId", "vendorName",
                "branchId", "branchName",
                "warehouseId", "warehouseName",
                "costCenterId", "costCenterName",
                "purchaseRepresentativeId", "representitiveName");
        SoftAssert softly = new SoftAssert();
        for (Map.Entry<String, String> field : fields.entrySet()) {
            String expected = DocumentApi.textOf(record, field.getValue()).trim();
            if (expected.isEmpty()) {
                continue;
            }
            // The supplier is shown as "<code> - <name>" (QC 2026-12-03: "SUPAGE27 - مورد1-صأ").
            boolean shown = becomesTrue(Duration.ofSeconds(10), () -> page.selectedText(field.getKey()).contains(expected));
            softly.assertTrue(shown, "\"" + field.getKey() + "\" of " + code + ": list [" + expected
                    + "], form [" + page.selectedText(field.getKey()) + "].");
        }
        softly.assertAll();
    }

    @Test(priority = 42, groups = {"inventory", SCREEN, "form"},
            description = "Every header field is read-only; no add / copy / edit / delete / cancel / undo / barcode / log / journal; save disabled")
    public void notificationIsReadOnly() {
        openRandomOrSkip(r -> true);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.editableHeaderInputs(), List.of(), "Editable text fields on " + code + ".");
        softly.assertEquals(page.enabledHeaderSelects(), List.of(), "Enabled lists on " + code + ".");
        softly.assertFalse(page.isActionEnabled(ACTION_SAVE), "\"حفظ\" is enabled on " + code + ".");
        for (String id : ReceivedNotificationPage.ABSENT_ACTIONS) {
            softly.assertFalse(page.hasAction(id), "\"" + id + "\" is offered on " + code + ".");
        }
        softly.assertAll();
    }

    @DataProvider(name = "recordStatuses")
    public Object[][] recordStatuses() {
        return new Object[][]{{DRAFT}, {APPROVED}};
    }

    private static int recordStatusOf(String label) {
        return ReceivedNotificationPage.RECORD_STATUSES.entrySet().stream().filter(e -> e.getValue().equals(label))
                .map(Map.Entry::getKey).findFirst().orElseThrow();
    }

    private Map<String, Object> openWithStatusOrSkip(String label) {
        int status = recordStatusOf(label);
        return page.openRandomWithDetails(d -> ReceivedNotificationPage.recordStatus(d) == status)
                .orElseThrow(() -> new SkipException("QC has no [" + label + "] notification."));
    }

    @Test(priority = 43, groups = {"inventory", SCREEN, "toolbar"}, dataProvider = "recordStatuses",
            description = "Toolbar of a Draft / an Approved notification: print, pricing, attachments, record search, approve, ⋮, exit enabled; save disabled; approve button reads اعتماد / الغاء اعتماد")
    public void toolbarMatchesNotificationStatus(String label) {
        openWithStatusOrSkip(label);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        for (String id : ReceivedNotificationPage.ENABLED_ACTIONS) {
            softly.assertTrue(page.hasAction(id) && page.waitForActionEnabled(id), "\"" + id + "\" must be enabled on " + code + " [" + label + "].");
        }
        for (String id : ReceivedNotificationPage.DISABLED_ACTIONS) {
            softly.assertFalse(page.hasAction(id) && page.isActionEnabled(id), "\"" + id + "\" must be disabled on " + code + " [" + label + "].");
        }
        String title = page.actionTitle(ACTION_APPROVE);
        log.info("Approve button of {} [{}]: [{}]", code, label, title);
        if (title.isEmpty()) {
            log.warn("The approve button of {} has no readable tooltip: its label is not checked.", code);
        } else {
            softly.assertEquals(title, DRAFT.equals(label) ? "اعتماد" : "الغاء اعتماد", "Approve button of " + code + " [" + label + "].");
        }
        softly.assertAll();
    }

    @Test(priority = 44, groups = {"inventory", SCREEN, "form"}, dataProvider = "recordStatuses",
            description = "Status badge (مسودة / معتمد) and \"تاريخ الاعتماد\" of the form match the notification's API data")
    public void statusAndApprovalDateMatchApi(String label) {
        Map<String, Object> details = openWithStatusOrSkip(label);
        String code = page.waitForCode();
        String approval = DocumentApi.textOf(details, "approvalDate");
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(waitUntilEquals(page::statusLabel, label), label, "Status of " + code + ".");
        if (APPROVED.equals(label)) {
            softly.assertFalse(approval.isBlank(), code + " is approved but has no approval date in the API.");
            if (approval.length() >= 10) {
                softly.assertEquals(waitUntilEquals(page::approvalDate, approval.substring(0, 10)), approval.substring(0, 10),
                        "\"تاريخ الاعتماد\" of " + code + ".");
            }
        } else {
            softly.assertTrue(approval.isBlank(), "Draft " + code + " has approval date " + approval + " in the API.");
            softly.assertTrue(page.approvalDate().isBlank(), "Draft " + code + " shows approval date " + page.approvalDate() + ".");
        }
        softly.assertAll();
    }

    @Test(priority = 45, groups = {"inventory", SCREEN, "form", "lines"},
            description = "The lines of the form are the notification's lines in the API (same items, same count)")
    public void formLinesMatchApi() {
        Map<String, Object> details = page.openRandomWithDetails(d -> !ReceivedNotificationPage.lines(d).isEmpty()
                        && DocumentApi.intOf(d, TYPE_COLUMN) != ReceivedNotificationPage.TYPE_DISCOUNT)
                .orElseThrow(() -> new SkipException("QC has no notification with item lines."));
        String code = page.waitForCode();
        List<String> expected = ReceivedNotificationPage.lines(details).stream()
                .map(l -> DocumentApi.textOf(l, "code").trim()).sorted().toList();
        becomesTrue(Duration.ofSeconds(10), () -> page.lineTexts("code").stream().filter(t -> !t.isBlank()).count() >= expected.size());
        List<String> shown = page.lineTexts("code").stream().map(String::trim).filter(t -> !t.isBlank()).sorted().toList();
        assertEquals(shown, expected, "Item codes of the lines of " + code + ".");
    }

    @Test(priority = 46, groups = {"inventory", SCREEN, "form", "lines"},
            description = "A quantity notification shows الكمية في الفاتورة، الكمية المستلمة and الفارق of the API on each line")
    public void quantityNotificationShowsQuantitiesOfApi() {
        Map<String, Object> details = page.openRandomWithDetails(d -> DocumentApi.intOf(d, TYPE_COLUMN) == ReceivedNotificationPage.TYPE_QUANTITY
                        && !ReceivedNotificationPage.lines(d).isEmpty())
                .orElseThrow(() -> new SkipException("QC has no quantity notification with lines."));
        String code = page.waitForCode();
        page.waitForGridToSettle();
        Map<String, Map<String, Object>> byItem = new HashMap<>();
        ReceivedNotificationPage.lines(details).forEach(l -> byItem.put(DocumentApi.textOf(l, "code").trim(), l));
        becomesTrue(Duration.ofSeconds(10), () -> page.lineTexts("code").stream().filter(t -> !t.isBlank()).count() >= byItem.size());
        SoftAssert softly = new SoftAssert();
        int rows = page.lineCount();
        for (int row = 0; row < rows; row++) {
            String item = page.lineText(row, "code").trim();
            Map<String, Object> line = byItem.get(item);
            if (line == null) {
                continue; // checked by formLinesMatchApi
            }
            for (String column : List.of("quantity", "receivedQty", "differenceQty")) {
                softly.assertEquals(page.lineNumber(row, column).compareTo(decimal(line.get(column))), 0,
                        code + " / " + item + ": \"" + column + "\" shows " + page.lineText(row, column) + ", API " + line.get(column) + ".");
            }
        }
        softly.assertAll();
    }

    @Override
    @Test(priority = 50, groups = {"inventory", SCREEN, "menu"},
            description = "\"⋮\" of a notification offers \"التصدير الى Excel\"")
    public void formMenuOffersExpectedItems() {
        super.formMenuOffersExpectedItems();
    }

    @Override
    @Test(priority = 51, groups = {"inventory", SCREEN, "excel"},
            description = "⋮ → التصدير الى Excel: an .xlsx with the notification's items is downloaded")
    public void userCanExportDocumentToExcel() {
        super.userCanExportDocumentToExcel();
    }

    @Override
    @Test(priority = 52, enabled = false, groups = {"inventory", SCREEN, "print"},
            description = "Print preview of a notification shows its number; save as PDF downloads a PDF")
    public void userCanPrintDocumentAsPdf() {
        super.userCanPrintDocumentAsPdf();
    }

    @Override
    @Test(priority = 53, groups = {"inventory", SCREEN, "print"},
            description = "\"طباعة\": the preview shows the number; printed through Chrome's print dialog")
    public void userCanPrintDocument() {
        super.userCanPrintDocument();
    }

    @Override
    @Test(priority = 54, groups = {"inventory", SCREEN, "pricing"},
            description = "\"تسعير الأصناف\": Sales → Pricing opens with the notification's items")
    public void userCanOpenItemsPricing() {
        super.userCanOpenItemsPricing();
    }

    @Override
    @Test(priority = 55, groups = {"inventory", SCREEN, "exit"},
            description = "\"خروج\" from a viewed notification returns to the list")
    public void userCanExitDocument() {
        super.userCanExitDocument();
    }

    // =====================================================================
    // 56–59: attachments from the 📎 icon (view mode: the screen has no "تعديل")
    // =====================================================================

    /**
     * The notification the attachment tests work on: always the same one (lowest id), so the
     * delete test finds what the add test uploaded.
     */
    private String openAttachmentNotification() {
        Map<String, Object> first = page.api().findAll().stream()
                .min(java.util.Comparator.comparingLong(r -> ((Number) r.get("id")).longValue()))
                .orElseThrow(() -> new SkipException("QC has no notification."));
        page.openDocument(first.get("id"));
        String code = page.waitForCode();
        page.waitForGridToSettle();
        assertTrue(page.hasAction(ACTION_ATTACHMENTS) && page.waitForActionEnabled(ACTION_ATTACHMENTS),
                "\"المرفقات\" is not enabled on " + code + ".");
        return code;
    }

    /** Back to the notification from the server (reload) and its attachments, read once settled. */
    private List<String> attachmentsAfterReopening() {
        page.reload();
        page.openAttachments();
        List<String> rows = page.attachmentRowsWhenLoaded();
        page.closeAttachments();
        return rows;
    }

    /** QC 2026-12-03 (view/25): 📎 → "تفاصيل المرفق" → "إضافة مرفق" is offered in view mode. */
    @Test(priority = 56, groups = {"inventory", SCREEN, "attachments"},
            description = "📎 in view mode → \"إضافة مرفق\": the files are listed, kept after reopening, and the notification stays read-only")
    public void userCanAddAttachmentsFromViewMode() {
        String code = openAttachmentNotification();
        page.openAttachments();
        int before = page.attachmentCount();
        int files = page.countAttachmentFiles();
        page.addAttachmentFiles(ATTACHMENT_TITLE, ATTACHMENT_DESCRIPTION);
        assertEquals(page.waitForAttachmentCount(before + files), before + files, "The added files are not listed on " + code + ".");
        page.closeAttachments();

        SoftAssert softly = new SoftAssert();
        softly.assertTrue(driver.getCurrentUrl().contains("/view/"), "Adding attachments left view mode: " + driver.getCurrentUrl());
        softly.assertFalse(page.isActionEnabled(ACTION_SAVE), "\"حفظ\" is enabled on " + code + " after adding attachments.");
        List<String> rows = attachmentsAfterReopening();
        log.info("Attachments of {} after reopening: {}", code, rows);
        softly.assertEquals(rows.size(), before + files, "Attachments of " + code + " after reopening: " + rows);
        softly.assertEquals(rows.stream().filter(r -> r.contains(ATTACHMENT_TITLE)).count() >= files, true,
                "The files titled [" + ATTACHMENT_TITLE + "] are not all listed on " + code + " after reopening: " + rows);
        softly.assertAll();
    }

    /**
     * Same steps as the shared {@code userCanDeleteAttachment} of the other screens, in view mode (this
     * screen has no "تعديل" and no "حفظ": a delete in the dialog is kept at once): deletes ONE
     * attachment, the last row; uploads the test files first when the notification has none.
     */
    @Test(priority = 57, groups = {"inventory", SCREEN, "attachments"},
            description = "📎 in view mode → ⚙ → \"حذف\" of the last attachment: it stays deleted after reopening")
    public void userCanDeleteAttachmentsFromViewMode() {
        String code = openAttachmentNotification();
        page.openAttachments();
        int before = page.attachmentCount();
        if (before == 0) {
            int files = page.countAttachmentFiles();
            page.addAttachmentFiles(ATTACHMENT_TITLE, ATTACHMENT_DESCRIPTION);
            before = page.waitForAttachmentCount(files);
        }
        String deleted = page.deleteLastAttachment();
        assertEquals(page.waitForAttachmentCount(before - 1), before - 1, "The deleted attachment is still listed on " + code + ".");
        page.closeAttachments();
        page.waitForToastToAppearAndClear();

        List<String> after = attachmentsAfterReopening();
        log.info("Attachments of {} after reopening: {} (deleted [{}])", code, after, deleted);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(after.size(), before - 1, "The deleted attachment of " + code + " came back: " + after);
        softly.assertFalse(com.erp.automation.pages.purchasing.PurchasingDocumentPage.isAttachmentListed(after, deleted),
                "Attachment [" + deleted + "] of " + code + " is still listed after reopening.");
        softly.assertAll();
    }

    // =====================================================================
    // 60–69: Kanban
    // =====================================================================

    @Test(priority = 60, groups = {"inventory", SCREEN, "list", "kanban"},
            description = "List → Kanban: the same notifications as the list page; a card opens its notification; back to the list")
    public void userCanSwitchListToKanbanAndOpenCard() {
        requireRows();
        page.waitForListReady();
        List<String> listNumbers = page.visibleListCodes();
        try {
            page.switchToKanbanView();
            List<String> cards = page.kanbanCardCodes();
            log.info("List page: {} | Kanban: {}", listNumbers, cards);
            assertEquals(new HashSet<>(cards), new HashSet<>(listNumbers), "Kanban cards differ from the list page.");
            String target = cards.get(random.nextInt(cards.size()));
            page.openKanbanCard(target);
            assertEquals(waitUntilEquals(page::code, target), target, "The card of " + target + " opened another notification.");
        } finally {
            if (page.isFormOpen()) {
                page.closeForm();
            }
            if (!page.isListViewShown()) {
                page.switchToListView();
            }
        }
        assertTrue(page.isListViewShown(), "The list view did not come back after the Kanban.");
    }

    /**
     * QC 2026-12-03: every card shows "غير معتمد", also for approved notifications (e.g.
     * PURCHDR2608-000003-Quantity, PURCHDR2608-000004-Cost): the list API has no status.
     */
    @Test(priority = 61, groups = {"inventory", SCREEN, "list", "kanban"},
            description = "The status on each Kanban card is the notification's status (غير معتمد / معتمد)")
    public void kanbanCardStatusMatchesApproval() {
        requireRows();
        Map<String, Integer> statusByNumber = new HashMap<>();
        for (Map<String, Object> record : page.api().findAll()) {
            statusByNumber.put(ReceivedNotificationPage.expectedNumber(record),
                    ReceivedNotificationPage.recordStatus(page.details(record.get("id"))));
        }
        try {
            page.switchToKanbanView();
            SoftAssert softly = new SoftAssert();
            for (String number : page.kanbanCardCodes()) {
                Integer status = statusByNumber.get(number);
                if (status == null) {
                    softly.fail("Kanban card " + number + " is not a notification of the API.");
                    continue;
                }
                softly.assertEquals(page.kanbanCardStatus(number), ReceivedNotificationPage.KANBAN_STATUSES.get(status),
                        "Kanban card " + number + " (recordStatus " + status + ").");
            }
            softly.assertAll();
        } finally {
            if (!page.isListViewShown()) {
                page.switchToListView();
            }
        }
    }

    // =====================================================================
    // 70+: approval (changes QC data; the notification is set back to Draft)
    // =====================================================================

    /**
     * Not run by hand on 2026-12-03 (approving in QC was not allowed from the exploring session):
     * written from the observed button ("اعتماد" on view/25, "الغاء اعتماد" on view/23). The
     * notification is set back to Draft at the end, also when a check fails.
     */
    @Test(priority = 70, groups = {"inventory", SCREEN, "approval", "destructive"},
            description = "Approve a Draft notification: معتمد, approval date today, API recordStatus 1; then \"الغاء اعتماد\": back to مسودة")
    public void userCanApproveAndDisapproveNotification() {
        Map<String, Object> details = openWithStatusOrSkip(DRAFT);
        Object id = details.get("id");
        String code = page.waitForCode();
        requireEnabled(ACTION_APPROVE, code);
        boolean approved = false;
        try {
            ActionOutcome approve = performAndRecord(form, "approv", () -> {
                page.clickApproveOrDisapprove();
                page.confirmDialogIfShown(Duration.ofSeconds(3));
            });
            assertFalse(approve.isRejected("approv"), "Approving " + code + " was refused: " + approve);
            approved = becomesTrue(Duration.ofSeconds(15), () -> ReceivedNotificationPage.recordStatus(page.details(id)) == 1);
            page.openDocument(id);
            SoftAssert softly = new SoftAssert();
            softly.assertTrue(approved, code + " is not approved in the API after \"اعتماد\".");
            softly.assertEquals(waitUntilEquals(page::statusLabel, APPROVED), APPROVED, "Status of " + code + " after approval.");
            softly.assertTrue(page.approvalDate().startsWith(LocalDate.now().toString()),
                    "Approval date of " + code + " is [" + page.approvalDate() + "], expected today.");
            softly.assertAll();

            ActionOutcome disapprove = performAndRecord(form, "approv", () -> {
                page.clickApproveOrDisapprove();
                page.confirmDialogIfShown(Duration.ofSeconds(3));
            });
            assertFalse(disapprove.isRejected("approv"), "\"الغاء اعتماد\" of " + code + " was refused: " + disapprove);
            boolean draft = becomesTrue(Duration.ofSeconds(15), () -> ReceivedNotificationPage.recordStatus(page.details(id)) == 0);
            approved = !draft;
            page.openDocument(id);
            assertTrue(draft, code + " is still approved in the API after \"الغاء اعتماد\".");
            assertEquals(waitUntilEquals(page::statusLabel, DRAFT), DRAFT, "Status of " + code + " after \"الغاء اعتماد\".");
        } finally {
            if (approved) {
                log.warn("{} was left approved by a failed check → \"الغاء اعتماد\".", code);
                try {
                    page.openDocument(id);
                    page.clickApproveOrDisapprove();
                    page.confirmDialogIfShown(Duration.ofSeconds(3));
                } catch (RuntimeException restoreFailed) {
                    log.error("Could not set {} back to Draft: {}", code, restoreFailed.getMessage());
                }
            }
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private static BigDecimal decimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value));
    }
}
