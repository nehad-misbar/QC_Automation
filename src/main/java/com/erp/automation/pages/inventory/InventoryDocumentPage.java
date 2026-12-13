package com.erp.automation.pages.inventory;

import com.erp.automation.pages.sales.SalesDocumentPage;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import static com.erp.automation.ui.DocumentApi.intOf;

/**
 * Shared page object for the document screens of "المخزون → العمليات".
 *
 * <p>The inventory screens are built from the same parts as the Purchasing and Sales
 * ones (checked in QC on 2026-11-25):</p>
 * <ul>
 *     <li>toolbar {@code <prefix>-save}/{@code -edit}/{@code -delete}/{@code -approveOrDisapprove}/
 *     {@code -cancel}/{@code -journalEntry}/{@code -clipboardBar} (⋮)/{@code -xIcon}/
 *     {@code -transactionLogs} and the record navigation {@code -pageFirst} … {@code -pageLast};</li>
 *     <li>React Select header fields {@code <prefix>-<field>} with an input {@code #<field>};</li>
 *     <li>an AG Grid of lines (item cell {@code itemId}, code {@code code}, unit {@code uomId});</li>
 *     <li>the list: AG Grid with a row menu ⋯ → "عرض" ({@code /view/<id>}), the pager,
 *     the search box; the list is filled by {@code POST /api/<resource>/filter}.</li>
 * </ul>
 * <p>So the generic parts come from {@link SalesDocumentPage} (and its parent
 * {@code PurchasingDocumentPage}): React-safe text inputs, list columns, row menu,
 * reference-document picker, journal entry, totals. This class adds what the inventory
 * screens have in common, and each screen's page object only declares its facts
 * (prefix, URL, API resource, columns, required fields, statuses).</p>
 */
public abstract class InventoryDocumentPage extends SalesDocumentPage {

    // ----- toolbar ids (data-testid suffixes) -----
    public static final String ACTION_COPY = "copy";
    public static final String ACTION_ADD = "add";
    public static final String ACTION_EDIT = "edit";
    public static final String ACTION_DELETE = "delete";
    public static final String ACTION_SAVE = "save";
    public static final String ACTION_UNDO = "undo";
    public static final String ACTION_PRINT = "print";
    public static final String ACTION_ATTACHMENTS = "uploadAttachment";
    public static final String ACTION_RECORD_SEARCH = "recordSearch";
    public static final String ACTION_APPROVE = "approveOrDisapprove";
    public static final String ACTION_CANCEL = "cancel";
    public static final String ACTION_JOURNAL = "journalEntry";
    public static final String ACTION_MENU = "clipboardBar";
    public static final String ACTION_EXIT = "xIcon";
    public static final String ACTION_LOG = "transactionLogs";

    /** "⋮" item that exports the opened document (every inventory screen that has a ⋮ menu). */
    public static final String MENU_EXPORT_EXCEL = "التصدير الى Excel";

    /** recordStatus labels shared by most inventory documents (QC 2026-11-25). */
    public static final String DRAFT = "مسودة";
    public static final String APPROVED = "معتمد";
    public static final String CANCELLED = "ملغي";

    /** Standard recordStatus → label (0 مسودة, 1 معتمد, 2 ملغي). */
    public static final Map<Integer, String> RECORD_STATUS_LABELS = Map.of(0, DRAFT, 1, APPROVED, 2, CANCELLED);

    /** "انزال من" sources offered by the screens that have it (QC 2026-11-25, أمر التوريد). */
    public static final List<String> DOWNLOAD_SOURCES = List.of(
            "بضاعة أول المدة", "أوامر التوريد", "أوامر الصرف", "أوامر الاستلام", "أوامر التسليم",
            "التحويل المخزني", "استلام التحويل المخزني", "التسويات المخزنية", "الإتلاف", "التجميع",
            "التفكيك", "أوامر الإصلاح");

    private static final By GRID_HEADER = By.cssSelector(".ag-header-cell[col-id]");

    protected final InventoryScreen screen;

    protected InventoryDocumentPage(WebDriver driver, InventoryScreen screen, String prefix, String apiResource,
                                    String codeField) {
        super(driver, prefix, screen.path(), apiResource, codeField);
        this.screen = screen;
    }

    // =====================================================================
    // What every screen declares
    // =====================================================================

    /** The menu entry of this screen. */
    public InventoryScreen screen() {
        return screen;
    }

    /** col-ids the list must show, in screen order. */
    public abstract List<String> expectedListColumns();

    /** Labels of the header fields marked "*" on a new document, without the "*". */
    public abstract List<String> requiredLabels();

    /**
     * React Select fields to fill on a new document, in the order the form needs them
     * (a branch before its warehouse). Only the fields that are empty and enabled are filled.
     */
    public abstract List<String> headerSelectsToFill();

    /** API field of the status: "recordStatus" (most screens) or "status". */
    public String statusField() {
        return "recordStatus";
    }

    /** Status code → label shown in the list and on the form. */
    public Map<Integer, String> statusLabels() {
        return RECORD_STATUS_LABELS;
    }

    /** Start of the document number (e.g. "OBO"), or {@code null} when it is not fixed. */
    public String codePrefix() {
        return null;
    }

    /** Field holding the document date on the form ("date", "shipmentDate", …); {@code null} when none. */
    public String dateField() {
        return null;
    }

    /** col-id of the line quantity, {@code null} when lines have none. */
    public String quantityColumn() {
        return "quantity";
    }

    /** col-id of the line cost / price, {@code null} when it is not typed. */
    public String costColumn() {
        return null;
    }

    /** col-id of the line total ({@code quantity × cost}), {@code null} when none. */
    public String totalColumn() {
        return null;
    }

    /** col-ids of the lines grid on a new document. */
    public List<String> lineColumns() {
        return List.of();
    }

    /** True when "جديد" creates a document on this screen. */
    public boolean canCreate() {
        return true;
    }

    // ----- the other fields a complete document fills (besides headerSelectsToFill) -----

    /** Line "تاريخ الإنتاج" written by the tests: a month ago. */
    public static final java.time.LocalDate PRODUCTION_DATE = java.time.LocalDate.now().minusMonths(1);
    /** Line "تاريخ الانتهاء" written by the tests: in a year. */
    public static final java.time.LocalDate EXPIRY_DATE = java.time.LocalDate.now().plusYears(1);
    /** Line "البيان" written by the tests. */
    public static final String LINE_NOTE = "سطر آلي";
    /** Line "السبب" written by the tests. */
    public static final String LINE_REASON = "سبب آلي";

    /** Optional React Select header fields to fill too (after the required ones), in form order. */
    public List<String> optionalSelects() {
        return List.of();
    }

    /** Optional text / number header inputs to fill: input id → value. */
    public Map<String, String> headerTexts() {
        return Map.of();
    }

    /** Header date inputs to set: input id → date (the document date is set to today). */
    public Map<String, java.time.LocalDate> headerDates() {
        return dateField() == null ? Map.of() : Map.of(dateField(), java.time.LocalDate.now());
    }

    /** Date cells of a line to set: col-id → date (from {@link #lineColumns()}). */
    public Map<String, java.time.LocalDate> lineDates() {
        Map<String, java.time.LocalDate> dates = new LinkedHashMap<>();
        if (lineColumns().contains("productionDate")) {
            dates.put("productionDate", PRODUCTION_DATE);
        }
        for (String expiry : List.of("expireDate", "expiryDate")) {
            if (lineColumns().contains(expiry)) {
                dates.put(expiry, EXPIRY_DATE);
            }
        }
        return dates;
    }

    /** Text cells of a line to fill: col-id → text ("note", "reason" when the grid has them). */
    public Map<String, String> lineTexts() {
        Map<String, String> texts = new LinkedHashMap<>();
        if (lineColumns().contains("note")) {
            texts.put("note", LINE_NOTE);
        }
        if (lineColumns().contains("reason")) {
            texts.put("reason", LINE_REASON);
        }
        return texts;
    }

    /** Rich-select cells of a line to fill with a random option (e.g. "problemTypeId"). */
    public List<String> lineOptions() {
        return List.of();
    }

    /**
     * Fills every optional header field of {@link #optionalSelects()}, {@link #headerTexts()} and
     * {@link #headerDates()} that is on the form and editable. Selects are tried twice, because some
     * are enabled only once another field has a value (e.g. "آلية التوزيع" after "مصاريف اضافية").
     *
     * @return field → value shown, for the log and the checks after save.
     */
    public Map<String, String> fillOptionalHeader() {
        Map<String, String> filled = new LinkedHashMap<>();
        for (Map.Entry<String, java.time.LocalDate> date : headerDates().entrySet()) {
            if (isInputEditable(date.getKey())) {
                setDate(date.getKey(), date.getValue());
                filled.put(date.getKey(), date.getValue().toString());
            }
        }
        fillOptionalSelects(filled);
        for (Map.Entry<String, String> text : headerTexts().entrySet()) {
            if (isInputEditable(text.getKey()) && setTextInput(text.getKey(), text.getValue())) {
                filled.put(text.getKey(), text.getValue());
            }
        }
        fillOptionalSelects(filled); // the ones enabled by a text field
        log.info("Optional header filled: {}", filled);
        return filled;
    }

    private void fillOptionalSelects(Map<String, String> filled) {
        for (String field : optionalSelects()) {
            if (filled.containsKey(field) || !hasField(field, Duration.ofMillis(300))
                    || !waitForSelectEnabled(field, Duration.ofSeconds(1))) {
                continue;
            }
            // Chosen even when the form fills it by default (e.g. "العملة" = الريال السعودي), so every
            // optional field is really selected by the test (QC team, 2026-11-26).
            String before = selectedText(field);
            selectRandomOption(field, o -> !o.isBlank() && !o.equals("اختر"));
            confirmDialogIfShown(Duration.ofMillis(800));
            log.info("{}: [{}] → [{}]", field, before, selectedText(field));
            filled.put(field, selectedText(field));
        }
    }

