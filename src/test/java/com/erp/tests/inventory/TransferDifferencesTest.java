package com.erp.tests.inventory;

import com.erp.automation.base.InventoryBaseTest;
import com.erp.automation.pages.inventory.InventoryPage;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.InventoryScreen;
import com.erp.automation.pages.inventory.StockTransferPage;
import com.erp.automation.pages.inventory.TransferDifferencesPage;
import com.erp.automation.pages.inventory.TransferDifferencesPage.CreateOutcome;
import com.erp.automation.pages.inventory.TransferDifferencesPage.Differences;
import com.erp.automation.ui.Downloads;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static com.erp.automation.pages.inventory.TransferDifferencesPage.*;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/**
 * معالجة فروقات التحويلات (المخزون → العمليات → التحويل المخزني → معالجة فروقات التحويلات).
 *
 * <p>Not a document screen: filters, a grid of differences per receipt line, a summary, a totals row,
 * "تصدير" and the button that creates the processing transfers as Draft. Screen facts (browser and API,
 * 2026-12-10): {@link TransferDifferencesPage}.</p>
 *
 * <p>Re-reviewed on 2026-12-10 (8 cases → 26 cases, 31 runs with the two DataProviders). Fixed: the row check box is a
 * {@code button[role=checkbox]}, so {@code tickRow} never found the {@code input} it looked for; the
 * ticking case ticked row 0 even when that row cannot be processed (it already has a Draft processing
 * document); the grid has a 17th column, "حالة المعالجة". Added: the grid, summary and totals row
 * against the API; the filters (status, receipt, warehouses, period, the request body); which rows can
 * be ticked; "مستند المعالجة المنتظر"; the export; and creating a processing Draft for a shortage and
 * for an excess, checked in the grid and in the API.</p>
 *
 * <p>Test data: the differences come from the receipts that {@code TransferReceiptTest} makes (a
 * partial receipt = shortage, a receipt of one more = excess). The cases read the last year and pick the
 * receipt, row, date, warehouse and filter values they use at random from it (logged as "Picked … at
 * random"), so each run checks other data. The two
 * creating cases use one unprocessed row each and leave its Draft (the Draft keeps the row from being
 * processed twice); a case skips when there is no row it can use.</p>
 */
public class TransferDifferencesTest extends InventoryBaseTest {

    private static final String SCREEN = "transfer-differences";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Picks the receipt, row, warehouse, date and filter values each case uses, so every run checks
     * other data (until 2026-12-10 17:16 the cases always took the first API row, i.e. the same
     * receipt every run). Every choice is logged ("Picked … at random") to repeat a failing run.
     */
    private final Random random = new Random();

    /** A random element of {@code items} (not empty), logged as {@code what}. */
    private <T> T pick(List<T> items, String what) {
        T chosen = items.get(random.nextInt(items.size()));
        log.info("Picked {} at random (1 of {}): {}", what, items.size(), chosen);
        return chosen;
    }

    /**
     * PINNED DATA – OFF since 2026-12-10 19:59 (null = a random unprocessed shortage). To pin a line
     * again, put its receipt number and item code here. Last pinned run (2026-12-10 19:55, passed):
     * INTREC2612T101-000006 / item 35 → Draft IT2612T93-000018, approved; stock of item 35:
     * "رئيسي تكلفة الرياض" 97 → 99 (+2), "مخزن1-صأ" 1 → 1; transfer IT2612T93-000015 stayed "مستلم جزئياً".
     *
     * <p>Was (2026-12-10 19:35, asked for to follow the case and its effects by hand):
     * {@link #userCanCreateProcessingDraftForAShortage} processes this receipt line instead of a random
     * one. INTREC2612T101-000006 / item 35 "تست 25655555" (receiptDetailId 1405):
     * transfer IT2612T93-000015, from "فرع رئيسى / رئيسي تكلفة الرياض" to "فرع1-صأ / مخزن1-صأ",
     * transferred 3, received 1, shortage 2 (processingQty 2), cost 10.
     *
     * After one successful run the line has a Draft and cannot be processed again: a second run
     * FAILS and names the document. To go back to the random choice, set both to {@code null}.</p>
     */
    private static final String PINNED_SHORTAGE_RECEIPT = null;
    private static final String PINNED_SHORTAGE_ITEM = null;

    /**
     * PINNED DATA – OFF since 2026-12-10 20:24 (null = a random unprocessed excess). Last pinned run
     * (2026-12-10 20:18, passed): INTREC2612T103-000003 / item 101 → Draft IT2612T11-000051, approved
     * (transferCycleStatus 3); stock of item 101: "مخزن2-مص" 97 → 95 (−2), "مخزن1-مأ" 5 → 5.
     *
     * <p>Was (2026-12-10 20:09, asked for to follow the case and its effects by hand):
     * {@link #userCanCreateProcessingDraftForAnExcess} processes this receipt line instead of a random
     * one. INTREC2612T103-000003 / item 101 "POS Item10" (receiptDetailId 1375), unit حبه: transfer
     * IT2612T11-000045 (request TR-2026-000092; already "مغلق"), from "فرع2-مص / مخزن2-مص" (97 before the
     * run) to "فرع1-مأ / مخزن1-مأ" (5 before the run), transferred 3, received 5, excess 2
     * (processingQty 2), cost 10.
     *
     * After one successful run the line cannot be processed again: a second run FAILS and names the
     * document. To go back to the random choice, set both to {@code null}.</p>
     */
    private static final String PINNED_EXCESS_RECEIPT = null;
    private static final String PINNED_EXCESS_ITEM = null;

    private TransferDifferencesPage page;

    @Override
    protected void openScreen(InventoryPage inventoryPage) {
        inventoryPage.open(InventoryScreen.TRANSFER_DIFFERENCES);
        page = new TransferDifferencesPage(driver);
        page.dismissInstallPrompt();
        page.waitForScreenReady();
    }

    private static LocalDate yearAgo() {
        return LocalDate.now().minusYears(1);
    }

    /** "من تاريخ" = one year ago, "إلى تاريخ" = today, "حالة المعالجة" = {@code status} → بحث. */
    private void searchWholeYear(String status) {
        page.setPeriod(yearAgo(), LocalDate.now());
        page.selectProcessingStatus(status);
        page.search();
    }

    private void searchWholeYear() {
        searchWholeYear(ALL);
    }

    /** The API rows of the last year, every status. */
    private List<Map<String, Object>> apiRowsOfTheYear() {
        return page.apiDifferences(yearAgo(), LocalDate.now(), Map.of()).rows();
    }

