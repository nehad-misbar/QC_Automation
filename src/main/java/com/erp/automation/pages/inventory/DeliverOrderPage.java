package com.erp.automation.pages.inventory;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * "أمر التسليم" (المخزون → العمليات): {@code /inventory/deliver-orders}.
 *
 * <p>Re-checked in QC on 2026-12-03 (browser + API, 3 orders: DETA2608T20-000001 معتمد,
 * DETA2608T20-000002 مسودة, DETA2610T20-000003 معتمد):</p>
 * <ul>
 *     <li>API {@code POST /api/ShipmentV/filter/9}; a new number comes from
 *     {@code GET /api/ShipmentV/newCode/9?serialId=<type>} once "النوع" is chosen
 *     ({@code DETA<yyMM>T<type id>-nnnnnn}: T20 امر تسليم جديد, T81 تسليم عميل …);</li>
 *     <li>list: 17 columns (see {@link #expectedListColumns()}); toolbar جديد / list / Kanban /
 *     التصفيات / المفضلة;</li>
 *     <li>new order: "النوع" (امر تسليم جديد، تسليم عميل، تسليم فرع، تسليم مشروع، تسليم موظف،
 *     تسليم متنوع) → "المستند المرجعي" picker (approved sales invoices SI…: invoiceCode، invoiceDate،
 *     referenceDocument، partnerName، invoiceStatus) → download ⬇ ({@code /add/<invoice id>?typeName=SalesInvoice})
 *     loads the invoice lines with "الكمية" = what is still to deliver; العميل / المورد، العملة، الفرع
 *     come from the invoice and are locked; "الكميه المسلمة" is typed; "الفارق" = الكمية − المسلمة;</li>
 *     <li>observed 2026-12-03: the download CLEARS "النوع" (and the number), and leaves "المخزن*"
 *     empty and locked, although the invoice has a warehouse;</li>
 *     <li>saved order (Draft or Approved): every header field read-only; toolbar save (disabled),
 *     تسعير الأصناف، بحث السجل، ⋮ (التصدير الى Excel)، خروج — no add / copy / edit / delete /
 *     approve / cancel / print / attachments / log; new order: save، تسعير الأصناف (disabled)، بحث، خروج.</li>
 * </ul>
 */
public class DeliverOrderPage extends InventoryDocumentPage {

    public static final String PREFIX = "deliver-orders";
    public static final String API_RESOURCE = "ShipmentV/filter/9";

    /** Start of every delivery-order number. */
    public static final String NUMBER_START = "DETA";

    /** Options of "النوع" (QC 2026-12-03). */
    public static final List<String> TYPES = List.of("امر تسليم جديد", "تسليم عميل", "تسليم فرع",
            "تسليم مشروع", "تسليم موظف", "تسليم متنوع");

    /** Header fields filled from the sales invoice and locked after the download. */
    public static final Map<String, String> FIELDS_FROM_INVOICE = Map.of(
            "partnerId", "العميل / المورد",
            "currencyId", "العملة",
            "branchId", "الفرع",
            "sourceId", "المخزن");

    /** Header selects of a saved order (all read-only). */
    public static final List<String> HEADER_SELECTS = List.of("operationTypeCategoryId", "partnerId", "currencyId",
            "branchId", "sourceId", "costCenterId", "responsibleId");
    /** Header text inputs of a saved order (all read-only). */
    public static final List<String> HEADER_INPUTS = List.of("code", "referenceDocument", "convertionRate",
            "taxIdentificationNumber", "vendorInvoiceCode", "deliveryAddress", "note");

    /** col-id of the quantity of the source document on a line ("الكمية": still to deliver). */
    public static final String DOCUMENT_QUANTITY = "quantityInDocument";
    /** col-id of "الكميه المسلمة". */
    public static final String DELIVERED = "quantity";
    /** col-id of "الفارق". */
    public static final String DIFFERENCE = "diff";

    public DeliverOrderPage(WebDriver driver) {
        super(driver, InventoryScreen.DELIVER_ORDERS, PREFIX, API_RESOURCE, "code");
    }

    /** The 17 columns of the list (column chooser, QC 2026-12-03). */
    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "accountName", "sourceName", "currencyName", "currencyFactor", "costCenterName",
                "responsibleName", "shipmentDate", "deliveryAddress", "referenceDocument", "recordStatus", "branchName",
                "approvalDate", "taxIdentificationNumber", "vendorInvoiceCode", "forignBalance", "note");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("النوع", "المستند المرجعي", "العميل / المورد", "الفرع", "المخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("operationTypeCategoryId");
    }

    @Override
    public String dateField() {
        return "shipmentDate";
    }

    @Override
    public List<String> lineColumns() {
        return List.of("code", "itemId", "itemSupplierCode", "uomId", "displayPackingUnit", "quantityInDocument",
                "quantity", "diff", "productionDate", "expireDate", "period", "note");
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("costCenterId", "responsibleId");
    }

    @Override
    public Map<String, String> headerTexts() {
        return Map.of("deliveryAddress", "عنوان تسليم آلي");
    }

    // =====================================================================
    // Source document ("المستند المرجعي")
    // =====================================================================

    /** Button {@code index} beside "المستند المرجعي" (1 = picker, 2 = download). */
    private By referenceButton(int index) {
        return By.xpath("(//input[@id='referenceDocument']/following-sibling::div//button)[" + index + "]");
    }

    /**
     * Opens the picker of "المستند المرجعي", reads the rows of its first page
     * (invoiceCode, invoiceStatus, partnerName …) and closes it without choosing.
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, String>> referencePickerRows() {
        ui.clickWhenReady(referenceButton(1));
        By dialog = By.xpath("//*[@role='dialog' and @data-state='open'][.//h2[normalize-space()='المستند المرجعي']]");
        new WebDriverWait(driver, WAIT).until(ExpectedConditions.visibilityOfElementLocated(dialog));
        new WebDriverWait(driver, java.time.Duration.ofSeconds(15)).until(d -> !d.findElement(dialog)
                .findElements(By.cssSelector(".ag-center-cols-container div[role='row']")).isEmpty()
                || d.findElement(dialog).getText().contains("لا توجد"));
        Object rows = ((JavascriptExecutor) driver).executeScript(
                "const d=[...document.querySelectorAll('[role=dialog][data-state=open]')].pop();"
                        + "return [...d.querySelectorAll('.ag-center-cols-container div[role=row]')].map(r=>{const o={};"
                        + "r.querySelectorAll('[col-id]').forEach(c=>o[c.getAttribute('col-id')]=c.innerText.trim()); return o;});");
        new Actions(driver).sendKeys(Keys.ESCAPE).perform();
        new WebDriverWait(driver, WAIT).until(ExpectedConditions.invisibilityOfElementLocated(dialog));
        List<Map<String, String>> list = new ArrayList<>();
        if (rows instanceof List<?> raw) {
            raw.forEach(r -> list.add(new LinkedHashMap<>((Map<String, String>) r)));
        }
        return list;
    }

    /** The sales-invoice id of the new order's URL ({@code /add/<id>?typeName=SalesInvoice}); "" when none. */
    public String sourceInvoiceId() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("/add/(\\d+)").matcher(driver.getCurrentUrl());
        return m.find() ? m.group(1) : "";
    }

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

    /** {@code GET /api/SaleInvoice/<id>} (header + {@code invoiceDetails}). */
    @SuppressWarnings("unchecked")
    public Map<String, Object> saleInvoice(String id) {
        Object json = api.getJson(apiBase() + "/SaleInvoice/" + id);
        Object data = json instanceof Map<?, ?> map && map.get("data") instanceof Map<?, ?> inner ? inner : json;
        return (Map<String, Object>) data;
    }

    /** Lines of a sales invoice ({@code invoiceDetails}). */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> invoiceLines(Map<String, Object> invoice) {
        Object lines = invoice.get("invoiceDetails");
        return lines instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

    // =====================================================================
    // Form
    // =====================================================================

    /** Options of React Select {@code field} (opened, read, closed again without choosing). */
    public List<String> selectOptions(String field) {
        By control = By.cssSelector("[data-testid='" + prefix + "-" + field + "'] .select__control");
        ui.clickWhenReady(control);
        By option = By.cssSelector(".select__option, [role='option']");
        List<String> options = new WebDriverWait(driver, java.time.Duration.ofSeconds(5))
                .ignoring(org.openqa.selenium.StaleElementReferenceException.class)
                .until(d -> {
                    List<String> texts = d.findElements(option).stream().filter(org.openqa.selenium.WebElement::isDisplayed)
                            .map(e -> e.getText().trim()).filter(t -> !t.isEmpty()).toList();
                    return texts.isEmpty() ? null : texts;
                });
        new Actions(driver).sendKeys(Keys.ESCAPE).perform();
        return options;
    }

    /** Header text inputs of the open order that can be typed in. */
    public List<String> editableHeaderInputs() {
        return HEADER_INPUTS.stream().filter(this::isInputEditable).toList();
    }

    /** Header selects of the open order that are not disabled. */
    public List<String> enabledHeaderSelects() {
        return HEADER_SELECTS.stream().filter(f -> hasField(f, java.time.Duration.ofSeconds(1)))
                .filter(f -> !isSelectDisabled(f)).toList();
    }
}
