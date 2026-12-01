package pe.edu.utp.Paway.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import pe.edu.utp.Paway.service.AccountService;
import pe.edu.utp.Paway.service.AccountService.Credentials;

/** Loads accounts from the database for Spring Security (login by email, JWT subject by id). */
@Service
public class AccountUserDetailsService implements UserDetailsService {
    private final AccountService accounts;

    public AccountUserDetailsService(AccountService accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return accounts.findCredentials(email).map(AccountUserDetailsService::principal)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    /** Re-reads the account on every JWT request, so a deleted account stops working immediately. */
    public AccountPrincipal loadById(long accountId) throws UsernameNotFoundException {
        return accounts.findCredentials(accountId).map(AccountUserDetailsService::principal)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    private static AccountPrincipal principal(Credentials c) {
        return new AccountPrincipal(c.account().accountId(), c.account().role(), c.account().customerId(),
                c.account().displayName(), c.email(), c.passwordHash());
    }
}
