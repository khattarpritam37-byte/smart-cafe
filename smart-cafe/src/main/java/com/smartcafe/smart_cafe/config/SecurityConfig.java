package com.smartcafe.smart_cafe.config;

import com.smartcafe.smart_cafe.entity.AdminUser;
import com.smartcafe.smart_cafe.repository.AdminUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(AdminUserRepository adminUserRepository) {
        return username -> {
            String cleanUsername = username == null ? "" : username.trim();
            AdminUser admin = adminUserRepository.findByUsername(cleanUsername)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found: " + cleanUsername));

            String rawRole = (admin.getRole() == null || admin.getRole().isBlank())
                    ? "ROLE_USER"
                    : admin.getRole().trim().toUpperCase();
            String normalizedRole = rawRole.startsWith("ROLE_") ? rawRole : "ROLE_" + rawRole;

            return User.builder()
                    .username(admin.getUsername())
                    .password(admin.getPasswordHash())
                    .authorities(List.of(new SimpleGrantedAuthority(normalizedRole)))
                    .disabled(!admin.isActive())
                    .build();
        };
    }

    @Bean
    public CommandLineRunner seedDefaultAdmin(AdminUserRepository repo, PasswordEncoder encoder) {
        return args -> {
            AdminUser admin = repo.findByUsername("admin").orElseGet(AdminUser::new);
            if (admin.getFullName() == null || admin.getFullName().isBlank()) {
                admin.setFullName("Cafe Manager");
            }
            admin.setUsername("admin");
            if (admin.getEmail() == null || admin.getEmail().isBlank()) {
                admin.setEmail("admin@smartcafe.local");
            }
            admin.setPasswordHash(encoder.encode("admin123"));
            if (admin.getCafeName() == null || admin.getCafeName().isBlank()) {
                admin.setCafeName("Smart Cafe");
            }
            admin.setRole("ROLE_ADMIN");
            admin.setActive(true);
            repo.save(admin);
        };
    }

    @Bean
    public AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return (request, response, authentication) -> {
            boolean isAdmin = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch("ROLE_ADMIN"::equals);

            if (isAdmin) {
                response.sendRedirect("/admin/dashboard");
            } else {
                response.sendRedirect("/menu");
            }
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AuthenticationSuccessHandler roleBasedSuccessHandler) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/css/**", "/js/**", "/images/**", "/uploads/**",
                                "/menu", "/menu/**", "/auth", "/signup", "/error"
                        ).permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/auth")
                        .loginProcessingUrl("/login")
                        .successHandler(roleBasedSuccessHandler)
                        .failureUrl("/auth?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/auth?logout=true")
                        .permitAll()
                );
        return http.build();
    }
}