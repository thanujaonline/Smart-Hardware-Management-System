package lk.smarthardware;
import lk.smarthardware.model.*;
import lk.smarthardware.repository.*;
import lk.smarthardware.service.CreditService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @Transactional
class CreditServiceTest {   // the three edge cases required by the Definition of Done
    @Autowired CreditService credit; @Autowired ContractorRepository contractors; @Autowired CreditEntryRepository entries;
    private Contractor contractor(String limit) {
        var c = new Contractor(); c.setName("Test contractor"); c.setCreditLimit(new BigDecimal(limit)); return contractors.save(c); }
    private BigDecimal balance(Contractor c) { return contractors.findById(c.getId()).get().getBalance(); }
    @Test void exactlyAtLimitIsAllowed() {
        var c = contractor("1000"); credit.charge(c.getId(), new BigDecimal("1000"), 1L, "t");
        assertEquals(0, new BigDecimal("1000").compareTo(balance(c))); }
    @Test void overLimitIsBlocked() {
        var c = contractor("1000");
        assertThrows(IllegalArgumentException.class, () -> credit.charge(c.getId(), new BigDecimal("1000.01"), 1L, "t")); }
    @Test void overdueAccountIsBlockedUntilPaid() {
        var c = contractor("5000"); credit.charge(c.getId(), new BigDecimal("500"), 1L, "t");
        var e = entries.findByContractorIdOrderByCreatedAtDesc(c.getId()).get(0); e.setDueDate(LocalDate.now().minusDays(1)); entries.save(e);
        assertTrue(credit.isOverdue(c.getId()));
        assertThrows(IllegalArgumentException.class, () -> credit.charge(c.getId(), BigDecimal.TEN, 2L, "t"));
        credit.pay(c.getId(), new BigDecimal("500"), "settled", "t");
        assertFalse(credit.isOverdue(c.getId())); credit.charge(c.getId(), BigDecimal.TEN, 3L, "t"); }
    @Test void partialPaymentReducesBalanceAndCannotExceedDebt() {
        var c = contractor("5000"); credit.charge(c.getId(), new BigDecimal("800"), 1L, "t");
        credit.pay(c.getId(), new BigDecimal("300"), "part", "t");
        assertEquals(0, new BigDecimal("500").compareTo(balance(c)));
        assertThrows(IllegalArgumentException.class, () -> credit.pay(c.getId(), new BigDecimal("501"), "x", "t")); }
}
