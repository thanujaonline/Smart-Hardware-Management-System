package lk.smarthardware.config;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import javax.sql.DataSource;
@Component @Order(0)
public class DbConnectionCheck implements CommandLineRunner {   // prints a clear DB status in the console at startup
    private final DataSource ds;
    public DbConnectionCheck(DataSource d) { ds = d; }
    @Override public void run(String... args) {
        try (var c = ds.getConnection()) {
            var md = c.getMetaData();
            System.out.println("\n[DB CHECK] CONNECTED -> " + md.getURL() + " | " + md.getDatabaseProductName() + " " + md.getDatabaseProductVersion() + " | user=" + md.getUserName() + "\n");
        } catch (Exception e) {
            System.out.println("\n[DB CHECK] FAILED -> " + e.getMessage() + "\n   Check: MySQL is running, port 3306, and the password in application.properties.\n");
        }
    }
}
