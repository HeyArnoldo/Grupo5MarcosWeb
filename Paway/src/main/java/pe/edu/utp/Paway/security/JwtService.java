package pe.edu.utp.Paway.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

/** Issues and validates HS256-signed JWTs. Subject is the account id; {@code role} is a custom claim. */
@Service
public class JwtService {
    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final String ISSUER = "https://paway.groowtech.com";
    private static final int MIN_SECRET_BYTES = 32;

    public record IssuedToken(String value, long expiresInSeconds) { }

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final Duration expiration;

    public JwtService(@Value("${paway.jwt.secret}") String secret,
            @Value("${paway.jwt.expiration:PT1H}") Duration expiration,
            @Value("${paway.jwt.cookie-secure:false}") boolean cookieSecure) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("paway.jwt.secret must have at least " + MIN_SECRET_BYTES
                    + " bytes (256 bits) for HS256.");
        }
        boolean devSecret = secret.startsWith("paway-dev-only");
        if (devSecret && cookieSecure) {
            // Secure cookies mean an HTTPS deployment: the public dev secret would let anyone forge tokens.
            throw new IllegalStateException("PAWAY_JWT_SECRET must be set when PAWAY_COOKIE_SECURE=true.");
        }
        if (devSecret) {
            log.warn("Using the development JWT secret: set PAWAY_JWT_SECRET in production.");
        }
        SecretKey key = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        this.expiration = expiration;
    }

    public Duration expiration() { return expiration; }

    public IssuedToken issue(AccountPrincipal account) {
        return issue(account, Instant.now());
    }

    /** Issues a token as if it were created at {@code now} (tests use it to build expired tokens). */
    public IssuedToken issue(AccountPrincipal account, Instant now) {
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(ISSUER).subject(String.valueOf(account.accountId()))
                .issuedAt(now).expiresAt(now.plus(expiration)).claim("role", account.role().name()).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new IssuedToken(token, expiration.toSeconds());
    }

    /** The decoded token when the signature, issuer and expiry are valid; empty otherwise. */
    public Optional<Jwt> parse(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            return ISSUER.equals(jwt.getIssuer() == null ? null : jwt.getIssuer().toString())
                    ? Optional.of(jwt) : Optional.empty();
        } catch (JwtException ex) {
            return Optional.empty();
        }
    }
}