    /** "55 - حليب مجفف" → "55". */
    private static String itemCodeOf(String shown) {
        int dash = shown.indexOf(" - ");
        return dash < 0 ? shown.trim() : shown.substring(0, dash).trim();
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    /** One grid row as a comparable line: receipt | item | quantities | type | status | document. */
    private static String gridKey(Map<String, String> row) {
        return String.join(" | ", row.get("receiptCode"), itemCodeOf(row.get("itemName")),
                plain(number(row.get("transferredQty"))), plain(number(row.get("receivedQty"))),
                plain(number(row.get("differenceQty")).abs()), row.get("differenceType"), row.get("differenceStatus"),
                row.get("processingShipmentCode"));
    }

    /** The same line built from an API row. */
    private static String apiKey(Map<String, Object> row) {
        return String.join(" | ", text(row.get("receiptCode")), text(row.get("itemCode")),
                plain(number(row.get("transferredQty"))), plain(number(row.get("receivedQty"))),
                plain(number(row.get("differenceQty")).abs()),
                TYPE_BY_CODE.getOrDefault(intOf(row, "differenceType"), "?" + row.get("differenceType")),
                STATUS_BY_CODE.getOrDefault(intOf(row, "differenceStatus"), "?" + row.get("differenceStatus")),
                expectedDocumentText(row));
    }

    // =====================================================================
    // Screen and defaults
    // =====================================================================

    @Test(priority = 1, groups = {"inventory", SCREEN, "navigation"},
            description = "The menu link opens the screen with every filter, the 17 grid columns with their headers and the three buttons")
    public void screenShowsFiltersColumnsAndButtons() {
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(driver.getCurrentUrl().endsWith(InventoryScreen.TRANSFER_DIFFERENCES.path()),
                "Unexpected URL " + driver.getCurrentUrl());
        softly.assertEquals(page.missingFilters(), List.of(), "Filters missing.");
        Map<String, String> columns = page.gridColumns();
        for (String column : GRID_COLUMNS) {
            softly.assertTrue(columns.containsKey(column), "Grid column [" + column + "] is missing: " + columns.keySet());
        }
        for (Map.Entry<String, String> header : GRID_HEADERS.entrySet()) {
            if (columns.containsKey(header.getKey())) {
                softly.assertEquals(columns.get(header.getKey()), header.getValue(), "Header of column " + header.getKey());
            }
        }
        softly.assertTrue(page.isSearchShown(), "\"بحث\" is not shown.");
        softly.assertTrue(page.isCreateDocumentsShown(), "\"إنشاء مستندات المعالجة (مسودة)\" is not shown.");
        softly.assertTrue(page.isExportShown(), "\"تصدير\" is not shown.");
        softly.assertAll();
    }

    @Test(priority = 2, groups = {"inventory", SCREEN},
            description = "Default filters: the current month, \"نوع الفرق\" = الكل, \"حالة المعالجة\" = لم تتم, the other filters empty")
    public void defaultFiltersAreCurrentMonthAndNotProcessed() {
        YearMonth month = YearMonth.now();
        Map<String, String> filters = page.filterValues();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.fromDate(), month.atDay(1).toString(), "\"من تاريخ\".");
        softly.assertEquals(page.toDate(), month.atEndOfMonth().toString(), "\"إلى تاريخ\".");
        softly.assertEquals(filters.get("differenceType"), ALL, "\"نوع الفرق\".");
        softly.assertEquals(filters.get("differenceStatus"), NOT_PROCESSED, "\"حالة المعالجة\".");
        for (String empty : List.of("receiptCode", "reasonSearch")) {
            softly.assertEquals(filters.get(empty), "", "Filter " + empty + " is not empty.");
        }
        softly.assertAll();
    }

    // =====================================================================
    // Search and filters
    // =====================================================================

    @Test(priority = 3, groups = {"inventory", SCREEN},
            description = "\"بحث\" asks the server for the differences and it answers 2xx")
    public void searchCallsTheDifferencesApi() {
        List<String> calls = page.search();
        assertTrue(calls.stream().anyMatch(c -> isSearchCall(c) && c.matches("(?s).* -> 2\\d\\d .*")),
                "No successful " + API_PATH + " call: " + calls);
    }

    @Test(priority = 4, groups = {"inventory", SCREEN, "filter"},
            description = "\"بحث\" sends the filters shown (random each run): the period, \"نوع الفرق\" (1 عجز / 2 زيادة), \"حالة المعالجة\" (1 لم تتم / 2 تمت / 3 مُغلق يدوياً) and \"رقم إذن الاستلام\"")
    public void searchSendsTheFilters() {
        LocalDate to = LocalDate.now().minusDays(random.nextInt(30));
        LocalDate from = to.minusDays(1 + random.nextInt(365));
        String type = pick(List.of(SHORTAGE, EXCESS), "\"نوع الفرق\"");
        String status = pick(List.of(NOT_PROCESSED, PROCESSED, CLOSED_MANUALLY), "\"حالة المعالجة\"");
        List<Map<String, Object>> all = apiRowsOfTheYear();
        String receipt = all.isEmpty() ? "INTREC"
                : pick(all.stream().map(r -> text(r.get("receiptCode"))).distinct().toList(), "receipt");
        log.info("Period {} → {}", from, to);
        page.setPeriod(from, to);
        page.selectDifferenceType(type);
        page.selectProcessingStatus(status);
        page.setReceiptCode(receipt);
        Map<String, Object> body = page.searchRequestBody();
        int typeCode = TYPE_BY_CODE.entrySet().stream().filter(e -> e.getValue().equals(type)).findFirst().orElseThrow().getKey();
        int statusCode = STATUS_BY_CODE.entrySet().stream().filter(e -> e.getValue().equals(status)).findFirst().orElseThrow().getKey();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(body.isEmpty(), "The request of \"بحث\" was not seen.");
        softly.assertEquals(text(body.get("fromDate")), from.toString(), "fromDate");
        softly.assertEquals(text(body.get("toDate")), to.toString(), "toDate");
        softly.assertEquals(text(body.get("differenceType")), String.valueOf(typeCode), "differenceType (" + type + ")");
        softly.assertEquals(text(body.get("differenceStatus")), String.valueOf(statusCode), "differenceStatus (" + status + ")");
        softly.assertEquals(text(body.get("receiptCode")), receipt, "receiptCode");
        softly.assertAll();
    }

