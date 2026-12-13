package com.erp.automation.base;

import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.InventoryDocumentPage;
import com.erp.automation.pages.inventory.InventoryPage;
import com.erp.automation.pages.inventory.InventoryScreen;
import com.erp.automation.pages.inventory.StockTransferPage;
import com.erp.automation.pages.inventory.SupplyOrderPage;
import com.erp.automation.pages.inventory.TransferRequestPage;
import com.erp.automation.ui.DocumentApi;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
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
 * Shared test data of the "التحويل المخزني" screens: an approved "أمر توريد" (stock in a warehouse), then
 * approved "طلب تحويل" asking that warehouse, then (for "استلام التحويل") an approved "تحويل مخزني على
 * طلب" of such a request, «معتمد – تحت الاستلام».
 *
 * <p>Moved out of {@code StockTransferTest} on 2026-12-09 (the steps are unchanged, proven in QC on
 * 2026-12-07/08) so that {@code TransferReceiptTest} makes its own transfers too, instead of receiving
 * a random transfer of QC (which used every transfer «تحت الاستلام» of QC up, one run after the other).</p>
 *
 * @param <P> the page object of the screen under test
 */
public abstract class TransferChainBaseTest<P extends InventoryDocumentPage> extends InventoryDocumentBaseTest<P> {

    /** One failure per value of {@code before} that is different (or missing) in {@code after}, and per new value. */
    protected void compareSnapshots(SoftAssert softly, Map<String, String> before, Map<String, String> after, String code,
                                  String what) {
        List<String> changed = new ArrayList<>();
        for (Map.Entry<String, String> field : before.entrySet()) {
            String now = after.get(field.getKey());
            if (!field.getValue().equals(now)) {
                changed.add(field.getKey() + ": [" + field.getValue() + "] → [" + (now == null ? "not shown" : now) + "]");
            }
        }
        for (Map.Entry<String, String> field : after.entrySet()) {
            if (!before.containsKey(field.getKey())) {
                changed.add(field.getKey() + ": [not shown] → [" + field.getValue() + "]");
            }
        }
        if (!changed.isEmpty()) {
            log.warn("{}: {} {} change(s) between before \"حفظ\" and after reopening: {}", code, changed.size(), what, changed);
        }
        for (String change : changed) {
            softly.fail(code + " – " + what + " changed by the save: " + change);
        }
    }

    /** Quantity received by the supply order: far more than one request asks. */
    protected static final String SUPPLY_QUANTITY = "100";
    /**
     * Lines of the supply order, one item each. One more than the request needs ({@link #REQUEST_QUANTITIES}):
     * a random item may hold no stock, and only the items whose stock really rose are kept
     * ({@link #itemsWithStock}).
     */
    protected static final int SUPPLY_ITEMS = 4;
    /** "الكمية المطلوبة" of the request lines, in the order of the supply order's items. */
    protected static final List<String> REQUEST_QUANTITIES = List.of("2", "3", "4");
    /** "البيان" of the supply orders made for the chain. */
    protected String supplyNotePrefix() {
        return "أمر توريد لـ" + notePrefix();
    }

    /** "البيان" of the transfer requests made for the chain. */
    protected String requestNotePrefix() {
        return "طلب تحويل لـ" + notePrefix();
    }

    protected record SupplyItem(String name, String code) {
    }

    /** What the approved supply order put in stock. */
    protected record SupplyStock(String code, String branch, String warehouse, List<SupplyItem> items) {
    }

    /** An approved transfer request: its number, both sides and item code → "الكمية المطلوبة". */
    protected record ApprovedRequest(String code, String fromBranch, String fromWarehouse, String toBranch,
                                   String toWarehouse, Map<String, BigDecimal> quantities) {
    }

    /** The supply order of this run (one per test class); {@code null} until made. */
    protected SupplyStock stock;
    private String supplyFailure;

    /** The TransferRequest API ("status": 0 Draft, 1 approved, 3 transferred in full, 5 cancelled). */
    protected DocumentApi requestApi() {
        return new DocumentApi(driver, TransferRequestPage.API_RESOURCE);
    }