    /**
     * Fills every header select whose label ends with "*" and that is still empty and enabled.
     * Some become required only after another field (QC 2026-11-29: "الحساب التحليلي" after
     * "الحساب"), so they cannot be listed in {@link #headerSelectsToFill()}. Moved here from
     * {@code SupplyOrderPage} (2026-11-30) so "أمر الصرف" (same header) uses it too.
     *
     * @return field → chosen text.
     */
    public Map<String, String> fillRequiredEmptySelects() {
        Map<String, String> filled = new LinkedHashMap<>();
        for (String field : requiredSelectFields()) {
            if (!isSelectEmpty(field) || !waitForSelectEnabled(field, Duration.ofSeconds(1))) {
                continue;
            }
            String option = selectRandomOption(field, o -> !o.isBlank() && !o.equals("اختر"));
            confirmDialogIfShown(Duration.ofMillis(800));
            log.info("Required {} was empty → [{}]", field, option);
            filled.put(field, selectedText(field));
        }
        return filled;
    }

    /**
     * Id of the header input whose label is exactly {@code label} ("*" ignored): its id, else its
     * data-testid without the prefix; "" when the form has no such input.
     */
    public String inputIdOfLabel(String label) {
        Object id = ((JavascriptExecutor) driver).executeScript(
                "const p=arguments[0]+'-';"
                        + "for (const l of document.querySelectorAll('main label')) {"
                        + "  if (l.innerText.replace(/[\\s*]+/g,' ').trim()!==arguments[1]) continue;"
                        + "  for (let box=l.parentElement, i=0; box && i<3; box=box.parentElement, i++) {"
                        + "    if (box.querySelectorAll('label').length>1) break;"
                        + "    const input=box.querySelector('input');"
                        + "    if (!input) continue;"
                        + "    if (input.id) return input.id;"
                        + "    const t=input.getAttribute('data-testid')||'';"
                        + "    if (t.startsWith(p)) return t.substring(p.length);"
                        + "  }"
                        + "}"
                        + "return '';", prefix, label);
        return id == null ? "" : id.toString();
    }

    /** Field ids (without the prefix) of the React Selects whose label ends with "*". */
    @SuppressWarnings("unchecked")
    protected List<String> requiredSelectFields() {
        Object ids = ((JavascriptExecutor) driver).executeScript(
                "const p=arguments[0]+'-', out=[];"
                        + "for (const l of document.querySelectorAll('main label')) {"
                        + "  if (!l.innerText.replace(/\\s+/g,' ').trim().endsWith('*')) continue;"
                        + "  for (let box=l.parentElement, i=0; box && i<3; box=box.parentElement, i++) {"
                        + "    if (box.querySelectorAll('label').length>1) break;" // the next field's box
                        + "    const f=[...box.querySelectorAll(\"[data-testid^='\"+p+\"']\")]"
                        + "      .find(e=>e.matches('.select__control') || e.querySelector('.select__control'));"
                        + "    if (f) { const id=f.getAttribute('data-testid').substring(p.length);"
                        + "             if (!out.includes(id)) out.push(id); break; }"
                        + "  }"
                        + "}"
                        + "return out;", prefix);
        return ids == null ? List.of() : new ArrayList<>((List<String>) ids);
    }

    /**
     * Fills the other editable cells of line {@code row}: {@link #lineDates()}, {@link #lineTexts()}
     * and {@link #lineOptions()}. A cell the line does not let change is logged and kept.
     */
    public void fillLineExtras(int row) {
        for (Map.Entry<String, java.time.LocalDate> date : lineDates().entrySet()) {
            try {
                setLineDate(row, date.getKey(), date.getValue());
            } catch (RuntimeException locked) {
                log.warn("Line {} {} not set: {}", row + 1, date.getKey(), locked.getMessage());
            }
        }
        for (String option : lineOptions()) {
            try {
                setLineOption(row, option);
            } catch (RuntimeException locked) {
                log.warn("Line {} {} not set: {}", row + 1, option, locked.getMessage());
            }
        }
        for (Map.Entry<String, String> text : lineTexts().entrySet()) {
            try {
                setLineText(row, text.getKey(), text.getValue());
            } catch (RuntimeException locked) {
                log.warn("Line {} {} not set: {}", row + 1, text.getKey(), locked.getMessage());
            }
        }
        stopCellEditing();
    }

    // =====================================================================
    // List
    // =====================================================================

    /**
     * Waits until the list grid shows its header. Unlike {@link #waitForListLoaded()}
     * it does not need rows: "طلب التحويل" had no request in QC (2026-11-25).
     */
    public void waitForListReady() {
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(ExpectedConditions.presenceOfElementLocated(GRID_HEADER));
        ui.waitForGridToSettle();
    }

