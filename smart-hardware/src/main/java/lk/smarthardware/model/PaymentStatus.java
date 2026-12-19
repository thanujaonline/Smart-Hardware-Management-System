package lk.smarthardware.model;
public enum PaymentStatus {
    PAID("Paid"), PENDING_VERIFICATION("Waiting for bank transfer check"), PAY_ON_DELIVERY("To be paid in cash");
    private final String label;
    PaymentStatus(String l) { label = l; }
    public String getLabel() { return label; }
}
