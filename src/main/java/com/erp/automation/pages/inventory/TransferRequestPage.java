package com.erp.automation.pages.inventory;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * "طلب التحويل" (المخزون → العمليات → التحويل المخزني): {@code /inventory/transfer-requests}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code transfer-requests}; number TR-yyyy-nnnnnn shown on a new request; API
 *     {@code POST /api/TransferRequest/filter};</li>
 *     <li>header: رقم الطلب، تاريخ الطلب*، تاريخ انتهاء الصلاحية (read-only, request date + 1 day)،
 *     الحالة، الفرع الطالب*، المخزن الطالب*، الفرع المطلوب منه*، المخزن المطلوب منه*، أنشأه، اعتمده،
 *     البيان، السبب;</li>
 *     <li>lines: رصيد المخزن الحالي ({@code requesterStockQty})، المتاح في المخزن المطلوب منه
 *     ({@code requestedFromStockQty})، الكمية المطلوبة ({@code requestedQty});</li>
 *     <li>list columns: رقم الطلب، تاريخ الطلب، الفرع / المخزن الطالب، الفرع / المخزن المطلوب منه،
 *     تاريخ انتهاء الصلاحية، الكمية المطلوبة، المحول، السبب، أنشأه.</li>
 * </ul>
 *
 * <p>QC 2026-12-07 (checked in the browser, TR-2026-000008 … 000010):</p>
 * <ul>
 *     <li>"تاريخ انتهاء الصلاحية" follows "تاريخ الطلب" (+1 day) when the request date changes;</li>
 *     <li>"المخزن المطلوب منه" never offers the warehouse chosen in "المخزن الطالب"; choosing in
 *     "المخزن الطالب" the warehouse already chosen in "المخزن المطلوب منه" empties the latter;</li>
 *     <li>a line without "الكمية المطلوبة", or with 0, is refused on save ("الصف 1 - Requested Qty:
 *     هذا الحقل مطلوب"); a quantity above "المتاح في المخزن المطلوب منه" is accepted (1000 &gt; 85);</li>
 *     <li>a saved request shows three more line columns: المحول ({@code transferredQty})، المتبقي
 *     ({@code remainingQty})، المتبقي الملغى ({@code cancelledRemainingQty}), and a totals row;</li>
 *     <li>toolbar (data-testid {@code transfer-requests-<action>}): no "نسخ"، no "طباعة الباركود"،
 *     no "قيد اليومية". Draft: add, edit, delete, print, itemsPricing, uploadAttachment, recordSearch,
 *     approveOrDisapprove, cancel, ⋮, xIcon, transactionLogs enabled; save disabled. Approved: add,
 *     edit (it changes nothing: every field stays locked), print, itemsPricing, uploadAttachment,
 *     recordSearch, cancel, ⋮, xIcon, transactionLogs enabled; delete and save disabled; no
 *     approveOrDisapprove ("عدم اعتماد" is not offered). Cancelled: add, print, itemsPricing,
 *     recordSearch, ⋮, xIcon, transactionLogs enabled; edit, delete, save, uploadAttachment,
 *     approveOrDisapprove, cancel disabled;</li>
 *     <li>document "⋮": "التصدير الى Excel" only. List "⋮": "التصدير الى Excel" and "طباعة";</li>
 *     <li>"أنشأه" is filled with the user on save, "اعتمده" on approval;</li>
 *     <li>only APPROVED requests are offered in "تحويل مخزني على طلب" → "المستند المرجعي (طلب
 *     التحويل)"; its download fills من فرع / من مخزن with the requested-from branch / warehouse, إلى فرع /
 *     إلى مخزن with the requesting ones, and per line الكمية المطلوبة، المحولة سابقاً، المتبقي.</li>
 * </ul>
 */
public class TransferRequestPage extends InventoryDocumentPage {

    public static final String PREFIX = "transfer-requests";
    public static final String API_RESOURCE = "TransferRequest";

    // ----- header fields -----
    public static final String REQUEST_DATE = "requestDate";
    public static final String EXPIRY_DATE_FIELD = "expiryDate";
    public static final String REQUESTER_BRANCH = "requesterBranchId";
    public static final String REQUESTER_WAREHOUSE = "requesterWarehouseId";
    public static final String REQUESTED_FROM_BRANCH = "requestedFromBranchId";
    public static final String REQUESTED_FROM_WAREHOUSE = "requestedFromWarehouseId";
    public static final String CREATED_BY = "createdByName";
    public static final String APPROVED_BY = "approvedByName";
    public static final String REASON = "reason";

    // ----- line columns -----
    public static final String REQUESTER_STOCK = "requesterStockQty";
    public static final String REQUESTED_FROM_STOCK = "requestedFromStockQty";
    public static final String REQUESTED_QTY = "requestedQty";
    public static final String TRANSFERRED_QTY = "transferredQty";
    public static final String REMAINING_QTY = "remainingQty";
    public static final String CANCELLED_REMAINING_QTY = "cancelledRemainingQty";

