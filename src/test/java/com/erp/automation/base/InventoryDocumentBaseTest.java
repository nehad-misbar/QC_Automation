package com.erp.automation.base;

import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.InventoryDocumentPage;
import com.erp.automation.pages.inventory.InventoryPage;
import com.erp.automation.ui.Downloads;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.asserts.SoftAssert;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_ADD;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_APPROVE;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_ATTACHMENTS;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_CANCEL;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_DELETE;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_EDIT;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_EXIT;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_LOG;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_MENU;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_PRINT;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_SAVE;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.ACTION_UNDO;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.APPROVED;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.CANCELLED;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.DRAFT;
import static com.erp.automation.pages.inventory.InventoryDocumentPage.MENU_EXPORT_EXCEL;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * Template for the document screens of المخزون → العمليات.
 *
 * <p>The shared tests below have no {@code @Test} here: every screen class declares the ones
 * that apply to its screen ({@code @Override @Test(...)} calling {@code super}), as the Sales
 * classes do. So each class shows ALL its tests, in its own run order, and a test that does
 * not apply to a screen (no cancel, no approval, no "جديد" …) is simply not declared there.</p>
 *
 * <p>It holds:</p>
 * <ul>
 *     <li>the tests every inventory document screen needs in the same way: menu → list, list
 *     columns and total, "جديد", required fields, empty save, row menu, double click, search,
 *     record search and navigation, pager, toolbar per status, print / Excel, transaction log,
 *     exit — and the document life cycle (create, keep lines, line total, edit, undo, delete,
 *     approve, disapprove, cancel, read-only when cancelled). They run once per screen class
 *     and appear in the report under that screen;</li>
 *     <li>the reusable steps (fill the header, add an item line, save and check the result).</li>
 * </ul>
 * <p>What a screen does not have (no "جديد", no cancel, no ⋮ menu …) makes the related test
 * SKIP with the reason, never pass silently. A subclass adds the scenarios only its screen has
 * and overrides the hooks (e.g. {@link #fillNewDocument()}) where its form needs more.</p>
 *
 * <p>Priorities: 1–19 list and navigation, 20–29 new document, 30–49 life cycle, 50–69 shared
 * checks of an opened document, 70+ the screen's own scenarios.</p>
 *
 * @param <P> the screen's page object
 */
public abstract class InventoryDocumentBaseTest<P extends InventoryDocumentPage> extends InventoryBaseTest {

    protected P page;
    protected DocumentForm form;

    // =====================================================================
    // Shared test data
    // =====================================================================

    protected static final String QUANTITY = "2";
    protected static final String COST = "10";
    protected static final String SAVE_SUCCESS_MESSAGE = "تم الحفظ بنجاح";
    protected static final String LOG_CREATED = "انشاء العملية";
    protected static final int MAX_ITEM_ATTEMPTS = 8;
    protected static final int MAX_DEPENDENT_ATTEMPTS = 5;
    protected static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final int MAX_SAVE_QUESTIONS = 3;
    private final Random random = new Random();

    // =====================================================================
    // What the subclass says about its screen
    // =====================================================================

    protected abstract P createPage();

    /** Expected toolbar per status label (observed in QC); empty = not checked. */
    protected Map<String, ToolbarRule> toolbarRules() {
        return Map.of();
    }

    /** Expected "⋮" items of a saved document (any status); empty = not checked. */
    protected List<String> expectedMenuItems() {
        return List.of();
    }

    /**
     * True when a document can be created from "جديد" with the generic steps
     * ({@link #fillNewDocument()}). Screens that need a source document return false
     * or override {@link #fillNewDocument()}.
     */
    protected boolean createsFromForm() {
        return page.canCreate();
    }

    /** Status label of a newly saved document; {@code null} = not checked. */
    protected String statusAfterSave() {
        return DRAFT;
    }

    /** Status label after "اعتماد"; {@code null} when the screen has no approval. */
    protected String statusAfterApproval() {
        return APPROVED;
    }

    /**
     * Hook: true when the print preview must offer "حفظ كـ PDF" (its absence FAILS the PDF test);
     * false on a screen whose preview has no PDF by design (the test SKIPS).
     */
    protected boolean printOffersPdf() {
        return true;
    }

    /** True when the screen's lines need an item with stock (أمر الصرف، التحويل …). */
    protected boolean linesNeedStock() {
        return false;
    }

    /** Prefix of "البيان" written by the tests, so a saved value is told apart from old data. */
    protected String notePrefix() {
        return "مستند مخزون آلي ";
    }

    /** Expected enabled / disabled toolbar actions of a status. */
    public record ToolbarRule(Set<String> enabled, Set<String> disabled) {

        public static ToolbarRule of(Set<String> enabled, Set<String> disabled) {
            return new ToolbarRule(enabled, disabled);
        }
    }

    @Override
    protected void openScreen(InventoryPage inventoryPage) {
        inventoryPage.open(createPageScreen());
        page = createPage();
        form = new DocumentForm(driver, page.prefix());
        page.dismissInstallPrompt();
        page.waitForListReady();
    }

    /** The menu entry to open; the page object knows it, but is created after the click. */
    private com.erp.automation.pages.inventory.InventoryScreen createPageScreen() {
        return createPage().screen();
    }

    protected String uniqueNote() {
        return notePrefix() + LocalDateTime.now().format(STAMP);
    }

    // =====================================================================
    // 1–19: list and navigation
    // =====================================================================

    /** Shared test: المخزون → العمليات → the screen link opens the screen's list. Declared with @Test by each screen class. */
    public void menuLinkOpensList() {
        assertTrue(driver.getCurrentUrl().endsWith(page.screen().path()),
                "The menu link of [" + page.screen().title() + "] opened " + driver.getCurrentUrl()
                        + " instead of " + page.screen().path() + ".");
        if (page.canCreate()) {
            assertTrue(page.isNewButtonShown(), "\"جديد\" is not shown on the list of " + page.screen().title() + ".");
        }
    }

    /** Shared test: The list shows every expected column. Declared with @Test by each screen class. */
    public void listShowsExpectedColumns() {
        Map<String, String> columns = readListColumns();
        SoftAssert softly = new SoftAssert();
        for (String column : page.expectedListColumns()) {
            softly.assertTrue(columns.containsKey(column), "List column [" + column + "] is missing: " + columns);
        }
        softly.assertAll();
    }

    /** Shared test: The list total (pager) equals the number of documents in the API. Declared with @Test by each screen class. */
    public void listTotalMatchesApi() {
        int api = page.api().count();
        if (api == 0) {
            assertFalse(page.listHasRows(), "The API has no document but the list shows rows.");
            return;
        }
        assertTrue(page.listHasRows(), "The API has " + api + " documents but the list shows none.");
        int total = page.paginationRange()[2];
        assertEquals(total, api, "The list total differs from the API.");
    }

    /** Shared test: List row ⋯ → "عرض" opens that document. Declared with @Test by each screen class. */
    public void userCanOpenDocumentFromListRowActions() {
        requireRows();
        List<String> items = page.rowActionItems();
        assertTrue(items.contains("عرض"), "The row menu has no \"عرض\": " + items);
        String code = randomVisibleCode();
        page.openFromRowActions(code);
        assertEquals(waitUntilEquals(page::code, code), code, "Row menu → عرض did not open " + code + ".");
    }

    /** Shared test: Double-click on a list row opens that document. Declared with @Test by each screen class. */
    public void userCanOpenDocumentByDoubleClickOnListRow() {
        requireRows();
        String code = randomVisibleCode();
        page.openFromListByCode(code);
        assertEquals(waitUntilEquals(page::code, code), code, "The list opened another document than " + code + ".");
    }

    /** Shared test: List search by number shows that document. Declared with @Test by each screen class. */
    public void userCanSearchListByCode() {
        requireRows();
        String code = randomVisibleCode();
        page.searchList(code);
        assertTrue(page.waitUntilListShows(code), "Searching for " + code + " did not show it: " + page.visibleListCodes());
    }

    /** Shared test: List search for a text no document has shows no rows. Declared with @Test by each screen class. */
    public void listSearchWithoutMatchShowsNoRows() {
        String text = "لا-يوجد-" + System.currentTimeMillis();
        page.searchList(text);
        waitUntil("an empty list for [" + text + "]", Duration.ofSeconds(10), () -> page.visibleListCodes().isEmpty());
    }

    /** Shared test: Record search (magnifier) in the form opens the document typed. Declared with @Test by each screen class. */
    public void userCanOpenDocumentFromRecordSearch() {
        Map<String, Object> first = openRandomOrSkip(r -> true);
        String target = page.waitForCode();
        Map<String, Object> other = page.api().randomRecord(r -> !r.get("id").equals(first.get("id")));
        if (other == null) {
            throw new SkipException("QC has only one document on " + page.screen().title() + ".");
        }
        page.openDocument(other.get("id"));
        assertNotEquals(page.waitForCode(), target, "Could not move away from " + target + ".");
        page.openFromRecordSearch(target);
        assertEquals(waitUntilEquals(page::code, target), target, "Record search did not open " + target + ".");
    }

    /**
     * Shared test: Record navigation: every button (first, −10, back, next, +10, last) opens the expected
     * document, shows its position and enables / disables the buttons for that position.
     *
     * <p>The first document is opened FROM THE LIST (first row of page 1, as a user does): a document
     * opened by its link has no list context (empty position box, every button disabled after
     * "الأخير", run 2026-11-26 14:12). The list pager is NOT used: the expected documents are the
     * rows of page 1 (positions 1–{@code page size}); farther positions are checked by their
     * number in the position box, the last one by the list total, and by returning to known
     * documents (−10 back to the first, "الأول" back to the first). Before every click the test
     * waits until the document has settled ({@link InventoryDocumentPage#settleBeforeNavigation()}).</p>
     */
    public void userCanNavigateBetweenRecords() {
        requireRows();
        int[] range = page.paginationRange();
        if (range[0] != 1) {
            page.goToFirstListPage(); // the list normally opens on page 1
            range = page.paginationRange();
        }
        int total = range[2];
        if (total < 2) {
            throw new SkipException("Record navigation needs two documents; the list has " + total + ".");
        }
        List<String> firstPage = page.listCodesInRowOrder();
        if (firstPage.isEmpty()) {
            throw new SkipException("The list of " + page.screen().title() + " shows no document number.");
        }
        String firstCode = firstPage.get(0);
        log.info("{} documents; page 1: {}", total, firstPage);

        page.openFromListByCode(firstCode);
        page.settleBeforeNavigation();
        SoftAssert softly = new SoftAssert();
        String startPosition = page.waitForRecordPosition("1", Duration.ofSeconds(5));
        if (startPosition.isEmpty()) {
            log.warn("The position box is empty on the first document opened from the list.");
        } else {
            softly.assertEquals(startPosition, "1", "Position box of the first document " + firstCode + ".");
        }
        assertNavigationStates(softly, 0, total, "the first document " + firstCode);

        List<Object[]> steps = new ArrayList<>();
        steps.add(new Object[]{"pageNext", 1});
        if (total > 11) {
            steps.add(new Object[]{"pageNext10", 11});
            steps.add(new Object[]{"pageBack", 10});
            steps.add(new Object[]{"pagePrevious10", 0});
        } else {
            log.info("Only {} documents: \"+10\" / \"−10\" are checked for their state only.", total);
            steps.add(new Object[]{"pageBack", 0});
        }
        steps.add(new Object[]{"pageLast", total - 1});
        steps.add(new Object[]{"pageFirst", 0});

        String previousCode = firstCode;
        for (Object[] step : steps) {
            String button = (String) step[0];
            int index = (Integer) step[1];
            String what = "\"" + button + "\" → position " + (index + 1) + " of " + total;
            page.navigateRecord(button);
            String shownCode = page.waitForCode();
            if (index < firstPage.size()) {
                String expectedCode = firstPage.get(index);
                softly.assertEquals(waitUntilEquals(page::code, expectedCode), expectedCode,
                        what + ": number shown (row " + (index + 1) + " of list page 1).");
            } else {
                softly.assertNotEquals(shownCode, previousCode, what + ": the same document " + shownCode + " is still shown.");
            }
            String position = String.valueOf(index + 1);
            softly.assertEquals(page.waitForRecordPosition(position, Duration.ofSeconds(5)), position,
                    what + " (" + page.code() + "): the position box.");
            assertNavigationStates(softly, index, total, what + " (" + page.code() + ")");
            previousCode = page.code();
        }
        softly.assertAll();
    }

    /** Buttons of position {@code index} (0-based) of {@code total}: back ones off on the first, forward ones off on the last. */
    private void assertNavigationStates(SoftAssert softly, int index, int total, String where) {
        boolean atFirstPos = index == 0;
        boolean atLastPos = index == total - 1;
        // The bar re-renders after a navigation: wait (max 10 s) until the buttons show the position.
        becomesTrue(Duration.ofSeconds(10), () -> {
            Map<String, Boolean> now = page.recordNavigationStates();
            return Boolean.valueOf(!atFirstPos).equals(now.get("pageBack")) && Boolean.valueOf(!atLastPos).equals(now.get("pageNext"));
        });
        Map<String, Boolean> states = page.recordNavigationStates();
        softly.assertEquals(states.keySet(), new java.util.LinkedHashSet<>(InventoryDocumentPage.RECORD_NAVIGATION),
                "Navigation buttons on " + where + ".");
        boolean atFirst = index == 0;
        boolean atLast = index == total - 1;
        for (String id : List.of("pageFirst", "pagePrevious10", "pageBack")) {
            softly.assertEquals(states.get(id), Boolean.valueOf(!atFirst), "\"" + id + "\" on " + where + " " + states + ".");
        }
        for (String id : List.of("pageNext", "pageNext10", "pageLast")) {
            if ("pageNext10".equals(id) && total <= 10 && !atLast) {
                continue; // "+10" with 10 documents or fewer: not specified
            }
            softly.assertEquals(states.get(id), Boolean.valueOf(!atLast), "\"" + id + "\" on " + where + " " + states + ".");
        }
    }

    /** Shared test: List pager: first page starts at 1, last page ends at the total, Next follows page by page. Declared with @Test by each screen class. */
    public void userCanNavigateListPagination() {
        requireRows();
        SoftAssert softly = new SoftAssert();
        page.goToFirstListPage();
        int[] first = page.paginationRange();
        int total = first[2];
        softly.assertEquals(first[0], 1, "The first page must start at record 1.");
        softly.assertFalse(page.isListPreviousPageEnabled(), "'Previous' must be disabled on the first page.");
        page.goToLastListPage();
        int[] last = page.paginationRange();
        softly.assertEquals(last[1], total, "The last page must end at the last record.");
        softly.assertFalse(page.isListNextPageEnabled(), "'Next' must be disabled on the last page.");
        page.goToFirstListPage();
        int pages = 1;
        while (page.isListNextPageEnabled() && pages < 15) {
            int[] before = page.paginationRange();
            page.goToNextPage();
            int[] now = page.paginationRange();
            pages++;
            softly.assertEquals(now[0], before[1] + 1, "Page " + pages + " does not follow the previous one: "
                    + Arrays.toString(before) + " → " + Arrays.toString(now));
        }
        softly.assertAll();
    }

    // =====================================================================
    // 20–29: new document
    // =====================================================================

    /** Shared test: "جديد" opens an empty document in Add mode: number (when given on open), today's date, no status. Declared with @Test by each screen class. */
    public void newButtonOpensEmptyDocument() {
        openNewOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(form.isInMode(DocumentForm.Mode.ADD), "\"جديد\" did not open Add mode: " + driver.getCurrentUrl());
        if (page.codePrefix() != null) {
            String code = waitUntilEquals(() -> page.code().startsWith(page.codePrefix()) ? "ok" : page.code(), "ok");
            softly.assertEquals(code, "ok", "The new number does not start with " + page.codePrefix() + ": " + page.code());
        }
        if (page.dateField() != null) {
            String date = page.textValue(page.dateField());
            softly.assertTrue(date.startsWith(LocalDate.now().toString()),
                    "The date of a new document is [" + date + "], expected today " + LocalDate.now() + ".");
        }
        softly.assertTrue(page.approvalDate().isEmpty(), "A new document shows an approval date: " + page.approvalDate());
        softly.assertTrue(page.isActionEnabled(ACTION_EXIT), "\"خروج\" must be enabled on a new document.");
        for (String action : List.of(ACTION_EDIT, ACTION_DELETE, ACTION_APPROVE, ACTION_CANCEL, ACTION_LOG)) {
            if (page.hasAction(action)) {
                softly.assertFalse(page.isActionEnabled(action), "\"" + action + "\" must be disabled on a new document.");
            }
        }
        softly.assertAll();
    }

    /** Shared test: A new document marks exactly the expected required fields with *. Declared with @Test by each screen class. */
    public void newDocumentMarksRequiredFields() {
        openNewOrSkip();
        List<String> shown = page.requiredLabelsShown();
        log.info("Required labels on a new {}: {}", page.screen().title(), shown);
        SoftAssert softly = new SoftAssert();
        for (String label : page.requiredLabels()) {
            softly.assertTrue(shown.contains(label), "Field [" + label + "] is not marked as required: " + shown);
        }
        softly.assertAll();
    }

    /** Shared test: A new document shows the expected line columns. Declared with @Test by each screen class. */
    public void newDocumentShowsLineColumns() {
        openNewOrSkip();
        List<String> shown = page.lineColumnsShown();
        SoftAssert softly = new SoftAssert();
        for (String column : page.lineColumns()) {
            softly.assertTrue(shown.contains(column), "Line column [" + column + "] is missing: " + shown);
        }
        softly.assertAll();
    }

    /** Shared test: An empty document cannot be saved: save disabled, or an error and the required fields marked. Declared with @Test by each screen class. */
    public void userCannotSaveEmptyDocument() {
        openNewOrSkip();
        if (!page.isActionEnabled(ACTION_SAVE)) {
            log.info("\"حفظ\" is disabled on an empty {} → nothing can be saved.", page.screen().title());
            return;
        }
        page.clickSave();
        DocumentForm.Toast toast;
        try {
            toast = form.waitForToast();
        } catch (org.openqa.selenium.TimeoutException none) {
            toast = null;
        }
        List<String> marked = form.fieldsWithRequiredError();
        log.info("Empty save → toast [{}], required errors on {}", toast, marked);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue((toast != null && toast.isError()) || !marked.isEmpty(),
                "An empty document was not refused: toast " + toast + ", required errors " + marked);
        softly.assertFalse(toast != null && toast.isSuccess(), "An empty document was saved: " + toast);
        softly.assertTrue(form.isInMode(DocumentForm.Mode.ADD), "The form must stay in Add mode.");
        softly.assertAll();
    }

    // =====================================================================
    // 30–49: life cycle
    // =====================================================================

    /** Shared test: Create a document (required header + one item line): saved, number given, expected status, in the API. Declared with @Test by each screen class. */
    public void userCanCreateDocument() {
        String code = createDocumentOrSkip();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(code.isBlank(), "The saved document shows no number.");
        if (page.codePrefix() != null) {
            softly.assertTrue(code.startsWith(page.codePrefix()), "Number " + code + " does not start with " + page.codePrefix() + ".");
        }
        softly.assertNotNull(page.recordWithCode(code), code + " is not returned by the API.");
        softly.assertAll();
    }

    /** Shared test: A new document keeps its header and lines after save and reload. Declared with @Test by each screen class. */
    public void savedDocumentKeepsHeaderAndLines() {
        Map<String, String> header = new LinkedHashMap<>();
        List<String> lines = new ArrayList<>();
        String code = createDocumentOrSkip(() -> {
            header.putAll(page.headerValues(page.headerSelectsToFill()));
            lines.addAll(page.linesSnapshot());
        });
        page.reopenFromList();
        page.waitForGridToSettle();
        // The selects of a reloaded document fill in after their lookups: wait (max 10 s) for each.
        becomesTrue(Duration.ofSeconds(10), () -> page.headerValues(page.headerSelectsToFill()).values().stream()
                .noneMatch(v -> v.isBlank() || v.equals("اختر")));
        Map<String, String> after = page.headerValues(page.headerSelectsToFill());
        Map<String, Object> record = page.recordWithCode(code);
        SoftAssert softly = new SoftAssert();
        for (Map.Entry<String, String> field : header.entrySet()) {
            String shown = after.getOrDefault(field.getKey(), "");
            softly.assertEquals(shown, field.getValue(), "\"" + field.getKey() + "\" of " + code
                    + " after save and reload (the list / API shows branch [" + (record == null ? "?" : record.get("branchName"))
                    + "], warehouse [" + (record == null ? "?" : record.get("warehouseName")) + "]).");
        }
        softly.assertEquals(page.linesSnapshot(), lines, "Lines of " + code + " changed after reload.");
        softly.assertAll();
    }

    /** Shared test: Line total = quantity × cost. Declared with @Test by each screen class. */
    public void lineTotalIsQuantityTimesCost() {
        if (page.totalColumn() == null || page.costColumn() == null || page.quantityColumn() == null) {
            throw new SkipException(page.screen().title() + " has no quantity × cost total on its lines.");
        }
        Map<String, Object> record = openRandomOrSkip(r -> true);
        int lines = page.lineCount();
        if (lines == 0) {
            throw new SkipException(record.get(page.codeField()) + " has no line.");
        }
        SoftAssert softly = new SoftAssert();
        for (int row = 0; row < lines; row++) {
            if (page.lineText(row, "code").isEmpty()) {
                continue;
            }
            BigDecimal expected = page.expectedLineTotal(row);
            BigDecimal shown = page.lineNumber(row, page.totalColumn());
            softly.assertEquals(shown.setScale(2, java.math.RoundingMode.HALF_UP), expected.setScale(2, java.math.RoundingMode.HALF_UP),
                    "Line " + (row + 1) + " of " + page.code() + ": total " + shown + " ≠ "
                            + page.lineNumber(row, page.quantityColumn()) + " × " + page.lineNumber(row, page.costColumn()) + ".");
        }
        softly.assertAll();
    }

    /** Shared test: Edit a Draft: a new "البيان" is saved and shown after reload. Declared with @Test by each screen class. */
    public void userCanEditDraftDescription() {
        // A Draft the test saves itself (an existing one only when the screen cannot create one):
        // QC run 2026-11-29 14:04, Draft RO2610T7-000042 opens with "المخزن" empty although its API
        // record has a warehouse, so saving it shows "هذا الحقل مطلوب" (RO2610T7-000046 too, 13:58).
        String code = draftForDestructiveTest();
        requireEnabled(ACTION_EDIT, code);
        page.clickEdit();
        waitForEditMode();
        String note = uniqueNote();
        page.typeNote(note);
        saveAndVerify(DRAFT);
        page.reopenFromList();
        assertEquals(page.waitForNote(note), note, "\"البيان\" of " + code + " was not kept after reload.");
    }

    /** Shared test: Edit a Draft, change "البيان", then Undo: the saved value is back. Declared with @Test by each screen class. */
    public void undoRestoresSavedValues() {
        Map<String, Object> record = openDraftOrSkip();
        String code = page.waitForCode();
        String saved = waitForSavedNote(record);
        requireEnabled(ACTION_EDIT, code);
        page.clickEdit();
        waitForEditMode();
        page.typeNote(uniqueNote()); // typed: a value set from script does not enable "تراجع"
        if (!page.waitForActionEnabled(ACTION_UNDO)) {
            throw new SkipException("\"تراجع\" is not offered on " + page.screen().title() + ".");
        }
        page.clickUndo();
        page.confirmDialogIfShown(Duration.ofSeconds(2));
        assertEquals(waitUntilEquals(page::note, saved), saved, "Undo did not restore \"البيان\" of " + code + ".");
    }

    // =====================================================================
    // Edit / undo EVERY field (QC request 2026-11-26)
    // =====================================================================

    /**
     * Header selects the edit tests leave alone: the item made / taken apart ("الصنف" of التجميع /
     * التفكيك) — like "اسم الصنف" of a line, the item is not changed.
     */
    protected static final Set<String> KEPT_HEADER_FIELDS = Set.of("itemId");
    /** Cost written by the edit tests (the create writes {@link #COST}). */
    protected static final String EDITED_COST = "15";
    /** Added to the texts by the edit tests. */
    protected static final String EDITED_SUFFIX = " معدل";

    /** Set while a test edits the line cells: a screen that re-adds the line on a save error runs it again. */
    protected Runnable reapplyLineEdits;

    /** Quantity written by the edit tests: 1 when the line needs stock (the create writes 2), otherwise 3. */
    protected String editedQuantity() {
        return linesNeedStock() ? "1" : "3";
    }

    private String safely(java.util.function.Supplier<String> read) {
        try {
            String value = read.get();
            return value == null ? "" : value.replaceAll("\\s+", " ").trim();
        } catch (RuntimeException unreadable) {
            return "";
        }
    }

    /** Header selects the edit tests change, in form order: required ones, then the optional ones on the form. */
    protected List<String> editableHeaderSelects() {
        List<String> fields = new ArrayList<>();
        for (String field : page.headerSelectsToFill()) {
            if (!KEPT_HEADER_FIELDS.contains(field)) {
                fields.add(field);
            }
        }
        for (String field : page.optionalSelects()) {
            if (!fields.contains(field) && page.hasField(field, Duration.ofMillis(300))) {
                fields.add(field);
            }
        }
        return fields;
    }

    /** First line with an item, or -1. */
    protected int firstItemRow() {
        int count = page.lineCount();
        for (int row = 0; row < count; row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                return row;
            }
        }
        return -1;
    }

    /**
     * Every field the edit tests change, as the screen shows it: header selects, dates, texts and
     * "البيان", then the cells of the first item line ({@code line.<col-id>}, with "اسم الصنف").
     */
    protected Map<String, String> editableValues() {
        page.stopCellEditing();
        Map<String, String> values = new LinkedHashMap<>();
        for (String field : editableHeaderSelects()) {
            values.put(field, safely(() -> page.selectedText(field)));
        }
        for (String field : page.headerDates().keySet()) {
            values.put(field, safely(() -> page.textValue(field)));
        }
        for (String field : page.headerTexts().keySet()) {
            values.put(field, safely(() -> page.textValue(field)));
        }
        values.put("note", safely(page::note));
        int row = firstItemRow();
        if (row < 0) {
            return values;
        }
        values.put("line.itemId", safely(() -> page.lineText(row, "itemId")));
        for (String col : lineCellsToEdit()) {
            values.put("line." + col, safely(() -> page.lineText(row, col)));
        }
        if (page.lineColumns().contains("warehouseId")) {
            values.put("line.warehouseId", safely(() -> page.lineText(row, "warehouseId")));
        }
        return values;
    }

    /** col-ids of the line cells the edit tests change (never "اسم الصنف"). */
    protected List<String> lineCellsToEdit() {
        List<String> cols = new ArrayList<>();
        if (page.lineColumns().contains("uomId")) {
            cols.add("uomId");
        }
        if (page.quantityColumn() != null) {
            cols.add(page.quantityColumn());
        }
        if (page.costColumn() != null) {
            cols.add(page.costColumn());
        }
        cols.addAll(page.lineDates().keySet());
        cols.addAll(page.lineOptions());
        cols.addAll(page.lineTexts().keySet());
        return cols;
    }

    /** New value of a header text input: a number + 1, a text + " معدل". */
    private static String editedText(String current, String fallback) {
        String base = current == null || current.isBlank() ? fallback : current.trim();
        if (base.matches("-?\\d+(\\.\\d+)?")) {
            return new BigDecimal(base).add(BigDecimal.ONE).stripTrailingZeros().toPlainString();
        }
        return base.endsWith(EDITED_SUFFIX.trim()) ? base + " 2" : base + EDITED_SUFFIX;
    }

    /** New date of a header date: the document date two days ago, any other date three days later. */
    protected java.time.LocalDate editedHeaderDate(String field, java.time.LocalDate filled) {
        return field.equals(page.dateField()) ? java.time.LocalDate.now().minusDays(2) : filled.plusDays(3);
    }

    /** New date of a line date: a past date a month earlier, a future date a year later. */
    protected java.time.LocalDate editedLineDate(java.time.LocalDate filled) {
        return filled.isAfter(java.time.LocalDate.now()) ? filled.plusYears(1) : filled.minusMonths(1);
    }

    /**
     * In edit mode: changes every header field (dates, selects in form order — a field emptied by
     * the one before is filled again —, texts, "البيان"). Each change is logged; a field the screen
     * does not let change is logged and kept.
     */
    protected void editEveryHeaderField() {
        for (Map.Entry<String, java.time.LocalDate> date : page.headerDates().entrySet()) {
            String field = date.getKey();
            try {
                if (page.isInputEditable(field)) {
                    java.time.LocalDate value = editedHeaderDate(field, date.getValue());
                    page.setDate(field, value);
                    log.info("{} → {}", field, value);
                }
            } catch (RuntimeException locked) {
                log.warn("Header date {} not changed: {}", field, locked.getMessage());
            }
        }
        for (String field : editableHeaderSelects()) {
            try {
                if (!page.waitForSelectEnabled(field, Duration.ofSeconds(1))) {
                    log.info("{} is locked in edit mode → kept [{}].", field, safely(() -> page.selectedText(field)));
                    continue;
                }
                String before = safely(() -> page.selectedText(field));
                if (before.isEmpty() || before.equals("اختر")) {
                    page.selectRandomOption(field, o -> !o.isBlank() && !o.equals("اختر")); // emptied by the field before
                } else {
                    page.selectRandomOtherOption(field);
                }
                page.confirmDialogIfShown(Duration.ofMillis(800));
                log.info("{}: [{}] → [{}]", field, before, safely(() -> page.selectedText(field)));
            } catch (RuntimeException locked) {
                log.warn("Header field {} not changed: {}", field, locked.getMessage());
            }
        }
        for (Map.Entry<String, String> text : page.headerTexts().entrySet()) {
            String field = text.getKey();
            try {
                if (page.isInputEditable(field)) {
                    String value = editedText(page.textValue(field), text.getValue());
                    page.typeTextInput(field, value);
                }
            } catch (RuntimeException locked) {
                log.warn("Header text {} not changed: {}", field, locked.getMessage());
            }
        }
        page.typeNote(uniqueNote()); // typed: a value set from script does not enable "تراجع"
    }

    /**
     * In edit mode: changes every editable cell of line {@code row} except "اسم الصنف": unit,
     * quantity, cost, dates (from the calendar), options and texts.
     */
    protected void editLineCells(int row) {
        if (page.lineColumns().contains("uomId")) {
            try {
                // The option is random and can be the unit already shown (QC run 2026-11-30 13:50: كيلو
                // جرام → كيلو جرام): chosen again, at most 3 times, until it differs. Kept when the item
                // has one unit only.
                String unitBefore = page.lineText(row, "uomId").trim();
                for (int attempt = 1; attempt <= 3; attempt++) {
                    page.setLineOption(row, "uomId");
                    if (!page.lineText(row, "uomId").trim().equals(unitBefore)) {
                        break;
                    }
                    log.info("Line {} uomId is still [{}] (attempt {}/3) → another unit.", row + 1, unitBefore, attempt);
                }
            } catch (RuntimeException locked) {
                log.warn("Line {} uomId not changed: {}", row + 1, locked.getMessage());
            }
        }
        if (page.quantityColumn() != null) {
            page.setLineNumber(row, page.quantityColumn(), editedQuantity());
        }
        if (page.costColumn() != null) {
            try {
                page.setLineNumber(row, page.costColumn(), EDITED_COST);
            } catch (RuntimeException locked) {
                log.info("Cost of line {} is not editable ({}) → kept.", row + 1, locked.getMessage());
            }
        }
        for (Map.Entry<String, java.time.LocalDate> date : page.lineDates().entrySet()) {
            try {
                page.setLineDate(row, date.getKey(), editedLineDate(date.getValue()));
            } catch (RuntimeException locked) {
                log.warn("Line {} {} not changed: {}", row + 1, date.getKey(), locked.getMessage());
            }
        }
        for (String option : page.lineOptions()) {
            try {
                page.setLineOption(row, option);
            } catch (RuntimeException locked) {
                log.warn("Line {} {} not changed: {}", row + 1, option, locked.getMessage());
            }
        }
        for (Map.Entry<String, String> text : page.lineTexts().entrySet()) {
            try {
                page.setLineText(row, text.getKey(), text.getValue() + EDITED_SUFFIX);
            } catch (RuntimeException locked) {
                log.warn("Line {} {} not changed: {}", row + 1, text.getKey(), locked.getMessage());
            }
        }
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
    }

    /** Edit mode on the shown document → every header field and every cell of its first item line. */
    protected void editEveryField(String code) {
        requireEnabled(ACTION_EDIT, code);
        page.clickEdit();
        waitForEditMode();
        editEveryHeaderField();
        int row = firstItemRow();
        if (row < 0 && page.lineCount() == 0) {
            addItemLine(); // a header change (branch / warehouse) cleared the lines
            row = firstItemRow();
        }
        if (row >= 0) {
            editLineCells(row);
        } else {
            log.warn("{} has no item line: only the header is edited.", code);
        }
        log.info("{} edited on screen: {}", code, editableValues());
    }

    /**
     * Hook: runs right before the edit / undo tests read the saved values of the opened document
     * (before "تعديل"). Default: nothing. A screen whose form keeps loading values after it opens
     * waits here (QC request 2026-11-30, أمر الصرف) so the values compared later are the final ones.
     */
    protected void waitBeforeReadingSavedValues(String code) {
    }

    /**
     * Hook: opens the Draft the undo test edits and returns its API record. Default: an existing
     * Draft ({@link #openDraftOrSkip()}).
     */
    protected Map<String, Object> draftForUndoTest() {
        return openDraftOrSkip();
    }

    /**
     * Hook: true = the edit / undo tests also check the WHOLE form — every header field by its label
     * and every cell of every line ({@link #wholeForm()}) — not only the fields they change (QC request
     * 2026-11-30, e.g. "الرقم المرجعي"). Default: false.
     */
    protected boolean checksWholeForm() {
        return false;
    }

    /**
     * Hook: header labels and line col-ids that an edit must NOT change (checked after save and
     * reopening when {@link #checksWholeForm()}).
     */
    protected Set<String> keptByEdit() {
        return Set.of("الرقم المرجعي", "المستند المرجعي", "الفرع", "المخزن", "تاريخ الاعتماد", "الحالة",
                "code", "itemId", "sourceId", "warehouseId");
    }

    /** Every header field (label → value) and every line cell ("line&lt;n&gt;.&lt;col-id&gt;" → text). */
    protected Map<String, String> wholeForm() {
        page.stopCellEditing();
        Map<String, String> all = new LinkedHashMap<>(page.headerSnapshot());
        all.putAll(page.linesFullSnapshot());
        return all;
    }

    /** True when {@code key} of {@link #wholeForm()} is listed in {@link #keptByEdit()}. */
    private boolean keptByEdit(String key) {
        String name = key.startsWith("line") && key.contains(".") ? key.substring(key.indexOf('.') + 1) : key;
        return keptByEdit().contains(name);
    }

    /** Values that must differ after the edit (the selects / options may have one option only: logged). */
    private void assertChanged(SoftAssert softly, Map<String, String> before, Map<String, String> after, String code) {
        Set<String> mustChange = new java.util.HashSet<>(Set.of("note"));
        page.headerDates().keySet().forEach(mustChange::add);
        page.headerTexts().keySet().forEach(mustChange::add);
        if (page.quantityColumn() != null) {
            mustChange.add("line." + page.quantityColumn());
        }
        page.lineDates().keySet().forEach(c -> mustChange.add("line." + c));
        page.lineTexts().keySet().forEach(c -> mustChange.add("line." + c));
        for (Map.Entry<String, String> field : before.entrySet()) {
            String key = field.getKey();
            if (key.equals("line.itemId") || key.equals("line.warehouseId") || !after.containsKey(key)) {
                continue;
            }
            boolean same = field.getValue().equals(after.get(key));
            if (same && mustChange.contains(key)) {
                softly.fail("\"" + key + "\" of " + code + " did not change: [" + field.getValue() + "].");
            } else if (same) {
                log.warn("\"{}\" of {} kept [{}] (locked, or no other option).", key, code, field.getValue());
            }
        }
    }

    /**
     * Shared test: Edit a Draft: every header field and every cell of its item line change, except
     * "اسم الصنف"; after save and reopening from the list all is kept. Declared with @Test by each screen class.
     */
    public void userCanEditEveryFieldOfDraft() {
        String code = draftForDestructiveTest();
        waitBeforeReadingSavedValues(code);
        Map<String, String> before = editableValues();
        log.info("{} before the edit: {}", code, before);
        Map<String, String> wholeBefore = checksWholeForm() ? wholeForm() : Map.of();
        if (checksWholeForm()) {
            log.info("{} whole form before the edit: {}", code, wholeBefore);
        }
        int row = firstItemRow();
        editEveryField(code);
        int editedRow = firstItemRow();
        reapplyLineEdits = () -> {
            int r = firstItemRow();
            if (r >= 0) {
                editLineCells(r);
            }
        };
        try {
            saveAndVerify(DRAFT);
        } finally {
            reapplyLineEdits = null;
        }
        Map<String, String> saved = editableValues();

        page.reopenFromList();
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> page.headerValues(page.headerSelectsToFill()).values().stream()
                .noneMatch(v -> v.isBlank() || v.equals("اختر")));
        Map<String, String> reopened = editableValues();
        log.info("{} reopened from the list: {}", code, reopened);

        SoftAssert softly = new SoftAssert();
        if (row >= 0 && editedRow >= 0) {
            softly.assertEquals(reopened.get("line.itemId"), before.get("line.itemId"), "\"اسم الصنف\" of " + code + " must not change.");
        }
        if (page.quantityColumn() != null && reopened.containsKey("line." + page.quantityColumn())) {
            softly.assertEquals(page.lineNumber(firstItemRow(), page.quantityColumn()).compareTo(new BigDecimal(editedQuantity())), 0,
                    "\"" + page.quantityColumn() + "\" of line 1 of " + code + ".");
        }
        if (page.dateField() != null && reopened.containsKey(page.dateField())) {
            String date = java.time.LocalDate.now().minusDays(2).toString();
            softly.assertTrue(reopened.get(page.dateField()).startsWith(date),
                    "\"" + page.dateField() + "\" of " + code + ": " + reopened.get(page.dateField()) + ", expected " + date + ".");
        }
        if (reopened.containsKey("line.warehouseId") && reopened.containsKey("warehouseId")) {
            softly.assertEquals(reopened.get("line.warehouseId"), reopened.get("warehouseId"), "\"المخزن\" of line 1 differs from the header warehouse.");
        }
        assertChanged(softly, before, reopened, code);
        for (Map.Entry<String, String> field : saved.entrySet()) {
            softly.assertEquals(reopened.get(field.getKey()), field.getValue(),
                    "\"" + field.getKey() + "\" of " + code + " after save and reopening from the list.");
        }
        if (checksWholeForm()) {
            Map<String, String> wholeAfter = wholeForm();
            log.info("{} whole form after save and reopening: {}", code, wholeAfter);
            for (Map.Entry<String, String> field : wholeBefore.entrySet()) {
                if (keptByEdit(field.getKey())) {
                    softly.assertEquals(wholeAfter.get(field.getKey()), field.getValue(),
                            "\"" + field.getKey() + "\" of " + code + " must not change with the edit.");
                }
            }
        }
        softly.assertAll();
    }

    /**
     * Shared test: Edit a Draft: change every header field and every cell of its item line (not
     * "اسم الصنف"), then "تراجع": every saved value and line is back. Declared with @Test by each screen class.
     */
    public void undoRestoresEveryField() {
        Map<String, Object> record = draftForUndoTest();
        String code = page.waitForCode();
        page.waitForGridToSettle();
        waitForSavedNote(record);
        becomesTrue(Duration.ofSeconds(10), () -> page.headerValues(page.headerSelectsToFill()).values().stream()
                .noneMatch(v -> v.isBlank() || v.equals("اختر")));
        waitBeforeReadingSavedValues(code);
        Map<String, String> saved = editableValues();
        List<String> savedLines = page.linesSnapshot();
        log.info("{} saved values: {}", code, saved);
        Map<String, String> wholeSaved = checksWholeForm() ? wholeForm() : Map.of();
        if (checksWholeForm()) {
            log.info("{} whole form before \"تعديل\": {}", code, wholeSaved);
        }
        editEveryField(code);
        Map<String, String> edited = editableValues();
        SoftAssert softly = new SoftAssert();
        assertChanged(softly, saved, edited, code + " (before \"تراجع\")");
        if (!page.waitForActionEnabled(ACTION_UNDO)) {
            throw new SkipException("\"تراجع\" is not offered on " + page.screen().title() + ".");
        }
        page.clickUndo();
        page.confirmDialogIfShown(Duration.ofSeconds(2));
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> editableValues().equals(saved));
        Map<String, String> undone = editableValues();
        log.info("{} after \"تراجع\": {}", code, undone);
        for (Map.Entry<String, String> field : saved.entrySet()) {
            softly.assertEquals(undone.get(field.getKey()), field.getValue(),
                    "\"تراجع\" did not restore \"" + field.getKey() + "\" of " + code + ".");
        }
        softly.assertEquals(page.linesSnapshot(), savedLines, "\"تراجع\" did not restore the lines of " + code + ".");
        if (checksWholeForm()) {
            Map<String, String> wholeUndone = wholeForm();
            log.info("{} whole form after \"تراجع\": {}", code, wholeUndone);
            for (Map.Entry<String, String> field : wholeSaved.entrySet()) {
                softly.assertEquals(wholeUndone.get(field.getKey()), field.getValue(),
                        "\"تراجع\" did not restore \"" + field.getKey() + "\" of " + code + ".");
            }
            for (String extra : wholeUndone.keySet()) {
                if (!wholeSaved.containsKey(extra)) {
                    softly.fail("After \"تراجع\" " + code + " shows \"" + extra + "\" = [" + wholeUndone.get(extra) + "], not there before.");
                }
            }
        }
        softly.assertAll();
    }

    /**
     * Part of {@link #userCanExitDocument()} (QC request 2026-11-26): "خروج" from a DRAFT — in view
     * mode, then in edit mode ("تعديل") — returns to the list each time. The Draft is an existing
     * one; a new one is saved when QC has none. SKIPS this part only when the screen has no Draft.
     */
    protected void exitDraft() {
        Integer draftStatus = statusCodeOf(DRAFT);
        if (draftStatus == null) {
            log.info("{} has no Draft status → no Draft to close.", page.screen().title());
            return;
        }
        String draft;
        if (page.openRandomWithStatus(draftStatus).isPresent()) {
            draft = page.waitForCode();
        } else {
            log.info("QC has no Draft on {} → saving one.", page.screen().title());
            try {
                draft = draftForDestructiveTest();
            } catch (SkipException none) {
                log.warn("No Draft to close on {}: {}", page.screen().title(), none.getMessage());
                return;
            }
        }
        assertEquals(page.statusLabel(), DRAFT, draft + " is not a Draft.");
        page.clickAction(ACTION_EXIT);
        page.confirmDialogIfShown(Duration.ofSeconds(1));
        assertBackOnList("closing Draft " + draft + " in view mode");
        log.info("Draft {} closed in view mode.", draft);

        page.searchList(draft);
        page.openFromListByCode(draft);
        page.waitForDocumentLoaded();
        if (!page.hasAction(ACTION_EDIT) || !page.waitForActionEnabled(ACTION_EDIT)) {
            log.info("\"تعديل\" is not offered on Draft {} → edit mode not closed.", draft);
            page.clickAction(ACTION_EXIT);
            page.confirmDialogIfShown(Duration.ofSeconds(1));
            assertBackOnList("closing Draft " + draft);
            return;
        }
        page.clickEdit();
        waitForEditMode();
        page.clickAction(ACTION_EXIT);
        page.confirmDialogIfShown(Duration.ofSeconds(2));
        assertBackOnList("closing Draft " + draft + " in edit mode");
        log.info("Draft {} closed in edit mode.", draft);
    }

    // =====================================================================
    // More shared tests (QC request 2026-11-26): "إضافة", print, print barcode, items pricing,
    // attachments, Kanban, filter (group) by status, import from Excel
    // =====================================================================

    protected static final String ATTACHMENT_TITLE = "مرفقات مستند مخزون تجريبي";
    protected static final String ATTACHMENT_DESCRIPTION = "مرفق آلي";

    /** SKIPS when toolbar action {@code id} is not on the open document (the screen does not offer it). */
    protected void requireOffered(String id, String what, String code) {
        if (!page.hasAction(id)) {
            throw new SkipException(page.screen().title() + " has no \"" + what + "\" (checked on " + code + ").");
        }
        assertTrue(page.waitForActionEnabled(id), "\"" + what + "\" is disabled on " + code + ".");
    }

    /**
     * Shared test: "إضافة" on an open document → a new, empty form, filled and saved exactly like
     * "جديد" ({@link #userCanCreateDocument()}): number, status, API. Declared with @Test by each screen class.
     */
    public void userCanAddNewDocumentFromOpenDocument() {
        if (!page.canCreate() || !createsFromForm()) {
            throw new SkipException(page.screen().title() + " documents are not created from an empty form here.");
        }
        openRandomOrSkip(r -> true);
        String viewed = page.waitForCode();
        requireOffered(ACTION_ADD, "إضافة", viewed);
        page.clickAdd();
        form.waitForMode(DocumentForm.Mode.ADD);
        page.waitForFormReady();

        // The new form is empty (nothing taken from the open document).
        SoftAssert empty = new SoftAssert();
        empty.assertTrue(driver.getCurrentUrl().contains("/add"), "\"إضافة\" did not open a new form: " + driver.getCurrentUrl());
        empty.assertNotEquals(page.code(), viewed, "The new form still shows " + viewed + ".");
        empty.assertEquals(page.itemLineCount(), 0, "The new form has item lines of " + viewed + ".");
        empty.assertTrue(page.note().isBlank(), "\"البيان\" of the new form is not empty: " + page.note());
        empty.assertAll();

        // Then exactly as a new document: every header field, "البيان", one full item line, save.
        fillNewDocument();
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
        Map<String, String> header = page.headerValues(page.headerSelectsToFill());
        List<String> lines = page.linesSnapshot();
        String code = saveAndVerify(statusAfterSave());
        log.info("Created {} with \"إضافة\" from {}.", code, viewed);

        SoftAssert softly = new SoftAssert();
        softly.assertFalse(code.isBlank(), "The saved document shows no number.");
        softly.assertNotEquals(code, viewed, "The save kept the number of the open document " + viewed + ".");
        if (page.codePrefix() != null) {
            softly.assertTrue(code.startsWith(page.codePrefix()), "Number " + code + " does not start with " + page.codePrefix() + ".");
        }
        softly.assertNotNull(page.recordWithCode(code), code + " is not returned by the API.");
        softly.assertNotNull(page.recordWithCode(viewed), "The open document " + viewed + " is no longer returned by the API.");

        // Kept after reopening it from the list.
        page.reopenFromList();
        page.waitForGridToSettle();
        becomesTrue(Duration.ofSeconds(10), () -> page.headerValues(page.headerSelectsToFill()).values().stream()
                .noneMatch(v -> v.isBlank() || v.equals("اختر")));
        Map<String, String> after = page.headerValues(page.headerSelectsToFill());
        for (Map.Entry<String, String> field : header.entrySet()) {
            softly.assertEquals(after.getOrDefault(field.getKey(), ""), field.getValue(),
                    "\"" + field.getKey() + "\" of " + code + " after reopening.");
        }
        softly.assertEquals(page.linesSnapshot(), lines, "Lines of " + code + " after reopening.");
        softly.assertAll();
    }

    /** Shared test: "طباعة" → preview with the number → print through Chrome's dialog. Declared with @Test by each screen class. */
    public void userCanPrintDocument() {
        openRandomOrSkip(r -> true);
        String code = page.waitForCode();
        requireOffered(ACTION_PRINT, "طباعة", code);
        String preview = page.openPrintPreviewWithRandomTemplate();
        assertTrue(preview.contains(code), "The print preview does not show " + code + ".");
        page.printFromPreview();
        try {
            page.confirmChromePrintDialog();
        } catch (java.awt.AWTException | java.awt.HeadlessException noScreen) {
            throw new SkipException("Chrome's print dialog cannot be confirmed here (no screen): " + noScreen.getMessage());
        }
        page.closePrintPreview();
        assertEquals(page.waitForCode(), code, "After printing, the form does not show " + code + " any more.");
    }

    /** Shared test: "طباعة الباركود" → Item Barcodes loaded from the document, with its items. Declared with @Test by each screen class. */
    public void userCanOpenPrintBarcode() {
        openRandomOrSkip(r -> true);
        String code = page.waitForCode();
        requireOffered("printBarcode", "طباعة الباركود", code);
        page.waitForGridToSettle();
        List<String> items = page.lineTexts("itemId").stream().filter(t -> !t.isBlank()).toList();
        page.clickPrintBarcode();
        String url = java.net.URLDecoder.decode(driver.getCurrentUrl(), java.nio.charset.StandardCharsets.UTF_8);
        page.waitForGridToSettle();
        List<String> barcodeItems = page.gridColumnTexts("itemId").stream().filter(t -> !t.isBlank()).toList();
        log.info("{} items {} → Item Barcodes {} ({})", code, items, barcodeItems, url);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(url.contains("/inventory/item-barcodes"), "Item Barcodes did not open: " + url);
        softly.assertTrue(url.contains("referenceCode=" + code), "Item Barcodes is not loaded from " + code + ": " + url);
        softly.assertEquals(new java.util.HashSet<>(barcodeItems), new java.util.HashSet<>(items),
                "Item Barcodes does not list the items of " + code + ".");
        softly.assertAll();
    }

    /** Shared test: "تسعير الأصناف" ($) → Sales → Pricing with the document's items. Declared with @Test by each screen class. */
    public void userCanOpenItemsPricing() {
        // A document WITH item lines (QC run 2026-11-29 18:43: RO2611T22-000001 was opened at random;
        // Pricing then showed no item, and the test only timed out waiting for one).
        String code = "";
        List<String> items = List.of();
        for (int attempt = 1; attempt <= 5 && items.isEmpty(); attempt++) {
            openRandomOrSkip(r -> true);
            code = page.waitForCode();
            page.waitForGridToSettle();
            items = page.lineTexts("code").stream().filter(t -> !t.isBlank()).toList();
            if (items.isEmpty()) {
                log.warn("{} has no item line → another document ({}/5).", code, attempt);
            }
        }
        if (items.isEmpty()) {
            throw new SkipException("No document with item lines was found on " + page.screen().title() + " (5 tries).");
        }
        requireOffered("itemsPricing", "تسعير الأصناف", code);
        page.clickItemsPricing();
        String url = java.net.URLDecoder.decode(driver.getCurrentUrl(), java.nio.charset.StandardCharsets.UTF_8);
        page.waitForGridToSettle();
        List<String> priced;
        try {
            priced = page.gridColumnTexts("itemCode").stream().filter(t -> !t.isBlank()).toList();
        } catch (org.openqa.selenium.TimeoutException noRow) {
            priced = List.of(); // reported below: the document HAS items, Pricing shows none
        }
        log.info("{} items {} → Pricing {} ({})", code, items, priced, url);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(url.contains("/sales/pricing/add"), "Pricing did not open: " + url);
        softly.assertFalse(priced.isEmpty(), "Pricing opened from " + code + " (items " + items + ") lists no item: " + url);
        softly.assertEquals(new java.util.HashSet<>(priced), new java.util.HashSet<>(items),
                "Pricing does not list the items of " + code + ".");
        softly.assertAll();
    }

    /** Opens a Draft in edit mode (a new one when the screen can create it); returns its number. */
    protected String draftInEditMode() {
        String code = draftForDestructiveTest();
        requireEnabled(ACTION_EDIT, code);
        page.clickEdit();
        waitForEditMode();
        return code;
    }

    /** Shared test: attachments added to a Draft in edit mode are kept after save and reopening. Declared with @Test by each screen class. */
    public void userCanAddAttachments() {
        String code = draftInEditMode();
        requireOffered(ACTION_ATTACHMENTS, "المرفقات", code);
        page.openAttachments();
        int before = page.attachmentCount();
        int files = page.countAttachmentFiles();
        page.addAttachmentFiles(ATTACHMENT_TITLE, ATTACHMENT_DESCRIPTION);
        assertEquals(page.waitForAttachmentCount(before + files), before + files, "The added files are not listed on " + code + ".");
        page.closeAttachments();
        saveAndVerify(DRAFT);
        page.reopenFromList();
        page.openAttachments();
        List<String> rows = page.attachmentRowsWhenLoaded();
        log.info("Attachments of {} after save and reopening: {}", code, rows);
        page.closeAttachments();
        assertEquals(rows.size(), before + files, "Attachments of " + code + " were not kept after save: " + rows);
    }

    /** Shared test: an attachment deleted in edit mode stays deleted after save and reopening. Declared with @Test by each screen class. */
    public void userCanDeleteAttachment() {
        String code = draftInEditMode();
        requireOffered(ACTION_ATTACHMENTS, "المرفقات", code);
        page.openAttachments();
        int before = page.attachmentCount();
        if (before == 0) {
            int files = page.countAttachmentFiles();
            page.addAttachmentFiles(ATTACHMENT_TITLE, ATTACHMENT_DESCRIPTION);
            before = page.waitForAttachmentCount(files);
            page.closeAttachments();
            saveAndVerify(DRAFT);
            page.clickEdit();
            waitForEditMode();
            page.openAttachments();
        }
        String deleted = page.deleteLastAttachment();
        assertEquals(page.waitForAttachmentCount(before - 1), before - 1, "The deleted attachment is still listed on " + code + ".");
        page.closeAttachments();
        page.waitForToastToAppearAndClear();
        saveAndVerify(DRAFT);
        page.reopenFromList();
        page.openAttachments();
        List<String> after = page.attachmentRowsWhenLoaded();
        page.closeAttachments();
        log.info("Attachments of {} after save and reopening: {} (deleted [{}])", code, after, deleted);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(after.size(), before - 1, "The deleted attachment of " + code + " came back: " + after);
        softly.assertFalse(com.erp.automation.pages.purchasing.PurchasingDocumentPage.isAttachmentListed(after, deleted),
                "Attachment [" + deleted + "] of " + code + " is still listed after save.");
        softly.assertAll();
    }

    /** Shared test: list → Kanban: the same documents as the list page; a card opens its document; back to the list. Declared with @Test by each screen class. */
    public void userCanSwitchListToKanbanAndBack() {
        requireRows();
        page.waitForListReady();
        List<String> gridCodes = page.visibleListCodes();
        try {
            page.switchToKanbanView();
            List<String> cardCodes = page.kanbanCardCodes();
            log.info("List page: {} | Kanban: {}", gridCodes, cardCodes);
            assertEquals(new java.util.HashSet<>(cardCodes), new java.util.HashSet<>(gridCodes),
                    "Kanban cards differ from the list page. List: " + gridCodes + " | cards: " + cardCodes + ".");
            SoftAssert softly = new SoftAssert();
            Map<String, String> statusByCode = new LinkedHashMap<>();
            for (Map<String, Object> record : page.listRecords()) {
                statusByCode.put(String.valueOf(record.get(page.codeField())), page.statusLabelOf(record));
            }
            for (String code : cardCodes) {
                String shown = page.kanbanCardStatus(code);
                String expected = statusByCode.get(code);
                if (expected != null && !shown.isEmpty()) {
                    softly.assertEquals(shown, expected, "Kanban card " + code + " shows status [" + shown + "].");
                }
            }
            String target = cardCodes.get(new Random().nextInt(cardCodes.size()));
            page.openKanbanCard(target);
            softly.assertEquals(waitUntilEquals(page::code, target), target, "The card of " + target + " opened another document.");
            softly.assertAll();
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

    /** Label of "تجميع حسب" for the status column. */
    protected String statusGroupLabel() {
        return "الحالة";
    }

    /** Shared test: filter (group) the list by status: each group = its status only, and its size = the API count. Declared with @Test by each screen class. */
    public void userCanFilterListByStatus() {
        requireRows();
        page.waitForListReady();
        int total = page.paginationRange()[2];
        page.groupListBy(statusGroupLabel());
        Map<String, Integer> groups = page.groupCounts();
        int sum = groups.values().stream().mapToInt(Integer::intValue).sum();
        log.info("Groups by status: {} (sum {}), list total {}", groups, sum, total);
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(groups.isEmpty(), "Grouping by \"" + statusGroupLabel() + "\" shows no group.");
        // QC run 2026-12-08 20:23 (تحويل مخزني على طلب): the group rows show no status name, so every group
        // was read as "" (6 groups merged into {=2}) and the run stopped on a technical timeout further down.
        if (groups.keySet().stream().anyMatch(String::isBlank)) {
            softly.fail("Grouping by \"" + statusGroupLabel() + "\": the group rows show NO status name (only the count, e.g. "
                    + groups + "); every group must be named after its status.");
            log.warn("Groups by status without a name: {}", groups);
            softly.assertAll();
        }
        softly.assertEquals(sum, total, "Status groups add up to " + sum + " but the list total is " + total + ".");
        for (Map.Entry<String, Integer> group : groups.entrySet()) {
            Integer status = statusCodeOf(group.getKey());
            if (status == null) {
                softly.fail("Group [" + group.getKey() + "] is not a status of " + page.screen().title() + ": " + page.statusLabels());
                continue;
            }
            int api = page.recordsWithStatus(status).size();
            softly.assertEquals(group.getValue().intValue(), api, "Group [" + group.getKey() + "] has " + group.getValue()
                    + " document(s), the API " + api + ".");
        }
        // Each group row and each document under it must show the group's status. QC run 2026-11-26
        // 20:34 PASSED although the "مسودة" and "معتمد" group rows show "ملغي": the row's own status
        // was read but not checked.
        List<com.erp.automation.ui.DocumentList.GroupStatus> groupStatuses = List.of();
        try {
            groupStatuses = page.groupStatuses();
        } catch (RuntimeException unreadable) {
            softly.fail("The documents under each status group could not be read: "
                    + unreadable.getMessage().lines().findFirst().orElse(""));
        }
        for (com.erp.automation.ui.DocumentList.GroupStatus group : groupStatuses) {
            log.info("Group [{}]: its row shows [{}], its documents {}", group.label(), group.rowStatus(), group.childStatuses());
            softly.assertTrue(group.rowStatus().isEmpty() || group.rowStatus().equals(group.label()),
                    "Group [" + group.label() + "] shows status [" + group.rowStatus() + "] on its own row.");
            softly.assertFalse(group.childStatuses().isEmpty(), "Group [" + group.label() + "] shows no documents when expanded.");
            List<String> others = group.childStatuses().stream().filter(st -> !st.equals(group.label())).distinct().toList();
            softly.assertTrue(others.isEmpty(), "Group [" + group.label() + "] holds documents with status " + others + ".");
        }
        softly.assertAll();
    }

    /** Column title of the item code in an import template ("كود الصنف" / "رمز الصنف"). */
    private static boolean isItemCodeHeader(String header) {
        String h = header.trim();
        return h.equals("كود الصنف") || h.equals("رمز الصنف");
    }

    /**
     * Shared test: new document → "الاستيراد من Excel" with the screen's own template ("تحميل النموذج"),
     * filled with one item allowed on this screen and a quantity → the line is added → saved and kept.
     * Declared with @Test by each screen class.
     */
    public void userCanCreateDocumentFromExcel() {
        openNewOrSkip();
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        if (!page.menuItemStates().getOrDefault(InventoryDocumentPage.MENU_IMPORT_EXCEL, false)) {
            throw new SkipException("\"" + InventoryDocumentPage.MENU_IMPORT_EXCEL + "\" is not offered on a new "
                    + page.screen().title() + " (after its required header).");
        }
        // An item this screen accepts (e.g. without movements on بضاعة اول مدة): chosen as for a line, then removed.
        addItemLine();
        String itemCode = page.lineText(0, "code").trim();
        String itemName = page.lineText(0, "itemId").trim();
        page.deleteAllLines();
        assertFalse(itemCode.isEmpty(), "No item could be chosen for the import file.");

        Path dir = page.prepareDownloadFolder("import");
        page.openImportFromExcel();
        Path template = page.downloadImportTemplate(dir);
        int headerRow = 0;
        List<String> headers = List.of();
        // The header row is the one with the column titles: QC run 2026-11-26 20:40, row 1 is a
        // single merged note ("... العمود المظلل (كود الصنف) إلزامي ...") that also contains "كود";
        // the titles are on row 2: كود الصنف، الوحدة، الكمية، التكلفة، الإجمالي، تاريخ الانتاج، تاريخ الانتهاء، البيان.
        for (int row = 1; row <= 5 && headerRow == 0; row++) {
            headers = Downloads.xlsxHeaders(template, row);
            if (headers.size() > 1 && headers.stream().anyMatch(InventoryDocumentBaseTest::isItemCodeHeader)) {
                headerRow = row;
            }
        }
        assertTrue(headerRow > 0, "The template " + template.getFileName() + " has no item-code column: " + headers);
        log.info("Template {}: row {} = {}", template.getFileName(), headerRow, headers);
        Map<String, Object> line = new LinkedHashMap<>();
        String codeHeader = headers.stream().filter(InventoryDocumentBaseTest::isItemCodeHeader).findFirst().orElseThrow();
        line.put(codeHeader, itemCode);
        headers.stream().filter(h -> h.contains("الكمية") && !h.contains("مجانية")).findFirst()
                .ifPresent(h -> line.put(h, Integer.valueOf(QUANTITY)));
        headers.stream().filter(h -> h.trim().equals("التكلفة")).findFirst().ifPresent(h -> line.put(h, Integer.valueOf(COST)));
        headers.stream().filter(h -> h.trim().equals("البيان")).findFirst().ifPresent(h -> line.put(h, "استيراد آلي"));
        Path file = Downloads.xlsxFromTemplate(template, dir.resolve("import-" + page.screen().name() + ".xlsx"), headerRow, List.of(line));
        page.importExcelFile(file);

        SoftAssert softly = new SoftAssert();
        int row = firstItemRow();
        assertTrue(row >= 0, "The import of " + line + " added no line.");
        softly.assertEquals(page.lineText(row, "code").trim(), itemCode, "Imported item code.");
        softly.assertEquals(page.lineText(row, "itemId").trim(), itemName, "Imported item name (filled by the system).");
        if (page.quantityColumn() != null && line.keySet().stream().anyMatch(h -> h.contains("الكمية"))) {
            softly.assertEquals(page.lineNumber(row, page.quantityColumn()).compareTo(new BigDecimal(QUANTITY)), 0, "Imported quantity.");
        }
        softly.assertFalse(page.lineText(row, "uomId").isBlank(), "\"الوحدة\" of the imported line is empty.");
        softly.assertAll();

        // Complete and save it like any new document.
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        if (page.costColumn() != null && page.lineText(row, page.costColumn()).isBlank()) {
            page.setLineNumber(row, page.costColumn(), COST);
        }
        page.fillLineExtras(row);
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
        List<String> lines = page.linesSnapshot();
        String code = saveAndVerify(statusAfterSave());
        page.reopenFromList();
        page.waitForGridToSettle();
        assertEquals(page.linesSnapshot(), lines, "Lines of " + code + " (imported from Excel) changed after save.");
    }

    /** Shared test: Delete a Draft: success, not in the API any more, not found by the list search. Declared with @Test by each screen class. */
    public void userCanDeleteDraft() {
        String code = draftForDestructiveTest();
        requireEnabled(ACTION_DELETE, code);
        ActionOutcome outcome = performAndRecord(form, "delete", () -> {
            page.clickDelete();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("delete"), "Deleting " + code + " was refused: " + outcome);
        waitUntil(code + " to leave the API", Duration.ofSeconds(15), () -> page.recordWithCode(code) == null);
        assertNotInList(code);
    }

    /**
     * The outer list, searched by {@code code}, does not show it (QC request 2026-11-26: a deleted
     * document is looked for in the list too, not only in the API).
     */
    protected void assertNotInList(String code) {
        if (!becomesTrue(Duration.ofSeconds(15), () -> !page.isFormOpen())) {
            log.info("The form is still open after deleting {} → closing it.", code);
            page.closeForm();
        }
        page.waitForListReady();
        page.searchList(code);
        page.waitForGridToSettle();
        // The search answers after a moment: wait (max 10 s) until it no longer shows the code.
        becomesTrue(Duration.ofSeconds(10), () -> !page.visibleListCodes().contains(code));
        pause(1000); // and check it stays so (a late answer would bring it back)
        List<String> shown = page.visibleListCodes();
        log.info("List searched for {}: {}", code, shown.isEmpty() ? "no row" : shown);
        assertFalse(shown.contains(code), "Deleted " + code + " is still shown in the list: " + shown);
    }

    /** Shared test: Approve a Draft: status changes, approval date is today, edit/delete follow the approved rule. Declared with @Test by each screen class. */
    public void userCanApproveDraft() {
        if (statusAfterApproval() == null) {
            throw new SkipException(page.screen().title() + " has no approval.");
        }
        String code = draftForDestructiveTest();
        requireEnabled(ACTION_APPROVE, code);
        ActionOutcome outcome = performAndRecord(form, "approv", () -> {
            page.clickApproveOrDisapprove();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("approv"), "Approving " + code + " was refused: " + outcome);
        page.reopenFromList();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(waitUntilEquals(page::statusLabel, statusAfterApproval()), statusAfterApproval(),
                "Status of " + code + " after approval.");
        softly.assertTrue(page.approvalDate().startsWith(LocalDate.now().toString()),
                "Approval date of " + code + " is [" + page.approvalDate() + "], expected today.");
        ToolbarRule rule = toolbarRules().get(statusAfterApproval());
        if (rule != null) {
            assertToolbar(softly, rule, code);
        }
        softly.assertAll();
    }

    /** Shared test: Disapprove an Approved document: back to Draft. Declared with @Test by each screen class. */
    public void userCanDisapproveApproved() {
        if (statusAfterApproval() == null) {
            throw new SkipException(page.screen().title() + " has no approval.");
        }
        String code = draftForDestructiveTest();
        requireEnabled(ACTION_APPROVE, code);
        page.clickApproveOrDisapprove();
        page.confirmDialog();
        page.reopenFromList();
        if (!statusAfterApproval().equals(waitUntilEquals(page::statusLabel, statusAfterApproval()))) {
            fail("Approving " + code + " did not give [" + statusAfterApproval() + "]: " + page.statusLabel());
        }
        if (!page.waitForActionEnabled(ACTION_APPROVE)) {
            throw new SkipException("\"عدم اعتماد\" is not offered on an approved " + page.screen().title() + ".");
        }
        ActionOutcome outcome = performAndRecord(form, "approv", () -> {
            page.clickApproveOrDisapprove();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("approv"), "Disapproving " + code + " was refused: " + outcome);
        page.reopenFromList();
        assertEquals(waitUntilEquals(page::statusLabel, DRAFT), DRAFT, "Status of " + code + " after disapproval.");
    }

    /** Shared test: Cancel a Draft: Cancelled after reload, and the document is read-only. Declared with @Test by each screen class. */
    public void userCanCancelDraft() {
        String code = draftForDestructiveTest();
        if (!page.hasAction(ACTION_CANCEL)) {
            throw new SkipException(page.screen().title() + " has no \"إلغاء\".");
        }
        requireEnabled(ACTION_CANCEL, code);
        ActionOutcome outcome = performAndRecord(form, "cancel", () -> {
            page.clickCancelDocument();
            page.confirmDialog();
        });
        assertFalse(outcome.isRejected("cancel"), "Cancelling " + code + " was refused: " + outcome);
        page.reopenFromList();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(waitUntilEquals(page::statusLabel, CANCELLED), CANCELLED, "Status of " + code + " after cancel.");
        for (String action : List.of(ACTION_EDIT, ACTION_APPROVE, ACTION_CANCEL, ACTION_ATTACHMENTS)) {
            if (page.hasAction(action)) {
                softly.assertFalse(page.isActionEnabled(action), "\"" + action + "\" must be disabled on the cancelled " + code + ".");
            }
        }
        softly.assertAll();
    }

    // =====================================================================
    // 50–69: shared checks of an opened document
    // =====================================================================

    /** One row per status that has a toolbar rule (no page object here: the browser is not open yet). */
    @DataProvider(name = "statusesWithRule")
    public Object[][] statusesWithRule() {
        return toolbarRules().keySet().stream().sorted().map(label -> new Object[]{label}).toArray(Object[][]::new);
    }

    /** Shared test: Toolbar of a document matches its status (enabled / disabled actions observed in QC). Declared with @Test by each screen class. */
    public void toolbarMatchesStatus(String label) {
        Integer code = statusCodeOf(label);
        if (code == null) {
            fail("Status [" + label + "] is not known on " + page.screen().title() + ": " + page.statusLabels());
        }
        Optional<Map<String, Object>> record = page.openRandomWithStatus(code);
        if (record.isEmpty()) {
            throw new SkipException("QC has no [" + label + "] document on " + page.screen().title() + ".");
        }
        String number = page.waitForCode();
        page.waitForGridToSettle();
        SoftAssert softly = new SoftAssert();
        assertToolbar(softly, toolbarRules().get(label), number + " [" + label + "]");
        softly.assertAll();
    }

    /** Shared test: "⋮" of a saved document offers the expected items. Declared with @Test by each screen class. */
    public void formMenuOffersExpectedItems() {
        if (expectedMenuItems().isEmpty()) {
            throw new SkipException(page.screen().title() + " has no \"⋮\" items to check.");
        }
        openRandomOrSkip(r -> true);
        Map<String, Boolean> items = page.menuItemStates();
        SoftAssert softly = new SoftAssert();
        for (String item : expectedMenuItems()) {
            softly.assertTrue(items.containsKey(item), "\"⋮\" has no [" + item + "]: " + items.keySet());
        }
        softly.assertAll();
    }

    /** Shared test: ⋮ → التصدير الى Excel: an .xlsx with the document's items is downloaded. Declared with @Test by each screen class. */
    public void userCanExportDocumentToExcel() {
        openRandomOrSkip(r -> true);
        if (!page.hasAction(ACTION_MENU) || !page.menuItemStates().getOrDefault(MENU_EXPORT_EXCEL, false)) {
            throw new SkipException("\"" + MENU_EXPORT_EXCEL + "\" is not offered on " + page.screen().title() + ".");
        }
        String code = page.waitForCode();
        page.waitForGridToSettle();
        List<String> items = page.lineTexts("code").stream().filter(s -> !s.isBlank()).toList();
        Path dir = page.prepareDownloadFolder("excel");
        page.clickMenuItem(MENU_EXPORT_EXCEL);
        Path xlsx = page.waitForDownloadedFile(dir, ".xlsx", Duration.ofSeconds(60));
        assertTrue(Downloads.fileStartsWith(xlsx, "PK"), xlsx.getFileName() + " is not an .xlsx (zip) file.");
        String content = Downloads.xlsxText(xlsx);
        SoftAssert softly = new SoftAssert();
        for (String item : items) {
            softly.assertTrue(content.contains(item), "Item [" + item + "] of " + code + " is missing in the Excel file.");
        }
        softly.assertAll();
    }

    /** Shared test: Print preview of a random document shows its number; save as PDF downloads a PDF. Declared with @Test by each screen class. */
    public void userCanPrintDocumentAsPdf() {
        openRandomOrSkip(r -> true);
        if (!page.hasAction(ACTION_PRINT) || !page.isActionEnabled(ACTION_PRINT)) {
            throw new SkipException("\"طباعة\" is not offered on " + page.screen().title() + ".");
        }
        String code = page.waitForCode();
        Path dir = page.prepareDownloadFolder("pdf");
        String preview = page.openPrintPreviewWithRandomTemplate();
        assertTrue(preview.contains(code), "The print preview does not show " + code + ".");
        // The button is drawn after the preview: wait for it (max 5 s). Missing = the test FAILS:
        // QC run 2026-11-26 18:10 (OBO2610-000043) passed without any PDF (it returned when the
        // button was not found).
        boolean pdfOffered = becomesTrue(Duration.ofSeconds(5), page::hasPreviewPdfButton);
        if (!pdfOffered) {
            page.closePrintPreview();
            if (!printOffersPdf()) {
                throw new SkipException("\"حفظ كـ PDF\" is not part of the print preview of " + page.screen().title() + ".");
            }
            org.testng.Assert.fail("The print preview of " + code + " offers no \"حفظ كـ PDF\": no PDF can be saved.");
        }
        page.savePreviewAsPdf();
        Path pdf = page.waitForDownloadedFile(dir, ".pdf", Duration.ofSeconds(60));
        assertTrue(Downloads.fileStartsWith(pdf, "%PDF"), pdf.getFileName() + " is not a PDF file.");
    }

    /** Shared test: Transaction log: the first entry is the creation. Declared with @Test by each screen class. */
    public void userCanViewTransactionLog() {
        openRandomOrSkip(r -> true);
        if (!page.hasAction(ACTION_LOG)) {
            throw new SkipException(page.screen().title() + " has no transaction log.");
        }
        String code = page.waitForCode();
        List<String> actions = page.readTransactionLog();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(actions.isEmpty(), "Transaction log of " + code + " is empty.");
        softly.assertEquals(actions.isEmpty() ? "" : actions.get(0), LOG_CREATED, "The first log entry of " + code + " must be the creation.");
        softly.assertAll();
    }

    /** Shared test: Close a viewed document and a new one: each returns to the list. Declared with @Test by each screen class. */
    public void userCanExitDocument() {
        openRandomOrSkip(r -> true);
        String viewed = page.waitForCode();
        page.clickAction(ACTION_EXIT);
        page.confirmDialogIfShown(Duration.ofSeconds(1));
        assertBackOnList("closing " + viewed + " in view mode");
        exitDraft();
        if (page.canCreate()) {
            page.clickNew();
            form.waitForMode(DocumentForm.Mode.ADD);
            page.clickAction(ACTION_EXIT);
            page.confirmDialogIfShown(Duration.ofSeconds(2));
            assertBackOnList("closing a new document");
        }
    }

    /** Shared test: Journal entry of an approved document is balanced: total debit = total credit > 0. Declared with @Test by each screen class. */
    public void journalEntryOfApprovedDocumentIsBalanced() {
        Integer approved = statusAfterApproval() == null ? null : statusCodeOf(statusAfterApproval());
        if (approved == null) {
            throw new SkipException(page.screen().title() + " has no approval, so no journal entry.");
        }
        // Any EXISTING approved document (whatever its items). The toolbar is checked once it is
        // open: QC run 2026-11-26 18:28 skipped because "قيد اليومية" was looked for on the list.
        page.openRandomWithStatus(approved)
                .orElseThrow(() -> new SkipException("QC has no approved document on " + page.screen().title() + "."));
        String code = page.waitForCode();
        log.info("Approved document chosen: {} [{}]", code, page.statusLabel());
        if (!page.hasAction(InventoryDocumentPage.ACTION_JOURNAL)) {
            throw new SkipException(page.screen().title() + " has no \"قيد اليومية\" (checked on the approved " + code + ").");
        }
        if (!page.waitForActionEnabled(InventoryDocumentPage.ACTION_JOURNAL)) {
            fail("\"قيد اليومية\" is disabled on the approved " + code + ".");
        }
        var lines = page.readJournalEntry();
        BigDecimal debit = lines.stream().map(l -> l.debit()).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credit = lines.stream().map(l -> l.credit()).reduce(BigDecimal.ZERO, BigDecimal::add);
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(lines.isEmpty(), "The journal entry of " + code + " has no line.");
        softly.assertEquals(debit.compareTo(credit), 0, "Journal entry of " + code + " is not balanced: debit "
                + debit + " ≠ credit " + credit + " " + lines);
        softly.assertAll();
    }

    /** Shared test: The document total in the list (API) equals the sum of its line totals. Declared with @Test by each screen class. */
    public void documentTotalEqualsSumOfLines() {
        String field = balanceField();
        if (field == null || page.totalColumn() == null) {
            throw new SkipException(page.screen().title() + " has no document total to compare.");
        }
        Map<String, Object> record = openRandomOrSkip(r -> r.get(field) instanceof Number);
        String code = page.waitForCode();
        page.waitForGridToSettle();
        BigDecimal sum = BigDecimal.ZERO;
        int lines = page.lineCount();
        for (int row = 0; row < lines; row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                sum = sum.add(page.lineNumber(row, page.totalColumn()));
            }
        }
        BigDecimal total = new BigDecimal(String.valueOf(record.get(field)));
        String foreignField = foreignBalanceField();
        if (foreignField == null) {
            assertEquals(total.setScale(2, java.math.RoundingMode.HALF_UP), sum.setScale(2, java.math.RoundingMode.HALF_UP),
                    "Total of " + code + " (" + field + " in the list) differs from the sum of its " + lines + " line totals.");
            return;
        }
        // QC run 2026-11-30 15:07 (أمر الصرف DO2611T9-000029, الجنيه الإسترليني, التعادل 11): the line
        // totals are in the document currency (20); "balance" is in the local currency (220 = 20 × 11)
        // and "forignBalance" in the document currency (20). Both are checked.
        BigDecimal factor = record.get(currencyFactorField()) instanceof Number n
                ? new BigDecimal(String.valueOf(n)) : BigDecimal.ONE;
        Object foreignValue = record.get(foreignField);
        SoftAssert softly = new SoftAssert();
        if (foreignValue instanceof Number) {
            softly.assertEquals(new BigDecimal(String.valueOf(foreignValue)).setScale(2, java.math.RoundingMode.HALF_UP),
                    sum.setScale(2, java.math.RoundingMode.HALF_UP),
                    "Total of " + code + " in its currency (" + foreignField + " in the list, " + record.get("currencyName")
                            + ") differs from the sum of its " + lines + " line totals.");
        } else if (factor.compareTo(BigDecimal.ONE) != 0) {
            // QC 2026-11-30 (ShipmentV/filter/1 and /2): "forignBalance" is only given for a foreign
            // currency (31 of 150 supply orders, all with a factor ≠ 1); the local-currency orders
            // have none, and "balance" alone is compared below (factor 1).
            softly.fail(code + " (" + record.get("currencyName") + ", factor " + factor + ") has no " + foreignField + " in the list.");
        }
        softly.assertEquals(total.setScale(2, java.math.RoundingMode.HALF_UP),
                sum.multiply(factor).setScale(2, java.math.RoundingMode.HALF_UP),
                "Total of " + code + " in the local currency (" + field + " in the list) differs from the sum of its "
                        + lines + " line totals (" + sum + ") × " + currencyFactorField() + " (" + factor + ").");
        log.info("{}: lines {} × factor {} = {}; {} = {}, {} = {}.", code, sum, factor, sum.multiply(factor),
                foreignField, foreignValue, field, total);
        softly.assertAll();
    }

    /**
     * Hook: API field of the document total in the document currency (e.g. "forignBalance"); null
     * (default) when {@link #balanceField()} is compared with the line totals directly.
     */
    protected String foreignBalanceField() {
        return null;
    }

    /** Hook: API field of the currency factor ("التعادل") of a document. */
    protected String currencyFactorField() {
        return "currencyFactor";
    }

    // =====================================================================
    // Reusable steps
    // =====================================================================

    /** Hook: API field of the document total ("balance"); {@code null} when the screen has none. */
    protected String balanceField() {
        return null;
    }

    /** col-id → header of the list grid. */
    protected Map<String, String> readListColumns() {
        return page.listHeaderColumns();
    }

    /** SKIPS when the list has no row (e.g. "طلب التحويل" in QC). */
    protected void requireRows() {
        if (!page.listHasRows()) {
            throw new SkipException("The list of " + page.screen().title() + " is empty in QC.");
        }
    }

    /** A document number shown on the current list page; SKIPS when the list shows none. */
    protected String randomVisibleCode() {
        List<String> codes = page.visibleListCodes();
        if (codes.isEmpty()) {
            throw new SkipException("The list of " + page.screen().title() + " shows no document number.");
        }
        return codes.get(random.nextInt(codes.size()));
    }

    /** "جديد" → Add mode; SKIPS when the screen has no "جديد". */
    protected void openNewOrSkip() {
        if (!page.canCreate() || !page.isNewButtonShown()) {
            throw new SkipException(page.screen().title() + " has no \"جديد\".");
        }
        page.clickNew();
        form.waitForMode(DocumentForm.Mode.ADD);
        page.waitForFormReady();
    }

    /** Opens a random document matching {@code filter}; SKIPS when QC has none. */
    protected Map<String, Object> openRandomOrSkip(Predicate<Map<String, Object>> filter) {
        return page.openRandom(filter)
                .orElseThrow(() -> new SkipException("QC has no document for this scenario on " + page.screen().title() + "."));
    }

    /**
     * API filter of the Drafts the tests may open and save again (default: every Draft). A screen
     * whose QC data has Drafts without a required header field overrides it (QC run 2026-11-29
     * 13:58: supply order RO2610T7-000046 has no "الفرع" / "المخزن", so saving it after editing
     * "البيان" shows "هذا الحقل مطلوب" and nothing is saved).
     */
    protected Predicate<Map<String, Object>> savableDraft() {
        return r -> true;
    }

    /** True when API field {@code field} of {@code record} has a value. */
    protected static boolean hasValue(Map<String, Object> record, String field) {
        Object value = record.get(field);
        return value != null && !String.valueOf(value).isBlank() && !"null".equals(String.valueOf(value));
    }

    /** Opens a random Draft accepted by {@link #savableDraft()}; SKIPS when QC has none. */
    protected Map<String, Object> openDraftOrSkip() {
        Integer draft = statusCodeOf(DRAFT);
        if (draft == null) {
            throw new SkipException(page.screen().title() + " has no Draft status.");
        }
        Predicate<Map<String, Object>> savable = savableDraft();
        return page.openRandomDocument(r -> page.statusCode(r) == draft && savable.test(r))
                .orElseThrow(() -> new SkipException("QC has no complete Draft on " + page.screen().title() + "."));
    }

    /**
     * A Draft the test may delete / approve / cancel: a new one when the screen can create it,
     * otherwise an existing one. Returns its number.
     */
    protected String draftForDestructiveTest() {
        if (createsFromForm()) {
            String code = createDocumentOrSkip();
            String status = page.statusLabel();
            if (DRAFT.equals(status) || statusAfterSave() == null || statusAfterSave().equals(status)) {
                return code;
            }
            log.warn("{} was saved as [{}], not Draft → using an existing Draft.", code, page.statusLabel());
        }
        openDraftOrSkip();
        return page.waitForCode();
    }

    /** Status code of {@code label} on this screen, or null. */
    protected Integer statusCodeOf(String label) {
        return page.statusLabels().entrySet().stream().filter(e -> e.getValue().equals(label))
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** SKIPS when toolbar action {@code id} is missing, FAILS when it is there but stays disabled. */
    protected void requireEnabled(String id, String code) {
        if (!page.hasAction(id)) {
            throw new SkipException(page.screen().title() + " has no \"" + id + "\".");
        }
        assertTrue(page.waitForActionEnabled(id), "\"" + id + "\" is disabled on " + code + ".");
    }

    protected void assertToolbar(SoftAssert softly, ToolbarRule rule, String what) {
        for (String id : rule.enabled()) {
            softly.assertTrue(page.hasAction(id) && page.isActionEnabled(id), "\"" + id + "\" must be enabled on " + what + ".");
        }
        for (String id : rule.disabled()) {
            softly.assertFalse(page.hasAction(id) && page.isActionEnabled(id), "\"" + id + "\" must be disabled on " + what + ".");
        }
    }

    /**
     * Edit mode ({@code /edit/} or {@code /view-approved/}) with an editable "البيان", then a short
     * settle: QC run 2026-11-26 17:29, typing at once after "تعديل" made "تراجع" go back to a
     * half-typed value ([بضاعة]) instead of the saved one.
     */
    protected void waitForEditMode() {
        waitUntil("edit mode", Duration.ofSeconds(15),
                () -> driver.getCurrentUrl().contains("/edit/") || driver.getCurrentUrl().contains("/view-approved/"));
        waitUntil("an editable description", Duration.ofSeconds(10), page::isNoteEditable);
        page.waitForGridToSettle();
        pause(EDIT_MODE_SETTLE_MILLIS);
    }

    /** Wait after "تعديل" before the first change. */
    protected static final long EDIT_MODE_SETTLE_MILLIS = 1500;

    /**
     * Waits (max 10 s) until "البيان" of the opened document shows its SAVED value — the one the API
     * list returned for it — and returns it. QC run 2026-11-26 17:29 (OBO2610-000039): the value was
     * read before the form had loaded it ([] instead of the saved text).
     */
    protected String waitForSavedNote(Map<String, Object> record) {
        Object fromApi = record == null ? null : record.get("note");
        String expected = fromApi == null ? "" : String.valueOf(fromApi).trim();
        String shown = waitUntilEquals(() -> page.note().trim(), expected);
        if (!expected.equals(shown)) {
            log.warn("\"البيان\" shows [{}], the API has [{}] → the shown value is used.", shown, expected);
        }
        log.info("Saved \"البيان\": [{}]", page.note());
        return page.note();
    }

    protected String waitUntilChanges(String previous) {
        long end = System.currentTimeMillis() + 10_000;
        String now = page.code();
        while ((now.isEmpty() || now.equals(previous)) && System.currentTimeMillis() < end) {
            pause(POLL_MILLIS);
            now = page.code();
        }
        return now;
    }

    protected void assertBackOnList(String afterWhat) {
        waitUntil("the list after " + afterWhat, Duration.ofSeconds(15), () -> !page.isFormOpen());
        page.waitForListReady();
    }

    /** "جديد" → {@link #fillNewDocument()} → save; SKIPS when the screen cannot create here. */
    protected String createDocumentOrSkip() {
        return createDocumentOrSkip(() -> { });
    }

    /** Like {@link #createDocumentOrSkip()}, {@code beforeSave} runs once the form is filled. */
    protected String createDocumentOrSkip(Runnable beforeSave) {
        if (!createsFromForm()) {
            throw new SkipException(page.screen().title() + " documents are not created from an empty form here.");
        }
        openNewOrSkip();
        fillNewDocument();
        // The lines as they will be saved: QC run 2026-11-26 16:24, committing the last cell of a line
        // ("البيان") left a copy of the line (same item) that the save removes anyway.
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
        beforeSave.run();
        String code = saveAndVerify(statusAfterSave());
        log.info("Created {} on {}.", code, page.screen().title());
        return code;
    }

    /**
     * Hook: fills a new document completely. Default: the required header selects of the page in
     * order, every optional header field ({@link InventoryDocumentPage#fillOptionalHeader()}),
     * "البيان", then one item line with every editable cell ({@link #fillLine(int)}).
     */
    protected void fillNewDocument() {
        page.fillSelectsInOrder(page.headerSelectsToFill(), MAX_DEPENDENT_ATTEMPTS);
        page.fillOptionalHeader();
        page.setNote(uniqueNote());
        addItemLine();
    }

    /** Every editable cell (dates, texts, options) of the item lines already in the grid (downloaded ones). */
    protected void fillExtrasOnItemLines() {
        int lines = page.lineCount();
        for (int row = 0; row < lines; row++) {
            if (!page.lineText(row, "code").isEmpty()) {
                page.fillLineExtras(row);
            }
        }
    }

    /** Adds one item line (a different item on every attempt when one is refused); returns its code. */
    protected String addItemLine() {
        page.deleteEmptyLines();
        int row = page.addLine();
        for (int attempt = 1; attempt <= MAX_ITEM_ATTEMPTS; attempt++) {
            String item = selectLineItem(row);
            String code = page.lineText(row, "code");
            if (page.lineText(row, "uomId").isEmpty() || code.isEmpty()) {
                form.closeEmptyItemSearchDialog();
                log.warn("Item {} did not load into line {} → another item ({}/{}).", item, row + 1, attempt, MAX_ITEM_ATTEMPTS);
                continue;
            }
            if (linesNeedStock() && page.lineColumnsShown().contains("availableQty")
                    && page.lineNumber(row, "availableQty").compareTo(new BigDecimal(QUANTITY)) < 0) {
                log.warn("Item {} has only {} in stock → another item ({}/{}).", item,
                        page.lineNumber(row, "availableQty"), attempt, MAX_ITEM_ATTEMPTS);
                continue;
            }
            fillLine(row);
            page.stopCellEditing();
            log.info("Line {}: {} ({}) × {}", row + 1, item, code, QUANTITY);
            return code;
        }
        fail("No accepted item found for the new line after " + MAX_ITEM_ATTEMPTS + " attempts.");
        return "";
    }

    /**
     * Hook: true when the screen needs an item that never had a movement (بضاعة اول مدة: the
     * server refuses an item with movements, "لايمكن اتمام العملية هناك حركات سابقة").
     */
    protected boolean needsItemWithoutMovements() {
        return false;
    }

    /**
     * Hook: the item to use first on a new line (e.g. an item the QC team defined for this screen);
     * {@code null} = none. When the server refuses it, the screen sets {@link #avoidPreferredItem}.
     */
    protected String preferredItem() {
        return null;
    }

    /** True while the preferred item was refused for the document being saved. */
    protected boolean avoidPreferredItem;

    /**
     * Hook: true = every line uses {@link #preferredItem()} and nothing else (no fallback item);
     * a line whose item cannot be chosen fails the step.
     */
    protected boolean onlyPreferredItem() {
        return false;
    }

    /** The item search drops spaces: the longest word of a name finds it. */
    private static String longestWord(String name) {
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .max(java.util.Comparator.comparingInt(String::length)).orElse(name);
    }

    /** Items without movements not used yet in this run (read once per test class). */
    private final java.util.Deque<String> freshItems = new java.util.ArrayDeque<>();
    private boolean freshItemsRead;

    /**
     * Item for line {@code row}: an item without movements when the screen needs one (a different
     * one every time), otherwise a random item.
     */
    protected String selectLineItem(int row) {
        if (!needsItemWithoutMovements()) {
            return page.selectRandomItem(row);
        }
        String preferred = preferredItem();
        if (preferred != null && onlyPreferredItem()) {
            log.info("Line {} → the item defined for this screen: [{}]", row + 1, preferred);
            return page.selectItem(row, longestWord(preferred), preferred);
        }
        if (preferred != null && !avoidPreferredItem) {
            try {
                return page.selectItem(row, longestWord(preferred), preferred);
            } catch (RuntimeException notOffered) {
                log.warn("Preferred item [{}] could not be chosen ({}) → another item.", preferred, notOffered.getMessage());
                page.stopCellEditing();
            }
        }
        if (!freshItemsRead) {
            freshItems.addAll(page.itemsWithoutMovements(40));
            freshItemsRead = true;
        }
        String name = freshItems.poll();
        if (name == null) {
            log.warn("No item without movements left → a random item.");
            return page.selectRandomItem(row);
        }
        try {
            return page.selectItem(row, longestWord(name), name);
        } catch (RuntimeException notOffered) {
            log.warn("Item [{}] could not be chosen ({}) → a random item.", name, notOffered.getMessage());
            page.stopCellEditing();
            return page.selectRandomItem(row);
        }
    }

    /**
     * Hook: every editable cell of a new line once its item is loaded: the quantity, the cost (when
     * the line lets it change), then dates, texts and options ({@link InventoryDocumentPage#fillLineExtras}).
     */
    protected void fillLine(int row) {
        if (page.quantityColumn() != null) {
            page.setLineNumber(row, page.quantityColumn(), QUANTITY);
        }
        if (page.costColumn() != null) {
            try {
                page.setLineNumber(row, page.costColumn(), COST);
            } catch (RuntimeException locked) {
                log.info("Cost of line {} is not editable ({}) → kept.", row + 1, locked.getMessage());
            }
        }
        page.fillLineExtras(row);
    }

    /**
     * Saves and verifies the RESULT: confirmation → success toast → view mode → number →
     * "البيان" persisted → status (when {@code expectedStatus} is not null).
     *
     * @return the saved document's number.
     */
    protected String saveAndVerify(String expectedStatus) {
        String note = page.note();
        if (!note.startsWith(notePrefix())) {
            note = uniqueNote();
            page.setNote(note);
        }
        page.stopCellEditing();
        page.deleteEmptyLines();
        page.deleteDuplicateItemLines();
        assertTrue(page.waitForActionEnabled(ACTION_SAVE), "\"حفظ\" stayed disabled. Required errors: "
                + form.fieldsWithRequiredError());
        DocumentForm.Toast toast = null;
        for (int attempt = 1; attempt <= MAX_SAVE_RETRIES; attempt++) {
            page.startRecordingSaveRequest();
            page.clickSave();
            Optional<DocumentForm.Toast> early = form.waitForConfirmationDialogOrToast();
            if (early.isPresent() && early.get().isError()) {
                fail("Save was rejected before confirmation: " + early.get() + " | required errors: "
                        + form.fieldsWithRequiredError());
            }
            page.confirmDialog();
            toast = form.waitForConfirmationDialogOrToast().orElse(null);
            for (int question = 1; toast == null && question <= MAX_SAVE_QUESTIONS; question++) {
                if (!page.confirmDialogIfShown(Duration.ofSeconds(2))) {
                    break;
                }
                log.warn("Save asked to continue ({}) → confirmed.", question);
                toast = form.waitForConfirmationDialogOrToast().orElse(null);
            }
            if (toast == null) {
                toast = form.waitForToast();
            }
            if (!toast.isError() || attempt == MAX_SAVE_RETRIES || !recoverFromSaveError(toast, attempt)) {
                break;
            }
            log.warn("Save refused [{}] → the screen changed its data, saving again ({}/{}).",
                    toast.fullText().replace('\n', ' '), attempt, MAX_SAVE_RETRIES);
            page.waitForToastToAppearAndClear();
            page.stopCellEditing();
            page.deleteEmptyLines();
            page.deleteDuplicateItemLines();
            assertTrue(page.waitForActionEnabled(ACTION_SAVE), "\"حفظ\" stayed disabled after changing the data.");
        }
        assertFalse(toast.isError(), "Save failed on the server: " + toast + " | lines sent: " + page.lastSavedLines());

        waitUntil("view mode after save", Duration.ofSeconds(20), () -> form.isInMode(DocumentForm.Mode.VIEW));
        String code = page.waitForCode();
        String shownNote = page.waitForNote(note);
        if (!note.equals(shownNote)) {
            page.reopenFromList();
            shownNote = page.waitForNote(note);
        }
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(toast.fullText().contains(SAVE_SUCCESS_MESSAGE) || toast.isSuccess(), "Unexpected save message: " + toast);
        softly.assertEquals(shownNote, note, "\"البيان\" was not persisted in " + code + ".");
        if (expectedStatus != null) {
            softly.assertEquals(waitUntilEquals(page::statusLabel, expectedStatus), expectedStatus,
                    "Unexpected status after saving " + code + ".");
        }
        softly.assertAll();
        log.info("Saved {} [{}]", code, page.statusLabel());
        return code;
    }

    /** Saves tried by {@link #saveAndVerify} when the screen can recover from the refusal. */
    protected static final int MAX_SAVE_RETRIES = 5;

    /**
     * Hook: the server refused a save with {@code toast}. A screen that knows the reason and can
     * change its data (another item, another warehouse …) does so and returns true, and the save
     * is tried again. Default: false (the refusal fails the test).
     */
    protected boolean recoverFromSaveError(DocumentForm.Toast toast, int attempt) {
        return false;
    }

    /** {@code value} as a number ("" → 0). */
    protected static BigDecimal number(String value) {
        String digits = value == null ? "" : value.replaceAll("[^0-9.\\-]", "");
        return digits.isEmpty() || "-".equals(digits) ? BigDecimal.ZERO : new BigDecimal(digits);
    }

    /** Values of {@code list} without blanks, as a list. */
    protected static List<String> nonBlank(List<String> list) {
        List<String> out = new ArrayList<>();
        list.stream().filter(s -> s != null && !s.isBlank()).forEach(out::add);
        return out;
    }
}
