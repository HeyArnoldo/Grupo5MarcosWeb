package pe.edu.utp.Paway.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Validates a JWT and fills the SecurityContext. The web chain reads it from the HttpOnly cookie, the
 * API chain only from {@code Authorization: Bearer}. A missing or invalid token leaves the request
 * anonymous; the entry point of each chain decides how to answer.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final String BEARER = "Bearer ";
    private final JwtService jwt;
    private final AccountUserDetailsService users;
    private final boolean fromCookie;

    public JwtAuthenticationFilter(JwtService jwt, AccountUserDetailsService users, boolean fromCookie) {
        this.jwt = jwt;
        this.users = users;
        this.fromCookie = fromCookie;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = fromCookie ? AuthCookie.read(request) : bearer(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            jwt.parse(token).ifPresent(parsed -> authenticate(parsed, request));
        }
        chain.doFilter(request, response);
    }

    private void authenticate(Jwt parsed, HttpServletRequest request) {
        try {
            AccountPrincipal principal = users.loadById(Long.parseLong(parsed.getSubject()));
            // A role change after issuing the token invalidates it.
            if (!principal.role().name().equals(parsed.getClaimAsString("role"))) return;
            var authentication = UsernamePasswordAuthenticationToken.authenticated(principal, null,
                    principal.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (UsernameNotFoundException | NumberFormatException ex) {
            // Deleted account or malformed subject: stay anonymous.
        }
    }

    private static String bearer(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        return header != null && header.regionMatches(true, 0, BEARER, 0, BEARER.length())
                ? header.substring(BEARER.length()).strip() : null;
    }
}
