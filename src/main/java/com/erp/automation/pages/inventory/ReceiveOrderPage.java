package com.erp.automation.pages.inventory;

import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.Map;

/**
 * "أمر الاستلام" (المخزون → العمليات): {@code /inventory/recieve-orders} (the app spells it "recieve").
 *
 * <p>QC 2026-11-25:</p>
 * <ul>
 *     <li>prefix {@code recieve-orders}; number PURCHDRyyMM-nnnnnn shown on a new order; API
 *     {@code POST /api/PurchaseReceived/filter} (24 records: 16 معتمد، 8 مسودة); flags
 *     {@code isApproved}, {@code isCanceled}, {@code isInvoiced}, {@code purchaseOrderCode};</li>
 *     <li>the list has no status column;</li>
 *     <li>header: النوع*، المستند المرجعي* (a purchase order)، المورد*، الرقم الضريبي، رقم فاتورة
 *     المورد*، الفرع*، المخزن*، العملة، التعادل، مركز التكلفة، طريقة احتساب الضريبة، التاريخ
 *     ({@code receivedDate})، تاريخ الاعتماد، امين المخزن، الأسعار* (باستثناء / شاملة الضريبة)،
 *     تكاليف الأصناف، تعميم خصم على الأصناف (نسبة % / قيمة)، الوسم*، البيان;</li>
 *     <li>line tabs "تفاصيل الفاتورة" / "الخصومات والإضافات"; lines: الكمية في الفاتورة
 *     ({@code quantity})، الكمية المستلمة ({@code receivedQty})، الفارق ({@code differenceQty}) …;</li>
 *     <li>toolbar: no cancel; Draft → edit/delete/approve; Approved → edit and delete disabled;</li>
 *     <li>"⋮": التصدير الى Excel، انشاء طلب اعتماد تكاليف (Draft) / طلبات اعتماد التكاليف الجديده،
 *     متابعة من أمر شراء، انشاء فاتورة مشتريات (enabled on an Approved order only)، and the price /
 *     quantity / discount notifications.</li>
 * </ul>
 */
public class ReceiveOrderPage extends InventoryDocumentPage {

    public static final String PREFIX = "recieve-orders";
    public static final String API_RESOURCE = "PurchaseReceived";

    public static final List<String> LINE_TABS = List.of("تفاصيل الفاتورة", "الخصومات والإضافات");
    public static final String MENU_CREATE_PURCHASE_INVOICE = "انشاء فاتورة مشتريات";
    public static final String MENU_FOLLOW_PURCHASE_ORDER = "متابعة من أمر شراء";
    public static final List<String> PRICE_RADIOS = List.of("prices-0", "prices-1");

    // QC 2026-12-02 (⋮ of PURCHDR2608-000001/2/4/6/11):
    // Draft (view): Excel + "انشاء طلب اعتماد تكاليف" enabled, the rest disabled;
    // Draft (edit): "متابعة من أمر شراء" enabled too;
    // Approved: "طلبات اعتماد التكاليف الجديده" replaces "انشاء طلب اعتماد تكاليف"; each notification
    // is enabled only when the order has that difference; a notification opens
    // /inventory/received-notification/view/{id} with code {orderCode}-Cost / -Quantity … and
    // "المستند المرجعي" = the order.
    public static final String MENU_CREATE_COST_REQUEST = "انشاء طلب اعتماد تكاليف";
    public static final String MENU_NEW_COST_REQUESTS = "طلبات اعتماد التكاليف الجديده";
    public static final String MENU_APPROVE_ALL_NOTIFICATIONS = "اعتماد جميع الاشعارات";
    public static final String NOTIFICATION_PATH = "received-notification";
    /** "انشاء فاتورة مشتريات" opens /purchase/invoice-local/add/{id}?typeName=PurchaseReciept. */
    public static final String PURCHASE_INVOICE_PATH = "purchase/invoice-local/add";

    /** ⋮ notification item → a word its "نوع الإشعار" must hold (سعر / كمية observed; the rest by name). */
    public static final Map<String, String> NOTIFICATION_ITEMS = new java.util.LinkedHashMap<>();
    static {
        NOTIFICATION_ITEMS.put("اخطار فارق سعر", "سعر");
        NOTIFICATION_ITEMS.put("اخطار فارق خصومات الاصناف", "خصوم");
        NOTIFICATION_ITEMS.put("اخطار فارق كمية", "كمية");
        NOTIFICATION_ITEMS.put("اخطار فارق خصم", "خصم");
        NOTIFICATION_ITEMS.put("اخطار الاصناف الغير مرغوبة", "مرغوب");
    }

    public ReceiveOrderPage(WebDriver driver) {
        super(driver, InventoryScreen.RECEIVE_ORDERS, PREFIX, API_RESOURCE, "code");
    }

    @Override
    public List<String> expectedListColumns() {
        return List.of("code", "createDate", "representitiveName", "approvalDate", "referenceDocument", "vendorName",
                "currencyName", "convertionRate", "branchName", "warehouseName", "costCenterName", "orderDate");
    }

    @Override
    public List<String> requiredLabels() {
        return List.of("النوع", "المستند المرجعي", "المورد", "رقم فاتورة المورد", "الفرع", "المخزن", "الأسعار", "الوسم");
    }

    @Override
    public List<String> headerSelectsToFill() {
        return List.of("operationTypeCategoryId", "tagId");
    }

    @Override
    public String codePrefix() {
        return "PURCHDR";
    }

    @Override
    public String dateField() {
        return "receivedDate";
    }

    /**
     * "الكمية المستلمة": the quantity a receive order changes. "الكمية في الفاتورة" (quantity) comes
     * from the purchase order and is locked (QC run 2026-12-02 16:02).
     */
    @Override
    public String quantityColumn() {
        return "receivedQty";
    }

    @Override
    public String costColumn() {
        return "cost";
    }

    @Override
    public List<String> lineColumns() {
        return List.of("serial", "code", "itemId", "itemSupplierCode", "mainCategoryName", "uomId",
                "displayPackingUnit", "quantity", "receivedQty", "differenceQty", "cost", "discountRate",
                "discountValue", "actualDiscountRate", "actualDiscountValue");
    }

    /** Approved order: isApproved and not cancelled. */
    public static boolean isApproved(java.util.Map<String, Object> record) {
        return Boolean.TRUE.equals(record.get("isApproved")) && !Boolean.TRUE.equals(record.get("isCanceled"));
    }

    /**
     * Every notification of the order is approved ({@code allNotificationPosted}). QC 2026-12-02 (10
     * approved orders): "انشاء فاتورة مشتريات" is enabled exactly when this is true — also on orders
     * already invoiced (PURCHDR2608-000004/5/10) — and disabled while a notification is pending
     * (PURCHDR2608-000002/3/8/9/14/15).
     */
    public static boolean allNotificationsPosted(java.util.Map<String, Object> record) {
        return Boolean.TRUE.equals(record.get("allNotificationPosted"));
    }

    /** A purchase invoice was already made from it. */
    public static boolean isInvoiced(java.util.Map<String, Object> record) {
        return Boolean.TRUE.equals(record.get("isInvoiced"));
    }

    @Override
    public List<String> optionalSelects() {
        return List.of("currencyId", "costCenterId", "taxCalculationMethode", "purchaseRepresentativeId", "itemsCostsMethode");
    }
}
