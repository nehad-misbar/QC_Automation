package com.erp.automation.ui;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Reads a screen's records through the application's own API, from inside
 * the logged-in browser.
 *
 * <p>Why: the list shows the status ("الحالة"), but not everything a
 * scenario may need, for example whether a requisition is linked to a
 * quotation or an invoice. The API returns those flags:
 * {@code recordStatus}, {@code isApproved}, {@code isCanceled},
 * {@code isInvoice}, {@code totalQutotaionCount}, and so on.</p>
 *
 * <p>How: the request runs in the page with {@code fetch}. It uses the
 * bearer token the app keeps in the {@code authToken} cookie, so no
 * credentials are handled by the test. The API host is the one the page
 * itself calls (read from the browser's resource timings), so nothing is
 * hard-coded per environment.</p>
 *
 * <pre>
 * DocumentApi api = new DocumentApi(driver, "PurchasRequisitions");
 * Map&lt;String, Object&gt; draft = api.randomRecord(r -&gt; api.intOf(r, "recordStatus") == 0);
 * </pre>
 */
public class DocumentApi {

    /** Records read per request; every Purchasing screen has far fewer in QC. */
    private static final int PAGE_SIZE = 1000;

    private final WebDriver driver;
    private final String resource;
    private final Random random = new Random();
    /**
     * The records the screen's list shows, out of all those the API returns (default: all). Set by a
     * screen whose list sends a filter of its own; see {@link #restrictTo(Predicate, String)}.
     */
    private Predicate<Map<String, Object>> listFilter = r -> true;
    private String listFilterDescription = "";

    /**
     * @param resource API resource name as the app spells it,
     *                 e.g. {@code PurchasRequisitions}. When the screen's
     *                 filter endpoint has an extra part, pass the whole path:
     *                 local purchase invoices read
     *                 {@code PurchasInvoice/filter/0} (QC 2026-11-05;
     *                 {@code PurchasInvoice/filter} answers 405).
     */
    public DocumentApi(WebDriver driver, String resource) {
        this.driver = driver;
        this.resource = resource;
    }

    /** Tries of one API call when the server answers 429 (too many requests). */
    private static final int MAX_TRIES = 5;

    /**
     * Runs {@code call} again while it answers {@code "ERROR: HTTP 429 …"}, waiting the server's
     * Retry-After (seconds) or 1, 2, 4, 8 s. Run 2026-12-03 13:06 (إشعارات اوامر الاستلام,
     * userCanFilterListByStatus): one count per group, read back to back, got HTTP 429 and failed
     * the test although the grouping was right.
     */
    private Object withRetryOn429(String what, java.util.function.Supplier<Object> call) {
        for (int attempt = 1; ; attempt++) {
            Object result = call.get();
            if (!(result instanceof String error) || !error.contains("HTTP 429") || attempt == MAX_TRIES) {
                return result;
            }
            java.util.regex.Matcher after = java.util.regex.Pattern.compile("retry-after=(\\d+)").matcher(error);
            long waitMs = after.find() ? Math.min(30, Long.parseLong(after.group(1))) * 1000L : 1000L << (attempt - 1);
            org.slf4j.LoggerFactory.getLogger(DocumentApi.class)
                    .warn("{}: HTTP 429 (too many requests), try {}/{} → again in {} ms.", what, attempt, MAX_TRIES, waitMs);
            try {
                Thread.sleep(waitMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return result;
            }
        }
    }

    /** All records of the screen, as returned by {@code POST /api/<resource>/filter}. */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> findAll() {

        Object result = withRetryOn429(resource, () -> ((JavascriptExecutor) driver).executeAsyncScript(
                "const [resource, take, done] = arguments;"
                        + "const cookie = document.cookie.split(';').map(c => c.trim())"
                        + "  .find(c => c.startsWith('authToken='));"
                        + "if (!cookie) { done('ERROR: no authToken cookie (not logged in?)'); return; }"
                        + "const token = decodeURIComponent(cookie.substring('authToken='.length));"
                        + "const api = performance.getEntriesByType('resource').map(e => e.name)"
                        + "  .map(n => n.match(/^(https?:\\/\\/[^/]+\\/api)\\//)).find(m => m);"
                        + "if (!api) { done('ERROR: API host not found in resource timings'); return; }"
                        + "const body = {skip: 0, take: take, columnSettings: [],"
                        + "  distinctField: {aggregation: 0, dataType: '', fieldName: ''},"
                        + "  filters: [], multiSelectField: [],"
                        + "  sorting: {fieldName: '', isDescending: false}, searchTerm: ''};"
                        + "fetch(api[1] + '/' + resource, {method: 'POST',"
                        + "  headers: {'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token},"
                        + "  body: JSON.stringify(body)})"
                        + ".then(r => r.ok ? r.json() : Promise.reject('HTTP ' + r.status"
                        + "  + ' retry-after=' + (r.headers.get('Retry-After') || '')))"
                        + ".then(j => done(((j.data || {}).data || {}).data || []))"
                        + ".catch(e => done('ERROR: ' + e));",
                filterPath(), PAGE_SIZE));

        if (result instanceof String error) {
            throw new IllegalStateException("Reading " + resource + " through the API failed: " + error);
        }
        List<Map<String, Object>> records = (List<Map<String, Object>>) result;
        return new ArrayList<>(records.stream().filter(listFilter).toList());
    }

    /**
     * Keeps only the records the screen's list shows: from now on {@link #findAll()} (and so
     * {@link #find}, {@link #count()}, {@link #randomRecord}, {@link #byCode}) returns those matching
     * {@code shownByList}. For a screen whose list sends a filter of its own in the request body.
     *
     * <p>QC 2026-12-08, "تحويل مخزني على طلب": the list asks {@code ShipmentV/filter/3?isDirectTransfer=false}
     * with {@code transferKind >= 1} and shows 19 transfers; the same call without that filter returns 57
     * (38 old transfers without "النوع" the list never shows). The list total was compared with 57, and
     * random documents were looked for among transfers the list cannot open.</p>
     *
     * @param description how the list filters, for the logs (e.g. "transferKind >= 1")
     */
    public DocumentApi restrictTo(Predicate<Map<String, Object>> shownByList, String description) {
        this.listFilter = shownByList;
        this.listFilterDescription = description;
        org.slf4j.LoggerFactory.getLogger(DocumentApi.class).info("{}: only the records with {} (as the list).",
                resource, description);
        return this;
    }

    /** How the records are filtered as the list does ("" = not filtered). */
    public String listFilterDescription() {
        return listFilterDescription;
    }

    /**
     * Every record the API returns for the screen, without the list's filter
     * ({@link #restrictTo(Predicate, String)}). Equal to {@link #findAll()} when no filter is set.
     */
    public List<Map<String, Object>> findAllUnfiltered() {
        Predicate<Map<String, Object>> kept = listFilter;
        listFilter = r -> true;
        try {
            return findAll();
        } finally {
            listFilter = kept;
        }
    }

    /**
     * GET {@code url} (an absolute API url, e.g. one found by {@link #apiUrlsUsedByPage}) with the
     * page's bearer token; returns the parsed JSON (maps / lists), or throws when it fails.
     */
    public Object getJson(String url) {
        Object result = withRetryOn429("GET " + url, () -> ((JavascriptExecutor) driver).executeAsyncScript(
                "const [url, done] = arguments;"
                        + "const cookie = document.cookie.split(';').map(c => c.trim())"
                        + "  .find(c => c.startsWith('authToken='));"
                        + "if (!cookie) { done('ERROR: no authToken cookie (not logged in?)'); return; }"
                        + "const token = decodeURIComponent(cookie.substring('authToken='.length));"
                        + "fetch(url, {headers: {'Authorization': 'Bearer ' + token}})"
                        + ".then(r => r.ok ? r.json() : Promise.reject('HTTP ' + r.status"
                        + "  + ' retry-after=' + (r.headers.get('Retry-After') || '')))"
                        + ".then(j => done({json: j}))"
                        + ".catch(e => done('ERROR: ' + e));",
                url));
        if (result instanceof String error) {
            throw new IllegalStateException("GET " + url + " failed: " + error);
        }
        return ((Map<?, ?>) result).get("json");
    }

    /**
     * POST {@code body} (sent as JSON) to {@code url} (an absolute API url) with the page's bearer token;
     * returns the parsed JSON answer, or throws when it fails. E.g. {@code Item/ItemsAvailableQty}.
     */
    public Object postJson(String url, Object body) {
        Object result = withRetryOn429("POST " + url, () -> ((JavascriptExecutor) driver).executeAsyncScript(
                "const [url, body, done] = arguments;"
                        + "const cookie = document.cookie.split(';').map(c => c.trim())"
                        + "  .find(c => c.startsWith('authToken='));"
                        + "if (!cookie) { done('ERROR: no authToken cookie (not logged in?)'); return; }"
                        + "const token = decodeURIComponent(cookie.substring('authToken='.length));"
                        + "fetch(url, {method: 'POST', headers: {'Content-Type': 'application/json',"
                        + "  'Authorization': 'Bearer ' + token}, body: JSON.stringify(body)})"
                        + ".then(r => r.ok ? r.json() : Promise.reject('HTTP ' + r.status"
                        + "  + ' retry-after=' + (r.headers.get('Retry-After') || '')))"
                        + ".then(j => done({json: j}))"
                        + ".catch(e => done('ERROR: ' + e));",
                url, body));
        if (result instanceof String error) {
            throw new IllegalStateException("POST " + url + " failed: " + error);
        }
        return ((Map<?, ?>) result).get("json");
    }

    /** {@code https://<api host>/api} of the API the page talks to (read from the calls it has made). */
    public String apiBase() {
        return apiUrlsUsedByPage("/api/").stream().findFirst()
                .map(u -> u.substring(0, u.indexOf("/api/") + "/api".length()))
                .orElseThrow(() -> new IllegalStateException("The page has made no /api/ call yet."));
    }

    /**
     * API urls the page has loaded so far (GET calls seen in the browser's resource timings)
     * that contain {@code part}, oldest first. Used to learn the url the app reads a document
     * with (its id in the path), without hard-coding it.
     */
    @SuppressWarnings("unchecked")
    public List<String> apiUrlsUsedByPage(String part) {
        Object urls = ((JavascriptExecutor) driver).executeScript(
                "return performance.getEntriesByType('resource').map(e => e.name)"
                        + "  .filter(n => /\\/api\\//.test(n) && n.includes(arguments[0]));",
                part);
        return urls == null ? List.of() : new ArrayList<>((List<String>) urls);
    }

    /** {@code <resource>/filter}, or {@code resource} itself when it already names the filter path. */
    private String filterPath() {
        return resource.contains("/filter") ? resource : resource + "/filter";
    }

    /** Records matching {@code filter}. */
    public List<Map<String, Object>> find(Predicate<Map<String, Object>> filter) {
        return findAll().stream().filter(filter).toList();
    }

    /** A random record matching {@code filter}, or {@code null} when there is none. */
    public Map<String, Object> randomRecord(Predicate<Map<String, Object>> filter) {

        List<Map<String, Object>> matches = find(filter);
        return matches.isEmpty() ? null : matches.get(random.nextInt(matches.size()));
    }

    /** The record with this document number, or {@code null}. */
    public Map<String, Object> byCode(String code) {
        return find(r -> code.equals(r.get("code"))).stream().findFirst().orElse(null);
    }

    /** Number of records the API reports. */
    public int count() {
        return findAll().size();
    }

    // ----- typed readers (JSON numbers arrive as Long or Double) -----

    public static int intOf(Map<String, Object> record, String field) {
        Object value = record.get(field);
        return value instanceof Number n ? n.intValue() : -1;
    }

    public static boolean isTrue(Map<String, Object> record, String field) {
        return Boolean.TRUE.equals(record.get(field));
    }

    public static String textOf(Map<String, Object> record, String field) {
        Object value = record.get(field);
        return value == null ? "" : value.toString();
    }
}
