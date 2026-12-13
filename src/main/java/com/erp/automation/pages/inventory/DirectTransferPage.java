package com.erp.automation.pages.inventory;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * "التحويل المخزني المباشر" (المخزون → العمليات → التحويل المخزني): {@code /inventory/direct-transfer}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code direct-transfer}; API {@code POST /api/ShipmentV/filter/3?isDirectTransfer=true}
 *     (2 records, both معتمد);</li>
 *     <li>header: النوع*، رقم التحويل، التاريخ*، الرقم المرجعي، من فرع*، من مخزن* ({@code sourceId})،
 *     إلى فرع*، إلى مخزن* ({@code distentionId})، امين المخزن، مركز التكلفة، البيان، تاريخ الاعتماد;</li>
 *     <li>lines: … الكمية المتوفرة، الكمية، التكلفة ({@code costPrice})، الإجمالي …;</li>
 *     <li>Approved: edit/delete/cancel disabled, journal entry enabled; no "⋮" menu.</li>
 * </ul>
 *
 * <p>QC 2026-12-06 (checked in the browser):</p>
 * <ul>
 *     <li>list "⋮" (beside "إضافة إلى المفضلة"): "التصدير الى Excel" and "طباعة" only (no
 *     "الاستيراد من Excel"); "طباعة" opens the printout in a new window;</li>
 *     <li>document toolbar (data-testid {@code direct-transfer-<action>}): no "نسخ", no "⋮".
 *     "طباعة" ({@code print}) opens a drop-down: template "الافتراضي" + button "طباعة". View of a
 *     Draft: add, edit, delete, print, printBarcode, itemsPricing, uploadAttachment,
 *     approveOrDisapprove, cancel ("إلغاء") enabled; save and journalEntry disabled. View of an
 *     Approved: add, print, printBarcode, itemsPricing, uploadAttachment, journalEntry enabled;
 *     edit, delete, save, cancel disabled; no approveOrDisapprove. Edit mode:
 *     undo and save disabled until a change, approveOrDisapprove disabled, printBarcode hidden;</li>
 *     <li>"مركز التكلفة": filled from "من مخزن" and read-only when the warehouse has a cost centre
 *     (مخزن الرياض); empty and editable otherwise (مخزن 1 تقرير أعمار الذمم، مخزن اختبار الدمام).</li>
 * </ul>
 */
public class DirectTransferPage extends InventoryDocumentPage {

    public static final String PREFIX = "direct-transfer";
    public static final String API_RESOURCE = "ShipmentV/filter/3?isDirectTransfer=true";

    public DirectTransferPage(WebDriver driver) {
        super(driver, InventoryScreen.DIRECT_TRANSFER, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "shipmentDate", "referenceDocument", "sourceBranchName", "sourceName",
                "destinationBranchName", "distinationName", "costCenterName", "approvalDate", "balance", "userName",
                "note", "recordStatus");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("النوع", "التاريخ", "من فرع", "من مخزن", "إلى فرع", "إلى مخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("operationTypeCategoryId", "sourceBranchId", "sourceId", "destinationBranchId", "distentionId");
    }

    @Override
    public String dateField() {
        return "shipmentDate";
    }

    @Override
    public String costColumn() {
        return "costPrice";
    }

    @Override
    public String totalColumn() {
        return "total";
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "itemSupplierCode", "uomId", "displayPackingUnit", "availableQty", "quantity",
                "costPrice", "total", "productionDate", "expireDate", "period", "note");
    }

    /** "مركز التكلفة" is not here: it follows "من مخزن" (filled and locked, or empty and editable); the test fills it when editable. */
    @Override
    public List<String> optionalSelects() {
        return List.of("responsibleId");
    }

    public static final String COST_CENTER = "costCenterId";
    public static final String ACTION_PRINT_BARCODE = "printBarcode";
    public static final String ACTION_ITEMS_PRICING = "itemsPricing";
    public static final String EXPIRY_DIALOG_TITLE = "تواريخ انتهاء الصنف";

    /** The "تواريخ انتهاء الصنف" dialog (QC run 2026-12-06 11:32: radio per expiry date + "موافق"). */
    private static final By EXPIRY_DIALOG = By.xpath("//*[@role='dialog'][.//*[normalize-space()='" + EXPIRY_DIALOG_TITLE + "']]");

