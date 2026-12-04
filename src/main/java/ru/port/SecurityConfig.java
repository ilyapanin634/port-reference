package ru.port;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(Accounts accounts) {
        return username -> {
            Account account = accounts.find(username);
            if (account == null) throw new UsernameNotFoundException(username);
            return User.withUsername(account.username).password(account.passwordHash).roles(account.role).build();
        };
    }

    @Bean
    ApplicationRunner demoAccounts(Accounts accounts, Environment environment) {
        return args -> {
            accounts.seed("admin", environment.getProperty("PORT_ADMIN_PASSWORD", ""), "ADMIN");
            accounts.seed("dispatcher", environment.getProperty("PORT_DISPATCHER_PASSWORD", ""), "DISPATCHER");
        };
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, Accounts accounts) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/register", "/style.css", "/error").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/dispatch/**").hasRole("DISPATCHER")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true))
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .addFilterBefore(new OncePerRequestFilter() {
                    @Override
                    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                                    FilterChain chain) throws ServletException, IOException {
                        var authentication = SecurityContextHolder.getContext().getAuthentication();
                        if (authentication != null && !(authentication instanceof AnonymousAuthenticationToken)) {
                            Account current = accounts.find(authentication.getName());
                            if (current == null || authentication.getAuthorities().stream()
                                    .noneMatch(granted -> granted.getAuthority().equals("ROLE_" + current.role))) {
                                new SecurityContextLogoutHandler().logout(request, response, authentication);
                                response.sendRedirect(request.getContextPath() + "/login?roleChanged");
                                return;
                            }
                        }
                        chain.doFilter(request, response);
                    }
                }, AuthorizationFilter.class)
                .build();
    }
}