    /**
     * Creates and approves a transfer request asking the supply order's warehouse for its
     * {@link #SUPPLY_ITEMS} items ({@link #REQUEST_QUANTITIES}), from another warehouse; then opens the
     * transfer list again. FAILS when it cannot be made (no fallback to a request of QC).
     */
    protected ApprovedRequest createApprovedRequest() {
        ensureSupplyStock();
        try {
            new InventoryPage(driver).open(InventoryScreen.TRANSFER_REQUESTS);
            TransferRequestPage request = new TransferRequestPage(driver);
            DocumentForm requestForm = new DocumentForm(driver, request.prefix());
            request.dismissInstallPrompt();
            request.waitForListReady();
            request.clickNew();
            requestForm.waitForMode(DocumentForm.Mode.ADD);
            request.waitForFormReady();

            selectRequester(request);
            request.selectOption(TransferRequestPage.REQUESTED_FROM_BRANCH, stock.branch());
            request.confirmDialogIfShown(Duration.ofMillis(800));
            request.selectOption(TransferRequestPage.REQUESTED_FROM_WAREHOUSE, stock.warehouse());
            request.confirmDialogIfShown(Duration.ofMillis(800));
            assertEquals(request.selectedText(TransferRequestPage.REQUESTED_FROM_WAREHOUSE), stock.warehouse(),
                    "\"المخزن المطلوب منه\" is not the warehouse of supply order " + stock.code() + ".");
            request.setNote(requestNotePrefix() + java.time.LocalDateTime.now().format(STAMP));

            Map<String, BigDecimal> asked = new LinkedHashMap<>();
            for (int i = 0; i < stock.items().size() && i < REQUEST_QUANTITIES.size(); i++) {
                SupplyItem item = stock.items().get(i);
                request.deleteEmptyLines();
                int row = request.addLine();
                request.selectItem(row, longestWord(item.name()), item.name());
                request.stopCellEditing();
                requestForm.closeEmptyItemSearchDialog();
                request.typeLineNumber(row, TransferRequestPage.REQUESTED_QTY, REQUEST_QUANTITIES.get(i));
                request.stopCellEditing();
                String itemCode = request.lineText(row, "code");
                assertFalse(itemCode.isEmpty(), "Item " + item.name() + " did not load into request line " + (row + 1) + ".");
                asked.put(itemCode, new BigDecimal(REQUEST_QUANTITIES.get(i)));
            }
            request.deleteEmptyLines();

            DocumentForm.Toast saved = saveOtherDocument(request, requestForm);
            assertFalse(saved.isError(), "Transfer request was not saved: " + saved);
            waitUntil("transfer request in view mode", Duration.ofSeconds(20), () -> requestForm.isInMode(DocumentForm.Mode.VIEW));
            String code = request.waitForCode();
            String toBranch = request.selectedText(TransferRequestPage.REQUESTER_BRANCH);
            String toWarehouse = request.selectedText(TransferRequestPage.REQUESTER_WAREHOUSE);
            String fromBranch = request.selectedText(TransferRequestPage.REQUESTED_FROM_BRANCH);
            String fromWarehouse = request.selectedText(TransferRequestPage.REQUESTED_FROM_WAREHOUSE);

            ActionOutcome approval = performAndRecord(requestForm, "approv", () -> {
                request.clickApproveOrDisapprove();
                request.confirmDialog();
            });
            assertFalse(approval.isRejected("approv"), "Transfer request " + code + " was not approved: " + approval);
            request.reopenFromList();
            assertEquals(waitUntilEquals(request::statusLabel, APPROVED), APPROVED,
                    "Transfer request " + code + " is [" + request.statusLabel() + "] after approval.");
            ApprovedRequest made = new ApprovedRequest(code, fromBranch, fromWarehouse, toBranch, toWarehouse, Map.copyOf(asked));
            log.info("Approved transfer request for the transfers: {}", made);
            return made;
        } finally {
            backToScreen();
        }
    }

