package pe.edu.utp.Paway.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import pe.edu.utp.Paway.entity.AccountEntity.Role;

/** Authenticated Paway account: the Spring Security view of an {@code account} row. */
public final class AccountPrincipal implements UserDetails {
    private final long accountId;
    private final Role role;
    private final Long customerId;
    private final String displayName;
    private final String email;
    private final String passwordHash;

    public AccountPrincipal(long accountId, Role role, Long customerId, String displayName, String email,
            String passwordHash) {
        this.accountId = accountId;
        this.role = role;
        this.customerId = customerId;
        this.displayName = displayName;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public long accountId() { return accountId; }
    public Role role() { return role; }
    public Long customerId() { return customerId; }
    public String displayName() { return displayName; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }
}