    /**
     * An item with expiry dates opens "تواريخ انتهاء الصنف" once chosen on a line: one row (radio)
     * per expiry date in stock, then "موافق". Until a row is chosen, "الكمية المتوفرة" stays 0.
     * Waits up to {@code timeout} for the dialog; when shown, chooses the row of {@code wanted}
     * (yyyy-MM-dd; null or not listed = the first row) and confirms.
     *
     * @return the expiry date chosen; null when the dialog did not open (item without expiry).
     */
    public String chooseExpiryDateIfShown(String wanted, Duration timeout) {
        List<WebElement> dialogs;
        try {
            dialogs = new WebDriverWait(driver, timeout).until(d -> {
                List<WebElement> shown = d.findElements(EXPIRY_DIALOG).stream().filter(WebElement::isDisplayed).toList();
                return shown.isEmpty() ? null : shown;
            });
        } catch (org.openqa.selenium.TimeoutException none) {
            return null;
        }
        WebElement dialog = dialogs.get(0);
        // QC 2026-12-06 (browser): an AG grid; the date is in the centre row (col-id "expireDate")
        // and the radio (button role=radio, data-testid <prefix>-radio-<i>) in the pinned row with
        // the same row-index, so the radio is found through the row-index of the date.
        Object found = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "const dlg=arguments[0], wanted=arguments[1];"
                        + "const cells=[...dlg.querySelectorAll('[role=gridcell][col-id=expireDate]')]"
                        + ".filter(c=>c.textContent.trim());"
                        + "if(!cells.length) return null;"
                        + "const cell=cells.find(c=>c.textContent.trim()===wanted) || cells[0];"
                        + "const index=cell.closest('[role=row]').getAttribute('row-index');"
                        + "const radio=dlg.querySelector('[role=row][row-index=\"'+index+'\"] button[role=radio]');"
                        + "return radio ? [radio, cell.textContent.trim(), index] : null;",
                dialog, wanted == null ? "" : wanted);
        if (!(found instanceof List<?> pair) || pair.size() < 3) {
            throw new IllegalStateException("\"" + EXPIRY_DIALOG_TITLE + "\" shows no expiry date with a radio.");
        }
        WebElement radio = (WebElement) pair.get(0);
        String chosen = String.valueOf(pair.get(1));
        String index = String.valueOf(pair.get(2));
        // The grid draws the row again once the radio is chosen (QC run 2026-12-06 11:46: the radio
        // element went stale), so the radio, the dialog and "موافق" are looked up again each time.
        By radioOfRow = By.xpath("//*[@role='dialog'][.//*[normalize-space()='" + EXPIRY_DIALOG_TITLE
                + "']]//*[@role='row'][@row-index='" + index + "']//button[@role='radio']");
        try {
            radio.click();
        } catch (RuntimeException covered) {
            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].click();", radio);
        }
        new WebDriverWait(driver, Duration.ofSeconds(5))
                .ignoring(org.openqa.selenium.StaleElementReferenceException.class)
                .until(d -> d.findElements(radioOfRow).stream().anyMatch(r -> "true".equals(r.getAttribute("aria-checked"))));
        By ok = By.xpath("//*[@role='dialog'][.//*[normalize-space()='" + EXPIRY_DIALOG_TITLE
                + "']]//button[normalize-space()='موافق']");
        new WebDriverWait(driver, Duration.ofSeconds(5))
                .ignoring(org.openqa.selenium.StaleElementReferenceException.class)
                .until(ExpectedConditions.elementToBeClickable(ok)).click();
        new WebDriverWait(driver, Duration.ofSeconds(10)).until(ExpectedConditions.invisibilityOfElementLocated(EXPIRY_DIALOG));
        log.info("{}: {} chosen (wanted [{}]).", EXPIRY_DIALOG_TITLE, chosen, wanted);
        return chosen;
    }

    /** Closes "تواريخ انتهاء الصنف" without choosing (its ×, else Escape); nothing when it is not open. */
    public void closeExpiryDialogIfShown() {
        List<WebElement> shown = driver.findElements(EXPIRY_DIALOG).stream().filter(WebElement::isDisplayed).toList();
        if (shown.isEmpty()) {
            return;
        }
        List<WebElement> close = shown.get(0).findElements(By.xpath(".//button[not(normalize-space())][1]"));
        if (!close.isEmpty()) {
            close.get(0).click();
        } else {
            new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
        }
        new WebDriverWait(driver, Duration.ofSeconds(5)).until(ExpectedConditions.invisibilityOfElementLocated(EXPIRY_DIALOG));
    }

    /**
     * After the item of a line is chosen (and its expiry date, if asked): waits until the grid is
     * quiet before the next cell is typed. QC run 2026-12-06 12:19: typing the quantity right after
     * the item went to the item cell, opened "البحث عن صنف" and the quantity stayed empty (fixed on
     * the 2nd attempt). Here, for at most {@code timeout}: a dialog left open (e.g. "البحث عن صنف")
     * is closed with Escape, an open cell editor is stopped, until neither has been seen for 600 ms.
     */
    public void waitForLineToSettle(int row, Duration timeout) {
        By editor = By.cssSelector(".ag-cell-inline-editing, .ag-popup-editor");
        long end = System.currentTimeMillis() + timeout.toMillis();
        long quietSince = System.currentTimeMillis();
        while (System.currentTimeMillis() < end) {
            boolean busy = false;
            if (isDialogOpen()) {
                log.info("Line {}: dialog [{}] open after choosing the item → closing it.", row + 1, openDialogTitle());
                new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
                busy = true;
            }
            if (driver.findElements(editor).stream().anyMatch(e -> {
                try {
                    return e.isDisplayed();
                } catch (org.openqa.selenium.StaleElementReferenceException gone) {
                    return false;
                }
            })) {
                stopCellEditing();
                busy = true;
            }
            if (busy) {
                quietSince = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - quietSince >= 600) {
                return;
            }
            try {
                Thread.sleep(150);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        log.warn("Line {}: the grid was still busy after {} → typing anyway.", row + 1, timeout);
    }

    /** True when the select {@code id} is disabled or read-only. */
    public boolean isSelectReadOnly(String id) {
        WebElement input = driver.findElement(By.id(id));
        return !input.isEnabled() || input.getAttribute("readonly") != null;
    }

    @Override
    public Map<String, String> headerTexts() {
        return Map.of("referenceDocument", "REF-AUTO");
    }
}
