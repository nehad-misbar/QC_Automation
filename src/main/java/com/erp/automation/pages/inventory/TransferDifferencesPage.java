package com.erp.automation.pages.inventory;

import com.erp.automation.pages.sales.SalesDocumentPage;
import com.erp.automation.ui.ApiRecorder;
import com.erp.automation.ui.Downloads;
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
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "معالجة فروقات التحويلات" (المخزون → العمليات → التحويل المخزني): {@code /inventory/transfer-differences}.
 *
 * <p>Not a document screen: a filter panel, a grid of differences (one row per line of a
 * "استلام التحويل", never grouped) and three buttons. Re-checked in the browser and the API on
 * 2026-12-10:</p>
 * <ul>
 *     <li>filters ({@code #id} and data-testid {@code transfer-differences-<id>}): من تاريخ / إلى تاريخ
 *     (default = the current month), من فرع، المخزن المحوِّل، إلى فرع، المخزن المستلم (every warehouse,
 *     whatever the branch)، رقم إذن الاستلام (part of the number is enough)، الصنف، نوع الفرق (الكل / عجز /
 *     زيادة)، حالة المعالجة (الكل / لم تتم / تمت / مُغلق يدوياً; default "لم تتم")، بحث في سبب المعالجة;</li>
 *     <li>"بحث" = {@code POST /api/TransferCycle/differences} with {@code fromDate}, {@code toDate},
 *     {@code differenceType} (null / 1 عجز / 2 زيادة), {@code differenceStatus} (null / 1 لم تتم / 2 تمت /
 *     3 مُغلق يدوياً) …; it answers the rows and {@code totals} (shortageQty, excessQty, differenceValue);</li>
 *     <li>grid: ☐، رقم إذن الاستلام، تاريخ الإذن، رقم التحويل، المخزن المحوِّل / المستلم ("الفرع / المخزن")،
 *     الصنف ("كود - اسم")، وحدة القياس، المحول، المستلم، الفرق (the size, no sign)، نوع الفرق، التكلفة،
 *     قيمة الفرق، مستند المعالجة المنتظر (the code of the processing document, else "تحويل عكسي" for a
 *     shortage / "تحويل إضافي" for an excess)، سبب المعالجة (اختياري) (edited in the cell)، حالة المعالجة;
 *     a pinned totals row under it (المحول، المستلم، الفرق، قيمة الفرق);</li>
 *     <li>the check box of a row is a {@code button[role=checkbox]} (not an input), disabled when the
 *     row cannot be processed ({@code canProcess} false: it already has a processing document, or it
 *     is "تمت");</li>
 *     <li>summary under the grid: "عدد السطور N — إجمالي العجز X، إجمالي الزيادة Y، قيمة الفروقات Z";</li>
 *     <li>"إنشاء مستندات المعالجة (مسودة)" is disabled until a row is ticked; it posts
 *     {@code TransferCycle/differences/process} {@code {lines:[{receiptDetailId, reason}]}}, shows
 *     "تم إنشاء N مستند معالجة بحالة مسودة: <codes>" and searches again. The document is a Draft
 *     "تحويل مخزني على طلب" ({@code transferKind} 2 عكسي / 3 إضافي) whose reference is the receipt;</li>
 *     <li>"تصدير" saves "معالجة فروقات التحويلات.xlsx": title row, headers on row 2, one row per grid row.</li>
 * </ul>
 */
public class TransferDifferencesPage extends SalesDocumentPage {

    public static final String PREFIX = "transfer-differences";
    public static final String API_PATH = "TransferCycle/differences";
    public static final String PROCESS_API_PATH = "TransferCycle/differences/process";

    public static final List<String> DIFFERENCE_TYPES = List.of("الكل", "عجز", "زيادة");
    public static final List<String> PROCESSING_STATUSES = List.of("الكل", "لم تتم", "تمت", "مُغلق يدوياً");
    public static final String ALL = "الكل";
    public static final String SHORTAGE = "عجز";
    public static final String EXCESS = "زيادة";
    public static final String NOT_PROCESSED = "لم تتم";
    public static final String PROCESSED = "تمت";
    public static final String CLOSED_MANUALLY = "مُغلق يدوياً";

    /** "مستند المعالجة المنتظر" of a row without processing document. */
    public static final String REVERSE_TRANSFER = "تحويل عكسي";
    public static final String ADDITIONAL_TRANSFER = "تحويل إضافي";

    /** {@code differenceType} of the API → "نوع الفرق". */
    public static final Map<Integer, String> TYPE_BY_CODE = Map.of(1, SHORTAGE, 2, EXCESS);
    /** {@code differenceStatus} of the API → "حالة المعالجة". */
    public static final Map<Integer, String> STATUS_BY_CODE = Map.of(1, NOT_PROCESSED, 2, PROCESSED, 3, CLOSED_MANUALLY);
    /** {@code transferKind} of a processing document: 2 = عكسي (shortage), 3 = إضافي (excess). */
    public static final int REVERSE_KIND = 2;
    public static final int ADDITIONAL_KIND = 3;

    public static final List<String> FILTER_FIELDS = List.of("fromDate", "toDate", "sourceBranchId", "sourceWarehouseId",
            "destinationBranchId", "destinationWarehouseId", "receiptCode", "itemId", "differenceType",
            "differenceStatus", "reasonSearch");

    public static final List<String> GRID_COLUMNS = List.of("isSelected", "receiptCode", "receiptDate", "transferCode",
            "sourceWarehouseName", "destinationWarehouseName", "itemName", "uomName", "transferredQty", "receivedQty",
            "differenceQty", "differenceType", "costPrice", "differenceValue", "processingShipmentCode",
            "processingReason", "differenceStatus");

    /** Headers of the grid (as shown and as exported), by col-id. */
    public static final Map<String, String> GRID_HEADERS = headers();

    private static Map<String, String> headers() {
        Map<String, String> h = new LinkedHashMap<>();
        h.put("receiptCode", "رقم إذن الاستلام");
        h.put("receiptDate", "تاريخ الإذن");
        h.put("transferCode", "رقم التحويل");
        h.put("sourceWarehouseName", "المخزن المحوِّل");
        h.put("destinationWarehouseName", "المخزن المستلم");
        h.put("itemName", "الصنف");
        h.put("uomName", "وحدة القياس");
        h.put("transferredQty", "المحول");
        h.put("receivedQty", "المستلم");
        h.put("differenceQty", "الفرق");
        h.put("differenceType", "نوع الفرق");
        h.put("costPrice", "التكلفة");
        h.put("differenceValue", "قيمة الفرق");
        h.put("processingShipmentCode", "مستند المعالجة المنتظر");
        h.put("processingReason", "سبب المعالجة (اختياري)");
        h.put("differenceStatus", "حالة المعالجة");
        return java.util.Collections.unmodifiableMap(h);
    }

    /** Columns of the pinned totals row. */
    public static final List<String> TOTAL_COLUMNS = List.of("transferredQty", "receivedQty", "differenceQty", "differenceValue");

    /** File name of "تصدير". */
    public static final String EXPORT_FILE = "معالجة فروقات التحويلات.xlsx";
    /** Row of the export that holds the headers (row 1 is the title). */
    public static final int EXPORT_HEADER_ROW = 2;

    private static final By SEARCH = By.xpath("//main//button[normalize-space()='بحث']");
    private static final By CREATE_DOCUMENTS = By.xpath("//main//button[contains(normalize-space(),'إنشاء مستندات المعالجة')]");
    private static final By EXPORT = By.xpath("//main//button[normalize-space()='تصدير']");
    private static final By TOASTS = By.cssSelector("[data-rht-toaster] > div");
    private static final Pattern SUMMARY = Pattern.compile(
            "عدد السطور\\s*([\\d,.]+).*?إجمالي العجز\\s*([-\\d,.]+).*?إجمالي الزيادة\\s*([-\\d,.]+).*?قيمة الفروقات\\s*([-\\d,.]+)");
    /** Codes of the documents named by the success toast ("…بحالة مسودة: IT2612T92-000023"). */
    private static final Pattern DOCUMENT_CODE = Pattern.compile("[A-Z]{2,}\\d{4}T\\d+-\\d+");

    /** Numbers of the summary line under the grid. */
    public record Summary(int lines, BigDecimal shortage, BigDecimal excess, BigDecimal value) {
    }

    /** What "إنشاء مستندات المعالجة" did: the toast, the codes it names and the recorded API calls. */
    public record CreateOutcome(String toast, List<String> codes, List<String> apiCalls) {
        public boolean isSuccess() {
            return toast != null && toast.contains("تم إنشاء");
        }
    }

    public TransferDifferencesPage(WebDriver driver) {
        super(driver, PREFIX, InventoryScreen.TRANSFER_DIFFERENCES.path(), API_PATH);
    }

    /** Waits until the filter panel and the grid header are shown. */
    public void waitForScreenReady() {
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(ExpectedConditions.presenceOfElementLocated(SEARCH));
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".ag-header-cell[col-id='receiptCode']")));
    }

    // =====================================================================
    // Filters
    // =====================================================================

    /** col-id → header of the grid (works on an empty grid). */
    @SuppressWarnings("unchecked")
    public Map<String, String> gridColumns() {
        Object raw = ((JavascriptExecutor) driver).executeScript(
                "const out={}; document.querySelectorAll('.ag-header-cell[col-id]').forEach(c=>{"
                        + "const id=c.getAttribute('col-id'); if(id && !(id in out)) out[id]=c.innerText.trim();}); return out;");
        return new LinkedHashMap<>((Map<String, String>) raw);
    }

    /** Filters of {@link #FILTER_FIELDS} that are not on the screen. */
    public List<String> missingFilters() {
        List<String> missing = new ArrayList<>();
        for (String field : FILTER_FIELDS) {
            if (driver.findElements(By.id(field)).isEmpty() && driver.findElements(byTestId(field)).isEmpty()) {
                missing.add(field);
            }
        }
        return missing;
    }

    public String fromDate() {
        return textValue("fromDate");
    }

    public String toDate() {
        return textValue("toDate");
    }

    /** "من تاريخ" / "إلى تاريخ". */
    public void setPeriod(LocalDate from, LocalDate to) {
        setDate("fromDate", from);
        setDate("toDate", to);
    }

    /** "نوع الفرق". */
    public void selectDifferenceType(String type) {
        selectOption("differenceType", type);
    }

    /** "حالة المعالجة". */
    public void selectProcessingStatus(String status) {
        selectOption("differenceStatus", status);
    }

    /** "رقم إذن الاستلام". */
    public void setReceiptCode(String code) {
        setTextInput("receiptCode", code);
    }

    /** "بحث في سبب المعالجة". */
    public void setReasonSearch(String text) {
        setTextInput("reasonSearch", text);
    }

    /** "المخزن المحوِّل" (options are the warehouse names, without the branch). */
    public void selectSourceWarehouse(String warehouse) {
        selectOptionContaining("sourceWarehouseId", warehouse.trim());
    }

    /** "المخزن المستلم". */
    public void selectDestinationWarehouse(String warehouse) {
        selectOptionContaining("destinationWarehouseId", warehouse.trim());
    }

    /** Filters as shown: field → value / selected text. */
    public Map<String, String> filterValues() {
        Map<String, String> values = new LinkedHashMap<>();
        for (String field : FILTER_FIELDS) {
            String select = driver.findElements(byTestId(field)).isEmpty() ? "" : selectedText(field);
            values.put(field, select.isBlank() ? textValue(field) : select);
        }
        return values;
    }

    // =====================================================================
    // Buttons
    // =====================================================================

    /** "بحث"; returns the recorded API calls of the search ("POST url -> status body…"). */
    public List<String> search() {
        ApiRecorder recorder = new ApiRecorder(driver);
        recorder.startRecordingApiCalls();
        ui.clickWhenReady(SEARCH);
        long end = System.currentTimeMillis() + 15_000;
        List<String> calls = recorder.getRecordedApiCalls();
        while (calls.stream().noneMatch(TransferDifferencesPage::isSearchCall) && System.currentTimeMillis() < end) {
            pause();
            calls = recorder.getRecordedApiCalls();
        }
        waitForGridToSettle();
        return calls;
    }

    /** A call of "بحث" (and not of "إنشاء مستندات المعالجة"). */
    public static boolean isSearchCall(String call) {
        return call.contains(API_PATH) && !call.contains(PROCESS_API_PATH);
    }

    /**
     * The request body "بحث" sends, as the page sent it (read with a one-time XHR/fetch hook, as
     * {@link ApiRecorder} records the answers only).
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> searchRequestBody() {
        ((JavascriptExecutor) driver).executeScript(
                "window.__qaDiffBody = null;"
                        + "if (!window.__qaDiffHooked) { window.__qaDiffHooked = true;"
                        + "  const os = XMLHttpRequest.prototype.send, oo = XMLHttpRequest.prototype.open;"
                        + "  XMLHttpRequest.prototype.open = function(m, u) { this.__qaDiffU = u; return oo.apply(this, arguments); };"
                        + "  XMLHttpRequest.prototype.send = function(b) {"
                        + "    if (String(this.__qaDiffU).match(/TransferCycle\\/differences$/)) window.__qaDiffBody = b;"
                        + "    return os.apply(this, arguments); };"
                        + "  const of = window.fetch; window.fetch = function(i, o) {"
                        + "    const u = typeof i === 'string' ? i : i.url;"
                        + "    if (/TransferCycle\\/differences$/.test(u) && o) window.__qaDiffBody = o.body;"
                        + "    return of.apply(this, arguments); }; }");
        search();
        Object body = ((JavascriptExecutor) driver).executeScript(
                "return window.__qaDiffBody ? JSON.parse(window.__qaDiffBody) : null;");
        return body == null ? Map.of() : new LinkedHashMap<>((Map<String, Object>) body);
    }

    public boolean isCreateDocumentsEnabled() {
        List<WebElement> button = driver.findElements(CREATE_DOCUMENTS);
        return !button.isEmpty() && button.get(0).isEnabled();
    }

    public boolean isExportShown() {
        return !driver.findElements(EXPORT).isEmpty();
    }

    public boolean isSearchShown() {
        return !driver.findElements(SEARCH).isEmpty();
    }

    public boolean isCreateDocumentsShown() {
        return !driver.findElements(CREATE_DOCUMENTS).isEmpty();
    }

    /** "تصدير". */
    public void clickExport() {
        ui.clickWhenReady(EXPORT);
    }

    /** "تصدير" into an empty download folder; returns the .xlsx saved. */
    public Path exportToExcel() {
        Path dir = downloads().prepareDownloadFolder("transfer-differences");
        clickExport();
        return downloads().waitForDownloadedFile(dir, ".xlsx", Duration.ofSeconds(30));
    }

    /**
     * "إنشاء مستندات المعالجة (مسودة)": clicks it, waits for the toast and for the grid to be searched
     * again. The toast and the API answer are both returned: a toast alone is not proof.
     */
    public CreateOutcome createDocuments() {
        ApiRecorder recorder = new ApiRecorder(driver);
        recorder.startRecordingApiCalls();
        ui.clickWhenReady(CREATE_DOCUMENTS);
        String toast = waitForToast(Duration.ofSeconds(20));
        long end = System.currentTimeMillis() + 10_000;
        List<String> calls = recorder.getRecordedApiCalls();
        while (calls.stream().noneMatch(c -> c.contains(PROCESS_API_PATH)) && System.currentTimeMillis() < end) {
            pause();
            calls = recorder.getRecordedApiCalls();
        }
        waitForGridToSettle();
        List<String> codes = new ArrayList<>();
        if (toast != null) {
            Matcher m = DOCUMENT_CODE.matcher(toast);
            while (m.find()) {
                codes.add(m.group());
            }
        }
        log.info("إنشاء مستندات المعالجة → toast [{}], documents {}", toast, codes);
        return new CreateOutcome(toast, codes, calls);
    }

    /** Text of the first toast shown within {@code within} (title and message on one line); null if none. */
    public String waitForToast(Duration within) {
        long end = System.currentTimeMillis() + within.toMillis();
        while (System.currentTimeMillis() < end) {
            try {
                for (WebElement toast : driver.findElements(TOASTS)) {
                    String text = toast.getText().replaceAll("\\s+", " ").trim();
                    if (!text.isEmpty()) {
                        return text;
                    }
                }
            } catch (StaleElementReferenceException rerendered) {
                // read again
            }
            pause();
        }
        return null;
    }

    // =====================================================================
    // Grid
    // =====================================================================

    /**
     * Rows of the grid in display order: col-id → text, for every column of {@link #GRID_COLUMNS}.
     *
     * <p>Every row, not only the rendered ones. The grid body scrolls and AG Grid renders only the
     * rows in view plus a buffer: run 2026-12-10 17:00, 31 rows in the grid, 20 rendered, so
     * {@code readListRows} (rendered rows only) gave 20 and {@code gridMatchesApi} failed with
     * "20 / 31". See {@link #readAllRows}.</p>
     */
    public List<Map<String, String>> rows() {
        return new ArrayList<>(readAllRows().values());
    }

    /** Number of rows of the grid (every row, see {@link #rows()}). */
    public int rowCount() {
        return readAllRows().size();
    }

    /**
     * row-index → cells of {@link #GRID_COLUMNS} of every row of the grid. The body is scrolled down
     * half a view at a time; at each place the grid is also scrolled sideways (both ways, it is right
     * to left) until every rendered row has every column. Scrolls back to the top-start at the end.
     */
    @SuppressWarnings("unchecked")
    public java.util.SortedMap<Integer, Map<String, String>> readAllRows() {
        Object result = ((JavascriptExecutor) driver).executeAsyncScript(
                "const [cols, done] = arguments;"
                        + "const wait = ms => new Promise(r => setTimeout(r, ms));"
                        + "(async () => {"
                        + "  const body = document.querySelector('.ag-body-viewport');"
                        + "  const hvps = ['.ag-center-cols-viewport','.ag-body-horizontal-scroll-viewport']"
                        + "    .map(q => document.querySelector(q)).filter(Boolean);"
                        + "  const hmax = Math.max(0, ...hvps.map(v => v.scrollWidth - v.clientWidth));"
                        + "  const hstep = Math.max(200, Math.floor(Math.max(300, ...hvps.map(v => v.clientWidth)) / 2));"
                        + "  const hpos = [0];"
                        + "  for (let x = hstep; x < hmax + hstep; x += hstep) hpos.push(-Math.min(x, hmax));"
                        + "  for (let x = hstep; x < hmax + hstep; x += hstep) hpos.push(Math.min(x, hmax));"
                        + "  const hscroll = x => hvps.forEach(v => { v.scrollLeft = x; v.dispatchEvent(new Event('scroll', {bubbles: true})); });"
                        + "  const vscroll = y => { if (body) { body.scrollTop = y; body.dispatchEvent(new Event('scroll', {bubbles: true})); } };"
                        + "  const out = {};"
                        + "  const rendered = () => [...document.querySelectorAll('.ag-center-cols-container div[role=row][row-index]')];"
                        + "  const read = () => rendered().forEach(r => { const i = r.getAttribute('row-index'); out[i] = out[i] || {};"
                        + "    cols.forEach(c => { const cell = r.querySelector('[col-id=\"' + c + '\"]'); if (cell) out[i][c] = cell.textContent.trim(); }); });"
                        + "  const complete = () => rendered().every(r => { const o = out[r.getAttribute('row-index')]; return o && cols.every(c => c in o); });"
                        + "  const vstep = body ? Math.max(100, Math.floor(body.clientHeight / 2)) : 0;"
                        + "  const vmax = body ? Math.max(0, body.scrollHeight - body.clientHeight) : 0;"
                        + "  for (let y = 0; ; y = Math.min(y + vstep, vmax)) {"
                        + "    vscroll(y); await wait(250);"
                        + "    read();"
                        + "    for (let i = 0; i < hpos.length && !complete(); i++) { hscroll(hpos[i]); await wait(200); read(); }"
                        + "    hscroll(0);"
                        + "    if (y >= vmax) break;"
                        + "  }"
                        + "  vscroll(0); hscroll(0); await wait(250);"
                        + "  done(out);"
                        + "})().catch(e => done('ERROR: ' + e));",
                GRID_COLUMNS.subList(1, GRID_COLUMNS.size()));
        if (result instanceof String error) {
            throw new IllegalStateException("Reading the grid failed: " + error);
        }
        java.util.SortedMap<Integer, Map<String, String>> rows = new java.util.TreeMap<>();
        if (result instanceof Map<?, ?> map) {
            map.forEach((index, cells) -> rows.put(Integer.parseInt(String.valueOf(index)), (Map<String, String>) cells));
        }
        ui.waitForGridColumnsToRender();
        return rows;
    }

    /** Scrolls the grid body until row {@code row} is rendered (in the middle of the view if it can). */
    public void scrollToRow(int row) {
        By rowLocator = By.cssSelector(".ag-center-cols-container div[role='row'][row-index='" + row + "']");
        for (int attempt = 0; attempt < 3; attempt++) {
            ((JavascriptExecutor) driver).executeScript(
                    "const i = arguments[0]; const body = document.querySelector('.ag-body-viewport'); if (!body) return;"
                            + "const any = document.querySelector('.ag-center-cols-container div[role=row]');"
                            + "const h = any ? any.offsetHeight : 42;"
                            + "body.scrollTop = Math.max(0, i * h - body.clientHeight / 2);"
                            + "body.dispatchEvent(new Event('scroll', {bubbles: true}));", row);
            try {
                new WebDriverWait(driver, Duration.ofSeconds(3))
                        .until(ExpectedConditions.presenceOfElementLocated(rowLocator));
                return;
            } catch (TimeoutException notYet) {
                pause();
            }
        }
        throw new TimeoutException("Grid row " + row + " was never rendered.");
    }

    /** Values of {@code colId} on every row. */
    public List<String> column(String colId) {
        List<String> values = new ArrayList<>();
        for (Map<String, String> row : rows()) {
            values.add(row.getOrDefault(colId, ""));
        }
        return values;
    }

    /**
     * row-index of the row of receipt {@code receiptCode} and item {@code itemCode} ("الصنف" shows
     * "<code> - <name>"); -1 when the grid has no such row. Row ids are random, so rows are found by
     * what they show.
     */
    public int rowIndexOf(String receiptCode, String itemCode) {
        for (Map.Entry<Integer, Map<String, String>> row : readAllRows().entrySet()) {
            Map<String, String> cells = row.getValue();
            if (receiptCode.equals(cells.get("receiptCode"))
                    && String.valueOf(cells.get("itemName")).startsWith(itemCode + " - ")) {
                return row.getKey();
            }
        }
        return -1;
    }

    private By rowCheckbox(int row) {
        return By.cssSelector("div[role='row'][row-index='" + row + "'] [col-id='isSelected'] button[role='checkbox'],"
                + "div[role='row'][row-index='" + row + "'] [col-id='isSelected'] input[type='checkbox']");
    }

    private WebElement checkbox(int row) {
        scrollGridToStart();
        scrollToRow(row);
        return new WebDriverWait(driver, WAIT).until(ExpectedConditions.presenceOfElementLocated(rowCheckbox(row)));
    }

    /** True when the check box of row {@code row} can be ticked. */
    public boolean isRowTickable(int row) {
        WebElement box = checkbox(row);
        return box.isEnabled() && box.getAttribute("disabled") == null && box.getAttribute("data-disabled") == null;
    }

    /** True when row {@code row} is ticked. */
    public boolean isRowTicked(int row) {
        WebElement box = checkbox(row);
        return "checked".equals(box.getAttribute("data-state")) || box.isSelected()
                || "true".equals(box.getAttribute("aria-checked"));
    }

    /** Ticks the check box of grid row {@code row} (fails when it is disabled). */
    public void tickRow(int row) {
        setTicked(row, true);
    }

    /** Unticks the check box of grid row {@code row}. */
    public void untickRow(int row) {
        setTicked(row, false);
    }

    private void setTicked(int row, boolean ticked) {
        if (isRowTicked(row) == ticked) {
            return;
        }
        if (!isRowTickable(row)) {
            throw new IllegalStateException("The check box of row " + row + " is disabled.");
        }
        WebElement box = checkbox(row);
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", box);
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", box);
        new WebDriverWait(driver, WAIT).ignoring(StaleElementReferenceException.class)
                .until(d -> isRowTicked(row) == ticked);
    }

    /**
     * Types {@code reason} in the "سبب المعالجة (اختياري)" cell of row {@code row} (double click, type,
     * Enter). The column is the last one, so the grid is scrolled sideways until the cell is rendered.
     */
    public void setReason(int row, String reason) {
        By cell = By.cssSelector(".ag-center-cols-container div[role='row'][row-index='" + row + "'] [col-id='processingReason']");
        scrollToRow(row);
        WebElement target = scrollUntilRendered(cell);
        new Actions(driver).doubleClick(target).perform();
        WebElement input = new WebDriverWait(driver, WAIT).until(d -> {
            WebElement active = d.switchTo().activeElement();
            return "input".equalsIgnoreCase(active.getTagName()) || "textarea".equalsIgnoreCase(active.getTagName())
                    ? active : null;
        });
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        input.sendKeys(reason);
        input.sendKeys(Keys.ENTER);
        new WebDriverWait(driver, WAIT).ignoring(StaleElementReferenceException.class)
                .until(d -> reason.equals(d.findElement(cell).getText().trim()));
        scrollGridToStart();
    }

    /** The cells of the pinned totals row (col-id → text) for {@link #TOTAL_COLUMNS}; empty when not shown. */
    @SuppressWarnings("unchecked")
    public Map<String, String> totalsRow() {
        Map<String, String> totals = new LinkedHashMap<>();
        for (String column : TOTAL_COLUMNS) {
            scrollUntilRendered(By.cssSelector(".ag-floating-bottom div[role='row'] [col-id='" + column + "']"));
            Object text = ((JavascriptExecutor) driver).executeScript(
                    "const c=document.querySelector(\".ag-floating-bottom div[role='row'] [col-id='\"+arguments[0]+\"']\");"
                            + "return c ? c.textContent.trim() : null;", column);
            if (text != null) {
                totals.put(column, text.toString());
            }
        }
        scrollGridToStart();
        return totals;
    }

    private WebElement scrollUntilRendered(By cell) {
        for (int step = 0; step <= 12; step++) {
            List<WebElement> found = driver.findElements(cell);
            if (!found.isEmpty()) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'nearest',inline:'center'});",
                        found.get(0));
                return driver.findElement(cell);
            }
            // RTL grid: the far columns are at negative scrollLeft in Chrome; try both ways.
            int x = (step % 2 == 0 ? -1 : 1) * (step / 2 + 1) * 400;
            ((JavascriptExecutor) driver).executeScript(
                    "document.querySelectorAll('.ag-center-cols-viewport,.ag-body-horizontal-scroll-viewport').forEach(v=>{"
                            + "v.scrollLeft=arguments[0]; v.dispatchEvent(new Event('scroll',{bubbles:true}));});", x);
            pause();
        }
        throw new TimeoutException("Grid cell " + cell + " was never rendered.");
    }

    private void scrollGridToStart() {
        ((JavascriptExecutor) driver).executeScript(
                "document.querySelectorAll('.ag-center-cols-viewport,.ag-body-horizontal-scroll-viewport').forEach(v=>{"
                        + "if(v.scrollLeft!==0){v.scrollLeft=0; v.dispatchEvent(new Event('scroll',{bubbles:true}));}});");
    }

    /** The summary line under the grid; {@code null} when it is not shown. */
    public Summary summary() {
        Object text = ((JavascriptExecutor) driver).executeScript(
                "const m=document.querySelector('main').innerText.match(/عدد السطور.*/); return m ? m[0] : null;");
        if (text == null) {
            return null;
        }
        Matcher m = SUMMARY.matcher(text.toString());
        if (!m.find()) {
            log.warn("Summary line not understood: {}", text);
            return null;
        }
        return new Summary(Integer.parseInt(m.group(1).replaceAll("[^0-9]", "")), number(m.group(2)),
                number(m.group(3)), number(m.group(4)));
    }

    /** The summary line as shown (for checking how its numbers are written). */
    public String summaryText() {
        Object text = ((JavascriptExecutor) driver).executeScript(
                "const m=document.querySelector('main').innerText.match(/عدد السطور.*/); return m ? m[0] : null;");
        return text == null ? null : text.toString().trim();
    }

    /** A number as shown ("1,250.50" → 1250.50, "" → 0). */
    public static BigDecimal number(String text) {
        String digits = text == null ? "" : text.replaceAll("[^0-9.\\-]", "");
        return digits.isEmpty() || digits.equals("-") || digits.equals(".") ? BigDecimal.ZERO : new BigDecimal(digits);
    }

    /** A number of the API (Number or text) as BigDecimal; 0 when null. */
    public static BigDecimal number(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof Number n ? new BigDecimal(n.toString()) : number(value.toString());
    }

    // =====================================================================
    // API
    // =====================================================================

    /** Answer of {@code POST TransferCycle/differences}: the rows and the totals. */
    public record Differences(List<Map<String, Object>> rows, int totalCount, Map<String, Object> totals) {
    }

    /**
     * {@code POST TransferCycle/differences} as "بحث" sends it, for {@code from}..{@code to} and the
     * given filters (e.g. {@code differenceStatus} = 1, {@code differenceType} = 2, {@code receiptCode});
     * every other filter null.
     */
    @SuppressWarnings("unchecked")
    public Differences apiDifferences(LocalDate from, LocalDate to, Map<String, Object> filters) {
        Map<String, Object> body = new LinkedHashMap<>();
        for (String field : List.of("sourceBranchId", "sourceWarehouseId", "destinationBranchId", "destinationWarehouseId",
                "receiptCode", "receiptId", "itemId", "differenceType", "differenceStatus", "reasonSearch")) {
            body.put(field, null);
        }
        body.put("fromDate", from.toString());
        body.put("toDate", to.toString());
        body.put("skip", 0);
        body.put("take", 500);
        body.putAll(filters);
        Object json = api().postJson(api().apiBase() + "/" + API_PATH, body);
        Map<String, Object> data = (Map<String, Object>) ((Map<String, Object>) json).get("data");
        if (data == null) {
            throw new IllegalStateException(API_PATH + " answered without data: " + json);
        }
        List<Map<String, Object>> rows = data.get("data") == null ? List.of() : (List<Map<String, Object>>) data.get("data");
        Map<String, Object> totals = data.get("totals") == null ? Map.of() : (Map<String, Object>) data.get("totals");
        int total = data.get("totalCount") instanceof Number n ? n.intValue() : rows.size();
        return new Differences(new ArrayList<>(rows), total, totals);
    }

    /** {@code GET ShipmentV/<id>}: a "تحويل مخزني على طلب" (the processing documents are such transfers). */
    @SuppressWarnings("unchecked")
    public Map<String, Object> shipment(int id) {
        Object json = api().getJson(api().apiBase() + "/ShipmentV/" + id);
        Object data = ((Map<String, Object>) json).get("data");
        return data == null ? Map.of() : (Map<String, Object>) data;
    }

    /**
     * "الكمية المتاحة" of item {@code itemId} / unit {@code uomId} in warehouse {@code warehouseId}:
     * {@code POST Item/ItemsAvailableQty?warehouseId=<id>} (the call the transfer forms make).
     */
    @SuppressWarnings("unchecked")
    public BigDecimal availableQty(int warehouseId, int itemId, int uomId) {
        Object json = api().postJson(api().apiBase() + "/Item/ItemsAvailableQty?warehouseId=" + warehouseId,
                List.of(Map.of("itemId", itemId, "uomId", uomId)));
        Object data = ((Map<String, Object>) json).get("data");
        if (data instanceof List<?> list) {
            for (Object entry : list) {
                Map<String, Object> qty = (Map<String, Object>) entry;
                if (intOf(qty, "itemId") == itemId && intOf(qty, "uomId") == uomId) {
                    return number(qty.get("availableQty"));
                }
            }
        }
        return BigDecimal.ZERO;
    }

    /** Opens this screen again by its address (after another screen was used) and waits for it. */
    public void openAgain() {
        String origin = (String) ((JavascriptExecutor) driver).executeScript("return location.origin;");
        driver.navigate().to(origin + InventoryScreen.TRANSFER_DIFFERENCES.path());
        dismissInstallPrompt();
        waitForScreenReady();
    }

    /** The rows of the API shown as the grid shows them: "عجز", "لم تتم", "تحويل عكسي" or the document code. */
    public static String expectedDocumentText(Map<String, Object> apiRow) {
        Object code = apiRow.get("processingShipmentCode");
        if (code != null && !code.toString().isBlank()) {
            return code.toString();
        }
        return intOf(apiRow, "differenceType") == 1 ? REVERSE_TRANSFER : ADDITIONAL_TRANSFER;
    }

    public static int intOf(Map<String, Object> record, String field) {
        Object v = record.get(field);
        return v instanceof Number n ? n.intValue() : v == null ? 0 : Integer.parseInt(v.toString().trim());
    }

    // =====================================================================
    // Export
    // =====================================================================

    /** Cells (column letter → text) of row {@code row} of the first sheet of an export. */
    public static Map<String, String> exportRow(Path xlsx, int row) {
        return Downloads.xlsxRowCells(xlsx, row);
    }

    private static void pause() {
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
