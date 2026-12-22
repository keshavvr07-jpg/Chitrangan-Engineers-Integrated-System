package com.fabrication.security;

import com.fabrication.entity.AppUser;
import com.fabrication.entity.Role;
import com.fabrication.repository.AppUserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Deny by default. Public: the website pages, /api/public/**, login/register.
 * Role-isolated portals: ADMIN (/admin, /api/admin), CUSTOMER (/portal, /api/customer),
 * EMPLOYEE (/employee, /api/employee), SUPPLIER (/supplier, /api/supplier).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, ObjectMapper mapper, AppUserRepository users,
                                    @Value("${app.rate-limit.max-attempts:10}") int maxAttempts) throws Exception {
        http
            .csrf(c -> c.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/*.html", "/css/**", "/js/**", "/images/**", "/media/gallery/**", "/favicon.svg", "/error").permitAll()
                .requestMatchers("/api/public/**", "/api/csrf", "/api/auth/**").permitAll()
                .requestMatchers("/api/admin/**", "/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/customer/**", "/portal/**").hasRole("CUSTOMER")
                .requestMatchers("/api/employee/**", "/employee/**").hasRole("EMPLOYEE")
                .requestMatchers("/api/supplier/**", "/supplier/**").hasRole("SUPPLIER")
                .requestMatchers("/api/account/**", "/api/media/avatars/**").authenticated()
                .anyRequest().denyAll())
            .formLogin(f -> f
                .loginPage("/login.html")
                .loginProcessingUrl("/api/auth/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler((req, res, auth) -> {
                    AppUser u = users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
                    json(res, mapper, 200, Map.of("name", u.getFullName(), "role", u.getRole().name(), "redirect", home(u.getRole())));
                })
                .failureHandler((req, res, ex) -> json(res, mapper, 401,
                        Map.of("message", ex instanceof DisabledException ? "This account has been disabled. Please contact us." : "Incorrect email or password."))))
            .logout(l -> l
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpServletResponse.SC_NO_CONTENT)))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> {
                    if (req.getRequestURI().startsWith("/api/")) json(res, mapper, 401, Map.of("message", "Please sign in to continue."));
                    else res.sendRedirect("/login.html?next=" + URLEncoder.encode(req.getRequestURI(), StandardCharsets.UTF_8));
                })
                .accessDeniedHandler((req, res, ex) -> {
                    if (req.getRequestURI().startsWith("/api/")) {
                        String msg = ex instanceof CsrfException ? "Your security token expired. Refresh the page and try again." : "You do not have permission to do that.";
                        json(res, mapper, 403, Map.of("message", msg));
                    } else {
                        res.sendRedirect("/login.html?denied=1");
                    }
                }))
            .addFilterBefore(new RateLimitFilter(maxAttempts), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static String home(Role role) {
        return switch (role) {
            case ADMIN -> "/admin/index.html";
            case CUSTOMER -> "/portal/index.html";
            case EMPLOYEE -> "/employee/index.html";
            case SUPPLIER -> "/supplier/index.html";
        };
    }

    private static void json(HttpServletResponse res, ObjectMapper mapper, int status, Map<String, ?> body) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        mapper.writeValue(res.getWriter(), body);
    }
}
