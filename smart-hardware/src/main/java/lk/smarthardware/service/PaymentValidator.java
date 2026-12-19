package lk.smarthardware.service;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
/**
 * Checks card details typed at the counter or in the online shop.
 * Only the last 4 digits are returned for storing - the full number and the CVV are never saved.
 * NOTE: this is a validation/simulation. A real card charge needs a payment gateway (for example PayHere in Sri Lanka).
 */
public final class PaymentValidator {
    private PaymentValidator() {}
    /** Returns the last 4 digits when everything is valid, otherwise throws IllegalArgumentException with a clear message. */
    public static String validateCard(String number, String holder, String expiry, String cvv) {
        String digits = number == null ? "" : number.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}")) throw new IllegalArgumentException("Card number must be 13 to 19 digits");
        if (!luhn(digits)) throw new IllegalArgumentException("Card number is not valid - please check it");
        if (holder == null || holder.isBlank()) throw new IllegalArgumentException("Enter the name on the card");
        if (!YearMonth.now().isBefore(parseExpiry(expiry))) throw new IllegalArgumentException("Expiry date must be a future date");
        if (cvv == null || !cvv.trim().matches("\\d{3,4}")) throw new IllegalArgumentException("CVV must be 3 or 4 digits");
        return digits.substring(digits.length() - 4);
    }
    /** Accepts 2027-08 (month picker), 08/27 or 08/2027. */
    static YearMonth parseExpiry(String s) {
        if (s == null || s.isBlank()) throw new IllegalArgumentException("Enter the card expiry date");
        String t = s.trim();
        try {
            if (t.matches("\\d{4}-\\d{2}")) return YearMonth.parse(t);
            if (t.matches("\\d{2}/\\d{2}")) return YearMonth.parse(t, DateTimeFormatter.ofPattern("MM/yy"));
            if (t.matches("\\d{2}/\\d{4}")) return YearMonth.parse(t, DateTimeFormatter.ofPattern("MM/yyyy"));
        } catch (DateTimeParseException e) { /* falls through to the message below */ }
        throw new IllegalArgumentException("Card expiry must look like 08/27");
    }
    static boolean luhn(String d) {
        int sum = 0; boolean dbl = false;
        for (int i = d.length() - 1; i >= 0; i--) {
            int n = d.charAt(i) - '0';
            if (dbl) { n *= 2; if (n > 9) n -= 9; }
            sum += n; dbl = !dbl;
        }
        return sum % 10 == 0;
    }
}
