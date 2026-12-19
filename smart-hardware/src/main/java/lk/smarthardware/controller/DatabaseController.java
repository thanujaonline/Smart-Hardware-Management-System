package lk.smarthardware.controller;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.*;
@Controller @RequestMapping("/admin/database")      // Admin only (/admin/**)
public class DatabaseController {
    private final JdbcTemplate jdbc; private final DataSource ds;
    public DatabaseController(JdbcTemplate j, DataSource d) { jdbc = j; ds = d; }
    @GetMapping public String view(@RequestParam(required = false) String table, @RequestParam(defaultValue = "false") boolean live, Model m) {
        List<String> tables = jdbc.queryForList("select table_name from information_schema.tables where table_schema = database() order by table_name", String.class);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String t : tables) counts.put(t, jdbc.queryForObject("select count(*) from `" + t + "`", Long.class));
        try (var c = ds.getConnection()) {
            var md = c.getMetaData();
            m.addAttribute("connected", true); m.addAttribute("url", md.getURL());
            m.addAttribute("product", md.getDatabaseProductName() + " " + md.getDatabaseProductVersion()); m.addAttribute("dbUser", md.getUserName());
        } catch (Exception e) { m.addAttribute("connected", false); m.addAttribute("url", e.getMessage()); }
        if (table != null && tables.contains(table)) {            // whitelist: only real table names are ever used in SQL
            var rows = jdbc.queryForList("select * from `" + table + "` order by 1 desc limit 15");
            rows.forEach(r -> r.keySet().removeIf(k -> k.equalsIgnoreCase("password")));   // never show password hashes
            m.addAttribute("rows", rows); m.addAttribute("columns", rows.isEmpty() ? List.of() : new ArrayList<>(rows.get(0).keySet()));
            m.addAttribute("table", table);
        }
        m.addAttribute("counts", counts); m.addAttribute("live", live); m.addAttribute("now", LocalDateTime.now());
        return "admin/database";
    }
}
