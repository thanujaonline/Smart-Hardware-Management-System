package lk.smarthardware.model;
public enum OrderStatus {
    PLACED, PACKED, READY, DELIVERED, CANCELLED;
    public OrderStatus next() {
        return switch (this) { case PLACED -> PACKED; case PACKED -> READY; case READY -> DELIVERED; default -> null; };
    }
}