    /** col-id → header text of the list grid (works on an empty list too). */
    @SuppressWarnings("unchecked")
    public Map<String, String> listHeaderColumns() {
        waitForListReady();
        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const out={};"
                        + "document.querySelectorAll('.ag-header-cell[col-id]').forEach(c=>{"
                        + "  const id=c.getAttribute('col-id'); if(id && !(id in out)) out[id]=c.innerText.trim();});"
                        + "return out;");
        return new LinkedHashMap<>((Map<String, String>) raw);
    }

    /** True when the list has at least one row (waits up to 5 s). */
    public boolean listHasRows() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5)).until(d -> visibleRowCount() > 0);
            return true;
        } catch (TimeoutException empty) {
            return false;
        }
    }

    // ----- "⋮" → "الاستيراد من Excel" (QC 2026-11-26, بضاعة اول مدة: offered on a NEW document,
    // enabled once الفرع and المخزن are chosen; the dialog has "تحميل النموذج" — "أدخل كود الصنف
    // والكمية ... وسيتم جلب باقي بيانات الصنف تلقائياً" — a file drop zone and "الاستيراد من Excel") -----

    public static final String MENU_IMPORT_EXCEL = "الاستيراد من Excel";
    public static final String IMPORT_TEMPLATE_BUTTON = "تحميل النموذج";

    private static final By IMPORT_DIALOG = By.xpath(
            "//*[@role='dialog' and @data-state='open'][.//h2[normalize-space()='" + MENU_IMPORT_EXCEL + "']]");

    /** ⋮ → "الاستيراد من Excel"; waits for its dialog. */
    public void openImportFromExcel() {
        clickMenuItem(MENU_IMPORT_EXCEL);
        new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ExpectedConditions.visibilityOfElementLocated(IMPORT_DIALOG));
        log.info("Dialog \"{}\" is open.", MENU_IMPORT_EXCEL);
    }

    private WebElement importDialogButton(String text) {
        return driver.findElement(IMPORT_DIALOG).findElements(By.cssSelector("button")).stream()
                .filter(b -> b.getText().trim().equals(text)).findFirst()
                .orElseThrow(() -> new IllegalStateException("No \"" + text + "\" in \"" + MENU_IMPORT_EXCEL + "\"."));
    }

    /** "تحميل النموذج" → the .xlsx template, downloaded into {@code dir}. */
    public java.nio.file.Path downloadImportTemplate(java.nio.file.Path dir) {
        importDialogButton(IMPORT_TEMPLATE_BUTTON).click();
        return waitForDownloadedFile(dir, ".xlsx", Duration.ofSeconds(30));
    }

    /** {@code file} into the dialog's file input → "الاستيراد من Excel"; waits (max 60 s) until the dialog closes. */
    public void importExcelFile(java.nio.file.Path file) {
        driver.findElement(IMPORT_DIALOG).findElement(By.cssSelector("input[type='file']"))
                .sendKeys(file.toAbsolutePath().normalize().toString());
        sleepQuietly(800);
        importDialogButton(MENU_IMPORT_EXCEL).click();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(60)).pollingEvery(Duration.ofMillis(500))
                    .until(ExpectedConditions.invisibilityOfElementLocated(IMPORT_DIALOG));
        } catch (TimeoutException stillOpen) {
            // Say what the dialog shows (its message about the file) instead of a bare timeout.
            String shown = driver.findElements(IMPORT_DIALOG).stream().map(WebElement::getText)
                    .findFirst().orElse("").replaceAll("\\s+", " ").trim();
            throw new IllegalStateException("\"" + MENU_IMPORT_EXCEL + "\" did not import " + file.getFileName()
                    + " within 60 s; the dialog shows: [" + shown + "]", stillOpen);
        }
        waitForGridToSettle();
        log.info("Imported {}.", file.getFileName());
    }

    /** Closes the import dialog without importing ("إلغاء"), when it is open. */
    public void cancelImportIfOpen() {
        if (!driver.findElements(IMPORT_DIALOG).isEmpty()) {
            importDialogButton("إلغاء").click();
        }
    }

    /**
     * Types {@code text} into header input {@code field} with the keyboard, as a user does: click,
     * select all, type key by key (the first key replaces the selection), Tab.
     *
     * <p>{@link #setTextInput} writes the value from script: the form shows it and saves it, but
     * does not count it as a user change — QC run 2026-11-26 17:17 (OBO2611-000070): "تراجع" stayed
     * disabled after "البيان" was set that way, while typing in "البيان" by hand enables it.</p>
     */
    public void typeTextInput(String field, String text) {
        WebElement input = new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> textInput(field));
        if (!input.isEnabled() || input.getAttribute("readonly") != null) {
            throw new IllegalStateException("\"" + field + "\" is locked.");
        }
        String before = textValue(field);
        // ONE clean change, key by key: QC run 2026-11-26 17:24 (OBO2611-000069), the whole text sent
        // at once came out as [بضاعة اولمدةآلي] (spaces and digits lost); it was retyped, and "تراجع"
        // then went back to that half-typed value instead of the saved one.
        input.click();
        input.sendKeys(Keys.chord(Keys.CONTROL, "a")); // the first key replaces the selected text
        boolean first = true;
        for (char c : text.toCharArray()) {
            textInput(field).sendKeys(String.valueOf(c));
            // At a typing pace: the form registers the first change (and "تراجع") before the rest.
            sleepQuietly(first ? FIRST_KEY_SETTLE_MILLIS : KEY_INTERVAL_MILLIS);
            if (first && !String.valueOf(c).equals(textValue(field))) {
                // QC runs 2026-11-30 12:47 / 12:54 (أمر الصرف, "الرقم المرجعي الخارجي"): "EXT-AUTO معدل"
                // came out as "XT-AUTO معدل". The first key after Ctrl+A was lost (typed by hand in QC it
                // is kept; "البيان", whose first letter is Arabic, never lost it: likely the Shift of an
                // upper-case first letter right after the Ctrl+A chord). Sent again: it replaces the
                // still-selected old text, or goes into the emptied field.
                // QC run 2026-11-30 13:03: sent again after a new Ctrl+A it was lost again (the key right
                // after the chord is the one lost). So it is sent WITHOUT Ctrl+A: the old text is still
                // selected and the key replaces it; if still not, Backspace clears the field first.
                log.warn("{}: the first key [{}] did not register (field shows [{}]) → sent again.", field, c, textValue(field));
                textInput(field).sendKeys(String.valueOf(c));
                sleepQuietly(FIRST_KEY_SETTLE_MILLIS);
                if (!String.valueOf(c).equals(textValue(field))) {
                    log.warn("{}: still [{}] → cleared with Backspace, then [{}].", field, textValue(field), c);
                    textInput(field).sendKeys(Keys.END);
                    for (int k = textValue(field).length(); k > 0; k--) {
                        textInput(field).sendKeys(Keys.BACK_SPACE);
                    }
                    textInput(field).sendKeys(String.valueOf(c));
                    sleepQuietly(FIRST_KEY_SETTLE_MILLIS);
                }
            }
            first = false;
        }
        textInput(field).sendKeys(Keys.TAB);
        if (!text.equals(textValue(field))) {
            throw new IllegalStateException(field + " shows [" + textValue(field) + "] instead of [" + text + "].");
        }
        log.info("{}: [{}] → [{}] (typed)", field, before, text);
    }

    /** Pause after the first typed key, then between keys ({@link #typeTextInput}). */
    public static final long FIRST_KEY_SETTLE_MILLIS = 500;
    public static final long KEY_INTERVAL_MILLIS = 40;

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Types "البيان" with the keyboard ({@link #typeTextInput}). */
    public void typeNote(String text) {
        typeTextInput(noteField, text);
    }

    /**
     * Opens the shown document again FROM THE LIST, as a user does: "خروج" → list search by its
     * number → double click on its row.
     *
     * <p>Use it instead of {@link #reload()} to check what was saved. QC run 2026-11-26 16:24
     * (OBO2611-000071): after a browser refresh of {@code /view/<id>} "المخزن" stayed empty in the
     * header, while the same document opened from the list shows it (checked by the QC team).</p>
     */
    public void reopenFromList() {
        String code = waitForCode();
        closeForm();
        waitForListReady();
        searchList(code);
        openFromListByCode(code);
        waitForDocumentLoaded();
        waitForGridToSettle();
        log.info("{} opened again from the list.", code);
    }

    // =====================================================================
    // Records (API) and statuses
    // =====================================================================

    /** Status code of {@code record} ({@link #statusField()}). */
    public int statusCode(Map<String, Object> record) {
        return intOf(record, statusField());
    }

    /** Label of the status of {@code record} ("" when unknown). */
    public String statusLabelOf(Map<String, Object> record) {
        return statusLabels().getOrDefault(statusCode(record), "");
    }

    /**
     * Numbers on the Kanban cards: anything shaped like this screen's numbers (prefix + yyMM-nnnnnn),
     * read from the whole card (QC 2026-11-26: the generic locator knew only purchasing / sales prefixes).
     */
    @Override
    public List<String> kanbanCardCodes() {
        String prefix = codePrefix() == null ? "[A-Z]{2,6}" : java.util.regex.Pattern.quote(codePrefix());
        // Also numbers with a branch code after yyMM (QC run 2026-11-29 19:03: RO2608T7-000002,
        // RO2608T0-000001): the old pattern wanted the 4 digits right before "-", so no card was read.
        return list.getKanbanCardCodes(java.util.regex.Pattern.compile(
                prefix + "(?:\\d{4}[A-Z0-9]*|[A-Z0-9]*\\d{4})-\\d{3,}"));
    }

    /** Every API record of the screen. */
    public List<Map<String, Object>> listRecords() {
        return api.find(r -> true);
    }

    /** API records whose status is {@code code}. */
    public List<Map<String, Object>> recordsWithStatus(int code) {
        return api.find(r -> statusCode(r) == code);
    }

    /** Opens a random document whose status is {@code code}; empty when QC has none. */
    public Optional<Map<String, Object>> openRandomWithStatus(int code) {
        return openRandomDocument(r -> statusCode(r) == code);
    }

    /** Opens a random document matching {@code filter}; empty when QC has none. */
    public Optional<Map<String, Object>> openRandom(Predicate<Map<String, Object>> filter) {
        Optional<Map<String, Object>> record = openRandomDocument(filter);
        record.ifPresent(r -> waitForDocumentLoaded());
        return record;
    }

    /** The API record with number {@code code}, or null. */
    public Map<String, Object> recordWithCode(String code) {
        return api.find(r -> code.equals(String.valueOf(r.get(codeField)))).stream().findFirst().orElse(null);
    }

    // =====================================================================
    // Header
    // =====================================================================

    /**
     * Labels marked "*" on the form, without the "*" (e.g. "الفرع"، "المخزن").
     * Read from the {@code <label>} elements of the header.
     */
    @SuppressWarnings("unchecked")
    public List<String> requiredLabelsShown() {
        Object labels = ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('main label')].map(l=>l.innerText.replace(/\\s+/g,' ').trim())"
                        + ".filter(t=>t.endsWith('*')).map(t=>t.replace(/\\*$/,'').trim());");
        return labels == null ? List.of() : new ArrayList<>((List<String>) labels);
    }

    /** True when React Select {@code field} shows nothing ("" or the placeholder "اختر"). */
    public boolean isSelectEmpty(String field) {
        String text = selectedText(field).trim();
        return text.isEmpty() || text.equals("اختر");
    }

    /**
     * Fills {@code fields} in order: every field that is on the form, enabled and empty
     * gets a random option. A field that offers no option (a warehouse of a branch without
     * warehouses) makes the previous field change to another option, at most
     * {@code maxAttempts} times.
     *
     * @return field → chosen text, for the log and the checks after save.
     */
    public Map<String, String> fillSelectsInOrder(List<String> fields, int maxAttempts) {
        Map<String, String> chosen = new LinkedHashMap<>();
        int retries = 0;
        for (int i = 0; i < fields.size(); i++) {
            String field = fields.get(i);
            if (!hasField(field, Duration.ofMillis(500)) || !waitForSelectEnabled(field, Duration.ofSeconds(3))) {
                continue;
            }
            if (!isSelectEmpty(field)) {
                chosen.put(field, selectedText(field));
                continue;
            }
            String option = selectRandomOption(field, o -> !o.isBlank() && !o.equals("اختر"));
            confirmDialogIfShown(Duration.ofMillis(800));
            if (option.isEmpty() && i > 0 && retries < maxAttempts) {
                String parent = fields.get(i - 1);
                log.warn("{} has no option after {} = [{}] → another {} ({}/{}).", field, parent,
                        selectedText(parent), parent, retries + 1, maxAttempts);
                selectRandomOtherOption(parent);
                confirmDialogIfShown(Duration.ofMillis(800));
                chosen.put(parent, selectedText(parent));
                retries++;
                i--; // this field again
                continue;
            }
            chosen.put(field, option);
        }
        log.info("Header filled: {}", chosen);
        return chosen;
    }

    /** Values of {@code fields}: the select text, else the input value. */
    public Map<String, String> headerValues(List<String> fields) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String field : fields) {
            String select = driver.findElements(byTestId(field)).isEmpty() ? "" : selectedText(field);
            values.put(field, select.isBlank() ? textValue(field) : select);
        }
        return values;
    }

    /**
     * Status badge under "الحالة". The inherited reader takes the label's grand-parent, which on
     * "الجرد الأولي" / "جرد الأصناف" is the whole header (QC 2026-11-25), so the nearest box that
     * holds only the label and its badge is used.
     */
    @Override
    public String statusLabel() {
        Object text = ((JavascriptExecutor) driver).executeScript(
                "const l=[...document.querySelectorAll('main label, label')].find(x=>x.textContent.trim()==='الحالة');"
                        + "if(!l) return '';"
                        + "for(let box=l.parentElement, i=0; box && i<3; box=box.parentElement, i++){"
                        + "  const t=box.innerText.replace('الحالة','').trim();"
                        + "  if(t && !t.includes('\\n')) return t; }"
                        + "return '';");
        return text == null ? "" : text.toString().trim();
    }

    /** "تاريخ الاعتماد" as shown ("" when empty). */
    public String approvalDate() {
        return textValue("approvalDate").trim();
    }

    // =====================================================================
    // Reference documents ("المستند المرجعي", "طلب التحويل", "رقم التحويل", …)
    // =====================================================================

    /**
     * Button {@code index} (1 = picker, 2 = download) next to reference {@code field}, counted over
     * ALL the buttons beside the input. QC run 2026-11-26 19:05 ("الجرد" IS2611-000006): with
     * {@code //button[2]} (second button of the SAME parent) the download ⬇, in its own wrapper,
     * was never found, so no line was downloaded.
     */
    private By referenceButton(String field, int index) {
        return By.xpath("(//input[@data-testid='" + prefix + "-" + field + "' or @id='" + field
                + "']/following-sibling::div//button)[" + index + "]");
    }

    /** True when {@code field} has a picker button next to it. */
    public boolean hasReferencePicker(String field) {
        return !driver.findElements(referenceButton(field, 1)).isEmpty();
    }

    /**
     * {@code field} → first button (the list of source documents) → a random row → "موافق";
     * then the second button (download) when there is one.
     *
     * @return the chosen number as shown, or "" when the list offered no document.
     */
    public String pickReference(String field) {
        return pickReference(field, null);
    }

    /**
     * Like {@link #pickReference(String)}, but the row of document {@code wanted} is chosen (the
     * dialog's search, else its pages); a random row when {@code wanted} is null.
     *
     * @return the chosen number as shown, or "" when the list offered no (such) document.
     */
    public String pickReference(String field, String wanted) {
        ui.clickWhenReady(referenceButton(field, 1));
        String picked;
        try {
            if (wanted == null) {
                picked = selectRandomRowInOpenDialog();
            } else if (selectRowInOpenDialogByNumber(wanted, 40)) {
                picked = wanted;
            } else {
                log.warn("{}: document {} is not in the list of source documents.", field, wanted);
                new Actions(driver).sendKeys(Keys.ESCAPE).perform();
                return "";
            }
        } catch (RuntimeException emptyList) {
            log.warn("{}: the list of source documents is empty ({}).", field, emptyList.getMessage());
            new Actions(driver).sendKeys(Keys.ESCAPE).perform();
            return "";
        }
        confirmDialog();
        String number = new WebDriverWait(driver, WAIT).until(d -> {
            String value = textValue(field).trim();
            return value.isBlank() ? null : value;
        });
        List<WebElement> download = driver.findElements(referenceButton(field, 2));
        if (download.isEmpty()) {
            log.info("{}: no download button beside it.", field);
        } else {
            new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> download.get(0).isEnabled());
            download.get(0).click();
            log.info("{}: download clicked.", field);
            confirmDialogIfShown(Duration.ofSeconds(2));
            // The lines come from the server: wait (max 20 s) for the first one.
            try {
                new WebDriverWait(driver, Duration.ofSeconds(20)).pollingEvery(Duration.ofMillis(300))
                        .ignoring(StaleElementReferenceException.class)
                        .until(d -> itemLineCount() > 0);
            } catch (TimeoutException noLine) {
                log.warn("{}: no line after the download (20 s).", field);
            }
        }
        waitForGridToSettle();
        log.info("{} = {} (row {})", field, number, picked);
        return number;
    }

    /**
     * Opens the picker of reference {@code field}, looks for document {@code code} (the dialog's search,
     * else its pages) and closes the dialog again WITHOUT choosing it. Moved here from
     * {@code StockTransferPage#isRequestOffered} (2026-12-09) for "استلام التحويل" (رقم التحويل).
     *
     * @return true when the picker offers {@code code}.
     */
    public boolean isReferenceOffered(String field, String code) {
        ui.clickWhenReady(referenceButton(field, 1));
        boolean offered;
        try {
            offered = selectRowInOpenDialogByNumber(code, 40);
            if (offered) {
                // QC run 2026-12-08 19:24 (TR-2026-000068, transferred in full a few seconds before): the search
                // showed the request at once, then the dialog emptied — the page had shown the result it got
                // for the same search a minute earlier (still approved then). Decide on the result once it
                // stops changing.
                offered = dialogStillShows(code);
            }
        } catch (RuntimeException emptyList) {
            log.info("The picker of {} shows no row ({}).", field, emptyList.getMessage());
            offered = false;
        } finally {
            for (int attempt = 1; attempt <= 3 && isDialogOpen(); attempt++) {
                new Actions(driver).sendKeys(Keys.ESCAPE).perform();
                try {
                    new WebDriverWait(driver, Duration.ofSeconds(2)).until(d -> !isDialogOpen());
                } catch (TimeoutException stillOpen) {
                    log.warn("The picker of {} is still open (attempt {}/3).", field, attempt);
                }
            }
        }
        log.info("{} offered by the picker of {}: {}", code, field, offered);
        return offered;
    }

    /** What the picker of a reference field offers: every number on all its pages, and the total of its pager (-1: none shown). */
    public record OfferedReferences(List<String> numbers, int total) {
    }

    /**
     * Opens the picker of reference {@code field} ONCE, reads the numbers of all its rows (every page) and
     * the total of its pager, then closes it WITHOUT choosing anything. Much faster than one
     * {@link #isReferenceOffered} per number (QC request 2026-12-09).
     */
    public OfferedReferences referenceDialogNumbers(String field, int maxPages) {
        ui.clickWhenReady(referenceButton(field, 1));
        try {
            List<String> numbers = dialogNumbersOnAllPages(maxPages);
            int total = openDialogTotal();
            log.info("The picker of {} offers {} document(s) (pager total {}).", field, numbers.size(), total);
            return new OfferedReferences(numbers, total);
        } finally {
            for (int attempt = 1; attempt <= 3 && isDialogOpen(); attempt++) {
                new Actions(driver).sendKeys(Keys.ESCAPE).perform();
                try {
                    new WebDriverWait(driver, Duration.ofSeconds(2)).until(d -> !isDialogOpen());
                } catch (TimeoutException stillOpen) {
                    log.warn("The picker of {} is still open (attempt {}/3).", field, attempt);
                }
            }
        }
    }

    /**
     * True when the open dialog still shows a row with {@code code} after its result has stopped changing:
     * no "جاري التحميل" and the same rows for 2 s in a row (max 10 s).
     */
    private boolean dialogStillShows(String code) {
        String script = "const d=[...document.querySelectorAll('[role=\"dialog\"]')].filter(e=>e.getClientRects().length>0).pop();"
                + "if(!d) return 'CLOSED';"
                + "if(d.innerText.includes('جاري التحميل')) return 'LOADING';"
                + "return [...d.querySelectorAll('.ag-center-cols-container .ag-row')].map(r=>r.innerText.replace(/\\s+/g,' ')).join(' || ');";
        String last = null;
        long stableSince = System.currentTimeMillis();
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end) {
            String now = String.valueOf(((JavascriptExecutor) driver).executeScript(script));
            if (!now.equals(last) || "LOADING".equals(now)) {
                last = now;
                stableSince = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - stableSince >= 2_000) {
                break;
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        boolean shown = last != null && last.contains(code);
        if (!shown) {
            log.warn("The picker showed {} at first, then no longer (final rows: [{}]).", code, last);
        }
        return shown;
    }

    /**
     * Options offered by React Select {@code field} (its menu is opened, read and closed again); nothing
     * is chosen. [] when the field is disabled or offers no option. Moved here from StockTransferPage.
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
        } catch (TimeoutException none) {
            log.info("{} offers no option.", field);
        } finally {
            new Actions(driver).sendKeys(Keys.ESCAPE).perform();
        }
        log.info("{} offers {}", field, options);
        return options;
    }

    /**
     * Types of "النوع" as the system defines them: name → id, read from {@code lookup} (e.g.
     * {@code OperationTypeCategory/Lookup}) with the url the open form loaded it from (same filter, e.g.
     * {@code ?moveId=15}). Throws when the form has not loaded it. Moved here from StockTransferPage.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Integer> typesFromLookup(String lookup) {
        List<String> urls = api.apiUrlsUsedByPage(lookup);
        if (urls.isEmpty()) {
            throw new IllegalStateException("The form did not load " + lookup + " (no such call in the page).");
        }
        String url = urls.get(urls.size() - 1);
        Object json = api.getJson(url);
        Object data = json instanceof Map<?, ?> map ? map.get("data") : json;
        Map<String, Integer> types = new LinkedHashMap<>();
        if (data instanceof List<?> rows) {
            for (Object row : rows) {
                Map<String, Object> type = (Map<String, Object>) row;
                types.put(String.valueOf(type.get("name")).trim(), intOf(type, "id"));
            }
        }
        log.info("Types of \"النوع\" from {}: {}", url, types);
        return types;
    }

    /** Whole text of the top-most open dialog (spaces normalised), "" when none is open. Moved here from StockTransferPage. */
    public String openDialogText() {
        Object text = ((JavascriptExecutor) driver).executeScript(
                "const d=[...document.querySelectorAll('[role=\"dialog\"],[role=\"alertdialog\"]')].filter(e=>e.getClientRects().length>0);"
                        + "return d.length ? d[d.length-1].innerText.replace(/\\s+/g,' ').trim() : '';");
        return text == null ? "" : text.toString();
    }

    /** "إلغاء" of the open dialog (it closes without doing anything); waits until the dialog is gone. Moved here from StockTransferPage. */
    public void cancelOpenDialog() {
        WebElement cancel = new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> d.findElements(By.xpath(
                        "(//*[@role='dialog' or @role='alertdialog'])[last()]//button[normalize-space()='إلغاء']"))
                .stream().filter(WebElement::isDisplayed).findFirst().orElse(null));
        cancel.click();
        new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> !isDialogOpen());
        log.info("Dialog closed with \"إلغاء\".");
    }

    /**
     * Text shown beside label {@code label} (a badge such as "حالة التحويل"), "" when the label is not
     * on the form. Like {@link #statusLabel()}, for another label.
     */
    public String badgeOf(String label) {
        Object text = ((JavascriptExecutor) driver).executeScript(
                "const l=[...document.querySelectorAll('main label, label')].find(x=>x.textContent.replace(/[\\s*]+/g,' ').trim()===arguments[0]);"
                        + "if(!l) return '';"
                        + "for(let box=l.parentElement, i=0; box && i<3; box=box.parentElement, i++){"
                        + "  const t=box.innerText.replace(l.textContent,'').trim();"
                        + "  if(t && !t.includes('\\n')) return t; }"
                        + "return '';", label);
        return text == null ? "" : text.toString().trim();
    }

    // =====================================================================
    // Lines
    // =====================================================================

    /**
     * Waits (max 20 s) until a newly opened form is really shown: its toolbar is there and the
     * lines grid has replaced the list grid. QC run 2026-11-26 15:09: right after "جديد" the URL was
     * /add but the form was still fading in and the DOM still held the LIST columns
     * (code, date, userName …), so the line columns were read from the list.
     */
    public void waitForFormReady() {
        String marker = lineColumns().contains("itemId") ? "itemId" : (lineColumns().isEmpty() ? null : lineColumns().get(0));
        new WebDriverWait(driver, Duration.ofSeconds(20)).pollingEvery(Duration.ofMillis(250))
                .ignoring(StaleElementReferenceException.class)
                .until(d -> isFormOpen() && (marker == null || lineColumnsShown().contains(marker)));
        ui.waitForGridToSettle();
    }

    /** col-ids of the lines grid of the open form. */
    @SuppressWarnings("unchecked")
    public List<String> lineColumnsShown() {
        Object ids = ((JavascriptExecutor) driver).executeScript(
                "return [...new Set([...document.querySelectorAll('main .ag-header-cell[col-id]')]"
                        + ".map(c=>c.getAttribute('col-id')))];");
        return ids == null ? List.of() : new ArrayList<>((List<String>) ids);
    }

    /** Lines that have an item (empty lines added by the grid are not counted). */
    public int itemLineCount() {
        int count = lineCount();
        int items = 0;
        for (int row = 0; row < count; row++) {
            if (!lineText(row, "code").isEmpty() || !lineText(row, "itemId").isEmpty()) {
                items++;
            }
        }
        return items;
    }

    /**
     * Sets date cell {@code colId} of line {@code row} ("productionDate", "expireDate" …) by CHOOSING
     * the date in the calendar.
     *
     * <p>QC 2026-11-26: the cell opens a date-picker popup (react-multi-date-picker: {@code .rmdp-wrapper},
     * header {@code .rmdp-header-values}, arrows {@code .rmdp-arrow-container}, days {@code .rmdp-day})
     * on a double click dispatched on the cell (F2 does nothing). A date TYPED into the picker is not
     * accepted (QC team, 2026-11-26), so the month is reached with the calendar's arrows and the day
     * is clicked.</p>
     */
    public void setLineDate(int row, String colId, java.time.LocalDate date) {
        String value = date.toString();
        By cell = By.cssSelector(".ag-center-cols-container div[role='row'][row-index='" + row
                + "'] div[role='gridcell'][col-id='" + colId + "']");
        String failure = "";
        String item = lineText(row, "code") + " / " + lineText(row, "itemId");
        for (int attempt = 1; attempt <= 3; attempt++) {
            ensureLineRendered(row);
            stopCellEditing();
            closeItemSearchIfOpen();
            WebElement element = new WebDriverWait(driver, WAIT).until(ExpectedConditions.presenceOfElementLocated(cell));
            // The cell gets the grid's focus first, then a REAL double click opens the calendar, as a
            // user does. QC runs 2026-11-29 16:14 / 16:18 / 16:38: with only a dblclick event sent by
            // script, the grid's focused cell stayed on another line, and the edits that followed gave
            // the other lines the item of the dated line (64 lines → all item 16). By hand (QC team,
            // 2026-11-29) choosing a date then editing another line keeps every item.
            ((JavascriptExecutor) driver).executeScript(
                    "const c=arguments[0]; c.scrollIntoView({block:'center', inline:'center'});"
                            + "const r=c.getBoundingClientRect();"
                            + "if (r.bottom > window.innerHeight * 0.6) window.scrollBy(0, r.bottom - window.innerHeight * 0.4);"
                            + "c.focus();",
                    element);
            try {
                new Actions(driver).doubleClick(element).perform();
            } catch (RuntimeException covered) {
                log.warn("Real double click on {} of line {} failed ({}) → dblclick event.", colId, row + 1,
                        covered.getClass().getSimpleName());
                ((JavascriptExecutor) driver).executeScript(
                        "arguments[0].dispatchEvent(new MouseEvent('dblclick', {bubbles:true, cancelable:true, view:window}));",
                        element);
            }
            try {
                new WebDriverWait(driver, Duration.ofSeconds(4)).pollingEvery(Duration.ofMillis(200))
                        .until(d -> calendarHeader() != null);
            } catch (TimeoutException notOpened) {
                failure = "the calendar did not open";
                log.warn("Calendar of {} on line {} did not open (attempt {}/3).", colId, row + 1, attempt);
                continue;
            }
            try {
                showCalendarMonth(java.time.YearMonth.from(date));
                clickCalendarDay(date.getDayOfMonth());
            } catch (IllegalStateException calendarProblem) {
                failure = calendarProblem.getMessage();
                log.warn("Line {} {}: {} (attempt {}/3).", row + 1, colId, failure, attempt);
                new Actions(driver).sendKeys(Keys.ESCAPE).perform();
                continue;
            }
            commitPopupEditor();
            try {
                new WebDriverWait(driver, Duration.ofSeconds(3)).pollingEvery(Duration.ofMillis(200))
                        .ignoring(StaleElementReferenceException.class)
                        .until(d -> lineText(row, colId).startsWith(value));
                String itemNow = lineText(row, "code") + " / " + lineText(row, "itemId");
                if (!itemNow.equals(item)) {
                    // An AssertionError: the callers keep going after a RuntimeException ("not set").
                    throw new AssertionError("Choosing " + colId + " = " + value + " changed the item of line "
                            + (row + 1) + ": " + item + " → " + itemNow);
                }
                log.info("Line {} {} = {} (chosen in the calendar)", row + 1, colId, value);
                return;
            } catch (TimeoutException notKept) {
                failure = "the cell shows [" + lineText(row, colId) + "] after choosing " + value;
                log.warn("Line {} {}: {} (attempt {}/3).", row + 1, colId, failure, attempt);
            }
        }
        throw new IllegalStateException("Could not choose " + colId + " of line " + (row + 1) + " = " + value
                + " in the calendar: " + failure + ".");
    }

    /** Text of the open calendar's month / year header, or {@code null} when no calendar is open. */
    private String calendarHeader() {
        Object text = ((JavascriptExecutor) driver).executeScript(
                "const w=[...document.querySelectorAll('.rmdp-wrapper')].filter(e=>e.offsetParent!==null || e.getClientRects().length);"
                        + "if(!w.length) return null;"
                        + "const h=w[w.length-1].querySelector('.rmdp-header-values');"
                        + "return h ? h.innerText.replace(/\\s+/g,' ').trim() : null;");
        return text == null ? null : text.toString();
    }

    /** Clicks the calendar's left ({@code true}) or right arrow. */
    private void clickCalendarArrow(boolean left) {
        Object clicked = ((JavascriptExecutor) driver).executeScript(
                "const w=[...document.querySelectorAll('.rmdp-wrapper')].filter(e=>e.offsetParent!==null || e.getClientRects().length);"
                        + "if(!w.length) return false;"
                        + "const a=w[w.length-1].querySelector(arguments[0] ? '.rmdp-arrow-container.rmdp-left' : '.rmdp-arrow-container.rmdp-right');"
                        + "if(!a) return false; a.click(); return true;", left);
        if (!Boolean.TRUE.equals(clicked)) {
            throw new IllegalStateException("the calendar has no " + (left ? "left" : "right") + " arrow");
        }
    }

    /** Which arrow moves to the next month (decided by the first click; the picker may be RTL). */
    private Boolean leftArrowIsNext;

    /** Moves the open calendar to {@code target} with its arrows (max 60 clicks). */
    private void showCalendarMonth(java.time.YearMonth target) {
        for (int click = 0; click < 60; click++) {
            String header = calendarHeader();
            java.time.YearMonth shown = parseYearMonth(header);
            if (shown == null) {
                throw new IllegalStateException("calendar header [" + header + "] not understood");
            }
            if (shown.equals(target)) {
                return;
            }
            boolean forward = target.isAfter(shown);
            boolean left = leftArrowIsNext == null ? !forward : (forward == leftArrowIsNext);
            clickCalendarArrow(left);
            String after = waitForHeaderChange(header);
            java.time.YearMonth now = parseYearMonth(after);
            if (now != null && leftArrowIsNext == null) {
                leftArrowIsNext = left == now.isAfter(shown);
                log.info("Calendar: the {} arrow moves to the next month.", leftArrowIsNext ? "left" : "right");
            }
        }
        throw new IllegalStateException("month " + target + " not reached in the calendar (shows [" + calendarHeader() + "])");
    }

    private String waitForHeaderChange(String before) {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(2)).pollingEvery(Duration.ofMillis(100))
                    .until(d -> {
                        String now = calendarHeader();
                        return now != null && !now.equals(before) ? now : null;
                    });
        } catch (TimeoutException unchanged) {
            return calendarHeader();
        }
    }

    /** Clicks day {@code day} of the shown month (not a greyed day of the previous / next month). */
    private void clickCalendarDay(int day) {
        Object clicked = ((JavascriptExecutor) driver).executeScript(
                "const toLatin=s=>s.replace(/[\\u0660-\\u0669]/g,c=>c.charCodeAt(0)-0x0660).replace(/[\\u06F0-\\u06F9]/g,c=>c.charCodeAt(0)-0x06F0);"
                        + "const w=[...document.querySelectorAll('.rmdp-wrapper')].filter(e=>e.offsetParent!==null || e.getClientRects().length);"
                        + "if(!w.length) return false;"
                        + "const d=[...w[w.length-1].querySelectorAll('.rmdp-day:not(.rmdp-day-hidden):not(.rmdp-disabled)')]"
                        + "  .find(e=>!e.classList.contains('rmdp-deactive') && toLatin(e.innerText.trim())===String(arguments[0]));"
                        + "if(!d) return null; return d.querySelector('span')||d;", day);
        if (clicked instanceof WebElement dayElement) {
            try {
                dayElement.click(); // a real click, as by hand
            } catch (RuntimeException covered) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", dayElement);
            }
            return;
        }
        if (!Boolean.TRUE.equals(clicked)) {
            throw new IllegalStateException("day " + day + " is not offered in [" + calendarHeader() + "]");
        }
    }

    /** Commits the cell's popup editor after a day was chosen (Tab in its input, when still open). */
    private void commitPopupEditor() {
        // The picker usually closes itself after the day is clicked (as by hand): wait for that first.
        try {
            new WebDriverWait(driver, Duration.ofMillis(1500)).pollingEvery(Duration.ofMillis(150))
                    .until(d -> calendarHeader() == null && d.findElements(By.cssSelector(".ag-popup-editor")).isEmpty());
            return;
        } catch (TimeoutException stillOpen) {
            log.info("Calendar still open after the day was chosen → committed with Tab.");
        }
        List<WebElement> inputs = driver.findElements(By.cssSelector(".ag-popup-editor input"));
        if (!inputs.isEmpty()) {
            try {
                inputs.get(0).sendKeys(Keys.TAB);
            } catch (RuntimeException closed) {
                // the picker closed itself after the click
            }
        }
        if (calendarHeader() != null) {
            ((JavascriptExecutor) driver).executeScript("document.body.click();");
        }
    }

    private static final String[][] MONTH_NAMES = {
            {"january", "jan", "يناير", "كانون الثاني"}, {"february", "feb", "فبراير", "شباط"},
            {"march", "mar", "مارس", "اذار"}, {"april", "apr", "ابريل", "نيسان"}, {"may", "مايو", "ايار"},
            {"june", "jun", "يونيو", "حزيران"}, {"july", "jul", "يوليو", "تموز"}, {"august", "aug", "اغسطس", "اب"},
            {"september", "sep", "سبتمبر", "ايلول"}, {"october", "oct", "اكتوبر", "تشرين الاول"},
            {"november", "nov", "نوفمبر", "تشرين الثاني"}, {"december", "dec", "ديسمبر", "كانون الاول"}};

    /**
     * Year and month of a calendar header ("November, 2026", "نوفمبر ٢٠٢٦", "11/2026" …);
     * {@code null} when not understood.
     */
    static java.time.YearMonth parseYearMonth(String header) {
        if (header == null) {
            return null;
        }
        StringBuilder latin = new StringBuilder();
        for (char c : header.toCharArray()) {
            if (c >= '\u0660' && c <= '\u0669') {
                latin.append((char) ('0' + c - '\u0660'));
            } else if (c >= '\u06F0' && c <= '\u06F9') {
                latin.append((char) ('0' + c - '\u06F0'));
            } else {
                latin.append(c);
            }
        }
        String text = latin.toString().toLowerCase().replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
                .replace('ى', 'ي').replaceAll("[,،]", " ").replaceAll("\\s+", " ").trim();
        java.util.regex.Matcher year = java.util.regex.Pattern.compile("(\\d{4})").matcher(text);
        if (!year.find()) {
            return null;
        }
        int y = Integer.parseInt(year.group(1));
        String rest = (text.substring(0, year.start()) + " " + text.substring(year.end())).trim();
        java.util.regex.Matcher number = java.util.regex.Pattern.compile("\\b(\\d{1,2})\\b").matcher(rest);
        if (number.find()) {
            int m = Integer.parseInt(number.group(1));
            return m >= 1 && m <= 12 ? java.time.YearMonth.of(y, m) : null;
        }
        // longest name first: "تشرين الثاني" before "تشرين", "كانون الاول" before "اب"
        int best = -1;
        int bestLength = 0;
        for (int m = 0; m < 12; m++) {
            for (String name : MONTH_NAMES[m]) {
                boolean found = name.matches("[a-z]+")
                        ? java.util.Arrays.asList(rest.split(" ")).contains(name)
                        : (" " + rest + " ").contains(" " + name + " ");
                if (found && name.length() > bestLength) {
                    best = m;
                    bestLength = name.length();
                }
            }
        }
        return best < 0 ? null : java.time.YearMonth.of(y, best + 1);
    }

    /** Closes the "البحث عن صنف" dialog when a key reached the item cell by mistake. */
    private void closeItemSearchIfOpen() {
        if (isDialogOpen() && openDialogTitle().contains("البحث عن صنف")) {
            log.warn("\"البحث عن صنف\" opened while editing a line → closed.");
            new Actions(driver).sendKeys(Keys.ESCAPE).perform();
            try {
                new WebDriverWait(driver, Duration.ofSeconds(3)).until(d -> !isDialogOpen());
            } catch (TimeoutException stillOpen) {
                log.warn("\"البحث عن صنف\" did not close with Escape.");
            }
        }
    }

    /**
     * Names of items that never had a movement, modelled on "صنف لبضاعة اول مدة" (defined by the QC
     * team, no movement anywhere): {@code hasSale} false, every unit with average cost 0 and last
     * cost 0, current quantity 0 ({@code GET /api/Item/ByItemCode}, without branch / warehouse).
     * QC 2026-11-26: "صنف منح 1" had costs 0 but {@code hasSale} true, and was refused — the only
     * difference from the model item besides its ids and category. Such an item can get an opening balance anywhere; an item
     * with movements is refused with "لايمكن اتمام العملية هناك حركات سابقة".
     *
     * @param max stop once this many are found (the items are read 25 at a time).
     */
    @SuppressWarnings("unchecked")
    public List<String> itemsWithoutMovements(int max) {
        Object result = ((JavascriptExecutor) driver).executeAsyncScript(
                "const [max, done] = arguments;"
                        + "const cookie = document.cookie.split(';').map(c => c.trim()).find(c => c.startsWith('authToken='));"
                        + "if (!cookie) { done('ERROR: not logged in'); return; }"
                        + "const H = {headers: {Authorization: 'Bearer ' + decodeURIComponent(cookie.substring(10))}};"
                        + "const m = performance.getEntriesByType('resource').map(e => e.name)"
                        + "  .map(n => n.match(/^(https?:\\/\\/[^/]+\\/api)\\//)).find(x => x);"
                        + "if (!m) { done('ERROR: API host not found'); return; }"
                        + "const api = m[1];"
                        + "(async () => {"
                        + "  const list = await fetch(api + '/Item/lookupAutoComplete?searchValue=&showVariants=true&skip=0&take=1000&typeOfSearch=2', H)"
                        + "    .then(r => r.json());"
                        + "  const items = ((list.data || {}).data || []).filter(i => !i.isDisabled && !i.isMaster);"
                        + "  for (let i = items.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [items[i], items[j]] = [items[j], items[i]]; }"
                        + "  const fresh = [];"
                        + "  for (let i = 0; i < items.length && fresh.length < max; i += 25) {"
                        + "    const batch = items.slice(i, i + 25);"
                        + "    const out = await Promise.all(batch.map(it => fetch(api + '/Item/ByItemCode?checkStopItem=false&moduleType=4'"
                        + "      + '&needMaster=true&onlyBarcode=false&showVariants=true&searchValue=' + encodeURIComponent(it.itemBarCode || it.code), H)"
                        + "      .then(r => r.json()).then(x => x.data).catch(() => null)));"
                        + "    out.forEach((d, k) => { if (d && d.uoms && d.uoms.length && !d.currentQty && !d.hasSale"
                        + "      && d.uoms.every(u => !u.avgCost && !u.lastCostPrice)) fresh.push(batch[k].itemName.trim()); });"
                        + "  }"
                        + "  done(fresh.slice(0, max));"
                        + "})().catch(e => done('ERROR: ' + e));",
                max);
        if (result instanceof String error) {
            throw new IllegalStateException("Reading the items without movements failed: " + error);
        }
        List<String> names = new ArrayList<>((List<String>) result);
        log.info("Items without movements ({}): {}", names.size(), names);
        return names;
    }

    /** Deletes a line whose item is already on an earlier line; returns how many were deleted. */
    public int deleteDuplicateItemLines() {
        int deleted = 0;
        java.util.Set<String> seen = new java.util.HashSet<>();
        List<Integer> duplicates = new ArrayList<>();
        int count = lineCount();
        for (int row = 0; row < count; row++) {
            String code = lineText(row, "code");
            if (!code.isEmpty() && !seen.add(code)) {
                duplicates.add(row);
            }
        }
        for (int i = duplicates.size() - 1; i >= 0; i--) {
            log.warn("Line {} repeats item {} → deleted.", duplicates.get(i) + 1, lineText(duplicates.get(i), "code"));
            deleteLine(duplicates.get(i));
            deleted++;
        }
        return deleted;
    }

    /** Deletes every line (max 30 tries); true when the grid has no line left. */
    public boolean deleteAllLines() {
        for (int i = 0; i < 30 && lineCount() > 0; i++) {
            deleteLine(lineCount() - 1);
        }
        return lineCount() == 0;
    }

    /** {@code quantity × cost} of line {@code row}. */
    public BigDecimal expectedLineTotal(int row) {
        return lineNumber(row, quantityColumn()).multiply(lineNumber(row, costColumn()));
    }

    /** "code × quantity" of every line with an item, for comparing before / after. */
    /** Reads every labelled header field of the form (see {@link #headerSnapshot()}). */
    private static final String HEADER_SNAPSHOT_SCRIPT = """
const root = document.querySelector('main') || document.body;
const clean = t => (t || '').replace(/[\\s*]+/g, ' ').trim();
const out = [];
for (const l of root.querySelectorAll('label')) {
  if (l.closest('.ag-root-wrapper, [role="dialog"]')) continue;
  const name = clean(l.innerText);
  if (!name) continue;
  let box = null;
  for (let b = l.parentElement, i = 0; b && i < 3; b = b.parentElement, i++) {
    if (b.querySelectorAll('label').length > 1) break;
    if (b.querySelector('input, textarea, .select__control') || i === 2) { box = b; }
    if (b.querySelector('input, textarea, .select__control')) break;
  }
  if (!box) continue;
  let value;
  const single = box.querySelector('.select__single-value');
  const multi = [...box.querySelectorAll('.select__multi-value__label')].map(e => clean(e.innerText));
  if (single) value = clean(single.innerText);
  else if (multi.length) value = multi.join(' | ');
  else if (box.querySelector('.select__control')) value = '';
  else {
    const input = [...box.querySelectorAll('input, textarea')].find(i => i.type !== 'hidden' && i.type !== 'checkbox' && i.type !== 'radio');
    const check = box.querySelector('input[type=checkbox], [role=checkbox], [role=switch]');
    if (input) value = clean(input.value);
    else if (check) value = String(check.checked !== undefined ? check.checked : check.getAttribute('aria-checked') === 'true');
    else value = clean(box.innerText.replace(l.innerText, ''));
  }
  let key = name, n = 2;
  while (out.some(([k]) => k === key)) key = name + ' #' + (n++);
  out.push([key, value]);
}
return out;
            """;

    /**
     * Every header field of the form as the screen shows it, label → value (QC request 2026-11-30:
     * the undo / edit tests check ALL fields, e.g. "الرقم المرجعي", not only the ones they change).
     * Selects give their chosen text ("" when empty), inputs their value, other boxes their text
     * (e.g. "الحالة"). A label shown twice gets " #2". The line grid is not part of it.
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> headerSnapshot() {
        Object rows = ((JavascriptExecutor) driver).executeScript(HEADER_SNAPSHOT_SCRIPT);
        Map<String, String> values = new LinkedHashMap<>();
        if (rows != null) {
            for (Object row : (List<Object>) rows) {
                List<Object> pair = (List<Object>) row;
                values.put(String.valueOf(pair.get(0)), pair.get(1) == null ? "" : String.valueOf(pair.get(1)));
            }
        }
        return values;
    }

    /**
     * Every cell of every item line, "line&lt;n&gt;.&lt;col-id&gt;" → text, for each column the grid
     * shows ({@link #lineColumnsShown()}, the actions column excepted).
     */
    public Map<String, String> linesFullSnapshot() {
        Map<String, String> cells = new LinkedHashMap<>();
        List<String> cols = lineColumnsShown();
        int count = lineCount();
        for (int row = 0; row < count; row++) {
            if (lineText(row, "code").isEmpty()) {
                continue;
            }
            for (String col : cols) {
                if (col == null || col.isBlank() || col.toLowerCase().contains("action")) {
                    continue;
                }
                String text;
                try {
                    text = lineText(row, col).replaceAll("\\s+", " ").trim();
                } catch (RuntimeException unreadable) {
                    text = "?";
                }
                cells.put("line" + (row + 1) + "." + col, text);
            }
        }
        return cells;
    }

    public List<String> linesSnapshot() {
        List<String> lines = new ArrayList<>();
        int count = lineCount();
        for (int row = 0; row < count; row++) {
            String code = lineText(row, "code");
            if (code.isEmpty()) {
                continue;
            }
            String quantity = quantityColumn() == null ? "-"
                    : lineNumber(row, quantityColumn()).stripTrailingZeros().toPlainString();
            lines.add(code + " × " + quantity);
        }
        return lines;
    }

    // =====================================================================
    // "⋮" menu
    // =====================================================================

    /** "⋮" items with their state: label → enabled (the menu is closed again). */
    public Map<String, Boolean> menuItemStates() {
        openFormMenu();
        Map<String, Boolean> states = new LinkedHashMap<>();
        try {
            new WebDriverWait(driver, WAIT)
                    .ignoring(StaleElementReferenceException.class)
                    .until(d -> !d.findElements(By.cssSelector("[role='menu'][data-state='open'] [role='menuitem']")).isEmpty());
            for (WebElement item : driver.findElements(By.cssSelector("[role='menu'][data-state='open'] [role='menuitem']"))) {
                String label = item.getText().trim();
                if (label.isEmpty()) {
                    continue;
                }
                boolean disabled = item.getAttribute("data-disabled") != null
                        || "true".equals(item.getAttribute("aria-disabled"))
                        || !item.findElements(By.cssSelector("button:disabled")).isEmpty();
                states.put(label, !disabled);
            }
        } finally {
            new Actions(driver).sendKeys(Keys.ESCAPE).perform();
        }
        log.info("⋮ menu: {}", states);
        return states;
    }

    // =====================================================================
    // Record navigation (⏮ −10 ◀ [position] ▶ +10 ⏭)
    // =====================================================================

    /** The six navigation buttons, in screen order. */
    public static final List<String> RECORD_NAVIGATION = List.of(
            "pageFirst", "pagePrevious10", "pageBack", "pageNext", "pageNext10", "pageLast");

    /**
     * Pause before each navigation click, so the opened document, its lines and the toolbar
     * have settled (a click right after loading was lost or answered with an empty position).
     * {@code navigationSettleMs} in config.properties; 1500 ms when it is not set.
     */
    public static long navigationSettleMillis() {
        try {
            return Long.parseLong(com.erp.automation.config.ConfigReader.get("navigationSettleMs"));
        } catch (RuntimeException notSet) {
            return 1500;
        }
    }

    /**
     * The box between the navigation buttons: the position of the opened document
     * ("1" … total). QC 2026-11-25: it is EMPTY on a document opened by its link, and is
     * filled only after the first navigation click.
     */
    public String recordPosition() {
        Object text = ((JavascriptExecutor) driver).executeScript(
                "const f=document.getElementById('pageFirst'); if(!f) return '';"
                        + "let bar=f; for(let i=0;i<4 && bar;i++){ bar=bar.parentElement; if(bar && bar.querySelector('#pageLast')) break; }"
                        + "if(!bar || bar.children.length<3) return '';"
                        + "return bar.children[1].innerText.trim();");
        return text == null ? "" : text.toString().trim();
    }

    /** Waits (max {@code timeout}) until the position box shows {@code expected}; returns what it shows. */
    public String waitForRecordPosition(String expected, Duration timeout) {
        try {
            new WebDriverWait(driver, timeout).pollingEvery(Duration.ofMillis(200))
                    .ignoring(StaleElementReferenceException.class)
                    .until(d -> expected.equals(recordPosition()));
        } catch (TimeoutException e) {
            // returned below for the caller's assertion
        }
        return recordPosition();
    }

    /** Enabled state of the six navigation buttons: id → enabled (missing buttons are left out). */
    public Map<String, Boolean> recordNavigationStates() {
        Map<String, Boolean> states = new LinkedHashMap<>();
        for (String id : RECORD_NAVIGATION) {
            List<WebElement> button = driver.findElements(By.id(id));
            if (!button.isEmpty()) {
                states.put(id, button.get(0).isEnabled());
            }
        }
        return states;
    }

    /** Waits until the opened document, its lines and the toolbar are settled, then pauses a little. */
    public void settleBeforeNavigation() {
        waitForDocumentLoaded();
        waitForGridToSettle();
        ui.waitForToastsToClear();
        new WebDriverWait(driver, WAIT).pollingEvery(Duration.ofMillis(200))
                .ignoring(StaleElementReferenceException.class)
                .until(d -> !d.findElements(By.id("pageFirst")).isEmpty());
        try {
            Thread.sleep(navigationSettleMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Waits a little ({@link #settleBeforeNavigation()}), clicks navigation button {@code id}
     * and waits until another document is opened and loaded.
     *
     * @return the id in the new URL ({@code /view/<id>}).
     */
    public String navigateRecord(String id) {
        settleBeforeNavigation();
        String urlBefore = driver.getCurrentUrl();
        assertNavigationEnabled(id);
        ui.clickWhenReady(By.id(id));
        try {
            new WebDriverWait(driver, Duration.ofSeconds(15)).until(d -> !d.getCurrentUrl().equals(urlBefore));
        } catch (TimeoutException lost) {
            log.warn("\"{}\" did not open another document → clicking it again.", id);
            settleBeforeNavigation();
            ui.clickWhenReady(By.id(id));
            new WebDriverWait(driver, Duration.ofSeconds(15)).until(d -> !d.getCurrentUrl().equals(urlBefore));
        }
        waitForDocumentLoaded();
        waitForGridToSettle();
        String opened = currentDocumentId();
        log.info("Record navigation {} → id {} ({})", id, opened, code());
        return opened;
    }

    /**
     * Waits (max 10 s) until navigation button {@code id} is enabled: right after a document
     * opens, the bar re-renders and its buttons are briefly disabled.
     */
    private void assertNavigationEnabled(String id) {
        try {
            new WebDriverWait(driver, WAIT).pollingEvery(Duration.ofMillis(200))
                    .ignoring(StaleElementReferenceException.class)
                    .until(d -> {
                        List<WebElement> button = d.findElements(By.id(id));
                        return !button.isEmpty() && button.get(0).isEnabled();
                    });
        } catch (TimeoutException stillDisabled) {
            throw new IllegalStateException("Navigation button \"" + id + "\" stayed disabled for " + WAIT.toSeconds()
                    + " s on " + code() + " (position box [" + recordPosition() + "]): " + recordNavigationStates(),
                    stillDisabled);
        }
    }

    /** Document numbers of the current list page, in row order (row-index), as the user sees them. */
    @SuppressWarnings("unchecked")
    public List<String> listCodesInRowOrder() {
        waitForListLoaded();
        ui.waitForGridToSettle();
        Object codes = ((JavascriptExecutor) driver).executeScript(
                "const rows=[...document.querySelectorAll('.ag-center-cols-container div[role=row][row-index]')];"
                        + "const byIndex={};"
                        + "rows.forEach(r=>{const c=r.querySelector(\"[col-id='\"+arguments[0]+\"']\");"
                        + "  if(c && c.innerText.trim()) byIndex[Number(r.getAttribute('row-index'))]=c.innerText.trim();});"
                        + "return Object.keys(byIndex).map(Number).sort((a,b)=>a-b).map(i=>byIndex[i]);",
                codeField);
        List<String> list = codes == null ? List.of() : new ArrayList<>((List<String>) codes);
        if (list.size() < visibleRowCount()) {
            // the number column is out of view: read it across the grid's width (row-id order)
            return visibleListCodes();
        }
        return list;
    }

    /** The document id in the URL ({@code /view/<id>}, {@code /edit/<id>}), "" when none. */
    public String currentDocumentId() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("/(?:view|edit|view-approved)/(\\d+)")
                .matcher(driver.getCurrentUrl());
        return m.find() ? m.group(1) : "";
    }

    // =====================================================================
    // Toolbar
    // =====================================================================

    /** State of every toolbar action in {@code ids}: id → enabled; absent ids are left out. */
    public Map<String, Boolean> toolbarStates(List<String> ids) {
        Map<String, Boolean> states = new LinkedHashMap<>();
        for (String id : ids) {
            if (hasAction(id)) {
                states.put(id, isActionEnabled(id));
            }
        }
        return states;
    }

    /** Waits (max 10 s) until toolbar action {@code id} is disabled; returns true when it is. */
    public boolean waitForActionDisabled(String id) {
        try {
            new WebDriverWait(driver, WAIT)
                    .pollingEvery(Duration.ofMillis(200))
                    .ignoring(StaleElementReferenceException.class)
                    .until(d -> !isActionEnabled(id));
            return true;
        } catch (TimeoutException stillEnabled) {
            return false;
        }
    }

    // =====================================================================
    // List "⋮" and the totals row under the lines (moved here from DirectTransferPage on
    // 2026-12-07: "طلب التحويل" has the same list menu and totals row, QC 2026-12-07)
    // =====================================================================

    public static final String LIST_MENU_PRINT = "طباعة";
    /** Items of the list "⋮", in order (QC 2026-12-06). */
    public static final List<String> LIST_MENU_ITEMS = List.of(MENU_EXPORT_EXCEL, LIST_MENU_PRINT);

    /** The list "⋮": the button just before "إضافة إلى المفضلة" (its data-testid changes every load). */
    private static final By LIST_MENU_BUTTON =
            By.xpath("//button[@aria-label='إضافة إلى المفضلة']/preceding::button[1]");

    private static By listMenuItem(String label) {
        return By.xpath("//ul/li//button[normalize-space()='" + label + "']");
    }

    /** Opens the list "⋮" and returns its items, in order. */
    public List<String> openListMenu() {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        wait.until(ExpectedConditions.elementToBeClickable(LIST_MENU_BUTTON)).click();
        WebElement first = wait.until(ExpectedConditions.visibilityOfElementLocated(listMenuItem(MENU_EXPORT_EXCEL)));
        return first.findElements(By.xpath("./ancestor::ul[1]//button")).stream()
                .map(e -> e.getText().trim()).filter(t -> !t.isEmpty()).toList();
    }

    /** List "⋮" → {@code label}. */
    public void clickListMenuItem(String label) {
        if (driver.findElements(listMenuItem(label)).stream().noneMatch(WebElement::isDisplayed)) {
            openListMenu();
        }
        new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.elementToBeClickable(listMenuItem(label))).click();
    }

    /**
     * Text of column {@code colId} in the totals row under the lines (AG grid pinned bottom row);
     * "" when the grid has no totals row. QC 2026-12-06, IT2612T12-000020: الكمية 2.00, الإجمالي 0.00
     * while its one line has الإجمالي 13.22.
     */
    public String linesFooterText(String colId) {
        // The grid draws only the columns in view: it is scrolled sideways until the cell is drawn.
        Object text = ((org.openqa.selenium.JavascriptExecutor) driver).executeAsyncScript(
                "const col=arguments[0], done=arguments[arguments.length-1];"
                        + "const read=()=>[...document.querySelectorAll('.ag-floating-bottom [col-id=\"'+col+'\"]')]"
                        + ".map(c=>c.innerText.trim()).find(t=>t);"
                        + "const views=[...document.querySelectorAll('.ag-body-horizontal-scroll-viewport,.ag-center-cols-viewport')];"
                        + "const start=views.map(v=>v.scrollLeft);"
                        + "const steps=[0,-500,-1000,-1500,-2000,500,1000,1500,2000];"
                        + "(async()=>{let found=read();"
                        + "for(const x of steps){if(found)break;views.forEach(v=>v.scrollLeft=x);"
                        + "await new Promise(r=>setTimeout(r,200));found=read();}"
                        + "views.forEach((v,i)=>v.scrollLeft=start[i]);done(found||'');})();", colId);
        return text == null ? "" : text.toString();
    }

    /**
     * Same method as the document print ({@link com.erp.automation.ui.BrowserPrint}), extended to the
     * window that list "⋮" → "طباعة" opens. QC run 2026-12-06 17:49: that window called its own
     * {@code print()}, Chrome's dialog blocked the browser and the session was lost. Here, before the
     * click: {@code print()} of the page and its frames is recorded (BrowserPrint), and
     * {@code window.open} is wrapped so the new window's {@code print()} is recorded too (re-applied
     * for 15 s, as the new window may load its page after it was opened). Nothing reaches a printer.
     */
    public void interceptListPrint() {
        com.erp.automation.ui.BrowserPrint.intercept(driver);
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "if (window.__openPatched) return;"
                        + "window.__openPatched = true;"
                        + "const open = window.open;"
                        + "const stub = (w) => { try {"
                        + "  if (!w || w.__printStubbed) return;"
                        + "  w.print = function () {"
                        + "    let text = '';"
                        + "    try { text = (w.document.body && w.document.body.innerText || '').trim(); } catch (e) { }"
                        + "    window.__printRequests = window.__printRequests || [];"
                        + "    window.__printRequests.push({where: 'new window', length: text.length, text: text.slice(0, 300)});"
                        + "  };"
                        + "  w.__printStubbed = true;"
                        + "} catch (e) { } };"
                        + "window.open = function () {"
                        + "  const w = open.apply(window, arguments);"
                        + "  stub(w);"
                        + "  const again = setInterval(() => stub(w), 30);"
                        + "  setTimeout(() => clearInterval(again), 15000);"
                        + "  return w;"
                        + "};");
    }

    /**
     * Types {@code value} into number cell {@code colId} of line {@code row}: double-click the cell,
     * check the focus is in ITS editor, select, type, Enter; then checks the cell shows the value.
     * QC runs 2026-12-06 12:19 and 15:44: the shared {@code setLineNumber} first writes the value by
     * script and sends Enter; right after the item was chosen that Enter reached the item cell,
     * opened "البحث عن صنف" and the quantity stayed empty (fixed only on its 2nd attempt, by typing).
     * Falls back to {@code setLineNumber} when the editor cannot be reached. Moved here from
     * DirectTransferPage on 2026-12-07: "طلب التحويل" had the same problem ("البحث عن صنف" opened
     * while "الكمية المطلوبة" was set, QC run 2026-12-07 17:34).
     */
    public void typeLineNumber(int row, String colId, String value) {
        By cell = By.cssSelector(".ag-center-cols-container [role='row'][row-index='" + row + "'] [col-id='" + colId + "']");
        By editor = By.cssSelector(".ag-center-cols-container [role='row'][row-index='" + row + "'] [col-id='" + colId
                + "'].ag-cell-inline-editing :is(input, textarea)");
        BigDecimal expected = new BigDecimal(value);
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                if (isDialogOpen()) {
                    new org.openqa.selenium.interactions.Actions(driver).sendKeys(org.openqa.selenium.Keys.ESCAPE).perform();
                }
                stopCellEditing();
                WebElement target = driver.findElement(cell);
                ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                        "arguments[0].scrollIntoView({block:'center', inline:'center'});", target);
                new org.openqa.selenium.interactions.Actions(driver).doubleClick(target).perform();
                WebElement input = new WebDriverWait(driver, Duration.ofSeconds(3))
                        .until(ExpectedConditions.visibilityOfElementLocated(editor));
                boolean focused = Boolean.TRUE.equals(((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                        "const i=arguments[0]; i.focus(); i.select && i.select(); return document.activeElement===i;", input));
                if (!focused) {
                    log.warn("Line {} {}: editor without focus (attempt {}/2).", row + 1, colId, attempt);
                    continue;
                }
                input.sendKeys(value);
                input.sendKeys(org.openqa.selenium.Keys.ENTER);
                new WebDriverWait(driver, Duration.ofSeconds(3))
                        .ignoring(org.openqa.selenium.StaleElementReferenceException.class)
                        .until(d -> expected.compareTo(lineNumber(row, colId)) == 0);
                log.info("Line {} {} = {} (typed)", row + 1, colId, value);
                return;
            } catch (RuntimeException notTyped) {
                log.warn("Line {} {} not typed (attempt {}/2): {}", row + 1, colId, attempt, notTyped.getMessage());
            }
        }
        setLineNumber(row, colId, value);
    }
}
