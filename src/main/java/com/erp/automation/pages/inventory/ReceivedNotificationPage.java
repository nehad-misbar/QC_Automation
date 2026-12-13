package com.erp.automation.pages.inventory;

import com.erp.automation.ui.DocumentApi;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * "إشعارات اوامر الاستلام" (المخزون → العمليات): {@code /inventory/received-notification}.
 *
 * <p>Re-checked in QC on 2026-12-03 (26 notifications). The notifications are made by an
 * approved receive order ("⋮ → اخطار فارق …"); this screen never creates, edits or deletes one.</p>
 * <ul>
 *     <li>API: {@code POST /api/PurchaseReceivedNotification/filter} (list, NO status field) and
 *     {@code GET /api/PurchaseReceivedNotification/<id>} (form: {@code recordStatus} 0 = مسودة,
 *     1 = معتمد, {@code approvalDate}, {@code notificationDetails} = the lines);</li>
 *     <li>{@code notificationType} → list label / number suffix: 0 الكمية {@code -Quantity},
 *     1 السعر {@code -Cost}, 2 الخصم {@code -Discount}, 4 الاصناف الغير مرغوبة {@code -Items},
 *     5 اخطار فارق خصومات الاصناف {@code -ItemDiscount}. Number = {@code <receive order>-<suffix>};</li>
 *     <li>list columns: نوع الإشعار، كود أمر الشراء، كود أمر الاستلام، المورد، المندوب، المخزن،
 *     الفرع، مركز التكلفة، الملاحظات. There is NO number column: the row-id is the notification id,
 *     and the number shown to the tests is rebuilt from "كود أمر الاستلام" + "نوع الإشعار". The list
 *     search finds the full number and the receive-order number. Row ⋯ → "عرض" only;</li>
 *     <li>list toolbar: list / Kanban / التصفيات (تجميع حسب: نوع الإشعار …) / المفضلة. No "جديد";</li>
 *     <li>form (Draft and Approved alike): print، تسعير الأصناف، المرفقات، بحث السجل،
 *     اعتماد / الغاء اعتماد، ⋮ (التصدير الى Excel only)، خروج enabled; save disabled; no
 *     add / copy / edit / delete / cancel / undo / print barcode / transaction log / journal entry.
 *     Every header field is read-only.</li>
 * </ul>
 */
public class ReceivedNotificationPage extends InventoryDocumentPage {

    public static final String PREFIX = "received-notification";
    public static final String API_RESOURCE = "PurchaseReceivedNotification";

    /** notificationType → label in the list ("نوع الإشعار") and in "تجميع حسب". */
    public static final Map<Integer, String> TYPES = Map.of(
            0, "الكمية",
            1, "السعر",
            2, "الخصم",
            4, "الاصناف الغير مرغوبة",
            5, "اخطار فارق خصومات الاصناف");

    /** notificationType → end of the notification number ({@code <receive order>-<suffix>}). */
    public static final Map<Integer, String> CODE_SUFFIXES = Map.of(
            0, "Quantity",
            1, "Cost",
            2, "Discount",
            4, "Items",
            5, "ItemDiscount");

    public static final int TYPE_QUANTITY = 0;
    public static final int TYPE_DISCOUNT = 2;

    /** recordStatus (form API) → status badge on the form. */
    public static final Map<Integer, String> RECORD_STATUSES = Map.of(0, DRAFT, 1, APPROVED);

    /** Status shown on a Kanban card for each recordStatus (QC 2026-12-03: "غير معتمد" for a Draft). */
    public static final Map<Integer, String> KANBAN_STATUSES = Map.of(0, "غير معتمد", 1, APPROVED);

    /** Toolbar of every notification, Draft or Approved (QC 2026-12-03, view/25 and view/23). */
    public static final List<String> ENABLED_ACTIONS = List.of(ACTION_PRINT, "itemsPricing", ACTION_ATTACHMENTS,
            ACTION_RECORD_SEARCH, ACTION_APPROVE, ACTION_MENU, ACTION_EXIT);
    public static final List<String> DISABLED_ACTIONS = List.of(ACTION_SAVE);
    public static final List<String> ABSENT_ACTIONS = List.of(ACTION_ADD, ACTION_COPY, ACTION_EDIT, ACTION_DELETE,
            ACTION_CANCEL, ACTION_UNDO, "printBarcode", ACTION_LOG, ACTION_JOURNAL);