    @Test(priority = 5, groups = {"inventory", SCREEN, "filter"},
            description = "The grid shows exactly the API rows of the same filter (receipt, item, quantities, type, status, document)")
    public void gridMatchesApi() {
        searchWholeYear();
        List<String> grid = page.rows().stream().map(TransferDifferencesTest::gridKey).sorted().toList();
        List<String> api = apiRowsOfTheYear().stream().map(TransferDifferencesTest::apiKey).sorted().toList();
        if (api.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        assertEquals(grid, api, "Grid rows ≠ API rows (" + grid.size() + " / " + api.size() + ").");
    }

    @Test(priority = 6, groups = {"inventory", SCREEN, "filter"},
            description = "\"نوع الفرق\" = عجز shows shortages only; = زيادة shows excesses only")
    public void differenceTypeFilterShowsOnlyThatType() {
        SoftAssert softly = new SoftAssert();
        for (String type : List.of(SHORTAGE, EXCESS)) {
            page.setPeriod(yearAgo(), LocalDate.now());
            page.selectProcessingStatus(ALL);
            page.selectDifferenceType(type);
            page.search();
            List<String> types = page.column("differenceType");
            softly.assertTrue(types.stream().allMatch(type::equals), "Filter [" + type + "] shows " + types);
        }
        softly.assertAll();
    }

    @DataProvider(name = "processingStatuses")
    public Object[][] processingStatuses() {
        return new Object[][]{{NOT_PROCESSED, 1}, {PROCESSED, 2}, {CLOSED_MANUALLY, 3}};
    }

    @Test(priority = 7, groups = {"inventory", SCREEN, "filter"}, dataProvider = "processingStatuses",
            description = "\"حالة المعالجة\" shows only the rows of that status, as many as the API has")
    public void processingStatusFilterShowsOnlyThatStatus(String status, int code) {
        searchWholeYear(status);
        List<String> shown = page.column("differenceStatus");
        int expected = page.apiDifferences(yearAgo(), LocalDate.now(), Map.of("differenceStatus", code)).rows().size();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(shown.stream().allMatch(status::equals), "Filter [" + status + "] shows " + shown);
        softly.assertEquals(shown.size(), expected, "Rows of [" + status + "] (API: " + expected + ").");
        softly.assertAll();
    }

    @Test(priority = 8, groups = {"inventory", SCREEN, "filter"},
            description = "\"رقم إذن الاستلام\" (a random receipt each run): the whole number shows that receipt's lines only; a random end of the number finds it too")
    public void receiptCodeFilterShowsOnlyThatReceipt() {
        List<Map<String, Object>> all = apiRowsOfTheYear();
        if (all.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        List<String> receipts = all.stream().map(r -> text(r.get("receiptCode"))).distinct().toList();
        String receipt = pick(receipts, "receipt");
        long lines = all.stream().filter(r -> receipt.equals(text(r.get("receiptCode")))).count();

        SoftAssert softly = new SoftAssert();
        page.setPeriod(yearAgo(), LocalDate.now());
        page.selectProcessingStatus(ALL);
        page.setReceiptCode(receipt);
        page.search();
        List<String> codes = page.column("receiptCode");
        softly.assertEquals(codes.size(), (int) lines, "Lines of receipt " + receipt);
        softly.assertTrue(codes.stream().allMatch(receipt::equals), "Receipt filter [" + receipt + "] shows " + codes);

        int length = 4 + random.nextInt(Math.max(1, receipt.length() - 4));   // 4 .. whole length − 1
        String part = receipt.substring(receipt.length() - Math.min(length, receipt.length() - 1));
        log.info("Part of {} searched: [{}]", receipt, part);
        page.setReceiptCode(part);
        page.search();
        List<String> partCodes = page.column("receiptCode");
        softly.assertTrue(partCodes.contains(receipt), "Part [" + part + "] does not find " + receipt + ": " + partCodes);
        softly.assertTrue(partCodes.stream().allMatch(c -> c.contains(part)), "Part [" + part + "] shows " + partCodes);
        softly.assertAll();
    }

    @Test(priority = 9, groups = {"inventory", SCREEN, "filter"},
            description = "\"المخزن المحوِّل\" / \"المخزن المستلم\" show only the rows of that warehouse")
    public void warehouseFiltersShowOnlyThatWarehouse() {
        searchWholeYear();
        List<Map<String, String>> rows = page.rows();
        if (rows.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        SoftAssert softly = new SoftAssert();
        for (String column : List.of("sourceWarehouseName", "destinationWarehouseName")) {
            String shown = pick(rows, "row for " + column).get(column);   // "الفرع / المخزن"
            String warehouse = shown.substring(shown.lastIndexOf('/') + 1).trim();
            openScreenAgain();
            page.setPeriod(yearAgo(), LocalDate.now());
            page.selectProcessingStatus(ALL);
            if (column.startsWith("source")) {
                page.selectSourceWarehouse(warehouse);
            } else {
                page.selectDestinationWarehouse(warehouse);
            }
            page.search();
            List<String> values = page.column(column);
            softly.assertFalse(values.isEmpty(), column + " = " + warehouse + " shows no row.");
            softly.assertTrue(values.stream().allMatch(v -> v.trim().endsWith("/ " + warehouse) || v.trim().endsWith(warehouse)),
                    column + " = " + warehouse + " shows " + values);
        }
        softly.assertAll();
    }

    /** "receiptCode | itemCode" of a grid row. */
    private static String lineOf(Map<String, String> row) {
        return row.get("receiptCode") + " | " + itemCodeOf(row.get("itemName"));
    }

    /** Periods of {@link #periodShowsExactlyTheReceiptsInsideIt}; D = a random receipt date of the last year. */
    private static final String PERIOD_D = "D → D";
    private static final String PERIOD_AFTER_D = "D + 1 → today";
    private static final String PERIOD_BEFORE_D = "one year ago → D − 1";
    /** Asked for on 2026-12-10 18:05: the two days of the receipts made on 2026-12-09 and 2026-12-10. */
    private static final String PERIOD_FIXED = "2026-12-09 → 2026-12-10";

    /**
     * One run per period, so each period is checked in its own browser (BaseTest opens a new browser
     * and logs in before every run, also for every row of a DataProvider).
     */
    @DataProvider(name = "periods")
    public Object[][] periods() {
        return new Object[][]{{PERIOD_D}, {PERIOD_AFTER_D}, {PERIOD_BEFORE_D}, {PERIOD_FIXED}};
    }

    /**
     * {from, to} of {@code period}. D is picked only among the receipt days that give the period
     * receipts to show: for "D + 1 → today" every receipt day but the last (a later receipt day is in
     * the period), for "one year ago → D − 1" every receipt day but the first (an earlier one is in it).
     * Run 2026-12-10 18:12: D was picked among all days, came out as 2026-12-10 (today, the last
     * receipt day) and "D + 1 → today" was 2026-12-11 → 2026-12-10, so the run was skipped; and
     * "one year ago → D − 1" with D = the first receipt day had no receipt, so it passed with 0 = 0.
     * Skips only when the receipts are all on one day (then no such D exists).
     */
    private LocalDate[] resolvePeriod(String period) {
        if (PERIOD_FIXED.equals(period)) {
            return new LocalDate[]{LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 10)};
        }
        List<LocalDate> days = apiRowsOfTheYear().stream()
                .map(r -> LocalDate.parse(text(r.get("receiptDate")).substring(0, 10))).distinct().sorted().toList();
        if (days.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        log.info("Receipt dates of the last year: {}", days);
        List<LocalDate> candidates = switch (period) {
            case PERIOD_D -> days;
            case PERIOD_AFTER_D -> days.subList(0, days.size() - 1);       // a later receipt day exists
            case PERIOD_BEFORE_D -> days.subList(1, days.size());          // an earlier receipt day exists
            default -> throw new IllegalArgumentException("Unknown period " + period);
        };
        if (candidates.isEmpty()) {
            throw new SkipException("Period " + period + " needs receipts on two different days; the last year has "
                    + "receipts on " + days + " only.");
        }
        LocalDate day = pick(candidates, "receipt date D for " + period);
        LocalDate[] range = switch (period) {
            case PERIOD_D -> new LocalDate[]{day, day};
            case PERIOD_AFTER_D -> new LocalDate[]{day.plusDays(1), LocalDate.now()};
            default -> new LocalDate[]{yearAgo(), day.minusDays(1)};
        };
        return range;
    }

    /**
     * Reviewed 2026-12-10 17:58: the old case searched one day and only checked that every row shown
     * had that date, so a grid missing receipts of that day still passed and both ends of the period
     * were never tested. The rows expected in the period are worked out from the API rows around it by
     * their receipt date (not by the server's date filter), and the grid must show exactly them.
     * Since 2026-12-10 18:05 each period is a run of its own (own browser), and 2026-12-09 → 2026-12-10
     * is one of them.
     */
    @Test(priority = 10, groups = {"inventory", SCREEN, "filter"}, dataProvider = "periods",
            description = "The period shows exactly the receipts dated inside it, both ends included (one browser per period)")
    public void periodShowsExactlyTheReceiptsInsideIt(String period) {
        LocalDate[] range = resolvePeriod(period);
        LocalDate from = range[0];
        LocalDate to = range[1];
        String where = "Period " + period + " (" + from + " → " + to + ")";
        log.info("{}", where);

        // Expected: API rows of a window wider than the period, kept by their receipt date.
        LocalDate windowFrom = from.isBefore(yearAgo()) ? from.minusDays(1) : yearAgo();
        LocalDate windowTo = to.isAfter(LocalDate.now()) ? to.plusDays(1) : LocalDate.now();
        List<String> expected = page.apiDifferences(windowFrom, windowTo, Map.of()).rows().stream()
                .filter(r -> {
                    LocalDate date = LocalDate.parse(text(r.get("receiptDate")).substring(0, 10));
                    return !date.isBefore(from) && !date.isAfter(to);
                })
                .map(r -> text(r.get("receiptCode")) + " | " + text(r.get("itemCode")))
                .sorted().toList();

        page.selectProcessingStatus(ALL);
        page.setPeriod(from, to);
        page.search();
        List<Map<String, String>> rows = page.rows();
        List<String> shown = rows.stream().map(TransferDifferencesTest::lineOf).sorted().toList();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.fromDate(), from.toString(), where + ": \"من تاريخ\" shown");
        softly.assertEquals(page.toDate(), to.toString(), where + ": \"إلى تاريخ\" shown");
        softly.assertEquals(shown, expected, where + ": rows shown vs the receipts dated inside it ("
                + shown.size() + " / " + expected.size() + ")");
        List<String> outside = rows.stream().map(r -> r.get("receiptDate"))
                .filter(d -> d == null || d.length() < 10
                        || LocalDate.parse(d.substring(0, 10)).isBefore(from) || LocalDate.parse(d.substring(0, 10)).isAfter(to))
                .toList();
        softly.assertEquals(outside, List.of(), where + ": rows dated outside it");
        Summary summary = page.summary();
        softly.assertTrue(summary != null && summary.lines() == expected.size(),
                where + ": \"عدد السطور\" " + (summary == null ? "not shown" : summary.lines()) + " vs " + expected.size());
        softly.assertAll();
    }

    @Test(priority = 11, groups = {"inventory", SCREEN, "filter"},
            description = "A period without receipts (ten years ago) shows no row and a summary of zeros")
    public void periodWithoutReceiptsShowsNoRow() {
        LocalDate emptyFrom = LocalDate.now().minusYears(10);
        page.selectProcessingStatus(ALL);
        page.setPeriod(emptyFrom, emptyFrom.plusDays(1));
        page.search();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.rowCount(), 0, "Rows in " + emptyFrom + " → " + emptyFrom.plusDays(1) + ".");
        Summary summary = page.summary();
        softly.assertNotNull(summary, "The summary line is not shown for an empty period.");
        if (summary != null) {
            softly.assertEquals(summary.lines(), 0, "\"عدد السطور\" of an empty period.");
            softly.assertEquals(summary.shortage().signum(), 0, "\"إجمالي العجز\" of an empty period.");
            softly.assertEquals(summary.excess().signum(), 0, "\"إجمالي الزيادة\" of an empty period.");
            softly.assertEquals(summary.value().signum(), 0, "\"قيمة الفروقات\" of an empty period.");
        }
        softly.assertAll();
    }

    /**
     * QC 2026-12-10: "من تاريخ" 2026-12-31 and "إلى تاريخ" 2026-12-01 are sent as they are and the grid
     * is simply empty, without a message. *Needs confirmation*: the expected rule is a message (or no search).
     */
    @Test(priority = 12, groups = {"inventory", SCREEN, "validation"},
            description = "\"من تاريخ\" after \"إلى تاريخ\" is refused with a message, and no search is sent (needs confirmation)")
    public void fromDateAfterToDateIsRefused() {
        LocalDate today = LocalDate.now();
        page.setPeriod(today, today.minusDays(30));
        List<String> calls = page.search();
        String toast = page.waitForToast(java.time.Duration.ofSeconds(3));
        boolean searched = calls.stream().anyMatch(TransferDifferencesPage::isSearchCall);
        assertTrue(!searched || toast != null,
                "A period from " + today + " to " + today.minusDays(30) + " was searched without any message: " + calls);
    }

    // =====================================================================
    // Calculations
    // =====================================================================

    @Test(priority = 13, groups = {"inventory", SCREEN, "calculation"},
            description = "Summary: عدد السطور = rows; إجمالي العجز / الزيادة = sums of the differences of each type; قيمة الفروقات = sum of the values")
    public void summaryMatchesTheRows() {
        searchWholeYear();
        List<Map<String, String>> rows = page.rows();
        Summary summary = page.summary();
        assertNotNull(summary, "The summary line is not shown.");
        BigDecimal shortage = BigDecimal.ZERO;
        BigDecimal excess = BigDecimal.ZERO;
        BigDecimal value = BigDecimal.ZERO;
        for (Map<String, String> row : rows) {
            BigDecimal difference = number(row.get("differenceQty")).abs();
            if (SHORTAGE.equals(row.get("differenceType"))) {
                shortage = shortage.add(difference);
            } else if (EXCESS.equals(row.get("differenceType"))) {
                excess = excess.add(difference);
            }
            value = value.add(number(row.get("differenceValue")).abs());
        }
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(summary.lines(), rows.size(), "\"عدد السطور\".");
        softly.assertEquals(summary.shortage().abs().compareTo(shortage), 0, "\"إجمالي العجز\" " + summary.shortage() + " ≠ " + shortage);
        softly.assertEquals(summary.excess().abs().compareTo(excess), 0, "\"إجمالي الزيادة\" " + summary.excess() + " ≠ " + excess);
        softly.assertEquals(summary.value().abs().setScale(2, RoundingMode.HALF_UP), value.setScale(2, RoundingMode.HALF_UP),
                "\"قيمة الفروقات\" " + summary.value() + " ≠ " + value);
        softly.assertAll();
    }

    @Test(priority = 14, groups = {"inventory", SCREEN, "calculation"},
            description = "Summary = the API totals of the same filter (totalCount, shortageQty, excessQty, differenceValue)")
    public void summaryMatchesApiTotals() {
        searchWholeYear();
        Summary summary = page.summary();
        assertNotNull(summary, "The summary line is not shown.");
        Differences api = page.apiDifferences(yearAgo(), LocalDate.now(), Map.of());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(summary.lines(), api.totalCount(), "\"عدد السطور\" vs totalCount");
        softly.assertEquals(summary.shortage().compareTo(number(api.totals().get("shortageQty"))), 0,
                "\"إجمالي العجز\" " + summary.shortage() + " vs " + api.totals().get("shortageQty"));
        softly.assertEquals(summary.excess().compareTo(number(api.totals().get("excessQty"))), 0,
                "\"إجمالي الزيادة\" " + summary.excess() + " vs " + api.totals().get("excessQty"));
        softly.assertEquals(summary.value().setScale(2, RoundingMode.HALF_UP),
                number(api.totals().get("differenceValue")).setScale(2, RoundingMode.HALF_UP),
                "\"قيمة الفروقات\" " + summary.value() + " vs " + api.totals().get("differenceValue"));
        softly.assertAll();
    }

    @Test(priority = 15, groups = {"inventory", SCREEN, "calculation"},
            description = "The totals row under the grid = the sums of المحول, المستلم, الفرق and قيمة الفرق of the rows")
    public void totalsRowMatchesTheRows() {
        searchWholeYear();
        List<Map<String, String>> rows = page.rows();
        if (rows.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        Map<String, String> totals = page.totalsRow();
        SoftAssert softly = new SoftAssert();
        for (String column : TOTAL_COLUMNS) {
            BigDecimal sum = rows.stream().map(r -> number(r.get(column)).abs()).reduce(BigDecimal.ZERO, BigDecimal::add);
            softly.assertTrue(totals.containsKey(column), "The totals row has no " + column + ": " + totals);
            if (totals.containsKey(column)) {
                softly.assertEquals(number(totals.get(column)).abs().setScale(2, RoundingMode.HALF_UP),
                        sum.setScale(2, RoundingMode.HALF_UP), "Total of " + column + " [" + totals.get(column) + "]");
            }
        }
        softly.assertAll();
    }

    /**
     * QC 2026-12-10: "التكلفة" and "قيمة الفرق" show 10.507327744, and the summary "قيمة الفروقات
     * 281.014655488", while the totals row shows 281.01. *Needs confirmation* of the rule (2 decimals).
     */
    @Test(priority = 16, groups = {"inventory", SCREEN, "calculation"},
            description = "Amounts (التكلفة، قيمة الفرق، قيمة الفروقات in the summary) are shown with at most 2 decimals (needs confirmation)")
    public void amountsAreShownWithTwoDecimals() {
        searchWholeYear();
        List<Map<String, String>> rows = page.rows();
        List<String> tooLong = new ArrayList<>();
        Map<String, Integer> perColumn = new java.util.LinkedHashMap<>();
        for (Map<String, String> row : rows) {
            for (String column : List.of("costPrice", "differenceValue")) {
                String shown = row.get(column);
                if (shown != null && shown.matches(".*\\.\\d{3,}.*")) {
                    String header = GRID_HEADERS.get(column);
                    perColumn.merge(header, 1, Integer::sum);
                    tooLong.add(row.get("receiptCode") + " / " + row.get("itemName") + " – \"" + header + "\" = " + shown
                            + " (with 2 decimals: " + number(shown).setScale(2, RoundingMode.HALF_UP).toPlainString() + ")");
                }
            }
        }
        String summary = page.summaryText();
        java.util.regex.Matcher value = java.util.regex.Pattern.compile("قيمة الفروقات\\s*([-\\d,]*\\.\\d{3,})").matcher(
                summary == null ? "" : summary);
        if (value.find()) {
            perColumn.merge("الملخص: قيمة الفروقات", 1, Integer::sum);
            tooLong.add("Summary – \"قيمة الفروقات\" = " + value.group(1) + " (with 2 decimals: "
                    + number(value.group(1)).setScale(2, RoundingMode.HALF_UP).toPlainString() + "; totals row: "
                    + page.totalsRow().getOrDefault("differenceValue", "not shown") + ")");
        }
        tooLong.forEach(line -> log.warn("More than 2 decimals: {}", line));

        // The report shows the message only: say how many, where, and give examples (TestNG's list
        // compare printed just "lists don't have the same size expected [0] but found [11]").
        int examples = 5;
        StringBuilder message = new StringBuilder()
                .append(tooLong.size()).append(" amount(s) shown with more than 2 decimals, in ")
                .append(rows.size()).append(" rows; by column: ").append(perColumn).append(".\nExamples:");
        tooLong.stream().limit(examples).forEach(line -> message.append("\n  • ").append(line));
        if (tooLong.size() > examples) {
            message.append("\n  … and ").append(tooLong.size() - examples).append(" more (every one is in the log).");
        }
        assertTrue(tooLong.isEmpty(), message.toString());
    }

    @Test(priority = 17, groups = {"inventory", SCREEN, "calculation"},
            description = "Every row: الفرق = |المستلم − المحول|, its type follows the sign, قيمة الفرق = الفرق × التكلفة")
    public void rowDifferenceTypeAndValueAreConsistent() {
        searchWholeYear();
        List<Map<String, String>> rows = page.rows();
        if (rows.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        SoftAssert softly = new SoftAssert();
        for (Map<String, String> row : rows) {
            BigDecimal transferred = number(row.get("transferredQty"));
            BigDecimal received = number(row.get("receivedQty"));
            BigDecimal difference = number(row.get("differenceQty"));
            BigDecimal cost = number(row.get("costPrice"));
            String receipt = row.get("receiptCode") + " / " + row.get("itemName");
            softly.assertEquals(difference.abs().compareTo(received.subtract(transferred).abs()), 0,
                    receipt + ": الفرق " + difference + " vs المستلم " + received + " − المحول " + transferred);
            String expectedType = received.compareTo(transferred) < 0 ? SHORTAGE : EXCESS;
            softly.assertEquals(row.get("differenceType"), expectedType, receipt + ": نوع الفرق");
            softly.assertEquals(number(row.get("differenceValue")).abs().setScale(2, RoundingMode.HALF_UP),
                    difference.abs().multiply(cost).setScale(2, RoundingMode.HALF_UP), receipt + ": قيمة الفرق");
        }
        softly.assertAll();
    }

    @Test(priority = 18, groups = {"inventory", SCREEN},
            description = "\"مستند المعالجة المنتظر\": the processing document when there is one, else تحويل عكسي for عجز and تحويل إضافي for زيادة")
    public void expectedDocumentFollowsTheDifferenceType() {
        searchWholeYear();
        List<Map<String, String>> rows = page.rows();
        if (rows.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        Map<String, String> documents = new java.util.HashMap<>();
        for (Map<String, Object> api : apiRowsOfTheYear()) {
            documents.put(text(api.get("receiptCode")) + "|" + text(api.get("itemCode")), expectedDocumentText(api));
        }
        SoftAssert softly = new SoftAssert();
        for (Map<String, String> row : rows) {
            String key = row.get("receiptCode") + "|" + itemCodeOf(row.get("itemName"));
            String shown = row.get("processingShipmentCode");
            if (shown.equals(REVERSE_TRANSFER) || shown.equals(ADDITIONAL_TRANSFER)) {
                softly.assertEquals(shown, SHORTAGE.equals(row.get("differenceType")) ? REVERSE_TRANSFER : ADDITIONAL_TRANSFER,
                        key + ": \"مستند المعالجة المنتظر\" of a " + row.get("differenceType"));
            }
            softly.assertEquals(shown, documents.get(key), key + ": \"مستند المعالجة المنتظر\" vs the API");
        }
        softly.assertAll();
    }

    // =====================================================================
    // Selection
    // =====================================================================

    @Test(priority = 19, groups = {"inventory", SCREEN, "validation"},
            description = "\"إنشاء مستندات المعالجة (مسودة)\" is disabled while no row is ticked")
    public void createDocumentsIsDisabledWithoutSelection() {
        searchWholeYear();
        assertFalse(page.isCreateDocumentsEnabled(), "\"إنشاء مستندات المعالجة\" is enabled without a ticked row.");
    }

    @Test(priority = 20, groups = {"inventory", SCREEN, "validation"},
            description = "Only the rows the API allows to process (canProcess) can be ticked: not a row with a processing document, not a processed row")
    public void onlyProcessableRowsCanBeTicked() {
        List<Map<String, Object>> api = apiRowsOfTheYear();
        if (api.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        searchWholeYear();
        SoftAssert softly = new SoftAssert();
        for (Map<String, Object> row : api) {
            String receipt = text(row.get("receiptCode"));
            String item = text(row.get("itemCode"));
            int index = page.rowIndexOf(receipt, item);
            softly.assertTrue(index >= 0, receipt + " / " + item + " is not in the grid.");
            if (index >= 0) {
                boolean canProcess = Boolean.TRUE.equals(row.get("canProcess"));
                softly.assertEquals(page.isRowTickable(index), canProcess, receipt + " / " + item
                        + " (status " + row.get("differenceStatus") + ", document " + row.get("processingShipmentCode")
                        + "): check box enabled");
            }
        }
        softly.assertAll();
    }

    /**
     * row-index of a random row the API allows to process ("لم تتم", {@code canProcess}), in the grid
     * searched for the last year and "لم تتم"; skips when there is none.
     */
    private int randomTickableRow() {
        List<Map<String, Object>> candidates = page.apiDifferences(yearAgo(), LocalDate.now(), Map.of("differenceStatus", 1))
                .rows().stream().filter(r -> Boolean.TRUE.equals(r.get("canProcess"))).toList();
        if (candidates.isEmpty()) {
            throw new SkipException("No unprocessed transfer difference that can be ticked in the last year.");
        }
        Map<String, Object> chosen = pick(candidates, "row to tick");
        String receipt = text(chosen.get("receiptCode"));
        String item = text(chosen.get("itemCode"));
        int row = page.rowIndexOf(receipt, item);
        assertTrue(row >= 0, receipt + " / " + item + " is not in the grid.");
        return row;
    }

    @Test(priority = 21, groups = {"inventory", SCREEN},
            description = "Ticking a row that can be processed enables \"إنشاء مستندات المعالجة (مسودة)\"")
    public void tickingARowEnablesCreateDocuments() {
        searchWholeYear(NOT_PROCESSED);
        int row = randomTickableRow();
        page.tickRow(row);
        assertTrue(page.isCreateDocumentsEnabled(), "\"إنشاء مستندات المعالجة\" stayed disabled after ticking row " + row + ".");
    }

    @Test(priority = 22, groups = {"inventory", SCREEN},
            description = "Unticking the last ticked row disables \"إنشاء مستندات المعالجة (مسودة)\" again")
    public void untickingEveryRowDisablesCreateDocuments() {
        searchWholeYear(NOT_PROCESSED);
        int row = randomTickableRow();
        page.tickRow(row);
        assertTrue(page.isCreateDocumentsEnabled(), "Not enabled after ticking row " + row + ".");
        page.untickRow(row);
        assertFalse(page.isCreateDocumentsEnabled(), "Still enabled after unticking row " + row + ".");
    }

    // =====================================================================
    // Export
    // =====================================================================

    @Test(priority = 23, groups = {"inventory", SCREEN, "export"},
            description = "\"تصدير\" saves an .xlsx with the grid headers on row 2 and one row per grid row, in the grid order")
    public void exportSavesTheGridRows() {
        searchWholeYear();
        List<Map<String, String>> rows = page.rows();
        Path xlsx = page.exportToExcel();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(xlsx.getFileName().toString(), EXPORT_FILE, "File name of the export.");
        softly.assertTrue(Downloads.fileStartsWith(xlsx, "PK"), xlsx + " is not an .xlsx file.");
        List<String> headers = Downloads.xlsxHeaders(xlsx, EXPORT_HEADER_ROW);
        for (String header : GRID_HEADERS.values()) {
            softly.assertTrue(headers.contains(header), "Export header [" + header + "] missing: " + headers);
        }
        softly.assertEquals(Downloads.xlsxRowCount(xlsx) - EXPORT_HEADER_ROW, rows.size(), "Data rows of the export.");
        String text = Downloads.xlsxText(xlsx);
        for (Map<String, String> row : rows) {
            softly.assertTrue(text.contains(row.get("receiptCode")) && text.contains(row.get("itemName")),
                    "The export does not have " + row.get("receiptCode") + " / " + row.get("itemName"));
        }
        softly.assertAll();
    }

    /**
     * QC 2026-12-10: the export writes "حالة المعالجة" as its code (1) and "الفرق" of an excess as −1,
     * while the grid shows "لم تتم" and 1; it also writes "false" in the check box column and the title
     * "تصدير الاصناف". This case checks the values the grid shows.
     */
    @Test(priority = 24, groups = {"inventory", SCREEN, "export"},
            description = "Each exported row shows what the grid shows: الفرق, نوع الفرق, حالة المعالجة, مستند المعالجة المنتظر")
    public void exportShowsTheValuesOfTheGrid() {
        searchWholeYear();
        List<Map<String, String>> rows = page.rows();
        if (rows.isEmpty()) {
            throw new SkipException("No transfer difference in the last year.");
        }
        Path xlsx = page.exportToExcel();
        Map<String, String> headerCells = exportRow(xlsx, EXPORT_HEADER_ROW);
        Map<String, String> columnOf = new java.util.HashMap<>();
        headerCells.forEach((letter, header) -> columnOf.put(header, letter));
        SoftAssert softly = new SoftAssert();
        for (int i = 0; i < rows.size(); i++) {
            Map<String, String> grid = rows.get(i);
            Map<String, String> cells = exportRow(xlsx, EXPORT_HEADER_ROW + 1 + i);
            String where = "Export row " + (i + 1) + " (" + grid.get("receiptCode") + " / " + grid.get("itemName") + ")";
            for (String column : List.of("receiptCode", "itemName", "differenceQty", "differenceType", "differenceStatus",
                    "processingShipmentCode")) {
                String letter = columnOf.get(GRID_HEADERS.get(column));
                if (letter == null) {
                    softly.fail("The export has no column " + GRID_HEADERS.get(column));
                    continue;
                }
                String exported = Objects.toString(cells.get(letter), "").trim();
                String shown = grid.get(column).trim();
                boolean same = column.equals("differenceQty")
                        ? number(exported).compareTo(number(shown)) == 0 : exported.equals(shown);
                softly.assertTrue(same, where + " – " + GRID_HEADERS.get(column) + ": [" + exported + "] vs grid [" + shown + "]");
            }
        }
        softly.assertAll();
    }

    // =====================================================================
    // Creating the processing documents
    // =====================================================================

    @Test(priority = 30, groups = {"inventory", SCREEN, "create"},
            description = "A shortage → \"إنشاء مستندات المعالجة\": a Draft تحويل عكسي of the receipt line, shown on the row with its reason; then the Draft is approved: the row becomes تمت and the shortage goes back to the sending warehouse")
    public void userCanCreateProcessingDraftForAShortage() {
        createProcessingDraft(1, REVERSE_KIND, "تحويل عكسي لعجز", PINNED_SHORTAGE_RECEIPT, PINNED_SHORTAGE_ITEM, true);
    }

    @Test(priority = 31, groups = {"inventory", SCREEN, "create"},
            description = "An excess → \"إنشاء مستندات المعالجة\": a Draft تحويل إضافي of the receipt line, shown on the row with its reason; then the Draft is approved: the row becomes تمت and the excess is taken out of the sending warehouse")
    public void userCanCreateProcessingDraftForAnExcess() {
        createProcessingDraft(2, ADDITIONAL_KIND, "تحويل إضافي", PINNED_EXCESS_RECEIPT, PINNED_EXCESS_ITEM, true);
    }

    /**
     * Processes one unprocessed row of type {@code differenceType} (1 عجز / 2 زيادة) with a reason, then
     * checks the toast, the API answer, the row, the processing document ({@code GET ShipmentV/<id>})
     * and "بحث في سبب المعالجة". The Draft is left in QC (QC 2026-12-10: IT2612T92-000023 from
     * INTREC2612T102-000004).
     */
    private void createProcessingDraft(int differenceType, int expectedKind, String notePrefix,
                                       String pinnedReceipt, String pinnedItem, boolean approve) {
        Map<String, Object> target = pinnedReceipt != null
                ? pinnedRow(differenceType, pinnedReceipt, pinnedItem)
                : apiRowsOfTheYear().stream()
                .filter(r -> intOf(r, "differenceType") == differenceType && intOf(r, "differenceStatus") == 1
                        && Boolean.TRUE.equals(r.get("canProcess")))
                .collect(java.util.stream.Collectors.collectingAndThen(java.util.stream.Collectors.toList(), candidates -> {
                    if (candidates.isEmpty()) {
                        throw new SkipException("No unprocessed " + TYPE_BY_CODE.get(differenceType)
                                + " that can be processed in the last year (run TransferReceiptTest to make some).");
                    }
                    return pick(candidates, TYPE_BY_CODE.get(differenceType) + " to process");
                }));
        String receipt = text(target.get("receiptCode"));
        String item = text(target.get("itemCode"));
        LocalDate day = LocalDate.parse(text(target.get("receiptDate")).substring(0, 10));
        String reason = "أتمتة فروقات التحويلات " + LocalDateTime.now().format(STAMP);
        log.info("Processing {} / {} ({}) with reason [{}]", receipt, item, TYPE_BY_CODE.get(differenceType), reason);

        page.setPeriod(day, day);
        page.selectProcessingStatus(NOT_PROCESSED);
        page.setReceiptCode(receipt);
        page.search();
        int row = page.rowIndexOf(receipt, item);
        assertTrue(row >= 0, receipt + " / " + item + " is not in the grid.");
        assertTrue(page.isRowTickable(row), receipt + " / " + item + " cannot be ticked although the API allows it.");
        page.setReason(row, reason);
        page.tickRow(row);
        CreateOutcome outcome = page.createDocuments();

        SoftAssert softly = new SoftAssert();
        softly.assertTrue(outcome.isSuccess(), "No success toast: [" + outcome.toast() + "]");
        softly.assertTrue(outcome.toast() != null && outcome.toast().contains("1 مستند معالجة بحالة مسودة"),
                "Toast [" + outcome.toast() + "]");
        softly.assertTrue(outcome.apiCalls().stream().anyMatch(c -> c.contains(PROCESS_API_PATH) && c.matches("(?s).* -> 2\\d\\d .*")),
                "No successful " + PROCESS_API_PATH + " call: " + outcome.apiCalls());
        softly.assertEquals(outcome.codes().size(), 1, "Documents named by the toast: " + outcome.codes());
        String code = outcome.codes().isEmpty() ? "" : outcome.codes().get(0);

        // The row after the new search: the document, the reason, still "لم تتم", not tickable.
        int after = page.rowIndexOf(receipt, item);
        softly.assertTrue(after >= 0, receipt + " / " + item + " left the grid after processing (it is still \"لم تتم\").");
        if (after >= 0) {
            Map<String, String> shown = page.rows().stream()
                    .filter(r -> receipt.equals(r.get("receiptCode")) && item.equals(itemCodeOf(r.get("itemName"))))
                    .findFirst().orElse(Map.of());
            softly.assertEquals(shown.get("processingShipmentCode"), code, "\"مستند المعالجة المنتظر\" of the row");
            softly.assertEquals(shown.get("processingReason"), reason, "\"سبب المعالجة\" of the row");
            softly.assertEquals(shown.get("differenceStatus"), NOT_PROCESSED, "\"حالة المعالجة\" while the document is a Draft");
            softly.assertFalse(page.isRowTickable(after), "The row can be ticked again after its document was made.");
        }
        softly.assertFalse(page.isCreateDocumentsEnabled(), "\"إنشاء مستندات المعالجة\" is still enabled after the search.");

        // The API row.
        Map<String, Object> apiRow = page.apiDifferences(day, day, Map.of("receiptCode", receipt)).rows().stream()
                .filter(r -> Objects.equals(r.get("receiptDetailId"), target.get("receiptDetailId")))
                .findFirst().orElse(Map.of());
        softly.assertEquals(text(apiRow.get("processingShipmentCode")), code, "API processingShipmentCode");
        softly.assertEquals(text(apiRow.get("processingReason")), reason, "API processingReason");
        softly.assertEquals(text(apiRow.get("processingRecordStatus")), "0", "API processingRecordStatus (Draft)");
        softly.assertEquals(apiRow.get("canProcess"), Boolean.FALSE, "API canProcess");

        // The processing document.
        Integer documentId = apiRow.get("processingShipmentId") instanceof Number n ? n.intValue() : null;
        if (apiRow.get("processingShipmentId") instanceof Number id) {
            Map<String, Object> shipment = page.shipment(id.intValue());
            softly.assertEquals(text(shipment.get("code")), code, "Document code");
            softly.assertEquals(intOf(shipment, "transferKind"), expectedKind, code + ": transferKind");
            softly.assertEquals(intOf(shipment, "recordStatus"), 0, code + ": recordStatus (Draft)");
            softly.assertEquals(text(shipment.get("referenceDocument")), receipt, code + ": referenceDocument");
            softly.assertEquals(text(shipment.get("referenceShipmentId")), text(target.get("receiptId")), code + ": referenceShipmentId");
            softly.assertTrue(text(shipment.get("note")).startsWith(notePrefix) && text(shipment.get("note")).contains(receipt),
                    code + ": note [" + shipment.get("note") + "]");
            Set<String> warehouses = new HashSet<>(List.of(text(shipment.get("sourceId")), text(shipment.get("distentionId"))));
            softly.assertEquals(warehouses, new HashSet<>(List.of(text(target.get("sourceWarehouseId")),
                    text(target.get("destinationWarehouseId")))), code + ": warehouses = those of the transfer");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> lines = shipment.get("shipmentDetails") instanceof List<?> l
                    ? (List<Map<String, Object>>) l : List.of();
            softly.assertEquals(lines.size(), 1, code + ": lines");
            if (lines.size() == 1) {
                Map<String, Object> line = lines.get(0);
                softly.assertEquals(text(line.get("itemId")), text(target.get("itemId")), code + ": item");
                softly.assertEquals(text(line.get("uomId")), text(target.get("uomId")), code + ": unit");
                softly.assertEquals(number(line.get("quantity")).compareTo(number(target.get("processingQty"))), 0,
                        code + ": quantity " + line.get("quantity") + " vs processingQty " + target.get("processingQty"));
                softly.assertEquals(number(line.get("costPrice")).setScale(4, RoundingMode.HALF_UP),
                        number(target.get("costPrice")).setScale(4, RoundingMode.HALF_UP), code + ": cost");
                softly.assertEquals(text(line.get("referenceDetailId")), text(target.get("receiptDetailId")),
                        code + ": referenceDetailId");
                softly.assertEquals(text(line.get("note")), reason, code + ": line note (the reason)");
            }
        } else {
            softly.fail("The API row has no processingShipmentId: " + apiRow);
        }

        // "بحث في سبب المعالجة" finds the row by its reason.
        page.setReceiptCode("");
        page.selectProcessingStatus(ALL);
        page.setReasonSearch(reason);
        page.search();
        List<Map<String, String>> found = page.rows();
        softly.assertEquals(found.size(), 1, "Rows found by the reason [" + reason + "]");
        if (found.size() == 1) {
            softly.assertEquals(found.get(0).get("receiptCode") + "|" + itemCodeOf(found.get(0).get("itemName")),
                    receipt + "|" + item, "Row found by the reason");
        }

        if (approve) {
            if (documentId == null || code.isEmpty()) {
                softly.fail("The Draft was not made, so it was not approved.");
            } else {
                approveProcessingDocument(softly, target, documentId, code, day);
            }
        }
        softly.assertAll();
    }

    /**
     * Approves the processing document {@code code} (id {@code documentId}) in "تحويل مخزني على طلب",
     * as a user does, and checks its effects. Asked for on 2026-12-10 19:47 to follow the effect on the
     * stock by hand. Facts from QC (IT2612T92-000023, approved 2026-12-10): an approved reverse transfer
     * has recordStatus 1 and transferCycleStatus 3 ("مغلق"), and its difference row becomes "تمت".
     *
     * <p>Stock: "الكمية المتاحة" of the item in both warehouses of the transfer, before and after, is
     * written to the report. The units in transit (processingQty) come back to the SENDING warehouse
     * (it rises by exactly processingQty) and the receiving warehouse does not change, as the run of
     * 2026-12-10 19:55 showed (IT2612T93-000018: 97 → 99 / 1 → 1; direction added at 20:02). The sum
     * of both warehouses and "no warehouse goes down" are checked too.</p>
     */
    private void approveProcessingDocument(SoftAssert softly, Map<String, Object> target, int documentId, String code,
                                           LocalDate day) {
        String receipt = text(target.get("receiptCode"));
        String item = text(target.get("itemCode"));
        int itemId = intOf(target, "itemId");
        int uomId = intOf(target, "uomId");
        int from = intOf(target, "sourceWarehouseId");
        int to = intOf(target, "destinationWarehouseId");
        String fromName = text(target.get("sourceBranchName")) + " / " + text(target.get("sourceWarehouseName"));
        String toName = text(target.get("destinationBranchName")) + " / " + text(target.get("destinationWarehouseName"));
        BigDecimal toProcess = number(target.get("processingQty"));

        BigDecimal fromBefore = page.availableQty(from, itemId, uomId);
        BigDecimal toBefore = page.availableQty(to, itemId, uomId);
        log.info("STOCK BEFORE approving {} – item {} ({}): \"{}\" = {}, \"{}\" = {}", code, item,
                target.get("itemName"), fromName, fromBefore.toPlainString(), toName, toBefore.toPlainString());

        StockTransferPage transfer = new StockTransferPage(driver);
        DocumentForm form = new DocumentForm(driver, transfer.prefix());
        transfer.openDocument(documentId);
        ActionOutcome approval = performAndRecord(form, "approv", () -> {
            transfer.clickApproveOrDisapprove();
            transfer.confirmDialog();
        });
        log.info("Approval of {}: {}", code, approval);
        softly.assertFalse(approval.isRejected("approv"), code + " was not approved: " + approval);

        Map<String, Object> shipment = page.shipment(documentId);
        softly.assertEquals(intOf(shipment, "recordStatus"), 1, code + ": recordStatus after approval");
        softly.assertEquals(shipment.get("isApproved"), Boolean.TRUE, code + ": isApproved");
        boolean shortage = intOf(target, "differenceType") == 1;
        // 3 = مغلق after approval: reverse (IT2612T92-000023) and additional (IT2612T11-000051, run 2026-12-10 20:18).
        softly.assertEquals(intOf(shipment, "transferCycleStatus"), StockTransferPage.STATUS_CLOSED,
                code + ": transferCycleStatus after approval (3 = مغلق)");

        // Stock after: the approval may be booked a moment later. A shortage: the units in transit come
        // back to the sending warehouse, so the sum rises by processingQty. An excess: the extra units
        // received are taken out of the sending warehouse, so the sum falls by processingQty.
        BigDecimal sumBefore = fromBefore.add(toBefore);
        BigDecimal expectedSum = sumBefore.add(toProcess);
        BigDecimal[] after = {fromBefore, toBefore};
        becomesTrue(java.time.Duration.ofSeconds(15), () -> {
            after[0] = page.availableQty(from, itemId, uomId);
            after[1] = page.availableQty(to, itemId, uomId);
            BigDecimal change = after[0].add(after[1]).subtract(sumBefore);
            return change.compareTo(shortage ? toProcess : toProcess.negate()) == 0;
        });
        log.info("STOCK AFTER approving {} – item {} ({}): \"{}\" = {} ({}), \"{}\" = {} ({}); processed quantity {}",
                code, item, target.get("itemName"),
                fromName, after[0].toPlainString(), signed(after[0].subtract(fromBefore)),
                toName, after[1].toPlainString(), signed(after[1].subtract(toBefore)), toProcess.toPlainString());
        if (!shortage) {
            // Direction (confirmed by the run of 2026-12-10 20:18, IT2612T11-000051: "مخزن2-مص" 97 → 95,
            // "مخزن1-مأ" 5 → 5): the additional transfer takes the excess out of the SENDING warehouse;
            // the receiving warehouse does not change (it already holds what it received).
            softly.assertEquals(after[0].subtract(fromBefore).compareTo(toProcess.negate()), 0, code + ": the sending warehouse \""
                    + fromName + "\" should give the " + toProcess.toPlainString() + " extra units – "
                    + fromBefore.toPlainString() + " → " + after[0].toPlainString() + " (" + signed(after[0].subtract(fromBefore))
                    + "), expected " + fromBefore.subtract(toProcess).toPlainString());
            softly.assertEquals(after[1].compareTo(toBefore), 0, code + ": the receiving warehouse \"" + toName
                    + "\" should not change – " + toBefore.toPlainString() + " → " + after[1].toPlainString()
                    + " (" + signed(after[1].subtract(toBefore)) + ")");
        } else {
            softly.assertEquals(after[0].add(after[1]).compareTo(expectedSum), 0, code + ": stock of item " + item
                    + " in both warehouses should rise by " + toProcess.toPlainString() + " – \"" + fromName + "\" "
                    + fromBefore.toPlainString() + " → " + after[0].toPlainString() + ", \"" + toName + "\" "
                    + toBefore.toPlainString() + " → " + after[1].toPlainString());
            softly.assertTrue(after[0].compareTo(fromBefore) >= 0 && after[1].compareTo(toBefore) >= 0,
                    code + ": a warehouse went down – \"" + fromName + "\" " + signed(after[0].subtract(fromBefore))
                            + ", \"" + toName + "\" " + signed(after[1].subtract(toBefore)));
            // Direction (confirmed by the run of 2026-12-10 19:55, IT2612T93-000018: "رئيسي تكلفة الرياض"
            // 97 → 99, "مخزن1-صأ" 1 → 1): the reverse transfer gives the shortage back to the SENDING
            // warehouse; the receiving warehouse does not change.
            softly.assertEquals(after[0].subtract(fromBefore).compareTo(toProcess), 0, code + ": the sending warehouse \""
                    + fromName + "\" should get the " + toProcess.toPlainString() + " units back – "
                    + fromBefore.toPlainString() + " → " + after[0].toPlainString() + " (" + signed(after[0].subtract(fromBefore))
                    + "), expected " + fromBefore.add(toProcess).toPlainString());
            softly.assertEquals(after[1].compareTo(toBefore), 0, code + ": the receiving warehouse \"" + toName
                    + "\" should not change – " + toBefore.toPlainString() + " → " + after[1].toPlainString()
                    + " (" + signed(after[1].subtract(toBefore)) + ")");
        }

        // The difference row after the approval: "تمت", the same document, cannot be ticked.
        page.openAgain();
        page.setPeriod(day, day);
        page.selectProcessingStatus(ALL);
        page.setReceiptCode(receipt);
        page.search();
        int row = page.rowIndexOf(receipt, item);
        softly.assertTrue(row >= 0, receipt + " / " + item + " is not in the grid after the approval.");
        if (row >= 0) {
            Map<String, String> shown = page.readAllRows().get(row);
            softly.assertEquals(shown.get("differenceStatus"), PROCESSED, "\"حالة المعالجة\" after approving " + code);
            softly.assertEquals(shown.get("processingShipmentCode"), code, "\"مستند المعالجة المنتظر\" after approving " + code);
            softly.assertFalse(page.isRowTickable(row), "The row can be ticked after approving " + code);
        }
        Map<String, Object> apiRow = page.apiDifferences(day, day, Map.of("receiptCode", receipt)).rows().stream()
                .filter(r -> Objects.equals(r.get("receiptDetailId"), target.get("receiptDetailId")))
                .findFirst().orElse(Map.of());
        softly.assertEquals(text(apiRow.get("differenceStatus")), "2", "API differenceStatus after approval (2 = تمت)");
        softly.assertEquals(text(apiRow.get("processingRecordStatus")), "1", "API processingRecordStatus after approval");
        softly.assertEquals(apiRow.get("canProcess"), Boolean.FALSE, "API canProcess after approval");

        Map<String, Object> original = page.shipment(intOf(target, "transferId"));
        log.info("Transfer {} after approving {}: transferCycleStatus {} ({})", target.get("transferCode"), code,
                original.get("transferCycleStatus"),
                switch (intOf(original, "transferCycleStatus")) {
                    case StockTransferPage.STATUS_PARTLY_RECEIVED -> StockTransferPage.PARTLY_RECEIVED;
                    case StockTransferPage.STATUS_CLOSED -> StockTransferPage.CLOSED;
                    default -> "?";
                });
    }

    private static String signed(BigDecimal value) {
        return (value.signum() > 0 ? "+" : "") + value.toPlainString();
    }

    /**
     * The pinned receipt line ({@code receipt} / item {@code itemCode}). FAILS (not skips) when it is not
     * there, is not of {@code differenceType}, or cannot be processed any more, so the pinned data is
     * never silently replaced by other data.
     */
    private Map<String, Object> pinnedRow(int differenceType, String receipt, String itemCode) {
        Map<String, Object> row = apiRowsOfTheYear().stream()
                .filter(r -> receipt.equals(text(r.get("receiptCode"))) && itemCode.equals(text(r.get("itemCode"))))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Pinned line " + receipt + " / item " + itemCode
                        + " is not among the transfer differences of the last year."));
        String where = "Pinned line " + receipt + " / item " + itemCode + " (" + row.get("itemName") + ")";
        assertEquals(intOf(row, "differenceType"), differenceType, where + ": differenceType ("
                + TYPE_BY_CODE.get(intOf(row, "differenceType")) + " instead of " + TYPE_BY_CODE.get(differenceType) + ")");
        assertTrue(intOf(row, "differenceStatus") == 1 && Boolean.TRUE.equals(row.get("canProcess")),
                where + " cannot be processed any more: status " + STATUS_BY_CODE.get(intOf(row, "differenceStatus"))
                        + ", processing document " + row.get("processingShipmentCode") + " (record status "
                        + row.get("processingRecordStatus") + "). Pin another line or set the pin to null.");
        log.info("PINNED data: {} – transfer {}, transferred {}, received {}, to process {}, cost {}",
                where, row.get("transferCode"), row.get("transferredQty"), row.get("receivedQty"),
                row.get("processingQty"), row.get("costPrice"));
        return row;
    }

    /** Loads the screen again (default filters). */
    private void openScreenAgain() {
        driver.navigate().refresh();
        page.dismissInstallPrompt();
        page.waitForScreenReady();
    }
}
