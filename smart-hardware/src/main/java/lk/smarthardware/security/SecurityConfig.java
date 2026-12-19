package lk.smarthardware.security;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
    @Bean SecurityFilterChain chain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a
            .requestMatchers("/css/**", "/img/**", "/js/**", "/uploads/**", "/login", "/register", "/").permitAll()
            .requestMatchers(HttpMethod.GET, "/shop", "/shop/cart").permitAll()                 // anyone can browse the shop and fill a cart
            .requestMatchers(HttpMethod.POST, "/shop/cart/add", "/shop/cart/remove").permitAll()
            .requestMatchers("/admin/**").hasRole("ADMIN")
            .requestMatchers("/pos/**").hasAnyRole("ADMIN", "CASHIER")
            .requestMatchers("/stock/**").hasAnyRole("ADMIN", "STOREKEEPER")
            .requestMatchers("/shop/**").hasAnyRole("ADMIN", "CUSTOMER")
            .requestMatchers("/supplier/**").hasAnyRole("ADMIN", "SUPPLIER")
            .anyRequest().authenticated())
          .formLogin(f -> f.loginPage("/login").defaultSuccessUrl("/dashboard", false).permitAll())
          .logout(l -> l.logoutSuccessUrl("/login?logout"));
        return http.build();
    }
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
