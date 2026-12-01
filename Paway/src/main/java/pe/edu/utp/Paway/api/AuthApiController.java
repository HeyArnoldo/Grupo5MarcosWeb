package pe.edu.utp.Paway.api;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import pe.edu.utp.Paway.entity.AccountEntity.Role;
import pe.edu.utp.Paway.model.Shipment;
import pe.edu.utp.Paway.security.AccountPrincipal;
import pe.edu.utp.Paway.security.JwtService;
import pe.edu.utp.Paway.security.LoginService;
import pe.edu.utp.Paway.service.ShipmentService;

/** JSON API secured with a Bearer JWT: obtain a token at {@code /api/auth/login}, then send it on each call. */
@RestController
@RequestMapping("/api")
public class AuthApiController {
    public record LoginRequest(@NotBlank @JsonAlias("username") String email, @NotBlank String password) { }

    public record TokenResponse(String token, String type, long expiresIn, String role) { }

    public record MeResponse(long id, String email, String name, String role, Long customerId) { }

    private final LoginService login;
    private final JwtService jwt;
    private final ShipmentService shipments;

    public AuthApiController(LoginService login, JwtService jwt, ShipmentService shipments) {
        this.login = login;
        this.jwt = jwt;
        this.shipments = shipments;
    }

    @PostMapping("/auth/login")
    public TokenResponse token(@Valid @RequestBody LoginRequest request) {
        AccountPrincipal account = login.authenticate(request.email(), request.password())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos."));
        JwtService.IssuedToken issued = jwt.issue(account);
        return new TokenResponse(issued.value(), "Bearer", issued.expiresInSeconds(), account.role().name());
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal AccountPrincipal account) {
        return new MeResponse(account.accountId(), account.getUsername(), account.displayName(),
                account.role().name(), account.customerId());
    }

    /** A client sees only their own shipments; the administrator sees all of them. */
    @GetMapping("/envios")
    public List<Shipment> myShipments(@AuthenticationPrincipal AccountPrincipal account) {
        return account.role() == Role.ADMIN ? shipments.search("", null, "") : shipments.forClient(account.customerId());
    }

    @GetMapping("/admin/envios")
    public List<Shipment> allShipments() {
        return shipments.search("", null, "");
    }
}