    /** Read-only text inputs of the header (by id). */
    public static final List<String> HEADER_INPUTS = List.of("notificationType", "code", "referenceDocument",
            "taxIdentificationNumber", "convertionRate", "note");
    /** Read-only React Selects of the header (data-testid suffix). */
    public static final List<String> HEADER_SELECTS = List.of("vendorId", "branchId", "warehouseId", "currencyId",
            "costCenterId", "taxCalculationMethode", "purchaseRepresentativeId", "itemsCostsMethode");

    /** List columns. */
    public static final String TYPE_COLUMN = "notificationType";
    public static final String RECEIVE_ORDER_COLUMN = "purchaseReceivedCode";

    private static final java.util.regex.Pattern NUMBER = java.util.regex.Pattern.compile(
            "PURCHDR[A-Z0-9]*\\d{4}[A-Z0-9]*-\\d{3,}-(?:Quantity|Cost|Discount|Items|ItemDiscount)");

    public ReceivedNotificationPage(WebDriver driver) {
        super(driver, InventoryScreen.RECEIVED_NOTIFICATIONS, PREFIX, API_RESOURCE, "code");
        // Grouping "تجميع حسب: نوع الإشعار" shows the type in this column (the list has no status).
        this.listStatusColumn = TYPE_COLUMN;
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("notificationType", "purchaseOrderCode", "purchaseReceivedCode", "vendorName",
                "representitiveName", "warehouseName", "branchName", "costCenterName", "note");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of();
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of();
    }

    /** The list API has no status: the "status" of a list record is its notification type. */
    @Override
    public String statusField() {
        return TYPE_COLUMN;
    }

    @Override
    public Map<Integer, String> statusLabels() {
        return TYPES;
    }

    @Override
    public boolean canCreate() {
        return false;
    }

    // =====================================================================
    // Notification number (rebuilt: the list has no number column)
    // =====================================================================

    /** {@code <receive order>-<suffix>} of a type label ("" when the label is unknown). */
    public static String numberOf(String receiveOrder, String typeLabel) {
        return TYPES.entrySet().stream().filter(e -> e.getValue().equals(typeLabel.trim())).findFirst()
                .map(e -> receiveOrder.trim() + "-" + CODE_SUFFIXES.get(e.getKey())).orElse("");
    }

    /** Number of a list (API) record: {@code purchaseReceivedCode-<suffix of notificationType>}. */
    public static String expectedNumber(Map<String, Object> record) {
        String suffix = CODE_SUFFIXES.get(DocumentApi.intOf(record, TYPE_COLUMN));
        return suffix == null ? "" : DocumentApi.textOf(record, RECEIVE_ORDER_COLUMN) + "-" + suffix;
    }

