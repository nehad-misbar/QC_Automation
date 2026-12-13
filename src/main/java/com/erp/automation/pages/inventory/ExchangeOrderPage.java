package com.erp.automation.pages.inventory;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * "أمر الصرف" (المخزون → العمليات): {@code /inventory/exchange-orders}.
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code exchange-orders}; number given on save (DO…); API
 *     {@code POST /api/ShipmentV/filter/2} (70 records: 62 معتمد، 7 مسودة، 1 ملغي);</li>
 *     <li>same header as "أمر التوريد", but "انزال من" and "الرقم" are disabled on a new order;</li>
 *     <li>lines add "الكمية المتوفرة" ({@code availableQty}) before الكمية; no production date;</li>
 *     <li>toolbar: Draft → copy/add/edit/delete/approve/cancel enabled, journal disabled; Approved →
 *     delete disabled, edit/approve/cancel/journal enabled; Cancelled → edit/delete/approve/cancel/
 *     attachments/journal disabled; "⋮" → التصدير الى Excel.</li>
 *     <li>2026-11-30 (coverage review against "أمر التوريد"): same header, so a required select that
 *     appears only after another field (e.g. "الحساب التحليلي" after "الحساب") is filled too
 *     ({@link #fillRequiredEmptySelects()}); "الرقم" beside "انزال من" is found by its label
 *     ({@link #downloadNumberField()}).</li>
 *     <li>QC run 2026-11-30 10:56 (userCanCreateDocument): choosing an item kept by expiry date
 *     ("صنف مبارك") opens the dialog "تواريخ انتهاء الصنف" (one radio per stock expiry date +
 *     "موافق"); it covered the line and typing "الكمية" failed (element not interactable). Every
 *     item choice now answers it ({@link #chooseExpiryDateIfAsked(int)}), and "تاريخ الانتهاء" is
 *     never typed on a line: it comes from the stock ({@link #lineDates()}).</li>
 *     <li>QC run 2026-11-30 11:04 (userCanCreateDocument): 8 random items in "مخزن1-حأ" all had
 *     "الكمية المتوفرة" 0 → no line. 11:13: {@code Item/ByItemCode} without branch / warehouse
 *     gives {@code currentQty} 0 for every item, so that list was empty and the run passed by luck.
 *     QC 2026-11-30 (browser, network): the screen calls {@code Item/ByItemCode?branchId=…&warehouseId=…
 *     &checkForQuntity=true}; its {@code currentQty} is "الكمية المتوفرة" of the warehouse. In "مخزن1-مص"
 *     3 of 389 items had stock. Stock is now read per warehouse ({@link #findStock}).</li>
 * </ul>
 */
public class ExchangeOrderPage extends InventoryDocumentPage {

    public static final String PREFIX = "exchange-orders";
    public static final String API_RESOURCE = "ShipmentV/filter/2";

    /** "تكاليف الأصناف": the same methods as "أمر التوريد" (to confirm in QC for this screen). */
    public static final List<String> COST_METHODS = SupplyOrderPage.COST_METHODS;

    public ExchangeOrderPage(WebDriver driver) {
        super(driver, InventoryScreen.EXCHANGE_ORDERS, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "accountName", "sourceName", "currencyName", "currencyFactor", "costCenterName",
                "responsibleName", "shipmentDate", "branchName", "referenceDocument", "recordStatus", "approvalDate");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("النوع", "الحساب", "الفرع", "المخزن");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("operationTypeCategoryId", "contactAccountId", "branchId", "sourceId");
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
                "costPrice", "total", "expireDate", "sourceId", "note");
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("currencyId", "costCenterId", "responsibleId", "itemsCostsMethode");
    }

    @Override
    public Map<String, String> headerTexts() {
        return Map.of("externalReferenceNo", "EXT-AUTO");
    }

    /** Optional header, then every required select still empty (e.g. "الحساب التحليلي"). */
    @Override
    public Map<String, String> fillOptionalHeader() {
        Map<String, String> filled = super.fillOptionalHeader();
        filled.putAll(fillRequiredEmptySelects());
        return filled;
    }

    /**
     * Id of the input "الرقم" beside "انزال من", found from its label (its id, else its data-testid
     * without the prefix); "" when the form has none.
     */
    public String downloadNumberField() {
        return inputIdOfLabel("الرقم");
    }

    // =====================================================================
    // "تواريخ انتهاء الصنف" (items kept by expiry date)
    // =====================================================================

    /** Title of the dialog shown after choosing an item kept by expiry date. */
    public static final String EXPIRY_DIALOG_TITLE = "تواريخ انتهاء الصنف";

    /** How long the expiry dialog is waited for after an item is chosen. */
    private static final Duration EXPIRY_DIALOG_WAIT = Duration.ofSeconds(3);

    @Override
    public String selectRandomItem(int row) {
        String item = super.selectRandomItem(row);
        chooseExpiryDateIfAsked(row);
        return item;
    }

    @Override
    public String selectItem(int row, String name) {
        String item = super.selectItem(row, name);
        chooseExpiryDateIfAsked(row);
        return item;
    }

    @Override
    public String selectItem(int row, String typed, String name) {
        String item = super.selectItem(row, typed, name);
        chooseExpiryDateIfAsked(row);
        return item;
    }

    /**
     * No header date is typed: "التاريخ" keeps today's date, as the form gives it. QC 2026-11-30
     * (run 13:04, checked by hand on DO2611T42-000001): an exchange order dated before a later
     * movement of its items is refused — "لايمكن اتمام العملية هناك حركات لاحقة للأصناف: …" — and
     * the items used always have one (the supply order that puts them in stock, the approved
     * exchange orders of the run). So the edit / undo / copy tests do not move the date back.
     */
    @Override
    public Map<String, java.time.LocalDate> headerDates() {
        return Map.of();
    }

    /**
     * An issue takes an expiry date that is in stock, chosen in "تواريخ انتهاء الصنف"; a date typed
     * by the test would not exist in the warehouse. So no line date is written (create and edit tests).
     */
    @Override
    public Map<String, java.time.LocalDate> lineDates() {
        return Map.of();
    }

    /**
     * When "تواريخ انتهاء الصنف" opens (within {@link #EXPIRY_DIALOG_WAIT}) after the item of line
     * {@code row} was chosen: a random expiry date (radio) is chosen, then "موافق", and the dialog
     * is waited for to close.
     *
     * @return the expiry date shown on the line afterwards, or "" when the dialog did not open.
     */
    public String chooseExpiryDateIfAsked(int row) {
        if (!isExpiryDialogOpen(EXPIRY_DIALOG_WAIT)) {
            return "";
        }
        Object picked = ((JavascriptExecutor) driver).executeScript(
                "const ds=[...document.querySelectorAll(\"[role='dialog'][data-state='open']\")]"
                        + "  .filter(d=>(d.querySelector('h2')||{}).innerText && d.querySelector('h2').innerText.includes(arguments[0]));"
                        + "const d=ds[ds.length-1]; if(!d) return null;"
                        + "const radios=[...d.querySelectorAll(\"[role='radio'], input[type='radio']\")]"
                        + "  .filter(r=>r.offsetParent!==null);"
                        + "if(!radios.length) return null;"
                        + "const r=radios[Math.floor(Math.random()*radios.length)];"
                        + "r.scrollIntoView({block:'center'}); r.click();"
                        + "const row=r.closest(\"[role='row']\");"
                        + "return (radios.length)+' | '+(row ? row.getAttribute('row-index') : '?');",
                EXPIRY_DIALOG_TITLE);
        if (picked == null) {
            throw new org.openqa.selenium.NoSuchElementException(
                    "\"" + EXPIRY_DIALOG_TITLE + "\" is open on line " + (row + 1) + " but shows no expiry date to choose.");
        }
        new WebDriverWait(driver, Duration.ofSeconds(4)).pollingEvery(Duration.ofMillis(200))
                .until(d -> Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                        "const ds=[...document.querySelectorAll(\"[role='dialog'][data-state='open']\")];"
                                + "const d=ds[ds.length-1]; if(!d) return false;"
                                + "return [...d.querySelectorAll(\"[role='radio'], input[type='radio']\")].some(r=>"
                                + "  r.getAttribute('aria-checked')==='true' || r.getAttribute('data-state')==='checked' || r.checked);")));
        log.info("Line {}: \"{}\" → expiry date chosen (radios | row: {}).", row + 1, EXPIRY_DIALOG_TITLE, picked);
        confirmDialog(); // "موافق"
        new WebDriverWait(driver, Duration.ofSeconds(10)).pollingEvery(Duration.ofMillis(200))
                .until(d -> !isExpiryDialogOpen(Duration.ZERO));
        String date = lineText(row, "expireDate");
        log.info("Line {}: expiry date [{}].", row + 1, date);
        return date;
    }

    /** True when "تواريخ انتهاء الصنف" is open, waiting up to {@code timeout}. */
    private boolean isExpiryDialogOpen(Duration timeout) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        do {
            if (openDialogTitle().contains(EXPIRY_DIALOG_TITLE)) {
                return true;
            }
            if (timeout.isZero()) {
                return false;
            }
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        } while (System.currentTimeMillis() < end);
        return false;
    }

    // =====================================================================
    // Stock per warehouse (QC 2026-11-30)
    // =====================================================================

    /** A branch / warehouse and the items it has in stock (names, as the item list shows them). */
    public record StockLocation(String branch, String warehouse, List<String> items) {
    }

    private static final String FIND_STOCK_SCRIPT = """
            const [branch, warehouse, minQty, searchOthers, done] = arguments;
            const cookie = document.cookie.split(';').map(c => c.trim()).find(c => c.startsWith('authToken='));
            if (!cookie) { done('ERROR: not logged in'); return; }
            const H = {headers: {Authorization: 'Bearer ' + decodeURIComponent(cookie.substring(10))}};
            const m = performance.getEntriesByType('resource').map(e => e.name)
              .map(n => n.match(/^(https?:\\/\\/[^/]+\\/api)\\//)).find(x => x);
            if (!m) { done('ERROR: API host not found'); return; }
            const api = m[1];
            const get = url => fetch(api + url, H).then(r => r.json()).then(x => x.data !== undefined ? x.data : x);
            const norm = t => (t || '').replace(/\\s+/g, ' ').trim();
            (async () => {
              const branches = (await get('/AccBranches/Lookup')).filter(b => !b.isDisabled);
              const warehouses = (await get('/WarehouseV/Lookup')).filter(w => !w.isDisabled && w.branchId);
              const list = await get('/Item/lookupAutoComplete?searchValue=&showVariants=true&skip=0&take=1000&typeOfSearch=2');
              const items = ((list || {}).data || list || []).filter(i => !i.isDisabled && !i.isMaster);
              const branchName = id => norm((branches.find(b => b.id === id) || {}).lookupName);
              let order = warehouses.filter(w => branchName(w.branchId));
              for (let i = order.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [order[i], order[j]] = [order[j], order[i]]; }
              const first = order.filter(w => norm(w.lookupName) === norm(warehouse) && branchName(w.branchId) === norm(branch));
              order = searchOthers ? first.concat(order.filter(w => !first.includes(w))) : first;
              for (const w of order) {
                const stocked = [];
                for (let i = 0; i < items.length; i += 25) {
                  const batch = items.slice(i, i + 25);
                  const out = await Promise.all(batch.map(it => get('/Item/ByItemCode?branchId=' + w.branchId + '&warehouseId=' + w.id
                      + '&checkForQuntity=true&checkStopItem=false&moduleType=4&needMaster=true&onlyBarcode=false&showVariants=true&searchValue='
                      + encodeURIComponent(it.itemBarCode || it.code)).catch(() => null)));
                  out.forEach((d, k) => { if (d && d.uoms && d.uoms.length && Number(d.currentQty) >= minQty) stocked.push(norm(batch[k].itemName)); });
                }
                if (stocked.length) { done([branchName(w.branchId), norm(w.lookupName), stocked]); return; }
              }
              done(null);
            })().catch(e => done('ERROR: ' + e));
            """;

    /**
     * The items of {@code warehouse} (branch {@code branch}) whose "الكمية المتوفرة" is at least
     * {@code minQty} ({@code GET /api/Item/ByItemCode?branchId&warehouseId&checkForQuntity=true}, as the
     * screen does). When that warehouse has none and {@code searchOthers} is true, the other active
     * warehouses are read, in random order, until one has such an item.
     *
     * @return the first branch / warehouse with stock and its stocked items; empty when none has.
     */
    @SuppressWarnings("unchecked")
    public java.util.Optional<StockLocation> findStock(String branch, String warehouse, double minQty, boolean searchOthers) {
        long start = System.currentTimeMillis();
        Object result = ((JavascriptExecutor) driver).executeAsyncScript(FIND_STOCK_SCRIPT, branch, warehouse, minQty, searchOthers);
        if (result instanceof String error) {
            throw new IllegalStateException("Reading the stock of the warehouses failed: " + error);
        }
        if (result == null) {
            log.warn("No warehouse has an item with \"الكمية المتوفرة\" ≥ {} (from {} / {}, others {}; {} ms).",
                    minQty, branch, warehouse, searchOthers ? "searched" : "not searched", System.currentTimeMillis() - start);
            return java.util.Optional.empty();
        }
        List<Object> found = (List<Object>) result;
        StockLocation location = new StockLocation(String.valueOf(found.get(0)), String.valueOf(found.get(1)),
                new ArrayList<>((List<String>) found.get(2)));
        log.info("Stock ≥ {} in {} / {}: {} item(s) {} ({} ms).", minQty, location.branch(), location.warehouse(),
                location.items().size(), location.items(), System.currentTimeMillis() - start);
        return java.util.Optional.of(location);
    }

    /** Stock of one item in a warehouse: name, "الكمية المتوفرة", and whether it is a plain item
     *  (no expiry dates enforced, a stock item, not an assembly, not a variant), the kind the replenishment uses. */
    public record ItemStock(String name, double qty, boolean plain) {
    }

    /** Common start of the stock scripts: API host, token, lookups. */
    private static final String STOCK_SCRIPT_START = """
            const cookie = document.cookie.split(';').map(c => c.trim()).find(c => c.startsWith('authToken='));
            if (!cookie) { done('ERROR: not logged in'); return; }
            const H = {headers: {Authorization: 'Bearer ' + decodeURIComponent(cookie.substring(10))}};
            const m = performance.getEntriesByType('resource').map(e => e.name)
              .map(n => n.match(/^(https?:\\/\\/[^/]+\\/api)\\//)).find(x => x);
            if (!m) { done('ERROR: API host not found'); return; }
            const api = m[1];
            const get = url => fetch(api + url, H).then(r => r.json()).then(x => x.data !== undefined ? x.data : x);
            const norm = t => (t || '').replace(/\\s+/g, ' ').trim();
            const byCode = (w, it) => get('/Item/ByItemCode?branchId=' + w.branchId + '&warehouseId=' + w.id
                + '&checkForQuntity=true&checkStopItem=false&moduleType=4&needMaster=true&onlyBarcode=false&showVariants=true&searchValue='
                + encodeURIComponent(it.itemBarCode || it.code)).catch(() => null);
            const locate = async (branch, warehouse) => {
              const branches = (await get('/AccBranches/Lookup')).filter(b => !b.isDisabled);
              const branchName = id => norm((branches.find(b => b.id === id) || {}).lookupName);
              const warehouses = (await get('/WarehouseV/Lookup')).filter(w => !w.isDisabled && w.branchId && branchName(w.branchId));
              const w = warehouses.find(x => norm(x.lookupName) === norm(warehouse) && branchName(x.branchId) === norm(branch));
              return w ? Object.assign({branchName: branchName(w.branchId)}, w) : null;
            };
            // A plain item: no expiry dates enforced, a stock item, not an assembly, not a variant. QC
            // 2026-11-30: itemMasterId differs from id on every item, so a variant is known by its name
            // ("<item> - <attribute>", e.g. "صنف5-صأ صنف5-صأ - أحمر").
            const plain = (d, it) => !d.enforcExpireDates && d.itemTypeId === 1 && !d.isAsembly
                && !/ - /.test(norm(it.itemName));
            const allItems = async () => {
              const list = await get('/Item/lookupAutoComplete?searchValue=&showVariants=true&skip=0&take=1000&typeOfSearch=2');
              return ((list || {}).data || list || []).filter(i => !i.isDisabled && !i.isMaster);
            };
            """;

    private static final String WAREHOUSE_STOCK_SCRIPT = "const [branch, warehouse, done] = arguments;\n" + STOCK_SCRIPT_START + """
            (async () => {
              const w = await locate(branch, warehouse);
              if (!w) { done(null); return; }
              const items = await allItems();
              const rows = [];
              for (let i = 0; i < items.length; i += 25) {
                const batch = items.slice(i, i + 25);
                const out = await Promise.all(batch.map(it => byCode(w, it)));
                out.forEach((d, k) => { if (d && d.uoms && d.uoms.length) rows.push([norm(batch[k].itemName), Number(d.currentQty) || 0,
                    plain(d, batch[k])]); });
              }
              done([w.branchName, norm(w.lookupName), rows]);
            })().catch(e => done('ERROR: ' + e));
            """;

    private static final String ITEM_STOCK_SCRIPT = "const [branch, warehouse, item, done] = arguments;\n" + STOCK_SCRIPT_START + """
            (async () => {
              const w = await locate(branch, warehouse);
              if (!w) { done('ERROR: no warehouse ' + warehouse + ' in ' + branch); return; }
              const it = (await allItems()).find(i => norm(i.itemName) === norm(item));
              if (!it) { done('ERROR: no item ' + item); return; }
              const d = await byCode(w, it);
              done(d ? Number(d.currentQty) || 0 : 'ERROR: no stock answer for ' + item);
            })().catch(e => done('ERROR: ' + e));
            """;

    /**
     * Every active item with its "الكمية المتوفرة" in {@code warehouse} of {@code branch}
     * ({@code Item/ByItemCode?branchId&warehouseId&checkForQuntity=true}); empty when that
     * branch / warehouse does not exist (or is disabled). Works on any screen of the app.
     */
    @SuppressWarnings("unchecked")
    public java.util.Optional<List<ItemStock>> warehouseStock(String branch, String warehouse) {
        long start = System.currentTimeMillis();
        Object result = ((JavascriptExecutor) driver).executeAsyncScript(WAREHOUSE_STOCK_SCRIPT, branch, warehouse);
        if (result instanceof String error) {
            throw new IllegalStateException("Reading the stock of " + branch + " / " + warehouse + " failed: " + error);
        }
        if (result == null) {
            return java.util.Optional.empty();
        }
        List<Object> found = (List<Object>) result;
        List<ItemStock> rows = new ArrayList<>();
        for (Object row : (List<Object>) found.get(2)) {
            List<Object> r = (List<Object>) row;
            rows.add(new ItemStock(String.valueOf(r.get(0)), ((Number) r.get(1)).doubleValue(), Boolean.TRUE.equals(r.get(2))));
        }
        log.info("Stock of {} / {}: {} item(s), {} with stock ({} ms).", found.get(0), found.get(1), rows.size(),
                rows.stream().filter(r -> r.qty() > 0).count(), System.currentTimeMillis() - start);
        return java.util.Optional.of(rows);
    }

    /** "الكمية المتوفرة" of {@code item} in {@code warehouse} of {@code branch}. */
    public double itemStock(String branch, String warehouse, String item) {
        Object result = ((JavascriptExecutor) driver).executeAsyncScript(ITEM_STOCK_SCRIPT, branch, warehouse, item);
        if (result instanceof String error) {
            throw new IllegalStateException("Reading the stock of " + item + " failed: " + error);
        }
        return ((Number) result).doubleValue();
    }

    private static final String FRESH_PLAIN_ITEMS_SCRIPT = "const [max, exclude, done] = arguments;\n" + STOCK_SCRIPT_START + """
            (async () => {
              const items = (await allItems()).filter(i => !exclude.includes(norm(i.itemName)));
              for (let i = items.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [items[i], items[j]] = [items[j], items[i]]; }
              const fresh = [];
              for (let i = 0; i < items.length && fresh.length < max; i += 25) {
                const batch = items.slice(i, i + 25);
                const out = await Promise.all(batch.map(it => get('/Item/ByItemCode?checkStopItem=false&moduleType=4&needMaster=true'
                    + '&onlyBarcode=false&showVariants=true&searchValue=' + encodeURIComponent(it.itemBarCode || it.code)).catch(() => null)));
                out.forEach((d, k) => {
                  if (d && d.uoms && d.uoms.length && !d.currentQty && !d.hasSale
                      && d.uoms.every(u => !u.avgCost && !u.lastCostPrice)
                      && plain(d, batch[k]) && fresh.length < max) fresh.push(norm(batch[k].itemName));
                });
              }
              done(fresh);
            })().catch(e => done('ERROR: ' + e));
            """;

    /**
     * Up to {@code max} random items without previous movements (no stock, no sale, no cost —
     * the rule of {@link #itemsWithoutMovements(int)}) that are also plain: no expiry dates
     * enforced, a stock item, not a variant. {@code exclude}: names not to return.
     * QC team 2026-11-30: the supply order that tops up the stock of the exchange orders uses them.
     */
    @SuppressWarnings("unchecked")
    public List<String> freshPlainItems(int max, List<String> exclude) {
        Object result = ((JavascriptExecutor) driver).executeAsyncScript(FRESH_PLAIN_ITEMS_SCRIPT, max, exclude);
        if (result instanceof String error) {
            throw new IllegalStateException("Reading the items without movements failed: " + error);
        }
        List<String> names = new ArrayList<>((List<String>) result);
        log.info("Plain items without movements ({}): {}", names.size(), names);
        return names;
    }
}
