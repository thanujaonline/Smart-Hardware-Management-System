package lk.smarthardware.model;
/** How an online (Digital Storefront) customer pays. */
public enum OnlinePayment {
    CARD("Credit / Debit card"), BANK_TRANSFER("Bank transfer"), CASH_ON_DELIVERY("Cash on delivery");
    private final String label;
    OnlinePayment(String l) { label = l; }
    public String getLabel() { return label; }
}
