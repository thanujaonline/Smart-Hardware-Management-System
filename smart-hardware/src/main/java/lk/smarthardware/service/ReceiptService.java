package lk.smarthardware.service;
import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lk.smarthardware.model.*;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
@Service
public class ReceiptService {   // US-20
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public byte[] forSale(Sale s) {
        List<String[]> rows = new ArrayList<>();
        for (var i : s.getItems()) rows.add(row(i.getProduct(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal()));
        List<String> meta = new ArrayList<>(List.of("Receipt #" + s.getId(), s.getCreatedAt().format(F),
                "Cashier: " + s.getCashierEmail(), "Payment: " + s.getPaymentMethod()));
        if (s.getCustomerName() != null && !s.getCustomerName().isBlank()) meta.add("Customer: " + s.getCustomerName());
        List<String> foot = new ArrayList<>();
        if (s.getDiscountAmount() != null && s.getDiscountAmount().signum() > 0) foot.add("Discount: -Rs. " + money(s.getDiscountAmount()));
        if (s.getPaymentMethod() == PaymentMethod.CASH) { foot.add("Cash: Rs. " + money(s.getAmountPaid())); foot.add("Change: Rs. " + money(s.getChangeGiven())); }
        if (s.getCardLast4() != null) foot.add("Paid by card ending " + s.getCardLast4());
        if (s.getRefundedTotal().signum() > 0) foot.add("Refunded so far: Rs. " + money(s.getRefundedTotal()));
        return render(meta, rows, "TOTAL: Rs. " + money(s.getTotal()), foot);
    }
    public byte[] forOrder(CustomerOrder o) {
        List<String[]> rows = new ArrayList<>();
        for (var i : o.getItems()) rows.add(row(i.getProduct(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal()));
        List<String> meta = List.of("Online order #" + o.getId(), o.getCreatedAt().format(F), "Customer: " + o.getCustomerEmail(), "Status: " + o.getStatus());
        List<String> foot = new ArrayList<>();
        if (o.getPaymentMethod() != null) foot.add("Payment: " + o.getPaymentMethod().getLabel() + (o.getCardLast4() != null ? " (card ending " + o.getCardLast4() + ")" : "")
                + (o.getPaymentStatus() != null ? " - " + o.getPaymentStatus().getLabel() : ""));
        return render(meta, rows, "TOTAL: Rs. " + money(o.getTotal()), foot);
    }
    private String[] row(Product p, BigDecimal q, BigDecimal price, BigDecimal total) {
        return new String[]{p.getName(), q.stripTrailingZeros().toPlainString() + " " + p.getBaseUnit(), money(price), money(total)};
    }
    private String money(BigDecimal v) { return v.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(); }
    private byte[] render(List<String> meta, List<String[]> rows, String totalLine, List<String> foot) {
        try {
            var out = new ByteArrayOutputStream(); var doc = new Document(PageSize.A5, 30, 30, 30, 30);
            PdfWriter.getInstance(doc, out); doc.open();
            doc.add(new Paragraph("SASIRI HARDWARE", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18)));
            for (String m : meta) doc.add(new Paragraph(m, FontFactory.getFont(FontFactory.HELVETICA, 10)));
            doc.add(new Paragraph(" "));
            var t = new PdfPTable(new float[]{4, 2.5f, 1.8f, 2}); t.setWidthPercentage(100);
            for (String h : new String[]{"Item", "Qty", "Price", "Total"})
                t.addCell(new Phrase(h, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10)));
            for (var r : rows) for (String c : r) t.addCell(new Phrase(c, FontFactory.getFont(FontFactory.HELVETICA, 10)));
            doc.add(t); doc.add(new Paragraph(" "));
            doc.add(new Paragraph(totalLine, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13)));
            for (String f : foot) doc.add(new Paragraph(f, FontFactory.getFont(FontFactory.HELVETICA, 10)));
            doc.add(new Paragraph("Thank you for shopping with us!", FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 10)));
            doc.close(); return out.toByteArray();
        } catch (Exception e) { throw new IllegalStateException("Could not create receipt", e); }
    }
}