    /** row-id (= notification id) → number, for every row of the current list page, in row order. */
    @SuppressWarnings("unchecked")
    public Map<String, String> listNumbersByRowId() {
        waitForListLoaded();
        Map<String, Map<String, String>> rows = readListRows(List.of(RECEIVE_ORDER_COLUMN, TYPE_COLUMN));
        Object order = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('.ag-center-cols-container div[role=row][row-id][row-index]')]"
                        + ".sort((a,b)=>Number(a.getAttribute('row-index'))-Number(b.getAttribute('row-index')))"
                        + ".map(r=>r.getAttribute('row-id'));");
        List<String> ids = order == null ? new ArrayList<>(rows.keySet()) : new ArrayList<>((List<String>) order);
        Map<String, String> numbers = new LinkedHashMap<>();
        for (String id : ids) {
            Map<String, String> cells = rows.get(id);
            if (cells == null) {
                continue;
            }
            String number = numberOf(cells.getOrDefault(RECEIVE_ORDER_COLUMN, ""), cells.getOrDefault(TYPE_COLUMN, ""));
            if (!number.isEmpty() && !cells.getOrDefault(RECEIVE_ORDER_COLUMN, "").isBlank()) {
                numbers.put(id, number);
            }
        }
        return numbers;
    }

    /** Notification numbers of the current list page (rebuilt from the receive order and the type). */
    @Override
    public List<String> visibleListCodes() {
        if (driver.findElements(By.cssSelector(".ag-center-cols-container div[role='row'][row-id]")).isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(listNumbersByRowId().values());
    }

    @Override
    public List<String> listCodesInRowOrder() {
        return visibleListCodes();
    }

    /** Number of data rows on the current list page (group rows excluded). */
    public int listRowCount() {
        return driver.findElements(By.cssSelector(
                ".ag-center-cols-container div[role='row'][row-id]:not(.ag-row-group)")).size();
    }

    private String rowIdOf(String number) {
        return listNumbersByRowId().entrySet().stream().filter(e -> e.getValue().equals(number))
                .map(Map.Entry::getKey).findFirst()
                .orElseThrow(() -> new NoSuchElementException(number + " is not on the current list page: "
                        + visibleListCodes()));
    }

    /** Double-click on the row of notification {@code number} (any of its cells). */
    @Override
    public void openFromListByCode(String number) {
        String rowId = rowIdOf(number);
        By cell = By.cssSelector(".ag-center-cols-container div[role='row'][row-id='" + rowId + "'] div[role='gridcell']");
        WebElement first = new WebDriverWait(driver, WAIT).until(ExpectedConditions.presenceOfElementLocated(cell));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", first);
        new Actions(driver).doubleClick(driver.findElement(cell)).perform();
        new WebDriverWait(driver, WAIT).until(ExpectedConditions.urlContains("/view/"));
        waitForDocumentLoaded();
    }

    /** Row ⋯ → "عرض" of notification {@code number}. */
    @Override
    public void openFromRowActions(String number) {
        String rowId = rowIdOf(number);
        By button = By.cssSelector("div[role='row'][row-id='" + rowId + "'] [col-id='actions' i] button");
        WebElement menu = new WebDriverWait(driver, WAIT).until(ExpectedConditions.presenceOfElementLocated(button));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center', inline:'center'});", menu);
        new Actions(driver).moveToElement(menu).click().perform();
        By viewLink = By.xpath("//*[@role='menu' and @data-state='open']//*[@role='menuitem']//a[normalize-space()='عرض']");
        By viewItem = By.xpath("//*[@role='menu' and @data-state='open']//*[@role='menuitem'][normalize-space()='عرض']");
        new WebDriverWait(driver, WAIT).until(ExpectedConditions.presenceOfElementLocated(viewItem));
        ui.clickWhenReady(driver.findElements(viewLink).isEmpty() ? viewItem : viewLink);
        new WebDriverWait(driver, WAIT).until(ExpectedConditions.urlContains("/view/"));
        waitForDocumentLoaded();
    }

    /**
     * 🔍 → type the notification number → its result → opened.
     *
     * <p>Run 2026-12-03 12:32: the record search FINDS {@code PURCHDR2612-000044-Discount}, but its
     * result is titled with the receive-order number ("PURCHDR2612-000044") and subtitled
     * "PURCHDR2612-000044 — 92" (92 = notification id), so the notifications of one receive order
     * look alike. The result is therefore chosen by the id at the end of its subtitle.</p>
     */
    @Override
    public void openFromRecordSearch(String number) {
        Object id = api.findAll().stream().filter(r -> number.equals(expectedNumber(r))).map(r -> r.get("id"))
                .findFirst().orElseThrow(() -> new NoSuchElementException(number + " is not a notification of the API."));
        String idSuffix = "— " + id;
        By result = By.xpath("//button[span[2][substring(normalize-space(), string-length(normalize-space()) - "
                + (idSuffix.length() - 1) + ") = " + xpathLiteral(idSuffix) + "]]");
        By input = By.cssSelector("input[placeholder^='ابحث بالاسم']");
        String urlBefore = driver.getCurrentUrl();
        clickAction(ACTION_RECORD_SEARCH);
        for (int attempt = 1; ; attempt++) {
            WebElement box = new WebDriverWait(driver, WAIT)
                    .ignoring(org.openqa.selenium.StaleElementReferenceException.class)
                    .until(d -> d.findElements(input).stream().filter(WebElement::isDisplayed).findFirst().orElse(null));
            box.sendKeys(org.openqa.selenium.Keys.chord(org.openqa.selenium.Keys.CONTROL, "a"), org.openqa.selenium.Keys.DELETE);
            box.sendKeys(number);
            try {
                new WebDriverWait(driver, java.time.Duration.ofSeconds(10))
                        .ignoring(org.openqa.selenium.StaleElementReferenceException.class)
                        .until(ExpectedConditions.elementToBeClickable(result));
                break;
            } catch (org.openqa.selenium.TimeoutException late) {
                if (attempt == 3) {
                    throw new org.openqa.selenium.TimeoutException("Record search did not list " + number + " (id " + id
                            + ") after 3 tries; results: " + driver.findElements(By.xpath("//button[span[2][contains(.,'—')]]"))
                            .stream().map(e -> e.getText().replaceAll("\\s+", " ")).toList(), late);
                }
                log.warn("Record search did not list {} (id {}), attempt {}/3 → typing again.", number, id, attempt);
            }
        }
        ui.clickWhenReady(result);
        new WebDriverWait(driver, java.time.Duration.ofSeconds(15)).until(d -> !d.getCurrentUrl().equals(urlBefore));
        waitForDocumentLoaded();
    }

    /** Numbers on the Kanban cards ({@code PURCHDR…-Quantity}, {@code …-Cost} …). */
    @Override
    public List<String> kanbanCardCodes() {
        return list.getKanbanCardCodes(NUMBER);
    }

    // =====================================================================
    // Form API (status, approval date, lines) and receive orders
    // =====================================================================

    /** {@code https://<api host>/api}, read from the calls the page made. */
    private String apiBase() {
        Object base = ((JavascriptExecutor) driver).executeScript(
                "const m=performance.getEntriesByType('resource').map(e=>e.name)"
                        + ".map(n=>n.match(/^(https?:\\/\\/[^/]+\\/api)\\//)).find(x=>x); return m ? m[1] : null;");
        if (base == null) {
            throw new IllegalStateException("The API host is not known yet (no API call in the page).");
        }
        return base.toString();
    }

    /** {@code GET /api/PurchaseReceivedNotification/<id>}: the notification as the form loads it. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> details(Object id) {
        Object json = api.getJson(apiBase() + "/" + API_RESOURCE + "/" + id);
        Object data = json instanceof Map<?, ?> map && map.get("data") instanceof Map<?, ?> inner ? inner : json;
        return (Map<String, Object>) data;
    }

    /** Lines of a notification ({@code notificationDetails}). */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> lines(Map<String, Object> details) {
        Object lines = details.get("notificationDetails");
        return lines instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

    /** recordStatus of a notification (form API); -1 when missing. */
    public static int recordStatus(Map<String, Object> details) {
        return DocumentApi.intOf(details, "recordStatus");
    }

    /** Every notification with its form data (status, approval date, lines), list order. */
    public List<Map<String, Object>> allDetails() {
        List<Map<String, Object>> all = new ArrayList<>();
        for (Map<String, Object> record : api.findAll()) {
            all.add(details(record.get("id")));
        }
        return all;
    }

    /** The first notification (random order) whose form data matches {@code filter}, opened; empty when none. */
    public Optional<Map<String, Object>> openRandomWithDetails(Predicate<Map<String, Object>> filter) {
        List<Map<String, Object>> records = new ArrayList<>(api.findAll());
        java.util.Collections.shuffle(records, random);
        for (Map<String, Object> record : records) {
            Map<String, Object> details = details(record.get("id"));
            if (filter.test(details)) {
                openDocument(record.get("id"));
                waitForDocumentLoaded();
                return Optional.of(details);
            }
        }
        return Optional.empty();
    }

    /** Receive orders ({@code PurchaseReceived/filter}) by id. */
    public Map<Object, Map<String, Object>> receiveOrdersById() {
        Map<Object, Map<String, Object>> byId = new LinkedHashMap<>();
        for (Map<String, Object> order : new DocumentApi(driver, "PurchaseReceived").findAll()) {
            byId.put(String.valueOf(order.get("id")), order);
        }
        return byId;
    }

    // =====================================================================
    // Form
    // =====================================================================

    /** Text inputs of the header that can be typed in (should be none). */
    public List<String> editableHeaderInputs() {
        List<String> editable = new ArrayList<>();
        for (String id : HEADER_INPUTS) {
            List<WebElement> input = driver.findElements(By.id(id));
            if (!input.isEmpty() && input.get(0).isEnabled() && input.get(0).getAttribute("readonly") == null) {
                editable.add(id);
            }
        }
        return editable;
    }

    /** React Selects of the header that are not disabled (should be none). */
    public List<String> enabledHeaderSelects() {
        return HEADER_SELECTS.stream().filter(f -> hasField(f, java.time.Duration.ofSeconds(1)))
                .filter(f -> !isSelectDisabled(f)).toList();
    }

    /** Text of the tooltip / accessible name of toolbar action {@code id} ("" when none). */
    public String actionTitle(String id) {
        List<WebElement> button = driver.findElements(byTestId(id));
        if (button.isEmpty()) {
            return "";
        }
        new Actions(driver).moveToElement(button.get(0)).perform();
        Object text = ((JavascriptExecutor) driver).executeScript(
                "const b=arguments[0];"
                        + "const own=b.getAttribute('aria-label')||b.getAttribute('title')||'';"
                        + "if(own) return own;"
                        + "const tip=[...document.querySelectorAll('[role=tooltip],[data-radix-popper-content-wrapper]')]"
                        + "  .map(t=>t.innerText.trim()).filter(Boolean);"
                        + "return tip.length ? tip[tip.length-1] : '';",
                button.get(0));
        return text == null ? "" : text.toString().trim();
    }
}