    /** "الفرع الطالب" / "المخزن الطالب": any warehouse but the supply order's. */
    private void selectRequester(TransferRequestPage request) {
        Set<String> tried = new HashSet<>();
        for (int attempt = 1; attempt <= MAX_DEPENDENT_ATTEMPTS; attempt++) {
            request.selectRandomOption(TransferRequestPage.REQUESTER_BRANCH,
                    o -> !o.isBlank() && !"اختر".equals(o) && !tried.contains(o));
            request.confirmDialogIfShown(Duration.ofMillis(800));
            String branch = request.selectedText(TransferRequestPage.REQUESTER_BRANCH);
            tried.add(branch);
            try {
                request.selectRandomOption(TransferRequestPage.REQUESTER_WAREHOUSE,
                        o -> !o.isBlank() && !"اختر".equals(o) && !o.equals(stock.warehouse()));
            } catch (RuntimeException none) {
                log.warn("الفرع الطالب [{}] offers no other warehouse ({}).", branch, none.getMessage());
                continue;
            }
            request.confirmDialogIfShown(Duration.ofMillis(800));
            String requester = request.selectedText(TransferRequestPage.REQUESTER_WAREHOUSE);
            if (!requester.isBlank() && !"اختر".equals(requester) && !requester.equals(stock.warehouse())) {
                return;
            }
            log.warn("الفرع الطالب [{}] offers no warehouse other than [{}] → another branch ({}/{}).", branch,
                    stock.warehouse(), attempt, MAX_DEPENDENT_ATTEMPTS);
        }
        fail("No \"المخزن الطالب\" other than the supply order's [" + stock.warehouse() + "]; branches tried " + tried + ".");
    }

    /** Creates and approves the supply order the first time a request is needed. */
    protected void ensureSupplyStock() {
        if (stock != null) {
            return;
        }
        if (supplyFailure != null) {
            throw new AssertionError("No approved supply order for the requests: " + supplyFailure);
        }
        try {
            stock = createApprovedSupplyOrder();
            log.info("Requests will ask {} / {} (supply order {}) for {}, {} received of each.", stock.branch(),
                    stock.warehouse(), stock.code(), stock.items(), SUPPLY_QUANTITY);
        } catch (RuntimeException | AssertionError failed) {
            supplyFailure = failed.getMessage();
            // QC run 2026-12-08 16:19: the unsaved supply order stayed open, so going back to the list from
            // the menu timed out and a new login was needed. It is closed first.
            if (driver.getCurrentUrl().contains(InventoryScreen.SUPPLY_ORDERS.path() + "/add")) {
                leaveUnsavedForm(new SupplyOrderPage(driver));
            }
            throw new AssertionError("No approved supply order for the requests: " + supplyFailure, failed);
        } finally {
            backToScreen();
        }
    }

    /**
     * أمر التوريد → جديد → required header + {@link #SUPPLY_ITEMS} lines of different items ×
     * {@link #SUPPLY_QUANTITY} → حفظ → اعتماد (the steps of TransferRequestTest, proven in QC on 2026-12-07).
     */
    private SupplyStock createApprovedSupplyOrder() {
        for (int order = 1; ; order++) {
            try {
                return createApprovedSupplyOrderOnce();
            } catch (TooFewStockItems tooFew) {
                if (order == MAX_SUPPLY_ORDERS) {
                    throw new AssertionError("No supply order put " + REQUEST_QUANTITIES.size() + " items in stock after "
                            + MAX_SUPPLY_ORDERS + " orders: " + tooFew.getMessage(), tooFew);
                }
                log.warn("Supply order {}/{}: {} → a new supply order.", order, MAX_SUPPLY_ORDERS, tooFew.getMessage());
            } catch (NoItemsOffered noItems) {
                if (order == MAX_SUPPLY_ORDERS) {
                    throw new AssertionError("No supply order could get items after " + MAX_SUPPLY_ORDERS
                            + " headers: " + noItems.getMessage(), noItems);
                }
                log.warn("Supply order {}/{}: {} → leaving it unsaved, a new one with another header.", order,
                        MAX_SUPPLY_ORDERS, noItems.getMessage());
                leaveUnsavedForm(new SupplyOrderPage(driver));
            }
        }
    }

    /** New supply orders tried, each with another random header, when a header offers no item. */
    private static final int MAX_SUPPLY_ORDERS = 3;
    /** Item cells in a row that show no option before the supply order is given up for another header. */
    private static final int MAX_EMPTY_ITEM_LISTS = 2;

    /** The approved supply order put fewer items in stock than a request asks for (some items hold no stock). */
    private static final class TooFewStockItems extends RuntimeException {
        TooFewStockItems(String message) {
            super(message);
        }
    }