    /** Line columns a SAVED request shows besides {@link #lineColumns()} (QC 2026-12-07). */
    public static final List<String> SAVED_LINE_COLUMNS = List.of(TRANSFERRED_QTY, REMAINING_QTY, CANCELLED_REMAINING_QTY);

    // ----- toolbar -----
    public static final String ACTION_ITEMS_PRICING = "itemsPricing";
    public static final String ACTION_PRINT_BARCODE = "printBarcode";

    /** Error shown for a line without a valid "الكمية المطلوبة" (QC 2026-12-07). */
    public static final String REQUIRED_MESSAGE = "هذا الحقل مطلوب";

    public TransferRequestPage(WebDriver driver) {
        super(driver, InventoryScreen.TRANSFER_REQUESTS, PREFIX, API_RESOURCE, "code");
    }

    /** Label of status 3 (QC 2026-12-07, TR-2026-000012 / 000014: requests transferred in full). */
    public static final String FULLY_EXECUTED = "منفذ بالكامل";

    /**
     * QC 2026-12-07 (API + form): the request API has no {@code recordStatus}; its status is in
     * {@code status}, with its own codes. Before this, every shared test that looks for a request by
     * status (an existing Draft, the toolbar per status, the status filter …) found none and SKIPPED
     * ("QC has no complete Draft on طلب التحويل"), although QC had Drafts.
     */
    @Override
    public String statusField() {
        return "status";
    }

    /**
     * {@code status} → label, as the form shows it (QC 2026-12-07): 0 مسودة (TR-2026-000011), 1 معتمد
     * (000008), 3 منفذ بالكامل (000012), 5 ملغي (000009). Codes 2 and 4 were not seen in QC (2 is
     * probably "منفذ جزئياً"): add them here once confirmed.
     */
    @Override
    public Map<Integer, String> statusLabels() {
        return Map.of(0, DRAFT, 1, APPROVED, 3, FULLY_EXECUTED, 5, CANCELLED);
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "requestDate", "requesterBranchName", "requesterWarehouseName",
                "requestedFromBranchName", "requestedFromWarehouseName", "expiryDate", "totalRequestedQty",
                "totalTransferredQty", "reason", "userName");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("تاريخ الطلب", "الفرع الطالب", "المخزن الطالب", "الفرع المطلوب منه", "المخزن المطلوب منه");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of(REQUESTER_BRANCH, REQUESTER_WAREHOUSE, REQUESTED_FROM_BRANCH, REQUESTED_FROM_WAREHOUSE);
    }

    @Override
    public String codePrefix() {
        return "TR-";
    }

    @Override
    public String dateField() {
        return REQUEST_DATE;
    }

    @Override
    public String quantityColumn() {
        return REQUESTED_QTY;
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "uomId", "displayPackingUnit", REQUESTER_STOCK, REQUESTED_FROM_STOCK,
                REQUESTED_QTY, "note");
    }

    @Override
    public Map<String, String> headerTexts() {
        return Map.of(REASON, "سبب طلب آلي");
    }

    /** "اعتماد" has no "عدم اعتماد" here: the button is gone on an approved request (QC 2026-12-07). */
    public boolean offersDisapproval() {
        return hasAction(ACTION_APPROVE) && isActionEnabled(ACTION_APPROVE);
    }

    /**
     * Options offered by React Select {@code field} (its menu is opened, read and closed again);
     * nothing is chosen. [] when the field is disabled or offers no option.
     */
    public List<String> selectOptions(String field) {
        if (isSelectDisabled(field)) {
            return List.of();
        }
        By control = By.cssSelector("[data-testid='" + prefix + "-" + field + "'] .select__control");
        WebElement element = new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ExpectedConditions.elementToBeClickable(control));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", element);
        element.click();
        List<String> options = new ArrayList<>();
        try {
            options = new WebDriverWait(driver, Duration.ofSeconds(5))
                    .pollingEvery(Duration.ofMillis(150))
                    .ignoring(StaleElementReferenceException.class)
                    .until(d -> {
                        List<String> shown = d.findElements(By.cssSelector("div[class*='select__option']")).stream()
                                .filter(WebElement::isDisplayed).map(e -> e.getText().trim())
                                .filter(t -> !t.isEmpty()).toList();
                        return shown.isEmpty() ? null : shown;
                    });
        } catch (org.openqa.selenium.TimeoutException none) {
            log.info("{} offers no option.", field);
        } finally {
            new Actions(driver).sendKeys(Keys.ESCAPE).perform();
        }
        log.info("{} offers {}", field, options);
        return options;
    }

    /** True when every header field of the request (dates, the four selects, البيان, السبب) is locked. */
    public boolean isHeaderLocked() {
        for (String select : headerSelectsToFill()) {
            if (!isSelectDisabled(select)) {
                log.info("{} can be changed.", select);
                return false;
            }
        }
        for (String input : List.of(REQUEST_DATE, "note", REASON)) {
            if (isInputEditable(input)) {
                log.info("{} can be changed.", input);
                return false;
            }
        }
        return true;
    }
}
