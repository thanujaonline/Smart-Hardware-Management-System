package lk.smarthardware.security;
import lk.smarthardware.repository.AppUserRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
@Service
public class DbUserDetailsService implements UserDetailsService {
    private final AppUserRepository repo;
    public DbUserDetailsService(AppUserRepository repo) { this.repo = repo; }
    @Override public UserDetails loadUserByUsername(String email) {
        var u = repo.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException(email));
        return User.withUsername(u.getEmail()).password(u.getPassword())
                .roles(u.getRole().name()).disabled(!u.isEnabled()).build();
    }
}
