package com.erp.automation.pages.inventory;

/**
 * The screens of "المخزون → العمليات" covered by the inventory suite, in menu order.
 *
 * <p>Checked in QC on 2026-11-25:</p>
 * <ul>
 *     <li>every link under "العمليات" has a data-testid ({@code inventory-opening-balance}, …);</li>
 *     <li>the five transfer screens sit in the sub-group "التحويل المخزني"
 *     ({@code data-testid="inventory-transfers"}) and their links have NO data-testid,
 *     so they are found by their {@code href};</li>
 *     <li>the menu also offers "اعتمادات تكاليف امر الاستلام"، "طلب التسوية المخزنية"،
 *     "طلبات التجميع" and "إعادة الطلب", which are not part of this suite.</li>
 * </ul>
 */
public enum InventoryScreen {

    OPENING_BALANCE("بضاعة اول مدة", "/inventory/opening-balance", "inventory-opening-balance", false),
    SUPPLY_ORDERS("أمر التوريد", "/inventory/supply-orders", "inventory-supply-orders", false),
    EXCHANGE_ORDERS("أمر الصرف", "/inventory/exchange-orders", "inventory-exchange-orders", false),
    RECEIVE_ORDERS("أمر الاستلام", "/inventory/recieve-orders", "inventory-recieve-orders", false),
    RECEIVED_NOTIFICATIONS("إشعارات اوامر الاستلام", "/inventory/received-notification",
            "inventory-received-notification", false),
    DELIVER_ORDERS("أمر التسليم", "/inventory/deliver-orders", "inventory-deliver-orders", false),
    DIRECT_TRANSFER("التحويل المخزني المباشر", "/inventory/direct-transfer", null, true),
    TRANSFER_REQUESTS("طلب التحويل", "/inventory/transfer-requests", null, true),
    STOCK_TRANSFER("تحويل مخزني على طلب", "/inventory/stock-transfer", null, true),
    TRANSFER_RECEIPT("استلام التحويل", "/inventory/transfer-receipt", null, true),
    TRANSFER_DIFFERENCES("معالجة فروقات التحويلات", "/inventory/transfer-differences", null, true),
    INITIAL_INVENTORY("الجرد الأولي", "/inventory/initial-inventory", "inventory-initial-inventory", false),
    INVENTORY_ITEMS("جرد الأصناف", "/inventory/inventory-items", "inventory-inventory-items", false),
    INVENTORY_ADJUSTMENTS("التسوية المخزنية", "/inventory/inventory-adjustments",
            "inventory-inventory-adjustment", false),
    SCRAP_REQUESTS("طلبات التوالف", "/inventory/scrap-requests", "inventory-scrap-requests", false),
    SCRAP_ORDERS("اوامر التوالف", "/inventory/scrap-operations-order", "inventory-scrap-operations", false),
    ASSEMBLY("التجميع", "/inventory/inventory-assembly", "inventory-inventory-assembly", false),
    DISASSEMBLY("التفكيك", "/inventory/inventory-disAssembly", "inventory-inventory-disassembly", false),
    REPAIR_ORDERS("أمر الإصلاح", "/inventory/external-repair-orders", "inventory-external-repair-orders", false);

    private final String title;
    private final String path;
    private final String linkTestId;
    private final boolean inTransfersGroup;

    InventoryScreen(String title, String path, String linkTestId, boolean inTransfersGroup) {
        this.title = title;
        this.path = path;
        this.linkTestId = linkTestId;
        this.inTransfersGroup = inTransfersGroup;
    }

    /** Arabic title as shown in the menu. */
    public String title() {
        return title;
    }

    /** List path, e.g. {@code /inventory/opening-balance}. */
    public String path() {
        return path;
    }

    /** data-testid of the menu link; {@code null} for the transfer screens (found by href). */
    public String linkTestId() {
        return linkTestId;
    }

    /** True for the screens under the sub-group "التحويل المخزني". */
    public boolean inTransfersGroup() {
        return inTransfersGroup;
    }
}
