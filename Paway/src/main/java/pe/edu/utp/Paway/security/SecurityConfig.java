package pe.edu.utp.Paway.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfException;

/**
 * Two stateless filter chains. {@code /api/**} accepts {@code Authorization: Bearer <jwt>} and has no CSRF
 * (no ambient credentials). Everything else is the Thymeleaf site: the JWT travels in an HttpOnly
 * SameSite=Lax cookie, CSRF tokens protect every form, and /admin and /cliente are role-restricted.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(AccountUserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http, JwtService jwt, AccountUserDetailsService users)
            throws Exception {
        http.securityMatcher("/api/**")
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login", "/api/v1/destinos/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(apiUnauthorized())
                        .accessDeniedHandler(apiForbidden()))
                .addFilterBefore(new JwtAuthenticationFilter(jwt, users, false), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain webChain(HttpSecurity http, JwtService jwt, AccountUserDetailsService users,
            AuthCookie cookie) throws Exception {
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .csrf(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/cliente", "/cliente/**").hasRole("CLIENT")
                        .anyRequest().permitAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(redirectToLogin())
                        .accessDeniedHandler(webDenied()))
                .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/")
                        .addLogoutHandler((request, response, authentication) -> cookie.clear(response)))
                .addFilterBefore(new JwtAuthenticationFilter(jwt, users, true), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** Anonymous visitors of a protected page are sent to the login form. */
    private static AuthenticationEntryPoint redirectToLogin() {
        return (request, response, ex) -> response.sendRedirect(request.getContextPath() + "/login");
    }

    /** Wrong role goes to /login (as before); a missing CSRF token is a plain 403. */
    private static AccessDeniedHandler webDenied() {
        return (request, response, ex) -> {
            if (ex instanceof CsrfException) {
                response.sendError(HttpStatus.FORBIDDEN.value());
            } else {
                response.sendRedirect(request.getContextPath() + "/login");
            }
        };
    }

    private static AuthenticationEntryPoint apiUnauthorized() {
        return (request, response, ex) -> json(response, HttpStatus.UNAUTHORIZED, "Token ausente o inválido.");
    }

    private static AccessDeniedHandler apiForbidden() {
        return (request, response, ex) -> json(response, HttpStatus.FORBIDDEN, "No tienes permisos para este recurso.");
    }

    private static void json(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        if (status == HttpStatus.UNAUTHORIZED) response.setHeader("WWW-Authenticate", "Bearer");
        response.getWriter().write("{\"status\":" + status.value() + ",\"message\":\"" + message + "\"}");
    }
}