    /**
     * The items of the approved supply order {@code code} whose "available quantity" in its warehouse is
     * at least {@link #SUPPLY_QUANTITY}: GET {@code ShipmentV/<id>} (lines: item, unit) then POST
     * {@code Item/ItemsAvailableQty?warehouseId=<warehouse>} (the call the transfer form makes).
     * QC run 2026-12-08 18:25 (RO2612T73-000012): "صنف غير مرغوب 1" (itemTypeId 2) was received ×100 but
     * stayed at 0 in مخزن2-مص; the transfer of TR-2026-000064 was then refused, "الكمية يجب أن تكون أقل من أو
     * تساوي الكمية المتوفرة (0)". The item list gives no type before choosing, so the stock is checked after.
     */
    @SuppressWarnings("unchecked")
    private List<SupplyItem> itemsWithStock(String code, List<SupplyItem> items) {
        DocumentApi supplyApi = new DocumentApi(driver, SupplyOrderPage.API_RESOURCE);
        Map<String, Object> record = supplyApi.byCode(code);
        assertTrue(record != null, "Supply order " + code + " is not returned by the API.");
        String base = supplyApi.apiBase();
        Map<String, Object> order = (Map<String, Object>) ((Map<String, Object>) supplyApi.getJson(
                base + "/ShipmentV/" + DocumentApi.intOf(record, "id"))).get("data");
        int warehouseId = DocumentApi.intOf(order, "sourceId");
        List<Map<String, Object>> lines = (List<Map<String, Object>>) order.get("shipmentDetails");
        List<Map<String, Object>> asked = new ArrayList<>();
        for (Map<String, Object> line : lines) {
            asked.add(Map.of("itemId", DocumentApi.intOf(line, "itemId"), "uomId", DocumentApi.intOf(line, "uomId")));
        }
        Object answer = supplyApi.postJson(base + "/Item/ItemsAvailableQty?warehouseId=" + warehouseId, asked);
        List<Map<String, Object>> available = (List<Map<String, Object>>) ((Map<String, Object>) answer).get("data");
        BigDecimal needed = new BigDecimal(SUPPLY_QUANTITY);
        Set<String> stocked = new HashSet<>();
        Map<String, String> seen = new LinkedHashMap<>();
        for (Map<String, Object> line : lines) {
            int itemId = DocumentApi.intOf(line, "itemId");
            int uomId = DocumentApi.intOf(line, "uomId");
            String itemCode = DocumentApi.textOf(line, "code");
            BigDecimal qty = available.stream()
                    .filter(a -> DocumentApi.intOf(a, "itemId") == itemId && DocumentApi.intOf(a, "uomId") == uomId)
                    .map(a -> new BigDecimal(String.valueOf(a.get("availableQty"))))
                    .findFirst().orElse(BigDecimal.ZERO);
            seen.put(itemCode + " " + DocumentApi.textOf(line, "itemName") + " (itemTypeId " + line.get("itemTypeId") + ")",
                    qty.toPlainString());
            if (qty.compareTo(needed) >= 0) {
                stocked.add(itemCode);
            }
        }
        log.info("Stock in warehouse {} after supply order {}: {}", warehouseId, code, seen);
        List<SupplyItem> kept = items.stream().filter(i -> stocked.contains(i.code())).toList();
        if (kept.size() < REQUEST_QUANTITIES.size()) {
            throw new TooFewStockItems("supply order " + code + " put only " + kept.size() + " of its items in stock " + seen);
        }
        if (kept.size() < items.size()) {
            log.warn("Supply order {}: items without stock left out of the requests: {}", code,
                    items.stream().filter(i -> !stocked.contains(i.code())).toList());
        }
        return kept;
    }

