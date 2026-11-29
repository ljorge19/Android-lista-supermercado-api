package android.api.config;

import android.api.persistence.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import jakarta.servlet.DispatcherType;

@Configuration
public class SecurityConfig {
    @Bean
    ApplicationRunner ensureUniqueLoginIndex(MongoTemplate mongo) {
        return args -> mongo.indexOps(android.api.model.User.class)
                .ensureIndex(new Index().on("login", Sort.Direction.ASC).unique());
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return login -> {
            android.api.model.User user = users.findByLogin(login);
            if (user == null || user.getId() == null) {
                throw new UsernameNotFoundException("Invalid credentials");
            }
            return User.withUsername(user.getId())
                    .password(user.getPassword())
                    .roles("USER")
                    .build();
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/health", "/health/").permitAll()
                        .requestMatchers(HttpMethod.POST, "/user", "/user/").permitAll()
                        .requestMatchers(HttpMethod.GET, "/user/me", "/user/me/").authenticated()
                        .requestMatchers("/lista", "/lista/**").authenticated()
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
