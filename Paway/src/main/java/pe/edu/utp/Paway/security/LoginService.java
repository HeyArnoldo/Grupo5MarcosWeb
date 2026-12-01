package pe.edu.utp.Paway.security;

import java.util.Optional;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import pe.edu.utp.Paway.service.AccountService;

/** Credential check shared by the web login form and {@code POST /api/auth/login}. */
@Service
public class LoginService {
    private final AuthenticationManager authentication;
    private final AccountUserDetailsService users;

    public LoginService(AuthenticationManager authentication, AccountUserDetailsService users) {
        this.authentication = authentication;
        this.users = users;
    }

    /** Empty for an unknown email and for a wrong password alike (no account enumeration). */
    public Optional<AccountPrincipal> authenticate(String email, String password) {
        if (email == null || password == null || password.isEmpty() || !AccountService.encodable(password)) {
            return Optional.empty();
        }
        try {
            Authentication result = authentication.authenticate(UsernamePasswordAuthenticationToken
                    .unauthenticated(AccountService.normalizeEmail(email), password));
            return result.getPrincipal() instanceof AccountPrincipal principal
                    ? Optional.of(principal) : Optional.empty();
        } catch (AuthenticationException ex) {
            return Optional.empty();
        }
    }

    /** The principal of an account that was just created (sign-up signs the customer in). */
    public AccountPrincipal principal(long accountId) {
        return users.loadById(accountId);
    }
}
