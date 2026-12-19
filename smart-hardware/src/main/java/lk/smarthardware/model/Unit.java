package lk.smarthardware.model;
public enum Unit {
    BAG, METER, LITER, KG, TON, PIECE;
    /** Bags and pieces are sold as whole numbers (1, 2, 3). Every other unit allows ONE decimal place (2.5 m). */
    public boolean wholeOnly() { return this == BAG || this == PIECE; }
}
