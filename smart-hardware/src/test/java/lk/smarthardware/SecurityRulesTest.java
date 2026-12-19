package lk.smarthardware;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@SpringBootTest @AutoConfigureMockMvc
class SecurityRulesTest {
    @Autowired MockMvc mvc;
    @Test void anonymousIsRedirectedToLogin() throws Exception { mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection()); }
    @Test @WithMockUser(roles = "CASHIER") void cashierCannotOpenAdmin() throws Exception { mvc.perform(get("/admin/users")).andExpect(status().isForbidden()); }
    @Test @WithMockUser(roles = "STOREKEEPER") void storekeeperCannotOpenPos() throws Exception { mvc.perform(get("/pos")).andExpect(status().isForbidden()); }
    @Test @WithMockUser(roles = "ADMIN") void adminCanOpenUsers() throws Exception { mvc.perform(get("/admin/users")).andExpect(status().isOk()); }
}