    /** The item cell of a new supply order offers no item (its option list never shows). */
    private static final class NoItemsOffered extends RuntimeException {
        NoItemsOffered(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** "خروج" from the open, unsaved form of {@code other}, answering "تجاهل التغييرات" with yes. */
    protected void leaveUnsavedForm(InventoryDocumentPage other) {
        try {
            new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
            other.stopCellEditing();
            other.clickAction(ACTION_EXIT);
            other.confirmDialogIfShown(Duration.ofSeconds(2));
        } catch (RuntimeException notClosed) {
            log.warn("The unsaved form was not closed by \"خروج\" ({}).", notClosed.getMessage());
        }
    }

    /**
     * One supply order: required header (random) → {@link #SUPPLY_ITEMS} lines → save → approve. QC run
     * 2026-12-08 14:20 (فرع1-حأ / مخزن2-حأ, مورد 19): the item cell of line 1 showed no option for 10 s, so
     * {@code selectRandomItem} timed out and the run failed; now another item is tried, and after
     * {@link #MAX_EMPTY_ITEM_LISTS} empty lists in a row {@link NoItemsOffered} asks for another header.
     */
    private SupplyStock createApprovedSupplyOrderOnce() {
        new InventoryPage(driver).open(InventoryScreen.SUPPLY_ORDERS);
        SupplyOrderPage supply = new SupplyOrderPage(driver);
        DocumentForm supplyForm = new DocumentForm(driver, supply.prefix());
        supply.dismissInstallPrompt();
        supply.waitForListReady();
        supply.clickNew();
        supplyForm.waitForMode(DocumentForm.Mode.ADD);
        supply.waitForFormReady();

        supply.fillSelectsInOrder(supply.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        supply.confirmDialogIfShown(Duration.ofMillis(800));
        supply.fillRequiredEmptySelects();
        supply.setNote(supplyNotePrefix() + java.time.LocalDateTime.now().format(STAMP));

        List<String> names = new ArrayList<>();
        List<Integer> rows = new ArrayList<>();
        for (int n = 1; n <= SUPPLY_ITEMS; n++) {
            // Each attempt works on a NEW line: a line whose item was refused, repeated or could not take its
            // quantity is deleted first. QC run 2026-12-08 16:19: line 2 got an item already on the order, a
            // second item was chosen in the same line, and its "الكمية" then stayed empty (3 tries) → failed.
            String item = null;
            int row = -1;
            int emptyLists = 0;
            for (int attempt = 1; attempt <= MAX_ITEM_ATTEMPTS && item == null; attempt++) {
                supply.deleteEmptyLines();
                row = supply.addLine();
                String chosen;
                try {
                    chosen = supply.selectRandomItem(row);
                    emptyLists = 0;
                } catch (RuntimeException noOption) {
                    emptyLists++;
                    log.warn("Supply order line {}: no item could be chosen ({}: {}) ({}/{}).", n,
                            noOption.getClass().getSimpleName(), firstLine(noOption.getMessage()), attempt, MAX_ITEM_ATTEMPTS);
                    new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
                    supply.stopCellEditing();
                    supplyForm.closeEmptyItemSearchDialog();
                    discardSupplyLine(supply, row, n);
                    if (emptyLists >= MAX_EMPTY_ITEM_LISTS) {
                        throw new NoItemsOffered("line " + n + " showed no item " + emptyLists + " times in a row (header "
                                + supply.headerValues(supply.headerSelectsToFill()) + ")", noOption);
                    }
                    continue;
                }
                if (supply.lineText(row, "code").isEmpty() || supply.lineText(row, "uomId").isEmpty()) {
                    supplyForm.closeEmptyItemSearchDialog();
                    log.warn("Supply order line {}: item {} did not load → another item ({}/{}).", n, chosen, attempt,
                            MAX_ITEM_ATTEMPTS);
                    discardSupplyLine(supply, row, n);
                    continue;
                }
                if (names.contains(chosen)) {
                    log.info("Supply order line {}: {} is already on the order → this line is deleted, another item.", n, chosen);
                    discardSupplyLine(supply, row, n);
                    continue;
                }
                try {
                    supply.setLineNumber(row, "quantity", SUPPLY_QUANTITY);
                } catch (RuntimeException notSet) {
                    log.warn("Supply order line {}: quantity of {} not set ({}) → this line is deleted, another item ({}/{}).",
                            n, chosen, firstLine(notSet.getMessage()), attempt, MAX_ITEM_ATTEMPTS);
                    discardSupplyLine(supply, row, n);
                    continue;
                }
                item = chosen;
            }
            assertTrue(item != null, "Supply order line " + n + ": no other item could be chosen after "
                    + MAX_ITEM_ATTEMPTS + " attempts (items so far " + names + ").");
            names.add(item);
            rows.add(row);
            try {
                supply.setLineNumber(row, supply.costColumn(), COST);
            } catch (RuntimeException locked) {
                log.info("Supply order line {}: cost not editable ({}) → kept.", n, locked.getMessage());
            }
            try {
                supply.setLineDate(row, "productionDate", PRODUCTION_DATE);
            } catch (RuntimeException locked) {
                log.warn("Supply order line {}: productionDate not set: {}", n, locked.getMessage());
            }
            supply.stopCellEditing();
        }
        supply.deleteEmptyLines();

        DocumentForm.Toast saved = saveOtherDocument(supply, supplyForm);
        if (saved.isError()) {
            log.warn("Supply order refused without an expiry date [{}] → \"تاريخ الانتهاء\" = {}, saving again.",
                    saved.fullText().replace('\n', ' '), EXPIRY_DATE);
            supply.waitForToastToAppearAndClear();
            for (int row : rows) {
                supply.setLineDate(row, "expireDate", EXPIRY_DATE);
            }
            supply.stopCellEditing();
            saved = saveOtherDocument(supply, supplyForm);
        }
        assertFalse(saved.isError(), "Supply order was not saved: " + saved);
        List<SupplyItem> items = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            items.add(new SupplyItem(names.get(i), supply.lineText(rows.get(i), "code")));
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
        assertEquals(waitUntilEquals(supply::statusLabel, APPROVED), APPROVED,
                "Supply order " + code + " is [" + supply.statusLabel() + "] after approval.");
        return new SupplyStock(code, branch, warehouse, List.copyOf(itemsWithStock(code, items)));
    }

    /** "حفظ" on another screen's document (supply order, request), answering its questions; returns the toast. */
    protected DocumentForm.Toast saveOtherDocument(InventoryDocumentPage other, DocumentForm otherForm) {
        assertTrue(other.waitForActionEnabled(ACTION_SAVE), other.screen().title() + ": \"حفظ\" stayed disabled. Required errors: "
                + otherForm.fieldsWithRequiredError());
        other.clickSave();
        Optional<DocumentForm.Toast> answer = otherForm.waitForConfirmationDialogOrToast();
        for (int question = 1; answer.isEmpty() && question <= 3; question++) {
            if (!other.confirmDialogIfShown(Duration.ofSeconds(2))) {
                break;
            }
            answer = otherForm.waitForConfirmationDialogOrToast();
        }
        return answer.orElseGet(otherForm::waitForToast);
    }

    /** The list of this class's screen again (through the menu; a new login when the menu fails). */
    protected void backToScreen() {
        try {
            openScreen(new InventoryPage(driver));
        } catch (RuntimeException menuFailed) {
            log.warn("Back to the transfer list from the menu failed ({}) → login again.", menuFailed.getMessage());
            loginAndOpenScreen();
        }
    }

    /** Deletes line {@code row} of the new supply order (an item refused or repeated, a quantity not taken). */
    private void discardSupplyLine(SupplyOrderPage supply, int row, int n) {
        try {
            supply.stopCellEditing();
            if (row >= 0 && row < supply.lineCount()) {
                supply.deleteLine(row);
            }
        } catch (RuntimeException notDeleted) {
            log.warn("Supply order line {}: line {} not deleted ({}).", n, row + 1, firstLine(notDeleted.getMessage()));
        }
    }

    /** First line of an exception message (Selenium adds build / driver details below it). */
    protected static String firstLine(String message) {
        return message == null ? "" : message.lines().findFirst().orElse("");
    }

    /** The item search drops spaces: the longest word of a name finds it. */
    protected static String longestWord(String name) {
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .max(java.util.Comparator.comparingInt(String::length)).orElse(name);
    }
    // =====================================================================
    // Approved transfers ("تحويل مخزني على طلب"), for "استلام التحويل"
    // =====================================================================

    /**
     * An approved transfer «معتمد – تحت الاستلام»: its number and API id, both warehouses, its date
     * (yyyy-MM-dd) and item code → "الكمية المحولة".
     */
    protected record ApprovedTransfer(String code, int id, String request, String fromBranch, String fromWarehouse,
                                      String toBranch, String toWarehouse, String date, Map<String, BigDecimal> quantities) {

        /** Sum of "الكمية المحولة" over the items. */
        public BigDecimal total() {
            return quantities.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    /** The transfer API of "تحويل مخزني على طلب" (transferKind &gt;= 1, as its list). */
    protected DocumentApi transferApi() {
        return new DocumentApi(driver, StockTransferPage.API_RESOURCE);
    }

    /**
     * Makes and approves a transfer of a new approved request (the whole request: 2 / 3 / 4 of three
     * items of this run's supply order): تحويل مخزني على طلب → جديد → request ⬇ → النوع → البيان → حفظ →
     * اعتماد; «معتمد – تحت الاستلام» after reopening. Then this class's list is opened again. FAILS when it
     * cannot be made (no fallback to a transfer of QC).
     */
    protected ApprovedTransfer createApprovedTransfer() {
        ApprovedRequest request = createApprovedRequest();
        try {
            new InventoryPage(driver).open(InventoryScreen.STOCK_TRANSFER);
            StockTransferPage transfer = new StockTransferPage(driver);
            DocumentForm transferForm = new DocumentForm(driver, transfer.prefix());
            transfer.dismissInstallPrompt();
            transfer.waitForListReady();
            transfer.clickNew();
            transferForm.waitForMode(DocumentForm.Mode.ADD);
            transfer.waitForFormReady();

            String picked = transfer.pickReference(StockTransferPage.REQUEST_FIELD, request.code());
            assertEquals(picked, request.code(), "The approved request " + request.code()
                    + " is not offered by \"تحويل مخزني على طلب\".");
            becomesTrue(Duration.ofSeconds(10), () -> !transfer.selectedText(StockTransferPage.FROM_WAREHOUSE).isBlank()
                    && transfer.itemLineCount() > 0);
            assertTrue(transfer.itemLineCount() > 0, "Request " + request.code() + " brought no line into the transfer.");
            transfer.fillSelectsInOrder(transfer.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
            transfer.confirmDialogIfShown(Duration.ofMillis(800));
            transfer.setNote(transferNotePrefix() + java.time.LocalDateTime.now().format(STAMP));
            transfer.stopCellEditing();
            Map<String, BigDecimal> quantities = transfer.transferredQuantities();

            DocumentForm.Toast saved = saveOtherDocument(transfer, transferForm);
            assertFalse(saved.isError(), "Transfer of " + request.code() + " was not saved: " + saved);
            waitUntil("transfer in view mode", Duration.ofSeconds(20), () -> transferForm.isInMode(DocumentForm.Mode.VIEW));
            String code = transfer.waitForCode();

            ActionOutcome approval = performAndRecord(transferForm, "approv", () -> {
                transfer.clickApproveOrDisapprove();
                transfer.confirmDialog();
            });
            assertFalse(approval.isRejected("approv"), "Transfer " + code + " was not approved: " + approval);
            transfer.reopenFromList();
            assertEquals(waitUntilEquals(transfer::statusLabel, StockTransferPage.UNDER_RECEIPT), StockTransferPage.UNDER_RECEIPT,
                    "Transfer " + code + " is [" + transfer.statusLabel() + "] after approval.");
            transfer.waitForGridToSettle();
            Map<String, Object> record = transfer.recordWithCode(code);
            assertTrue(record != null, "Transfer " + code + " is not returned by the API.");
            ApprovedTransfer made = new ApprovedTransfer(code, DocumentApi.intOf(record, "id"), request.code(),
                    transfer.selectedText(StockTransferPage.FROM_BRANCH), transfer.selectedText(StockTransferPage.FROM_WAREHOUSE),
                    transfer.selectedText(StockTransferPage.TO_BRANCH), transfer.selectedText(StockTransferPage.TO_WAREHOUSE),
                    transfer.textValue(transfer.dateField()).trim(), Map.copyOf(quantities));
            log.info("Approved transfer for the receipts: {}", made);
            return made;
        } finally {
            backToScreen();
        }
    }

    /** "البيان" of the transfers made for the chain. */
    protected String transferNotePrefix() {
        return "تحويل لـ" + notePrefix();
    }

    /** Status (transferCycleStatus) of transfer {@code code} in the API; -1 when it is not returned. */
    protected int transferStatusOf(String code) {
        Map<String, Object> record = transferApi().byCode(code);
        return record == null ? -1 : DocumentApi.intOf(record, "transferCycleStatus");
    }

    /**
     * {@code GET ShipmentV/<id>} of a transfer or a receipt: its header ("data") with its lines in
     * "shipmentDetails" (QC 2026-12-09).
     */
    @SuppressWarnings("unchecked")
    protected Map<String, Object> shipmentById(int id) {
        DocumentApi api = transferApi();
        Object json = api.getJson(api.apiBase() + "/ShipmentV/" + id);
        Object data = json instanceof Map<?, ?> map ? map.get("data") : null;
        assertTrue(data instanceof Map<?, ?>, "ShipmentV/" + id + " returned no document: " + json);
        return (Map<String, Object>) data;
    }

    /** The lines ("shipmentDetails") of {@link #shipmentById}. */
    @SuppressWarnings("unchecked")
    protected List<Map<String, Object>> shipmentLines(Map<String, Object> shipment) {
        Object lines = shipment.get("shipmentDetails");
        return lines instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }
}
