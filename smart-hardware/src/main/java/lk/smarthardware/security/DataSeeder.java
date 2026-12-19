package lk.smarthardware.security;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
@Component
public class DataSeeder implements CommandLineRunner {
    private final AppUserRepository repo; private final PasswordEncoder enc;
    private final SupplierRepository suppliers; private final SupplierInvoiceRepository invoices; private final SupplierRequestRepository requests;
    @Value("${app.demo-accounts:true}") private boolean demoAccounts;      // set to false in application.properties before real use
    public DataSeeder(AppUserRepository r, PasswordEncoder e, SupplierRepository s, SupplierInvoiceRepository i, SupplierRequestRepository q) {
        repo = r; enc = e; suppliers = s; invoices = i; requests = q; }
    @Override public void run(String... args) {
        seed("Shop Owner", "admin@shop.lk", Role.ADMIN);
        if (!demoAccounts) return;
        // demo logins, all with the password Pass@123 - for testing every role
        seed("Demo Cashier", "cashier@shop.lk", Role.CASHIER);
        seed("Demo Storekeeper", "storekeeper@shop.lk", Role.STOREKEEPER);
        seed("Demo Customer", "customer@shop.lk", Role.CUSTOMER);
        seed("Demo Supplier", "supplier@shop.lk", Role.SUPPLIER);
        if (suppliers.findByEmailIgnoreCase("supplier@shop.lk").isEmpty()) {
            var s = new Supplier(); s.setName("Lanka Cement Suppliers"); s.setPhone("0112345678"); s.setEmail("supplier@shop.lk"); suppliers.save(s);
            var i = new SupplierInvoice(); i.setSupplier(s); i.setInvoiceNo("INV-1001"); i.setAmount(new BigDecimal("250000.00")); i.setDueDate(LocalDate.now().plusDays(30)); invoices.save(i);
            var r = new SupplierRequest(); r.setSupplier(s); r.setProductName("Portland Cement OPC 42.5"); r.setQuantityText("200 bag");
            r.setQuantity(new BigDecimal("200")); r.setUnitPrice(new BigDecimal("780.00")); r.setRequestedBy("admin@shop.lk"); requests.save(r);
        }
    }
    private void seed(String name, String email, Role role) {
        if (repo.existsByEmail(email)) return;
        var u = new AppUser(); u.setFullName(name); u.setEmail(email);
        u.setPassword(enc.encode("Pass@123")); u.setRole(role); repo.save(u);
    }
}
